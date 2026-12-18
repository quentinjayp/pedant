package com.pedant.app

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt
import kotlin.random.Random
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

sealed interface Screen {
    /** The phone has less memory than Pedant needs; the app goes no further. */
    data object TooLittleMemory : Screen
    data object Setup : Screen
    data object Crashed : Screen
    data object Home : Screen
    data object PickLanguage : Screen
    data object Conversation : Screen
    data object Settings : Screen
    /** The quiz on the last conversation, a page of its own. */
    data object Quiz : Screen
    /** The lessons: the language, then the topics and their lessons. */
    data object Lessons : Screen
    /** A lesson under way. */
    data object Lesson : Screen
    /** The drag test (debug mode), from Settings. */
    data object DragTest : Screen
    data object ScoresTest : Screen
}

enum class Busy(val label: String) {
    Idle(""),
    /** From a tap on a talk button until the microphone is recording. */
    MicStarting("Getting the microphone ready…"),
    Listening("Listening…"),
    Transcribing("Working out what you said…"),
    Thinking("Thinking…"),
    Speaking("Speaking…"),
    Preparing("Preparing the phrase…"),
    Starting("Getting ready…"),
    Translating("Translating the reply…"),
}

/** A tapped word: its meaning in context and how to say it. Null fields are still loading. */
data class WordLookup(
    val word: String,
    val sentence: String,
    val meaning: String? = null,
    val sounds: String? = null,
    val error: String? = null,
    val loading: Boolean = true,
    /** The IPA isn't the dictionary's but generated (espeak-ng's), and is labelled so. */
    val soundsGenerated: Boolean = true,
    /** The dictionary's meanings, a group per part of speech, to lay out; [meaning] is the same as text. */
    val groups: List<Dictionary.Group>? = null,
) {
    /** [sounds] respelled the English way. */
    val soundsLike: String? get() = sounds?.let(Respell::fromIpa)?.ifEmpty { null }

    /** The meaning comes from the downloaded dictionary, not Gemma (whose meanings are labelled generated). */
    val fromDictionary: Boolean get() = groups != null
}

sealed interface ChatItem {
    /** What the learner typed, in English. */
    data class User(val text: String) : ChatItem
    /** What the learner said in the language, as the speech recognizer heard it (Free talk). */
    data class Spoken(val text: String, val typed: Boolean = false) : ChatItem
    data class Tutor(val reply: String, val english: String? = null) : ChatItem
    /** The phrase to say, translated from what the learner wanted to say. */
    data class Say(val english: String, val phrase: String) : ChatItem
    /** One try at saying [phrase]. */
    data class Attempt(val heard: String, val sounds: String, val result: AttemptResult, val phrase: String) : ChatItem
    data class Note(val text: String) : ChatItem
}

/** The phrase being practised, its audio and its expected sounds per word. */
private class Drill(val phrase: String, val audio: Audio, val refWords: Deferred<List<RefWord>>) {
    /** The phrase said slowly, made the first time it's asked for. */
    var slowAudio: Audio? = null
}

data class Progress(val done: Long, val total: Long, val label: String)

class AppViewModel(app: Application) : AndroidViewModel(app) {

    init {
        Instructions.load(app)
        Scenario.load(app)
        Lessons.load(app)
        loadLanguages(app)
    }

    private val store = ModelStore(app)
    private val diagnostics = Diagnostics(app)
    private val openings = OpeningCache(app.filesDir, app.assets)
    private val recorder = MicRecorder(app.assets)
    private var tutor: Tutor? = null

    /**
     * ONNX Runtime's settings for the speech recognizer, ZIPA and Piper: its memory pool off. With
     * it on, Piper and ZIPA held 859 MB after a little use, against 453 MB with it off, and kept
     * growing (Piper by about 160 MB at each of its first runs); they were no slower without it.
     */
    private val onnx by lazy { OnnxSettings(app.cacheDir) }
    private var stt: SpeechToText? = null
    private var zipa: SoundRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsVoice: String? = null

    var screen by mutableStateOf<Screen>(Screen.Setup)
        private set
    var progress by mutableStateOf<Progress?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var crashReport by mutableStateOf<String?>(null)
        private set
    var language by mutableStateOf<Language?>(null)
        private set
    private var busyState by mutableStateOf(Busy.Idle)

    /** What the app is busy with; Idle when it's waiting for the learner. A change resets [status]. */
    var busy: Busy
        get() = busyState
        private set(value) {
            if (value == busyState) return
            busyState = value
            status = Status(value.label, SystemClock.elapsedRealtime())
        }

    /**
     * What the app is doing while it's busy, said exactly (as AI chatbots do): [text], since [since]
     * (SystemClock.elapsedRealtime), so the conversation can count the seconds.
     */
    data class Status(val text: String, val since: Long)

    var status by mutableStateOf(Status("", 0L))
        private set

    /** Says exactly what's under way, while busy; the seconds count again from now if it changed. */
    private fun step(text: String) {
        if (status.text != text) status = Status(text, SystemClock.elapsedRealtime())
    }
    /** The conversation's scenario: chosen in New conversation (see [scenarioChoice]), or the saved one's. */
    var scenario by mutableStateOf(Scenario.None)
    /**
     * Gemma's mood in the conversation (one of [Instructions.moods]): drawn at random for a new one
     * in a scenario, none in No Scenario, and the saved one's when continuing.
     */
    var mood: String? = null
        private set
    /**
     * What goes wrong in the conversation, as Gemma is told (see [Scenario.drawTwist]): drawn at
     * random for a new one at Independent, and the saved one's when continuing. Not shown.
     */
    private var twist: String? = null
    /** Formal or casual: what Gemma is told with each phrase and translation, so a change applies to the next one. */
    var register by mutableStateOf(Register.Formal)

    private val uiPrefs = app.getSharedPreferences("ui", Context.MODE_PRIVATE)

    /**
     * Basic or Independent: the conversation's band. Chosen in New conversation and remembered for
     * the next one; a continued conversation keeps its own.
     */
    var band by mutableStateOf(Band.entries.firstOrNull { it.name == uiPrefs.getString("band", null) } ?: Band.Basic)
        private set

    /** Debug mode (Settings): records what the app does, and reports a crash when it opens next. Off by default. */
    var debugMode by mutableStateOf(diagnostics.enabled)
        private set

    /** Whether tips show, in conversations and lessons (Settings). On unless turned off. */
    var tipsOn by mutableStateOf(uiPrefs.getBoolean("tips", true))
        private set

    /**
     * Fast reply (Settings, the conversation settings and the new conversation form, all one setting): in
     * conversations and lessons, what the learner said is the speech recognizer's transcript, not
     * corrected by Gemma. Off unless turned on.
     */
    var fastReply by mutableStateOf(uiPrefs.getBoolean("fastReply", false))
        private set

    fun chooseFastReply(on: Boolean) {
        fastReply = on
        uiPrefs.edit().putBoolean("fastReply", on).apply()
    }

    fun chooseTips(on: Boolean) {
        tipsOn = on
        uiPrefs.edit().putBoolean("tips", on).apply()
    }

    fun chooseDebugMode(on: Boolean) {
        debugMode = on
        diagnostics.enabled = on
        if (!on) recordProfile(false)
    }

    /** Recording a profile can be offered: Android 15 and later. */
    val profilesOffered = Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM

    /** A profile is being recorded (see [ProfileRecorder]). */
    var profiling by mutableStateOf(false)
        private set

    /** Why the last profile couldn't be recorded, if it couldn't. */
    var profileProblem by mutableStateOf<String?>(null)
        private set

    private val profileRecorder: Any? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) ProfileRecorder(app) else null

    /**
     * Starts or stops recording a profile. Once it's recorded, the share sheet opens to send it
     * somewhere (Files, Drive, an email).
     */
    fun recordProfile(on: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM || on == profiling) return
        val recorder = profileRecorder as? ProfileRecorder ?: return
        if (!on) {
            recorder.stop()
            return
        }
        profileProblem = null
        profiling = true
        recorder.start { profile, problem ->
            profiling = false
            profileProblem = problem
            if (profile != null) shareProfile(profile)
        }
    }

    private fun shareProfile(profile: File) {
        val app = getApplication<Application>()
        val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", profile)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/octet-stream")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        app.startActivity(Intent.createChooser(send, "Share the profile").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Chooses the band for a new conversation. The scenario chosen is kept only if the band offers it. */
    fun chooseBand(chosen: Band) {
        band = chosen
        uiPrefs.edit().putString("band", chosen.name).apply()
        when (val c = scenarioChoice) {
            is ScenarioChoice.One -> if (chosen !in c.scenario.bands) scenarioChoice = ScenarioChoice.None
            ScenarioChoice.TwoCard -> drawCards()
            else -> {}
        }
    }

    /** What's chosen in New conversation's Scenario dropdown. */
    var scenarioChoice by mutableStateOf<ScenarioChoice>(ScenarioChoice.None)
        private set

    /** For 2 Card: the two scenarios drawn, and the one picked of them, if any. */
    var cards by mutableStateOf<List<Scenario>>(emptyList())
        private set
    var pickedCard by mutableStateOf<Scenario?>(null)
        private set

    fun chooseScenario(choice: ScenarioChoice) {
        scenarioChoice = choice
        if (choice == ScenarioChoice.TwoCard) drawCards()
    }

    fun pickCard(card: Scenario) {
        if (card in cards) pickedCard = card
    }

    /** Draws two of the band's scenarios with the app's random numbers (never Gemma's choice). */
    private fun drawCards() {
        cards = Scenario.forBand(band).shuffled().take(2)
        pickedCard = null
    }

    /** Whether New conversation's choices are complete enough to start: 2 Card needs a card picked. */
    val scenarioReady: Boolean get() = scenarioChoice != ScenarioChoice.TwoCard || pickedCard != null

    /** The scenario a new conversation starts with, from [scenarioChoice]; Random draws one now. */
    private fun chosenScenario(): Scenario = when (val c = scenarioChoice) {
        ScenarioChoice.None -> Scenario.None
        ScenarioChoice.Random -> Scenario.forBand(band).randomOrNull() ?: Scenario.None
        ScenarioChoice.TwoCard -> pickedCard ?: Scenario.None
        is ScenarioChoice.One -> c.scenario
    }

    /**
     * The learner's own language, chosen in Settings (English unless chosen otherwise): what they
     * say before it's translated, and what translations, meanings from Gemma and notes are in.
     * A new conversation takes it; one under way keeps the own language it started with ([own]).
     */
    var ownSetting by mutableStateOf(
        LANGUAGES.firstOrNull { it.code == uiPrefs.getString("ownLanguage", DEFAULT_OWN) && it.ownOffered }
            ?: LANGUAGES.first { it.code == DEFAULT_OWN },
    )
        private set

    fun chooseOwnLanguage(lang: Language) {
        ownSetting = lang
        uiPrefs.edit().putString("ownLanguage", lang.code).apply()
    }

    /**
     * The language chosen in New conversation, remembered for the next one: null until one is
     * chosen, or when it's now the learner's own language or isn't offered at any band. It's chosen
     * first, and the bands offered follow it ([bandsOffered]).
     */
    private var newLanguageSetting by mutableStateOf(LANGUAGES.firstOrNull { it.code == uiPrefs.getString("newLanguage", null) })
    val newLanguage: Language? get() = newLanguageSetting?.takeIf { it.code != ownSetting.code && it.bands.isNotEmpty() }

    /** The languages New conversation offers: every one offered at a band, but the learner's own. */
    val languagesToLearn: List<Language> get() = LANGUAGES.filter { it.code != ownSetting.code && it.bands.isNotEmpty() }

    /** The bands New conversation offers: the chosen language's (Czech only at Basic), or all of them. */
    val bandsOffered: List<Band> get() = Band.entries.filter { b -> newLanguage?.let { b in it.bands } ?: true }

    fun chooseNewLanguage(lang: Language) {
        newLanguageSetting = lang
        uiPrefs.edit().putString("newLanguage", lang.code).apply()
        fitBandToLanguage()
    }

    /** Moves the band to one the chosen language is offered at, if it isn't offered at this one. */
    fun fitBandToLanguage() {
        val offered = bandsOffered
        if (band !in offered) offered.firstOrNull()?.let(::chooseBand)
    }

    /** The learner's own language in the conversation on screen. */
    var own by mutableStateOf(ownSetting)
        private set

    /** How much help there is with each phrase, or none (Free talk, Text only). Remembered. */
    var mode by mutableStateOf(Mode.entries.firstOrNull { it.name == uiPrefs.getString("mode", null) } ?: Mode.Intermediate)
        private set

    /** Changes the mode. A phrase already under way carries on as it was; the next one follows it. */
    fun chooseMode(chosen: Mode) {
        mode = chosen
        // Out of Repeat word, a phrase waiting for its word-by-word step is practised whole instead.
        if (chosen != Mode.Beginner) walkPending = false
        uiPrefs.edit().putString("mode", chosen.name).apply()
        // Loaded ahead of the first try; switching to Free talk lets ZIPA go at the first talk there,
        // and the translation instructions go now.
        if (screen == Screen.Conversation && chosen.translatesAndGrades) {
            fitZipaToMode()
            language?.let { lang -> viewModelScope.launch(Dispatchers.Default) { prepareTranslation(lang) } }
        }
        if (!chosen.translatesAndGrades) tutor?.dropTranslation()
        if (screen == Screen.Conversation) {
            modeFit?.cancel()
            modeFit = conversationScope.launch { fitVoiceToMode() }
        }
    }

    /** The conversation being fitted to a newly chosen mode, once the app is idle. */
    private var modeFit: Job? = null

    /**
     * Once the app is idle: into Text only, a phrase under way is skipped, since it can't be said;
     * out of it, the voice is loaded, which Text only goes without.
     */
    private suspend fun fitVoiceToMode() {
        snapshotFlow { busy }.first { it == Busy.Idle }
        val lang = language ?: return
        if (mode.speaks) {
            if (tts != null && ttsVoice == lang.piperVoice) return
            launchAction(Busy.Starting) {
                step("Loading the voice…")
                voiceFor(lang)?.let { loadVoice(lang, it) }
            }
        } else {
            val d = drill ?: return
            launchAction(Busy.Thinking) { skipPhrase(d) }
        }
    }

    /**
     * Has Gemma read the translation instructions for [lang], the learner's lines' and its replies',
     * so the first translation doesn't wait for them: done while the conversation opens, not while
     * the learner talks, when the speech recognizer needs the phone. In Free talk only the replies'
     * (the learner's lines aren't translated); nothing to do for any already read.
     */
    private suspend fun prepareTranslation(lang: Language) {
        runCatching {
            // The learner's lines first, since they're translated first (not in Free talk); then
            // Gemma's replies, in every mode.
            if (mode.translatesAndGrades) tutor?.prepareTranslation(lang, register)
            tutor?.prepareReplyTranslation(lang)
        }.onFailure { diagnostics.log("Couldn't prepare translating: ${it.message}") }
    }

    /**
     * ZIPA hears sounds, which only the modes that grade need: in Free talk its memory is given back.
     * In the others it's not loaded ahead either: it loads once the first phrase's translation is
     * written, for its expected sounds, and whatever else needs it (a try, a lookup, the quiz) loads
     * it then.
     */
    private fun fitZipaToMode() {
        if (mode.translatesAndGrades) return
        viewModelScope.launch(Dispatchers.Default) {
            runCatching { zipa?.release() }.onFailure { diagnostics.log("ZIPA couldn't be released: ${it.message}") }
        }
    }

    /**
     * Beginner's word-by-word step: the phrase's words, the one being said ([position]), how many
     * tries at it have failed, the sounds heard in the last try and a line about what just happened.
     */
    data class WordWalk(
        val phrase: String,
        val words: List<RefWord>,
        val position: Int,
        val fails: Int = 0,
        val heard: String = "",
        val note: String? = null,
        /** The word's meaning, IPA and respelling, as the word bubble has them; null until found. */
        val info: WordLookup? = null,
    ) {
        val word: RefWord get() = words[position]
    }

    /**
     * The word-by-word step under way, shown as a page of its own in place of the conversation;
     * null when there is none. It can't be closed: only each word said right (or skipped after
     * [SKIP_AFTER_FAILS] failed tries) moves it on. Leaving the conversation keeps the word
     * reached, and continuing comes back to it.
     */
    var walk by mutableStateOf<WordWalk?>(null)
        private set

    /**
     * Repeat word's phrase is ready but its word-by-word step hasn't started: the conversation shows
     * what the learner said (to edit, if it was misheard) and the phrase, and Start learning opens
     * the step.
     */
    var walkPending by mutableStateOf(false)
        private set

    /**
     * Whether this conversation's tip that what was said can be edited before Start learning has
     * been shown and gone (Start learning tapped, or the line edited or deleted): it shows once per
     * conversation.
     */
    private var editTipDone by mutableStateOf(false)

    /** The tip, in the conversation below the phrase, while Repeat word's phrase waits on Start learning. */
    val editTipShown: Boolean get() = tipsOn && walkPending && mode == Mode.Beginner && !editTipDone

    /**
     * What the talking under way is for, when it isn't the conversation's own line or phrase: a try
     * in the practice window, at the word-by-word step's word, at a quiz question or in a lesson.
     */
    private sealed interface TalkFor {
        data class Practice(val target: PracticeTarget) : TalkFor
        data object Walk : TalkFor
        data object Quiz : TalkFor
        data class Lesson(val talk: LessonTalk) : TalkFor
    }

    private var talkFor: TalkFor? = null

    /** How the phrase to say is given: by voice, as text, or both. Remembered. */
    var phraseGuide by mutableStateOf(
        PhraseGuide.entries.firstOrNull { it.name == uiPrefs.getString("phraseGuide", null) } ?: PhraseGuide.VoiceAndText,
    )
        private set

    fun choosePhraseGuide(guide: PhraseGuide) {
        phraseGuide = guide
        uiPrefs.edit().putString("phraseGuide", guide.name).apply()
        // A phrase already hidden shows again; a change to Voice only starts with the next phrase.
        if (guide != PhraseGuide.VoiceOnly) hiddenPhraseIndex = null
    }

    /**
     * The chat index of the phrase whose text is hidden (Voice only): from when it's translated
     * until the first try at it, or until it's skipped or dropped.
     */
    var hiddenPhraseIndex by mutableStateOf<Int?>(null)
        private set

    /** Whether the voice says the phrase: after it's translated, after a failed try, and on request. */
    val phraseSpoken: Boolean get() = phraseGuide != PhraseGuide.TextOnly

    /** Whether the conversation's footer is folded away, leaving only the talk button. Remembered. */
    var dockCollapsed by mutableStateOf(uiPrefs.getBoolean("dockCollapsed", false))
        private set

    fun toggleDock() {
        dockCollapsed = !dockCollapsed
        uiPrefs.edit().putBoolean("dockCollapsed", dockCollapsed).apply()
    }
    private var drill by mutableStateOf<Drill?>(null)
    /** The phrase to repeat, or null while waiting for the next English line. */
    val drillPhrase: String? get() = drill?.phrase
    var drillAttempts by mutableStateOf(0)
        private set
    val chat = mutableStateListOf<ChatItem>()

    /**
     * Everything a conversation does (replies, speech, checks) runs in this scope, so starting a new
     * conversation can stop it all, and wait for it, before anything is released.
     */
    private val conversationJobs = SupervisorJob(viewModelScope.coroutineContext[Job])
    private val conversationScope = CoroutineScope(viewModelScope.coroutineContext + conversationJobs)
    /**
     * The chat index of the English line whose phrase is being practised. It can be
     * edited (from its menu) until the phrase is said or skipped.
     */
    var editableIndex by mutableStateOf<Int?>(null)
        private set

    /** The word bubble being shown, if any. */
    var lookup by mutableStateOf<WordLookup?>(null)
        private set
    private val lookupCache = mutableMapOf<Pair<String, String>, WordLookup>()

    /** The current language's downloaded dictionary, the first place word lookups look. */
    @Volatile private var dictionary: Dictionary? = null

    /** A newer dictionary for the current language, offered to the learner. */
    var dictionaryOffer by mutableStateOf<DictionaryInfo?>(null)
        private set

    /** Progress (0 to 1) of a dictionary download in progress, or null. */
    var dictionaryProgress by mutableStateOf<Float?>(null)
        private set

    /** What to do next, shown above the talk button. */
    val hint: String
        get() = when {
            busy != Busy.Idle -> status.text
            drillPhrase == null && mode == Mode.FreeTalk -> "Tap the button and say what you want in ${language?.englishName ?: "the language"}"
            mode == Mode.TextOnly -> "Type what you want to say in ${language?.englishName ?: "the language"}"
            drillPhrase == null -> "Tap the button and say in ${own.englishName} what you want to say, or type it"
            // The tip in the conversation says what to do; the talk button is hidden.
            walkPending && mode == Mode.Beginner -> ""
            else -> "Tap the button and say the phrase"
        }

    /** Whether the phone has the memory Pedant needs. A phone whose memory can't be read isn't turned away. */
    private fun enoughMemory(): Boolean {
        val am = getApplication<Application>().getSystemService(ActivityManager::class.java) ?: return true
        val total = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.totalMem
        return total == 0L || total >= MIN_MEMORY_BYTES
    }

    fun dismissCrash() {
        crashReport = null
        if (store.coreReady()) loadModels() else screen = Screen.Setup
    }

    /** The languages chosen in setup, whose voices and dictionaries download with the models. */
    var setupLanguages by mutableStateOf(listOf<Language>())
        private set

    fun addSetupLanguage(lang: Language) {
        if (progress == null && lang !in setupLanguages && setupLanguages.size < SETUP_LANGUAGES) setupLanguages = setupLanguages + lang
    }

    fun removeSetupLanguage(lang: Language) {
        if (progress == null) setupLanguages = setupLanguages - lang
    }

    /** Downloads the models, then the voice and dictionary of each language chosen in setup. */
    fun downloadCore() {
        if (setupLanguages.isEmpty()) return
        error = null
        viewModelScope.launch {
            try {
                withProgress("Downloading Pedant's models") { report -> store.downloadCore(report) }
                for (lang in setupLanguages) {
                    if (store.installedVoice(lang) == null) {
                        withProgress("Downloading the ${lang.englishName} voice") { report -> store.downloadVoice(lang, report) }
                    }
                    setupDictionary(lang)
                }
                refreshVoicesOnPhone()
                loadModels()
            } catch (e: Exception) {
                error = "Download failed: ${e.message}"
            }
        }
    }

    /**
     * Downloads [lang]'s dictionary in setup, if there's one published and it isn't on the phone.
     * Without one (or a connection), it's left to download on first use, as it otherwise would.
     */
    private suspend fun setupDictionary(lang: Language) {
        if (store.dictionaryVersion(lang) != null) return
        val info = runCatching { store.latestDictionary(lang) }.onFailure { if (it is CancellationException) throw it }.getOrNull() ?: return
        try {
            withProgress("Downloading the ${lang.englishName} dictionary") { report ->
                store.downloadDictionary(lang, info) { done, total -> report(done, total, "${lang.code}.db") }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            diagnostics.log("Dictionary: couldn't download ${lang.englishName} in setup (${e.message})")
        }
    }

    /** The codes of the languages whose voices are on the phone. */
    var voicesOnPhone by mutableStateOf(setOf<String>())
        private set

    private fun refreshVoicesOnPhone() {
        voicesOnPhone = LANGUAGES.filter { store.installedVoice(it) != null }.map { it.code }.toSet()
    }

    /** New conversation's languages: those with their voice on the phone first. */
    val newConversationLanguages: List<Language> get() = languagesToLearn.sortedBy { it.code !in voicesOnPhone }

    /** Deletes [lang]'s voice and dictionary from the phone; they download again when it's next used. */
    fun deleteLanguage(lang: Language) {
        if (progress != null) return
        store.deleteLanguage(lang)
        refreshVoicesOnPhone()
    }

    /**
     * Runs a download, showing its progress on screen and, titled [title], in the download
     * notification. The download reports from a background thread, so the latest value is copied
     * to the screen on the main thread a few times a second.
     */
    private suspend fun <T> withProgress(
        title: String,
        show: (Progress?) -> Unit = { progress = it },
        download: suspend ((Long, Long, String) -> Unit) -> T,
    ): T = keepDownloading(title) {
        val latest = AtomicReference(Progress(0, 0, "Starting…"))
        show(latest.get())
        val ticker = viewModelScope.launch {
            while (true) {
                show(latest.get())
                delay(250)
            }
        }
        try {
            download { done, total, label ->
                latest.set(Progress(done, total, label))
                DownloadService.update(getApplication(), title, done, total)
            }
        } finally {
            ticker.cancel()
            show(null)
        }
    }

    /** Downloads under way. While there are any, [DownloadService] keeps them going if the app is left. */
    private var downloads = 0

    private suspend fun <T> keepDownloading(title: String, download: suspend () -> T): T {
        if (downloads++ == 0) DownloadService.start(getApplication(), title)
        try {
            return download()
        } finally {
            if (--downloads == 0) DownloadService.stop(getApplication())
        }
    }

    /** The model loading right now, shown on the loading screen. */
    var loadingStep by mutableStateOf<String?>(null)
        private set

    /**
     * Rough loading progress, 0 to 1, estimated from how much memory the app has taken on so far
     * compared with how much loading took last time (the model files' size the first time).
     */
    var loadProgress by mutableStateOf(0f)
        private set

    private val loadPrefs = app.getSharedPreferences("loading", Context.MODE_PRIVATE)

    /** Loads one model, recording how long it took (the log adds the memory before and after). */
    private fun <T> timedLoad(name: String, load: () -> T): T {
        loadingStep = name
        diagnostics.step = "Loading $name"
        val start = System.currentTimeMillis()
        val result = load()
        diagnostics.log("Loading $name: done in ${(System.currentTimeMillis() - start) / 1000.0} s")
        return result
    }

    /**
     * Opens [then] straight away and loads Gemma (on the CPU) and ZIPA behind it, whichever aren't
     * loaded; what needs them waits with [modelsLoaded]. The speech recognizer isn't loaded here: it
     * loads each time the learner starts talking (see [SpeechToText]).
     */
    private fun loadModels() {
        error = null
        screen = Screen.Home
        val earlier = modelsLoading
        modelsLoading = viewModelScope.launch {
            earlier?.join()
            // Only a full load is a fair guide for next time; otherwise the files' size is.
            val loadingAll = tutor == null && zipa == null
            // Free talk loads without ZIPA, so its loading grows by less.
            val growthKey = "loading-E4B" + if (mode.translatesAndGrades) "" else "-no-zipa"
            val startBytes = residentBytes()
            val files = listOfNotNull(
                store.gemmaFile().takeIf { tutor == null },
                store.zipaModel.takeIf { zipa == null && mode.translatesAndGrades },
            )
            val expected = loadPrefs.getLong(growthKey, 0L).takeIf { it > 0 && loadingAll }
                ?: files.sumOf { it.length() }.coerceAtLeast(1L)
            loadProgress = 0f
            val ticker = launch(Dispatchers.Default) {
                while (true) {
                    val grown = (residentBytes() - startBytes).coerceAtLeast(0L)
                    // Never past 99% until loading is done, and never backwards.
                    loadProgress = maxOf(loadProgress, (grown.toFloat() / expected).coerceAtMost(0.99f))
                    delay(250)
                }
            }
            try {
                withContext(Dispatchers.Default) {
                    // Gemma and ZIPA load side by side, each on its own threads, to open sooner.
                    coroutineScope {
                        launch {
                            if (tutor == null) {
                                tutor = timedLoad("Gemma") {
                                    Tutor(getApplication(), checkNotNull(store.gemmaFile()) { "Gemma model file is missing" })
                                }
                            }
                        }
                        launch {
                            // Not loaded in Free talk, which doesn't grade sounds; it loads when it's needed.
                            if (zipa == null) {
                                val loadNow = mode.translatesAndGrades
                                zipa = timedLoad("ZIPA") { SoundRecognizer(store, diagnostics::log, loadNow, onnx) }
                            }
                        }
                    }
                    if (stt == null) stt = SpeechToText(store, diagnostics::log, onnx)
                    diagnostics.step = null
                    loadingStep = null
                }
                ticker.cancel()
                (residentBytes() - startBytes).takeIf { loadingAll && it > 0 }?.let { loadPrefs.edit().putLong(growthKey, it).apply() }
                loadProgress = 1f
            } catch (e: Throwable) {
                ticker.cancel()
                diagnostics.step = null
                loadingStep = null
                error = "Could not load the models: ${e.message}"
                screen = Screen.Setup
            }
        }
    }

    /** Gemma and ZIPA being loaded, if they are or have been. */
    private var modelsLoading: Job? = null

    /** Waits until Gemma and ZIPA are loaded. */
    private suspend fun modelsLoaded() {
        modelsLoading?.join()
        check(tutor != null && zipa != null) { "the models couldn't be loaded" }
    }

    /** Starts a new conversation in [lang]; the saved one is replaced once this one is under way. */
    fun pickLanguage(lang: Language) {
        if (!scenarioReady) return
        fitBandToLanguage()
        // A language with no formal "you" in use (English, Swedish) is held in the formal register.
        if (!lang.formal) register = Register.Formal
        scenario = chosenScenario()
        mood = Instructions.drawMood(scenario, Random.Default)
        twist = scenario.drawTwist(band, Random.Default)
        startSession(lang, resume = null)
    }

    /**
     * What the saved conversation is, for the home page ("French · Casual"; the scenario is left
     * out, being long), or null if there's none to continue.
     */
    var continueSummary by mutableStateOf(SavedConversation.load(app.filesDir)?.let(::summary))
        private set

    /** Whether there is a saved conversation to continue. */
    val canContinue: Boolean get() = continueSummary != null

    /** [saved]'s summary; "Quiz: …" while its quiz is under way, since continuing goes back to the quiz. */
    private fun summary(saved: SavedConversation): String? =
        LANGUAGES.firstOrNull { it.code == saved.languageCode }
            ?.let { "${it.englishName} · ${saved.register.title}" }
            ?.let { if (saved.quiz?.finished == false) "Quiz: $it" else it }

    /** Continues the saved conversation exactly where it was left. */
    fun continueConversation() {
        val saved = SavedConversation.load(getApplication<Application>().filesDir)
        val lang = saved?.let { s -> LANGUAGES.firstOrNull { it.code == s.languageCode } }
        if (saved == null || lang == null) {
            continueSummary = null
            return
        }
        // A quiz left part way is picked up where it was left.
        if (saved.quiz?.finished == false) {
            openQuiz(saved)
            return
        }
        scenario = saved.scenario
        mood = saved.mood
        twist = saved.twist
        register = saved.register
        band = saved.band
        startSession(lang, resume = saved)
    }

    /** Saves the conversation on screen, replacing the saved one. */
    private fun saveConversation() {
        if (screen != Screen.Conversation) return
        currentConversation()?.let(::writeSaved)
    }

    /**
     * Saves and loads (the conversation, the lessons' chats) one at a time, in order, so a later
     * save never lands before an earlier one.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val savingDispatcher = Dispatchers.IO.limitedParallelism(1)

    /** Writes [saved] in place of the saved conversation. */
    private fun writeSaved(saved: SavedConversation) {
        val dir = getApplication<Application>().filesDir
        viewModelScope.launch(savingDispatcher) {
            runCatching { saved.save(dir) }.onFailure { diagnostics.log("Couldn't save the conversation: ${it.message}") }
        }
        continueSummary = summary(saved)
    }

    /** The conversation on screen as it would be saved, or null if there's none. */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun currentConversation(): SavedConversation? {
        val lang = language ?: return null
        val d = drill
        return SavedConversation(
            languageCode = lang.code,
            scenario = scenario,
            mood = mood,
            twist = twist,
            register = register,
            band = band,
            chat = chat.toList(),
            history = tutor?.history.orEmpty(),
            drillPhrase = d?.phrase,
            // Left out while they're still being worked out; they're worked out again on continuing.
            drillWords = d?.refWords?.takeIf { it.isCompleted }?.let { runCatching { it.getCompleted() }.getOrNull() }.orEmpty(),
            drillAttempts = drillAttempts,
            editableIndex = editableIndex,
            walkPosition = walk?.position,
            walkFails = walk?.fails ?: 0,
            walkPending = walkPending,
            editTipDone = editTipDone,
            ownCode = own.code,
            quizOfferedAt = quizOfferedAt,
        )
    }

    /**
     * From the home page: choose the scenario and language for a new conversation. If the saved
     * conversation has a quiz due, it's offered first.
     */
    fun startNewConversation() {
        val saved = SavedConversation.load(getApplication<Application>().filesDir)
        if (saved != null && quizDue(saved)) {
            quizOffer = QuizOffer(saved, fromConversation = false)
            return
        }
        register = Register.Formal
        screen = Screen.PickLanguage
    }

    /** Goes back to the home page, stopping whatever the conversation is doing. */
    fun goHome() {
        viewModelScope.launch {
            stopConversationWork()
            lookup = null
            screen = Screen.Home
        }
    }

    /** How a conversation starts. */
    private sealed interface Start {
        /** The saved conversation, continued where it was left. */
        class Continue(val saved: SavedConversation) : Start

        /** A new one that opens with a line written earlier: shipped with the app, or saved on the phone. */
        class Opened(val key: String, val opening: Opening) : Start

        /** A new one that Gemma opens now; its line is saved under [key] for next time. */
        class Fresh(val key: String) : Start
    }

    /**
     * Opens a conversation in [lang]: a new one, or [resume] (the saved one). The page opens straight
     * away; Gemma and the voice get ready behind it, and talking waits until they are. Text only goes
     * without the voice: it isn't downloaded or loaded, and one left loaded is given back.
     */
    private fun startSession(lang: Language, resume: SavedConversation?) {
        error = null
        viewModelScope.launch {
            // Stop anything left from the last conversation before its voice is released.
            stopConversationWork()
            conversationScope.launch {
                val voice = if (mode.speaks) voiceFor(lang) ?: return@launch else null
                if (voice == null) dropVoice()
                // A continued conversation keeps the own language it started with; a new one takes the setting.
                own = resume?.let { r -> LANGUAGES.firstOrNull { it.code == r.ownCode } } ?: ownSetting
                quizOfferedAt = resume?.quizOfferedAt ?: 0
                val start = when {
                    resume != null -> Start.Continue(resume)
                    else -> {
                        val key = Tutor.openingKey(lang, scenario, register, own, band)
                        withContext(Dispatchers.IO) { openings.get(key) }?.let { Start.Opened(key, it) } ?: Start.Fresh(key)
                    }
                }
                showConversation(lang, start)
                fitZipaToMode()
                try {
                    diagnostics.step = "Starting a ${lang.englishName} session and loading the $voice voice"
                    coroutineScope {
                        // What Gemma is doing, said while the learner waits for it (once the voice
                        // has loaded, which is said first).
                        var tutorStep = "Getting ready…"
                        var voiceLoaded = false
                        fun showTutorStep(text: String) {
                            tutorStep = text
                            if (busy == Busy.Starting && voiceLoaded) step(text)
                        }
                        // Gemma reads its instructions while the voice loads and the opening plays.
                        val gemmaReady = async(Dispatchers.Default) {
                            // Still loading, if the conversation was opened soon after the app.
                            if (modelsLoading?.isActive == true) showTutorStep("Loading the tutor…")
                            modelsLoaded()
                            val earlier = when (start) {
                                is Start.Continue -> start.saved.history
                                is Start.Opened -> listOf(
                                    Tutor.Turn(true, Instructions.start(register)),
                                    Tutor.Turn(false, "REPLY: ${start.opening.reply}"),
                                )
                                is Start.Fresh -> emptyList()
                            }
                            showTutorStep("The tutor is reading the conversation…")
                            // A fresh opening is written without the mood or twist, as the saved ones
                            // were: they come in once it's written (below).
                            val fresh = start is Start.Fresh
                            checkNotNull(tutor).startConversation(
                                lang, scenario, own, band, earlier, mood.takeIf { !fresh }, twist.takeIf { !fresh },
                            )
                            diagnostics.log("Gemma ready for the ${lang.englishName} session")
                            // While the saved opening plays. A fresh one is written first (below).
                            if (start !is Start.Fresh) {
                                showTutorStep("The tutor is reading how to translate…")
                                prepareTranslation(lang)
                            }
                        }
                        if (voice != null) {
                            step("Loading the voice…")
                            loadVoice(lang, voice)
                        }
                        voiceLoaded = true
                        step(tutorStep)
                        when (start) {
                            is Start.Continue -> {
                                // Back to the phrase being practised, with the tries made so far.
                                modelsLoaded()
                                start.saved.drillPhrase?.let { phrase ->
                                    // Text only can't say a phrase: one under way is skipped once Gemma is ready.
                                    if (voice == null) {
                                        gemmaReady.await()
                                        chat += ChatItem.Note("Skipped")
                                        phraseDone(phrase)
                                        return@let
                                    }
                                    step("Getting the phrase back…")
                                    drill = withContext(Dispatchers.Default) {
                                        val audio = checkNotNull(tts).synthesize(phrase)
                                        // Words that weren't saved, or were saved before they were split as
                                        // they are now (Mandarin's, by character), are worked out again.
                                        val saved = start.saved.drillWords
                                        val words = if (saved.map { it.word } == wordsOf(phrase)) saved else expectedSounds(phrase, audio)
                                        Drill(phrase, audio, CompletableDeferred(words))
                                    }
                                    drillAttempts = start.saved.drillAttempts
                                    // Back to the word reached in the word-by-word step, if one was under way.
                                    val words = checkNotNull(drill).refWords.await()
                                    start.saved.walkPosition?.takeIf { it in words.indices }?.let { at ->
                                        walk = WordWalk(phrase, words, at, fails = start.saved.walkFails)
                                        refreshWalkInfo()
                                    }
                                    walkPending = start.saved.walkPending && walk == null && words.isNotEmpty()
                                }
                                step(tutorStep)
                                gemmaReady.await()
                            }
                            is Start.Opened -> {
                                if (voice != null) playOpening(start.key, voice, start.opening.reply)
                                busy = Busy.Starting
                                step(tutorStep)
                                gemmaReady.await()
                            }
                            is Start.Fresh -> {
                                gemmaReady.await()
                                runTurn(Instructions.start(register), saveOpening = start.key to voice, then = if (mood == null && twist == null) null else {
                                    suspend {
                                        val t = checkNotNull(tutor)
                                        t.startConversation(lang, scenario, own, band, t.history, mood, twist)
                                    }
                                })
                                // Without holding up the learner's first tap.
                                conversationScope.launch(Dispatchers.Default) { prepareTranslation(lang) }
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    chat += ChatItem.Note("Something went wrong: ${e.message}")
                } finally {
                    diagnostics.step = null
                    busy = Busy.Idle
                }
            }
        }
    }

    /** [lang]'s voice, downloaded first if it isn't here; null (with [error] set) if that fails. */
    private suspend fun voiceFor(lang: Language): String? = try {
        store.installedVoice(lang)
            ?: withProgress("Downloading the ${lang.englishName} voice") { report -> store.downloadVoice(lang, report) }
                .also { refreshVoicesOnPhone() }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        error = "Could not start: ${e.message}"
        null
    }

    /** Shows the conversation page straight away, with what there is to show before Gemma is ready. */
    private suspend fun showConversation(lang: Language, start: Start) {
        val saved = (start as? Start.Continue)?.saved
        openDictionary(lang)
        language = lang
        chat.clear()
        saved?.let { chat.addAll(it.chat) }
        practice = null
        lastRecording = withContext(Dispatchers.IO) {
            if (saved != null) {
                loadRecording()
            } else {
                recordingFile.delete()
                null
            }
        }
        startDrill(null)
        editableIndex = saved?.editableIndex
        editTipDone = saved?.editTipDone ?: false
        busy = Busy.Starting
        screen = Screen.Conversation
        if (start is Start.Opened) chat += ChatItem.Tutor(start.opening.reply, start.opening.english)
        conversationScope.launch { checkDictionary(lang) }
    }

    /** Gives back the voice, if one is loaded. */
    private suspend fun dropVoice() = withContext(Dispatchers.Default) {
        tts?.release()
        tts = null
        ttsVoice = null
    }

    /** Loads [voice] for speaking [lang], unless it's the one already loaded. */
    private suspend fun loadVoice(lang: Language, voice: String) = withContext(Dispatchers.Default) {
        if (ttsVoice != voice) {
            tts?.release()
            tts = TextToSpeech(store, voice, lang::espeakText, getApplication<Application>().cacheDir, onnx)
            ttsVoice = voice
            wordSoundsCache.clear()
            synchronized(wordAudioKept) { wordAudioKept.clear() }
            diagnostics.log("Loaded the $voice voice")
        }
    }

    // ---- Settings ------------------------------------------------------------------------------

    fun openSettings() {
        screen = Screen.Settings
    }

    fun closeSettings() {
        screen = Screen.Home
    }

    fun openDragTest() {
        screen = Screen.DragTest
    }

    fun closeDragTest() {
        screen = Screen.Settings
    }

    /** The scores test (debug mode): where it is, and its report once a recording has been heard. */
    sealed interface ScoresTestState {
        data object Ready : ScoresTestState
        data object Recording : ScoresTestState
        data class Working(val step: String) : ScoresTestState
        data class Done(val report: List<String>) : ScoresTestState
    }

    var scoresTest by mutableStateOf<ScoresTestState>(ScoresTestState.Ready)
        private set

    fun openScoresTest() {
        scoresTest = ScoresTestState.Ready
        screen = Screen.ScoresTest
    }

    fun closeScoresTest() {
        if (scoresTest == ScoresTestState.Recording) recorder.stop()
        screen = Screen.Settings
    }

    /** Starts recording for the scores test; it stops at a second tap ([stopScoresTest]) or after silence. */
    fun startScoresTest() {
        if (busy != Busy.Idle || scoresTest == ScoresTestState.Recording || scoresTest is ScoresTestState.Working) return
        scoresTest = ScoresTestState.Recording
        recorder.start(onListening = {}, onSilence = { viewModelScope.launch { stopScoresTest() } })
    }

    /**
     * Stops the recording and hears it four ways, one model in memory at a time: ZIPA and
     * Omnilingual through sherpa-onnx, as the app grades now, and each run directly for its scores
     * in every frame ([ZipaModel], [OmnilingualModel]). Reports what each heard, how long it took to
     * load and to hear, and how much memory the app had grown by while it was loaded.
     */
    fun stopScoresTest() {
        if (scoresTest != ScoresTestState.Recording) return
        scoresTest = ScoresTestState.Working("Stopping the recording")
        viewModelScope.launch {
            val report = mutableListOf<String>()
            try {
                withContext(Dispatchers.Default) {
                    val audio = Audio(recorder.stop(), SAMPLE_RATE)
                    report += "Recording: %.1f s".format(audio.samples.size.toDouble() / SAMPLE_RATE)
                    if (audio.samples.size < SAMPLE_RATE / 4) {
                        report += "Too short to hear."
                        return@withContext
                    }
                    fun ms(start: Long) = "%.2f s".format((System.nanoTime() - start) / 1e9)
                    fun mb(before: Long) = "%+d MB".format((residentBytes() - before) / 1_000_000)

                    scoresTest = ScoresTestState.Working("ZIPA through sherpa-onnx")
                    var before = residentBytes()
                    var start = System.nanoTime()
                    val sherpaZipa = SoundRecognizer(store, onnx = onnx)
                    val zipaLoad = ms(start)
                    start = System.nanoTime()
                    val sherpaSounds = sherpaZipa.sounds(audio)
                    report += "ZIPA, sherpa-onnx: load $zipaLoad, hear ${ms(start)}, memory ${mb(before)}"
                    sherpaZipa.release()
                    report += "  " + sherpaSounds.joinToString("")

                    scoresTest = ScoresTestState.Working("ZIPA run directly")
                    before = residentBytes()
                    start = System.nanoTime()
                    ZipaModel(store.zipaModel, store.zipaTokens).use { zipa ->
                        val load = ms(start)
                        start = System.nanoTime()
                        val scores = zipa.scores(zipaInput(audio), audio.sampleRate)
                        val sounds = scores.greedy().map { it.trim() }.filter { it.isNotEmpty() }
                        report += "ZIPA, direct: load $load, hear ${ms(start)}, memory ${mb(before)}"
                        report += "  " + sounds.joinToString("")
                        report += "  Sounds differing from sherpa-onnx: ${editDistance(sherpaSounds, sounds)} of ${sherpaSounds.size}"
                        report += "  Scores: ${scores.logProbs.size} frames × ${scores.symbols.size} sounds; " +
                            "most likely sound's probability, average ${averageTop(scores)}%"
                    }
                    NativeMemory.giveBack()

                    scoresTest = ScoresTestState.Working("Omnilingual through sherpa-onnx")
                    start = System.nanoTime()
                    // transcribe loads the model, hears and releases it in one call.
                    val sherpaText = SpeechToText(store, onnx = onnx).transcribe(audio.samples)
                    report += "Omnilingual, sherpa-onnx: load and hear ${ms(start)}"
                    report += "  $sherpaText"

                    scoresTest = ScoresTestState.Working("Omnilingual run directly")
                    before = residentBytes()
                    start = System.nanoTime()
                    OmnilingualModel(store.asrModel, store.asrTokens).use { omni ->
                        val load = ms(start)
                        start = System.nanoTime()
                        val scores = omni.scores(audio.samples, audio.sampleRate)
                        val text = omni.text(scores)
                        report += "Omnilingual, direct: load $load, hear ${ms(start)}, memory ${mb(before)}"
                        report += "  $text"
                        report += "  Characters differing from sherpa-onnx: ${editDistance(sherpaText.toList(), text.toList())} of ${sherpaText.length}"
                        report += "  Scores: ${scores.logProbs.size} frames × ${scores.symbols.size} symbols; " +
                            "most likely symbol's probability, average ${averageTop(scores)}%"
                    }
                    NativeMemory.giveBack()
                }
            } catch (e: Throwable) {
                report += "Failed: ${e.javaClass.simpleName}: ${e.message}"
            }
            scoresTest = ScoresTestState.Done(report)
        }
    }

    /** The average, over frames, of the most likely symbol's probability, as a whole percentage. */
    private fun averageTop(scores: FrameScores): Int {
        if (scores.logProbs.isEmpty()) return 0
        val mean = scores.logProbs.sumOf { frame -> kotlin.math.exp(frame.max().toDouble()) } / scores.logProbs.size
        return (mean * 100).toInt()
    }

    /** Stops a voice download in progress, staying on the language list. */
    fun cancelVoiceDownload() {
        viewModelScope.launch { stopConversationWork() }
    }

    /**
     * Goes back to the language list at any time, stopping whatever the conversation is doing. If
     * the conversation has a quiz due, it's offered first.
     */
    fun newConversation() {
        val saved = currentConversation()
        if (saved != null && quizDue(saved)) {
            quizOffer = QuizOffer(saved, fromConversation = true)
            return
        }
        leaveForNewConversation()
    }

    /** Leaves the conversation on screen, saved, for the language list. */
    private fun leaveForNewConversation() {
        viewModelScope.launch {
            stopConversationWork()
            currentConversation()?.let(::writeSaved)
            startDrill(null)
            editableIndex = null
            lookup = null
            register = Register.Formal
            screen = Screen.PickLanguage
        }
    }

    /**
     * Stops the current conversation's work: Gemma's reply, speech playback, recording, background
     * lookups and any download, and waits until it has all actually stopped.
     */
    private suspend fun stopConversationWork() {
        practice = null
        // The word-by-word step stays, so leaving the conversation saves the word reached.
        talkFor = null
        tutor?.cancelGeneration()
        // A question for the quiz may be being made.
        tutor?.cancelLookup()
        tts?.stopPlayback()
        if (busy == Busy.Listening || busy == Busy.MicStarting) {
            withContext(Dispatchers.Default) {
                recorder.stop()
                // Loaded when the talking started, and now not needed.
                stt?.release()
            }
        }
        conversationJobs.children.toList().also { jobs -> jobs.forEach { it.cancel() } }.joinAll()
        pauseBackground()
        // Clear the lookup queue too, or the background lookups would restart once the app is idle.
        pendingSentences.clear()
        pendingWord = null
        busy = Busy.Idle
        progress = null
    }

    /**
     * A tap on a talk button: the microphone is set up, and it listens until the button is tapped
     * again ([stopTalking]) or there's been no speech for a while.
     */
    fun startTalking() {
        if (busy != Busy.Idle) return
        busy = Busy.MicStarting
        val tapped = Profile.begin("Tap: until listening")
        recorder.start(
            onListening = {
                Profile.end("Tap: until listening", tapped)
                listening = Profile.begin("Listening")
                viewModelScope.launch { if (busy == Busy.MicStarting) busy = Busy.Listening }
            },
            onSilence = { viewModelScope.launch { stopTalking() } },
        )
        val talk = talkFor
        // So does ZIPA when this talk is a try, which it grades: at a word or phrase (the practice
        // window, word by word, the quiz) in any mode, or at the phrase under way. Not for the
        // learner's own line, which isn't graded: it's given back instead, so Gemma's model has the
        // room as it translates, and loads once the translation is written (see [translate]). In the
        // parts test that made the translation 0.6-1.1 s faster, with the phrase's expected sounds
        // still ready before Piper had finished reading it.
        val trying = talk != null && talk != TalkFor.Lesson(LessonTalk.Yours)
        val graded = trying || (talk == null && mode.translatesAndGrades && drill != null)
        // The speech recognizer loads while the learner talks, ready for when they've finished: for a
        // try it grades with ZIPA, and for what's only shown (Free talk, the learner's own line), whose
        // transcript Gemma corrects. Not for a word tried in the practice window, which only ZIPA hears.
        val wordsHeard = talk != TalkFor.Practice(PracticeTarget.Word)
        if (wordsHeard) stt?.expectSpeech()
        // What's said to be translated (no phrase under way): if Gemma hasn't read how to translate
        // (read as the conversation opened; a changed register needs reading again), it reads it now.
        val toTranslate = mode.translatesAndGrades && drill == null && talk == null
        val lang = language
        viewModelScope.launch(Dispatchers.Default) {
            if (wordsHeard) runCatching { stt?.warm() }
            runCatching { if (graded) zipa?.warm() else zipa?.release() }
            if (toTranslate && lang != null) prepareTranslation(lang)
        }
        viewModelScope.launch { pauseBackground() }
    }

    /**
     * Runs a conversation action: marks the app as [state], pauses the background lookups, reports
     * any error as a note, and goes back to idle when done. Leaving the conversation cancels it.
     */
    private fun launchAction(state: Busy, action: suspend () -> Unit) {
        busy = state
        conversationScope.launch {
            try {
                pauseBackground()
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                val message = "Something went wrong: ${e.message}"
                when (screen) {
                    Screen.Quiz -> quizError = message
                    Screen.Lesson -> lessonError = message
                    else -> chat += ChatItem.Note(message)
                }
            } finally {
                diagnostics.step = null
                busy = Busy.Idle
            }
        }
    }

    /** A second tap before the microphone was ready: nothing is kept or heard. */
    fun cancelTalking() {
        if (busy != Busy.MicStarting) return
        talkFor = null
        viewModelScope.launch {
            withContext(Dispatchers.Default) {
                recorder.stop()
                stt?.release()
            }
            busy = Busy.Idle
        }
    }

    /** What a tap on a talk button does now: starts talking ([start]), stops, or cancels. */
    fun tapTalk(start: () -> Unit) {
        when (busy) {
            Busy.Idle -> start()
            Busy.Listening -> stopTalking()
            Busy.MicStarting -> cancelTalking()
            else -> {}
        }
    }

    /** The profile's "Listening" block under way, from the microphone starting to the try's end. */
    @Volatile private var listening: Int? = null

    fun stopTalking() {
        if (busy != Busy.Listening) return
        listening?.let { Profile.end("Listening", it) }
        listening = null
        launchAction(Busy.Transcribing) {
            try {
                val audio = withContext(Dispatchers.Default) { Audio(recorder.stop(), SAMPLE_RATE) }
                val d = drill
                val talk = talkFor
                talkFor = null
                when {
                    talk is TalkFor.Lesson -> lessonTry(talk.talk, audio)
                    talk is TalkFor.Practice -> practiceTry(talk.target, audio)
                    talk == TalkFor.Quiz -> quizTry(audio)
                    talk == TalkFor.Walk -> walkTry(audio)
                    d == null && mode == Mode.FreeTalk -> {
                        // Free talk: what Gemma heard, in the language and any words of the learner's
                        // own, goes straight to the tutor, nothing to repeat.
                        step(heardStep(fastReply))
                        val heard = heardSaying(audio, checkNotNull(language), chat, mixed = true, correct = !fastReply) { ChatItem.Spoken(it, typed = false) }
                        if (heard.isNotBlank()) runTurn(Instructions.said(heard, register))
                    }
                    d == null -> {
                        // Waiting for the learner's own line: only the words matter here.
                        step(heardStep(fastReply))
                        val english = heardSaying(audio, own, chat, correct = !fastReply) { ChatItem.User(it) }
                        if (english.isNotBlank()) {
                            editableIndex = chat.lastIndex
                            translate(english, addLine = false)
                        }
                    }
                    else -> {
                        step("Checking how you said it…")
                        checkAttempt(d, audio)
                    }
                }
            } finally {
                // The speech recognizer is released as soon as it has heard the learner; this covers
                // a try it never hears (a word on its own, which only ZIPA hears) or one that's stopped.
                viewModelScope.launch(Dispatchers.Default) { stt?.release() }
            }
        }
    }

    /**
     * What the learner said in [audio], shown as a [line] added to [into]: the speech recognizer's
     * transcript at once, then replaced by that transcript corrected by Gemma hearing the recording
     * ([Tutor.transcribe]). Returns the corrected text; empty, with nothing shown, when the speech
     * recognizer heard nothing. The line can't be edited before it's corrected: editing waits for [Busy.Idle].
     * Not [correct] (Fast reply): the speech recognizer's transcript is shown and returned as it is.
     */
    private suspend fun <T> heardSaying(audio: Audio, language: Language, into: MutableList<T>, mixed: Boolean = false, correct: Boolean = true, line: (String) -> T): String {
        val heard = withContext(Dispatchers.Default) { checkNotNull(stt).transcribe(audio.samples) }.trim()
        if (heard.isEmpty()) return ""
        into += line(heard)
        if (!correct) return heard
        val shown = into.lastIndex
        val corrected = checkNotNull(tutor).transcribe(audio, heard, language, own, mixed).trim().ifEmpty { heard }
        into[shown] = line(corrected)
        return corrected
    }

    /** What the app is doing while it works out what the learner said: with [fast] (Fast reply), only transcribing. */
    private fun heardStep(fast: Boolean) = if (fast) "Transcribing letters heard…" else "The tutor is correcting what Pedant heard…"

    /** The learner typed what they want to say. */
    fun submitEnglish(text: String) {
        if (busy != Busy.Idle || drill != null || mode.talksFreely || text.isBlank()) return
        launchAction(Busy.Thinking) { translate(text.trim()) }
    }

    /** Text only: the learner typed [text] in the language. */
    fun submitTyped(text: String) {
        if (busy != Busy.Idle || drill != null || mode != Mode.TextOnly || text.isBlank()) return
        launchAction(Busy.Thinking) { typedLine(text.trim()) }
    }

    /** Text only: the learner typed [line] in the language, and the tutor answers it. */
    private suspend fun typedLine(line: String) {
        chat += ChatItem.Spoken(line, typed = true)
        runTurn(Instructions.said(line, register))
    }

    /** Plays the phrase again. */
    fun hearAgain(slow: Boolean) {
        val d = drill ?: return
        if (busy != Busy.Idle) return
        launchAction(Busy.Speaking) {
            withContext(Dispatchers.Default) {
                val voice = checkNotNull(tts)
                val audio = if (!slow) d.audio else d.slowAudio ?: voice.synthesize(d.phrase, SLOW_SPEED).also { d.slowAudio = it }
                voice.play(audio)
            }
        }
    }

    /** What ZIPA hears when Piper says [text]: the sounds the app expects for it. */
    private fun soundsOf(text: String): List<String> = checkNotNull(zipa).sounds(checkNotNull(tts).synthesize(text))

    /**
     * Piper's audio of single words (at normal speed, or slow), for the current voice: the most
     * recent [WORD_AUDIO_KEPT], so a word that has been said once plays at once the next time.
     */
    private val wordAudioKept = object : LinkedHashMap<Pair<String, Boolean>, Audio>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Pair<String, Boolean>, Audio>) = size > WORD_AUDIO_KEPT
    }

    private fun wordAudio(word: String, slow: Boolean = false): Audio =
        synchronized(wordAudioKept) { wordAudioKept[word to slow] }
            ?: checkNotNull(tts).synthesize(word, if (slow) SLOW_SPEED else 1.0f)
                .also { synchronized(wordAudioKept) { wordAudioKept[word to slow] = it } }

    /**
     * [soundsOf] for single words, remembered for the current voice (drills and lookups share them).
     * The audio made for it is kept too, so the word can be played without making it again.
     */
    private val wordSoundsCache = ConcurrentHashMap<String, List<String>>()
    private fun wordSounds(word: String): List<String> =
        wordSoundsCache.getOrPut(word) { checkNotNull(zipa).sounds(wordAudio(word)) }

    // Word meanings are worked out in the background, a whole sentence at a time, as soon as a
    // phrase or reply appears. The background work only runs while the app is idle: it stops when
    // the learner starts talking or the app needs Gemma or Piper, and picks up again afterwards.
    private val pendingSentences = ArrayDeque<String>()
    private val doneSentences = mutableSetOf<String>()
    /** A tapped word the sentence lookup didn't cover, to look up on its own. */
    private var pendingWord: Pair<String, String>? = null
    private val triedAlone = mutableSetOf<Pair<String, String>>()
    private var backgroundJob: Job? = null

    private fun openDictionary(lang: Language) {
        dictionary?.close()
        dictionary = store.dictionaryFile(lang)?.let { file ->
            runCatching { Dictionary(file) }.onFailure { diagnostics.log("Dictionary: couldn't open (${it.message})") }.getOrNull()
        }
        dictionaryOffer = null
        lookupCache.clear()
        doneSentences.clear()
        triedAlone.clear()
    }

    /**
     * Looks for a newer dictionary for [lang]: downloads it straight away the first time, and
     * offers it once one is installed. Without a connection (or a published dictionary), does nothing.
     */
    private suspend fun checkDictionary(lang: Language) {
        val latest = try {
            store.latestDictionary(lang)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            diagnostics.log("Dictionary: couldn't check for one (${e.message})")
            null
        } ?: return
        when (store.dictionaryVersion(lang)) {
            latest.version -> Unit
            null -> installDictionary(lang, latest)
            else -> dictionaryOffer = latest
        }
    }

    /** Downloads the newer dictionary on offer. */
    fun updateDictionary() {
        val offer = dictionaryOffer ?: return
        val lang = language ?: return
        dictionaryOffer = null
        conversationScope.launch { installDictionary(lang, offer) }
    }

    private suspend fun installDictionary(lang: Language, info: DictionaryInfo) {
        dictionaryProgress = 0f
        try {
            diagnostics.log("Dictionary: downloading ${lang.englishName} ${info.version}")
            val title = "Downloading the ${lang.englishName} dictionary"
            keepDownloading(title) {
                store.downloadDictionary(lang, info) { done, total ->
                    dictionaryProgress = done.toFloat() / total
                    DownloadService.update(getApplication(), title, done, total)
                }
            }
            if (language == lang) {
                pauseBackground()
                openDictionary(lang)
                startBackground()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            chat += ChatItem.Note("Couldn't download the ${lang.englishName} dictionary: ${e.message}")
        } finally {
            dictionaryProgress = null
        }
    }

    /** The dictionary's description of [word], or null if it isn't there (or there is no dictionary). */
    private fun fromDictionary(word: String): Dictionary.Description? =
        runCatching { dictionary?.describe(word) }.getOrNull()

    private fun dictionaryLookup(word: String, sentence: String, d: Dictionary.Description, generatedSounds: String? = null): WordLookup {
        val sounds = d.ipa ?: generatedSounds
        return WordLookup(
            word, sentence,
            meaning = d.text,
            groups = d.groups,
            sounds = sounds,
            loading = false,
            soundsGenerated = d.ipa == null,
        )
    }

    /** Queues [sentence]'s words to be explained in the background; [first] puts it at the front. */
    private fun queueLookups(sentence: String, first: Boolean = false) {
        if (sentence.isBlank() || sentence in doneSentences) return
        pendingSentences.remove(sentence)
        if (first) pendingSentences.addFirst(sentence) else pendingSentences.addLast(sentence)
        startBackground()
    }

    /** Whether the app is on screen. Background lookups only run while it is. */
    private var appVisible = true

    /** The app went off screen: stop the background lookups so a turn in progress gets the phone. */
    fun appHidden() {
        appVisible = false
        viewModelScope.launch { pauseBackground() }
    }

    /** The app is back on screen: the turn no longer needs keeping alive, and lookups can resume. */
    fun appShown() {
        appVisible = true
        KeepWorkingService.stop(getApplication())
        startBackground()
    }

    private fun startBackground() {
        if (backgroundJob?.isActive == true || busy != Busy.Idle || !appVisible) return
        if (pendingSentences.isEmpty() && pendingWord == null) return
        val lang = language ?: return
        diagnostics.log("Background lookups: start")
        backgroundJob = viewModelScope.launch {
            while (true) {
                val word = pendingWord
                if (word != null) {
                    lookUpAlone(lang, word.first, word.second)
                    pendingWord = null
                    continue
                }
                val sentence = pendingSentences.firstOrNull() ?: break
                lookUpSentence(lang, sentence)
                pendingSentences.remove(sentence)
                doneSentences += sentence
            }
        }
    }

    /** Stops the background lookups; they resume the next time the app is idle. */
    private suspend fun pauseBackground() {
        val job = backgroundJob ?: return
        tutor?.cancelLookup()
        val before = status.text
        if (busy != Busy.Idle) step("Finishing a lookup…")
        Profile.section("Stop background lookups") { job.cancelAndJoin() }
        if (busy != Busy.Idle) step(before)
        backgroundJob = null
        diagnostics.log("Background lookups: paused")
    }

    /** Works out the meaning and sounds of every word in [sentence] and stores them. */
    private suspend fun lookUpSentence(lang: Language, sentence: String) {
        val words = wordsOf(sentence).distinctBy { it.lowercase() }
        // The dictionary first; espeak-ng only for words it has no IPA for, Gemma only for words it lacks.
        val known = withContext(Dispatchers.IO) { words.associateWith { fromDictionary(it) } }
        val sounds = withContext(Dispatchers.Default) {
            words.filter { known[it]?.ipa == null }.associateWith { w -> wordIpa(lang, w) }
        }
        // Gemma explains only the words the dictionary lacks. When they're few it's asked about each
        // one on its own, since for a whole sentence it writes a line for every word; when most are
        // missing (as with no dictionary), the whole sentence at once is less work.
        val missing = words.filter { known[it] == null && lookupCache[it.lowercase() to sentence]?.meaning == null }
        val meanings: Map<String, String> = try {
            when {
                missing.isEmpty() -> emptyMap()
                missing.size * 2 < words.size -> missing.mapNotNull { w ->
                    val key = w.lowercase() to sentence
                    // Kept as each one is done, so being paused part-way doesn't ask again.
                    val meaning = lookupCache[key]?.meaning ?: try {
                        Tutor.parseLookup(checkNotNull(tutor).lookUp(lang, w, sentence))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        null
                    }
                    triedAlone += key
                    lookupCache[key] = WordLookup(w, sentence, meaning, sounds[w], loading = false)
                    refreshOpenLookup()
                    meaning?.let { w.lowercase() to it }
                }.toMap()
                else -> Tutor.parseSentenceLookup(checkNotNull(tutor).lookUpSentence(lang, sentence))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            emptyMap()
        }
        for (w in words) {
            val d = known[w]
            val wordSounds = sounds[w]
            val earlier = lookupCache[w.lowercase() to sentence]
            lookupCache[w.lowercase() to sentence] = if (d != null) dictionaryLookup(w, sentence, d, wordSounds) else WordLookup(
                w, sentence,
                meaning = meanings[w.lowercase()] ?: earlier?.meaning,
                sounds = wordSounds,
                loading = false,
            )
        }
        refreshOpenLookup()
    }

    /**
     * [word]'s IPA for the word bubble when the dictionary has none: espeak-ng's, as the voice is given
     * it (ZIPA's hearing of the voice mishears it: "mår" came out /voːl/); ZIPA's only if espeak-ng
     * can't be used, and not in Text only, which loads neither the voice nor ZIPA.
     */
    private fun wordIpa(lang: Language, word: String): String? {
        return runCatching { Phonemizer.ipa(store.espeakData, lang.espeakVoice, lang.espeakText(word)) }.getOrNull()
            ?: if (mode.speaks) SoundRecognizer.display(wordSounds(word)) else null
    }

    /** Looks up one word on its own, for a tapped word the sentence lookup missed. */
    private suspend fun lookUpAlone(lang: Language, word: String, sentence: String) {
        val key = word.lowercase() to sentence
        triedAlone += key
        val sounds = lookupCache[key]?.sounds ?: withContext(Dispatchers.Default) { wordIpa(lang, word) }
        val result = try {
            val meaning = Tutor.parseLookup(checkNotNull(tutor).lookUp(lang, word, sentence))
            WordLookup(word, sentence, meaning, sounds, loading = false)
        } catch (e: CancellationException) {
            triedAlone -= key
            throw e
        } catch (e: Throwable) {
            WordLookup(
                word, sentence,
                sounds = sounds,
                error = "Couldn't look this up: ${e.message}",
                loading = false,
            )
        }
        lookupCache[key] = result
        refreshOpenLookup()
    }

    /** Updates the open bubble once its word has been looked up. */
    private fun refreshOpenLookup() {
        // The word-by-word step's word may have just been looked up too.
        walk?.let { w -> if (w.info?.loading != false) refreshWalkInfo() }
        practice?.let { p -> if (p.info?.loading != false) refreshPracticeInfo() }
        val open = lookup ?: return
        val key = open.word.lowercase() to open.sentence
        val found = lookupCache[key] ?: return
        if (found.meaning == null && found.error == null && key !in triedAlone) {
            lookup = found.copy(loading = true)
            pendingWord = open.word to open.sentence
        } else {
            lookup = found
        }
    }

    /**
     * Opens the bubble for a tapped [word] from [sentence]: its meaning (the dictionary's, or Gemma's
     * in that sentence) and its IPA (the dictionary's, or espeak-ng's), with an English-style respelling.
     */
    fun lookUp(word: String, sentence: String) {
        val key = word.lowercase() to sentence
        val d = fromDictionary(word)
        if (d != null) {
            lookup = lookupCache[key] ?: dictionaryLookup(word, sentence, d)
            // Only the IPA can be missing: espeak-ng's, made now. Gemma isn't asked about anything.
            val lang = language
            if (d.ipa == null && lookupCache[key] == null && lang != null) {
                viewModelScope.launch {
                    val sounds = withContext(Dispatchers.Default) { wordIpa(lang, word) }
                    lookupCache[key] = dictionaryLookup(word, sentence, d, sounds)
                    refreshOpenLookup()
                }
            }
            return
        }
        // Not in the dictionary: Gemma explains this word on its own first, then the other words of
        // the sentence the dictionary lacks.
        lookup = lookupCache[key] ?: WordLookup(word, sentence)
        if (lookupCache[key] == null && key !in triedAlone) pendingWord = word to sentence
        queueLookups(sentence, first = true)
        refreshOpenLookup()
        startBackground()
    }

    /** A word tapped in the conversation: opens its bubble and says it at normal speed. */
    fun openWord(word: String, sentence: String) {
        lookUp(word, sentence)
        if (mode.speaks) hearWord(word, slow = false)
    }

    fun closeLookup() {
        lookup = null
    }

    /** Has Piper say [word] (or any text), slowly if [slow]. */
    fun hearWord(word: String, slow: Boolean) {
        if (busy != Busy.Idle || word.isBlank()) return
        launchAction(Busy.Speaking) {
            withContext(Dispatchers.Default) { checkNotNull(tts).play(wordAudio(word, slow)) }
        }
    }

    /** Has Piper say raw sounds, e.g. the sounds ZIPA heard. [sounds] is the displayed IPA text. */
    fun saySounds(sounds: String) {
        if (busy != Busy.Idle || sounds.isBlank()) return
        launchAction(Busy.Speaking) {
            withContext(Dispatchers.Default) { checkNotNull(tts).speakSounds(SoundRecognizer.symbols(sounds)) }
        }
    }

    /**
     * Replaces the English line at [index] with [text] (e.g. to fix a typo) and
     * translates it again, replacing the phrase being practised.
     */
    fun editEnglish(index: Int, text: String) {
        val english = text.trim()
        if (busy != Busy.Idle || index != editableIndex || english.isEmpty()) return
        if (editTipShown) editTipDone = true
        while (chat.size > index + 1) chat.removeAt(chat.lastIndex)
        chat[index] = ChatItem.User(english)
        startDrill(null)
        launchAction(Busy.Thinking) { translate(english, addLine = false) }
    }

    /**
     * In Free talk and Text only, the chat index of the learner's last line, which can be edited
     * (from its menu) when the tutor isn't busy; null in the other modes or before they've said anything.
     */
    val spokenEditableIndex: Int?
        get() = if (!mode.talksFreely) null else chat.indexOfLast { it is ChatItem.Spoken }.takeIf { it >= 0 }

    /**
     * Replaces the learner's last line in Free talk or Text only ([index]) with [text], as typed (it
     * isn't translated), for when Gemma heard it wrong; the tutor's reply to it is written again.
     */
    fun editSpoken(index: Int, text: String) {
        val line = text.trim()
        val old = chat.getOrNull(index) as? ChatItem.Spoken ?: return
        val lang = language ?: return
        if (busy != Busy.Idle || index != spokenEditableIndex || line.isEmpty() || line == old.text) return
        while (chat.size > index + 1) chat.removeAt(chat.lastIndex)
        chat[index] = ChatItem.Spoken(line, old.typed)
        launchAction(Busy.Starting) {
            step("The tutor is reading the conversation…")
            withContext(Dispatchers.Default) {
                // Gemma's conversation goes back to before the old line (and its reply, if one was
                // written), whatever the register it was said in.
                val t = checkNotNull(tutor)
                val history = t.history
                val said = history.indexOfLast { it.fromLearner && it.text.endsWith("] ${old.text}") }
                t.startConversation(lang, scenario, own, band, if (said >= 0) history.take(said) else history, mood, twist)
            }
            runTurn(Instructions.said(line, register))
        }
    }

    /** Removes the English line at [index] and its phrase, to say something else. */
    fun deleteEnglish(index: Int) {
        if (busy != Busy.Idle || index != editableIndex) return
        if (editTipShown) editTipDone = true
        while (chat.size > index) chat.removeAt(chat.lastIndex)
        startDrill(null)
        editableIndex = null
    }

    /** Moves on without getting the phrase right (offered after [SKIP_AFTER_FAILS] failed tries). */
    fun skip() {
        val d = drill ?: return
        if (busy != Busy.Idle) return
        launchAction(Busy.Thinking) { skipPhrase(d) }
    }

    private suspend fun skipPhrase(d: Drill) {
        chat += ChatItem.Note("Skipped")
        phraseDone(d.phrase)
    }

    /** Hears the recording with both Omnilingual (words) and ZIPA (sounds), side by side. */
    private suspend fun hear(audio: Audio): Pair<String, List<String>> = withContext(Dispatchers.Default) {
        diagnostics.step = "Hearing ${audio.samples.size / audio.sampleRate.toDouble()} s of speech"
        Profile.section("Hear a try (words and sounds)") {
            coroutineScope {
                val words = async { checkNotNull(stt).transcribe(audio.samples) }
                val sounds = async { checkNotNull(zipa).sounds(audio) }
                words.await() to sounds.await()
            }
        }
    }

    /** Grades an attempt at [phrase]: what was heard, the sounds heard, the result and the recording. */
    private suspend fun grade(phrase: String, refWords: List<RefWord>, audio: Audio): Graded {
        val (transcript, sounds) = hear(audio)
        var result = Matching.check(phrase, transcript, refWords, sounds)
        if (!result.passed && transcript.isNotBlank()) {
            // Sound-alike check: Piper says what Omnilingual heard and ZIPA listens, so a word
            // spelled differently but pronounced the same (like "sava" for "Ça va") still counts.
            val transcriptSounds = withContext(Dispatchers.Default) { soundsOf(transcript) }
            result = Matching.check(phrase, transcript, refWords, sounds, transcriptSounds)
        }
        // The heard sounds, split into words by how they lined up with the phrase's words.
        val heardText = result.words.map { it.heard }.filter { it.isNotEmpty() }.joinToString(" ")
            .ifEmpty { SoundRecognizer.display(sounds) }
        // ZIPA has heard all it will of this try; after a long one it gives its memory back before
        // Gemma answers.
        withContext(Dispatchers.Default) { zipa?.releaseIfGrown() }
        return Graded(transcript, heardText, result, audio)
    }

    private class Graded(val transcript: String, val heardText: String, val result: AttemptResult, val recording: Audio)

    /**
     * Translates what the learner wants to say and starts drilling it. The translation is said a
     * sentence at a time, each as soon as Gemma has finished writing it, so the voice starts while
     * the rest is still being written.
     */
    private suspend fun translate(english: String, addLine: Boolean = true) {
        if (addLine) {
            chat += ChatItem.User(english)
            editableIndex = chat.lastIndex
        }
        busy = Busy.Thinking
        step("The tutor is reading…")
        val index = chat.size
        chat += ChatItem.Say(english, "")
        // In Beginner the words are gone through one by one, so they aren't hidden.
        hiddenPhraseIndex = index.takeIf { phraseGuide == PhraseGuide.VoiceOnly && mode != Mode.Beginner }
        diagnostics.step = "Translating with Gemma and saying it with Piper"
        val voice = checkNotNull(tts)
        var started: Drill? = null
        val turn = Profile.begin("Turn: English to the phrase said")
        coroutineScope {
            // The voice makes each finished sentence's audio while Gemma writes the next...
            val sentences = Channel<String>(Channel.UNLIMITED)
            val clips = Channel<Audio>(Channel.UNLIMITED)
            // ...and, once it has made them all, the whole phrase's, for the drill.
            val whole = async(Dispatchers.Default) {
                val made = mutableListOf<Audio>()
                for (sentence in sentences) voice.synthesize(sentence.trim()).also { made += it; clips.send(it) }
                clips.close()
                joined(made)
            }
            // ...and says them in order.
            val speaking = launch(Dispatchers.Default) {
                for (clip in clips) {
                    if (!phraseSpoken) continue
                    busy = Busy.Speaking
                    step("Reading the phrase…")
                    voice.play(clip)
                }
            }
            var handed = 0
            var phrase = ""
            val redraw = Every(REDRAW_MS)
            try {
                val raw = checkNotNull(tutor).translate(checkNotNull(language), register, english) { partial ->
                    val say = Tutor.parse(partial).say ?: ""
                    if (busy == Busy.Thinking) step("The tutor is translating…")
                    if (redraw.due()) chat[index] = ChatItem.Say(english, say)
                    val end = finishedSentencesEnd(say, handed)
                    if (end > handed) {
                        sentences.trySend(say.substring(handed, end))
                        handed = end
                    }
                }
                phrase = Tutor.parseSay(raw)
                // ZIPA loads now, while Piper makes and reads the phrase, for its expected sounds.
                if (phrase.isNotBlank()) conversationScope.launch(Dispatchers.Default) { runCatching { zipa?.warm() } }
                // Whatever is left once Gemma has finished.
                if (phrase.length > handed) {
                    phrase.substring(handed).takeIf { rest -> rest.any { it.isLetterOrDigit() } }?.let { sentences.trySend(it) }
                }
            } finally {
                sentences.close()
            }
            chat[index] = ChatItem.Say(english, phrase)
            if (phrase.isBlank()) {
                chat[index] = ChatItem.Note("Couldn't translate that. Try saying it another way.")
                hiddenPhraseIndex = null
                return@coroutineScope
            }
            val audio = whole.await() ?: withContext(Dispatchers.Default) { voice.synthesize(phrase) }
            // The expected sounds are worked out while the phrase plays, and go on being worked out
            // after it: the learner can start their try as soon as the voice stops, and the try waits.
            val expected = conversationScope.async(Dispatchers.Default) { expectedSounds(phrase, audio) }
            started = Drill(phrase, audio, expected).also { startDrill(it) }
            if (phraseSpoken && !speaking.isCompleted) {
                busy = Busy.Speaking
                step("Reading the phrase…")
            }
            speaking.join()
        }
        Profile.end("Turn: English to the phrase said", turn)
        val d = started ?: return
        if (mode == Mode.Beginner) {
            // Word by word first: it needs each word's expected sounds, so it waits for them. It starts
            // when Start learning is tapped, so what the learner said can be edited before then.
            busy = Busy.Preparing
            step("Getting the sounds ready…")
            val words = Profile.section("Turn: waiting for word by word") { d.refWords.await() }
            walkPending = words.isNotEmpty()
        }
    }

    /**
     * Lets something through at most once every [ms]: Gemma's text is redrawn a few times a second
     * as it writes, not at every word, since redrawing takes the processor Gemma is writing with.
     */
    private class Every(private val ms: Long) {
        private var last = 0L

        fun due(): Boolean {
            val now = SystemClock.uptimeMillis()
            if (now - last < ms) return false
            last = now
            return true
        }
    }

    /** [clips] one after another, as one; null if there are none. */
    private fun joined(clips: List<Audio>): Audio? {
        val first = clips.firstOrNull() ?: return null
        val whole = FloatArray(clips.sumOf { it.samples.size })
        var at = 0
        for (clip in clips) {
            clip.samples.copyInto(whole, at)
            at += clip.samples.size
        }
        return Audio(whole, first.sampleRate)
    }

    /** Says the word-by-word step's word, unless the voice is turned off for the phrase. */
    private suspend fun sayWalkWord() {
        val word = walk?.word?.word ?: return
        if (!phraseSpoken) return
        busy = Busy.Speaking
        withContext(Dispatchers.Default) { checkNotNull(tts).play(wordAudio(word)) }
    }

    /** Starts recording a try at the word-by-word step's word. */
    fun startWalkTalking() {
        if (walk == null || busy != Busy.Idle) return
        talkFor = TalkFor.Walk
        startTalking()
    }

    /** Grades a try at the word-by-word step's word: on to the next word if it's right. */
    private suspend fun walkTry(audio: Audio) {
        val w = walk ?: return
        val (transcript, sounds) = hear(audio)
        val result = Matching.checkWordAlone(w.word, transcript, sounds)
        if (result.passed) {
            walkOn(w, "“${w.word.word}” was right.")
        } else {
            walk = w.copy(
                fails = w.fails + 1,
                heard = result.heard,
                note = "Not quite (sounds ${(result.score * 100).roundToInt()}%). Listen and try again.",
            )
            sayWalkWord()
        }
    }

    /** Moves the word-by-word step to its next word; after the last, it's the whole phrase's turn. */
    private suspend fun walkOn(w: WordWalk, note: String) {
        if (w.position + 1 < w.words.size) {
            walk = w.copy(position = w.position + 1, fails = 0, heard = "", note = note, info = null)
            refreshWalkInfo()
            sayWalkWord()
        } else {
            walk = null
            val d = drill
            if (d != null && phraseSpoken) {
                busy = Busy.Speaking
                withContext(Dispatchers.Default) { tts?.play(d.audio) }
            }
        }
    }

    /** Moves on without getting the word right (offered after [SKIP_AFTER_FAILS] failed tries). */
    fun skipWalkWord() {
        val w = walk ?: return
        if (busy != Busy.Idle) return
        launchAction(Busy.Speaking) { walkOn(w, "Skipped “${w.word.word}”.") }
    }

    /** Says the word-by-word step's word again. */
    fun hearWalkWord() {
        walk?.let { hearWord(it.word.word, slow = false) }
    }

    /**
     * [word]'s details as the word bubble shows them (meaning, IPA and respelling), for a page or
     * window that shows a word of [sentence] without opening the bubble. [show] gets them from the
     * lookups already made (fromLookups = true), or else from the dictionary and espeak-ng now, with
     * Gemma's meaning to follow from the background lookups for a word the dictionary lacks; it's
     * called again (through [refreshOpenLookup]) as those finish.
     */
    private fun fetchWordInfo(word: String, sentence: String, show: (info: WordLookup, fromLookups: Boolean) -> Unit) {
        val lang = language ?: return
        val key = word.lowercase() to sentence
        lookupCache[key]?.let { found ->
            if (found.meaning == null && found.error == null && key !in triedAlone) {
                // The sentence lookup missed it: ask about it on its own.
                show(found.copy(loading = true), true)
                pendingWord = word to sentence
                startBackground()
            } else {
                show(found, true)
            }
            queueLookups(sentence, first = true)
            return
        }
        viewModelScope.launch {
            val d = withContext(Dispatchers.IO) { fromDictionary(word) }
            val sounds = if (d?.ipa != null) null else withContext(Dispatchers.Default) { wordIpa(lang, word) }
            show(if (d != null) dictionaryLookup(word, sentence, d, sounds) else WordLookup(word, sentence, sounds = sounds), false)
            if (d == null && key !in triedAlone) pendingWord = word to sentence
            queueLookups(sentence, first = true)
        }
    }

    /** Fills in the word-by-word step's word details. */
    private fun refreshWalkInfo() {
        val w = walk ?: return
        fetchWordInfo(w.word.word, w.phrase) { info, fromLookups ->
            // Only if the step is still on this word, and never over what the lookups found.
            walk?.takeIf { it.phrase == w.phrase && it.position == w.position && (fromLookups || it.info == null) }
                ?.let { walk = it.copy(info = info) }
        }
    }

    /** Fills in the practice window's picked word details. */
    private fun refreshPracticeInfo() {
        val p = practice ?: return
        val word = p.result.words.getOrNull(p.position)?.word ?: return
        fetchWordInfo(word, p.phrase) { info, fromLookups ->
            practice?.takeIf { it.chatIndex == p.chatIndex && it.position == p.position && (fromLookups || it.info == null) }
                ?.let { practice = it.copy(info = info) }
        }
    }

    /**
     * The expected sounds of [phrase], word by word: ZIPA listens to Piper saying the whole phrase
     * ([audio], what the learner hears), and each word said on its own only guides where the word
     * boundaries fall. The sounds shown are the phonemes Piper was given (espeak-ng's).
     */
    private fun expectedSounds(phrase: String, audio: Audio): List<RefWord> {
        return Profile.section("Expected sounds") {
            val isolated = wordsOf(phrase).map { w -> RefWord(w, wordSounds(w)) }
            val heard = checkNotNull(zipa).sounds(audio)
            // A long phrase grows ZIPA's memory as a long recording does.
            zipa?.releaseIfGrown()
            withShownSounds(phrase, Matching.segmentReference(heard, isolated))
        }
    }

    /**
     * [refWords] with the sounds to show: espeak-ng's phonemes for each word of [phrase], as Piper is
     * given them (after the language's fixes for text espeak-ng misreads). Unchanged if espeak-ng
     * can't be used.
     */
    private fun withShownSounds(phrase: String, refWords: List<RefWord>): List<RefWord> {
        val lang = language ?: return refWords
        val shown = runCatching {
            Phonemizer.words(store.espeakData, lang.espeakVoice, lang.espeakText(phrase), refWords.map { lang.espeakText(it.word) })
        }.onFailure { diagnostics.log("espeak-ng: ${it.message}") }.getOrNull()
        if (shown == null || shown.size != refWords.size) return refWords
        return refWords.mapIndexed { i, r -> r.copy(shown = shown[i].ifEmpty { r.sounds }) }
    }

    private suspend fun checkAttempt(d: Drill, audio: Audio) {
        val graded = grade(d.phrase, d.refWords.await(), audio)
        // The first try has been made by ear; the phrase's text shows from here on.
        hiddenPhraseIndex = null
        val result = graded.result
        val attempt = ChatItem.Attempt(graded.transcript, graded.heardText, result, d.phrase)
        // Only the latest try at a phrase is shown: it takes the place of the try before it, right
        // or wrong, so failed tries don't pile up.
        if ((chat.lastOrNull() as? ChatItem.Attempt)?.phrase == d.phrase) chat[chat.lastIndex] = attempt else chat += attempt
        keepRecording(chat.lastIndex, graded.recording)
        if (result.passed) {
            phraseDone(d.phrase)
        } else {
            drillAttempts++
            if (phraseSpoken) {
                busy = Busy.Speaking
                step("Reading the phrase…")
                withContext(Dispatchers.Default) { tts?.play(d.audio) }
            }
        }
    }

    private fun startDrill(d: Drill?) {
        // A phrase dropped while its expected sounds are still being worked out doesn't need them.
        drill?.refWords?.cancel()
        if (d == null) hiddenPhraseIndex = null
        walk = null
        walkPending = false
        drill = d
        drillAttempts = 0
    }

    /** Start learning: Repeat word's word-by-word step for the phrase on screen. */
    fun startWalk() {
        val d = drill ?: return
        if (!walkPending || busy != Busy.Idle) return
        if (editTipShown) editTipDone = true
        launchAction(Busy.Preparing) {
            val words = d.refWords.await()
            walkPending = false
            if (words.isEmpty() || drill != d) return@launchAction
            walk = WordWalk(d.phrase, words, position = 0)
            refreshWalkInfo()
            sayWalkWord()
        }
    }

    /** The phrase being practised is done with (said right, or skipped): the tutor answers it. */
    private suspend fun phraseDone(phrase: String) {
        startDrill(null)
        editableIndex = null
        runTurn(Instructions.said(phrase, register))
    }

    /** Plays the saved opening [reply] for [key] (its saved audio, or Piper's if there is none yet). */
    private suspend fun playOpening(key: String, voice: String, reply: String) {
        busy = Busy.Speaking
        step("Reading the opening…")
        diagnostics.step = "Speaking the saved opening with Piper"
        withContext(Dispatchers.Default) {
            val engine = checkNotNull(tts)
            val audio = openings.audio(key, voice) ?: engine.synthesize(reply).also { openings.saveAudio(key, voice, it) }
            engine.play(audio)
        }
    }

    /**
     * Sends [message] to the tutor, shows the answer as it streams in and speaks the reply: each
     * sentence as soon as Gemma has finished writing it, so the voice starts while the rest is
     * still being written. Then, as its own step written while the reply plays, the English
     * translation of the reply, which isn't kept in Gemma's conversation memory.
     * [saveOpening] (key, voice) saves the answer and its audio as the opening for those choices (the
     * answer alone with no voice). In Text only nothing is said. [then] is done before the learner
     * can go on (a fresh opening's conversation read again with Gemma's mood and twist).
     */
    private suspend fun runTurn(
        message: String,
        saveOpening: Pair<String, String?>? = null,
        then: (suspend () -> Unit)? = null,
    ): Unit = Profile.section("Turn: Gemma's reply") {
        busy = Busy.Thinking
        step("The tutor is reading…")
        // ZIPA isn't used while Gemma replies: its memory is given back so Gemma's model has room
        // (kept loaded, it pushed Gemma's model out, and a three-sentence reply took 2 s longer to
        // write), and it loads again at the next tap, while the learner speaks.
        withContext(Dispatchers.Default) { zipa?.release() }
        val index = chat.size
        chat += ChatItem.Tutor("")
        fun update(change: (ChatItem.Tutor) -> ChatItem.Tutor) {
            (chat.getOrNull(index) as? ChatItem.Tutor)?.let { chat[index] = change(it) }
        }
        try {
            val lang = checkNotNull(language)
            var reply = ""
            val voice = if (mode.speaks) checkNotNull(tts) else null
            val spoken = mutableListOf<Audio>()
            var english: String? = null
            coroutineScope {
                // The voice makes each finished sentence's audio while Gemma writes the next...
                val sentences = Channel<String>(Channel.UNLIMITED)
                val clips = Channel<Audio>(Channel.UNLIMITED)
                if (voice != null) launch(Dispatchers.Default) {
                    for (sentence in sentences) {
                        ensureActive()
                        clips.send(voice.synthesize(sentence.trim()))
                    }
                    clips.close()
                } else {
                    clips.close()
                }
                // ...and says them in order.
                val speaking = launch(Dispatchers.Default) {
                    for (clip in clips) {
                        ensureActive()
                        busy = Busy.Speaking
                        step("Reading the reply…")
                        spoken += clip
                        voice?.play(clip)
                    }
                }
                diagnostics.step = "Generating a reply with Gemma"
                // How much of the reply has been handed to the voice.
                var handed = 0
                val redraw = Every(REDRAW_MS)
                try {
                    checkNotNull(tutor).respond(message).collect { raw ->
                        if (busy == Busy.Thinking) step("The tutor is replying…")
                        reply = Tutor.parse(raw).reply
                        if (redraw.due()) update { it.copy(reply = reply) }
                        val end = finishedSentencesEnd(reply, handed)
                        if (end > handed) {
                            sentences.trySend(reply.substring(handed, end))
                            handed = end
                        }
                    }
                    update { it.copy(reply = reply) }
                    // Whatever is left once Gemma has finished.
                    if (handed <= reply.length) {
                        reply.substring(handed).takeIf { rest -> rest.any { it.isLetterOrDigit() } }?.let { sentences.trySend(it) }
                    }
                } finally {
                    sentences.close()
                }
                diagnostics.step = "Speaking the reply with Piper"
                val extra = async {
                    try {
                        if (reply.isNotBlank()) {
                            val redrawEnglish = Every(REDRAW_MS)
                            val raw = checkNotNull(tutor).translateReply(lang, reply) { partial ->
                                if (redrawEnglish.due()) update { it.copy(english = Tutor.parse(partial).translation) }
                            }
                            english = Tutor.parseTranslation(raw)
                            update { it.copy(english = english) }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Throwable) {
                        diagnostics.log("Couldn't add the translation: ${e.message}")
                    }
                }
                speaking.join()
                if (extra.isActive) {
                    busy = Busy.Translating
                    step("The tutor is translating the reply…")
                }
                extra.await()
            }
            if (saveOpening != null && reply.isNotBlank()) {
                openings.save(saveOpening.first, Opening(reply, english))
                // The sentences' audio, joined into one.
                saveOpening.second?.takeIf { spoken.isNotEmpty() }?.let { openings.saveAudio(saveOpening.first, it, checkNotNull(joined(spoken))) }
            }
            if (then != null) {
                busy = Busy.Starting
                step("The tutor is reading the conversation…")
                withContext(Dispatchers.Default) { then() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            chat[index] = ChatItem.Tutor("(Something went wrong: ${e.message})")
        } finally {
            diagnostics.step = null
            busy = Busy.Idle
        }
    }

    companion object {
        /**
         * Where the last finished sentence of [text] ends (the index after it), looking past [from]; or
         * [from] if none has finished. A sentence has finished once something follows its full stop,
         * question mark or exclamation mark; a piece shorter than [MIN_SPOKEN_CHARS] waits for the next
         * sentence, so an abbreviation's full stop ("M. Dupont") rarely cuts one in two.
         */
        fun finishedSentencesEnd(text: String, from: Int): Int {
            for (i in text.length - 2 downTo from + MIN_SPOKEN_CHARS - 1) {
                val mark = text[i]
                // In writing without spaces between sentences (Chinese, Hindi's danda) the mark is enough.
                if (mark in "。！？।" || (mark in ".!?…" && text[i + 1].isWhitespace())) return i + 1
            }
            return from
        }

        /** How often Gemma's text is redrawn as it writes. */
        private const val REDRAW_MS = 250L

        /** The shortest piece of a reply the voice is given on its own, in characters. */
        private const val MIN_SPOKEN_CHARS = 20


        /** How many languages can be chosen in setup. */
        const val SETUP_LANGUAGES = 3

        /**
         * The least memory Pedant runs with: 8 GB phones. Android reports less than the size on the
         * box, since the system keeps some for itself, so the check is at 7 GB.
         */
        const val MIN_MEMORY_BYTES = 7_000_000_000L

        /** The pause before each of the tutor's lines in a lesson, in milliseconds. */
        private const val LESSON_LINE_MS = 450L

        /** Failed tries at a phrase before Skip is offered. */
        const val SKIP_AFTER_FAILS = 2

        /** How long the Lessons page shows before the tour of how lessons work fades in, in milliseconds. */
        private const val TOUR_DELAY_MS = 800L

        /** Speaking rate for "Slow": 40% of normal speed. */
        private const val SLOW_SPEED = 0.4f

        /** At about 50 KB a word, around 10 MB. */
        private const val WORD_AUDIO_KEPT = 200

        /** How long the loading bar takes to move to a new amount. */
        const val LOADING_BAR_FILL_MS = 500

        /** How many words a match-the-pairs question has. */
        private const val MATCH_PAIRS = 5

        /** How many words without a meaning the quiz passes over when looking for meanings. */
        private const val MEANING_MISSES = 4
    }

    // ---- Practice window: an attempt word by word, with retries ---------------------------------

    /**
     * The latest recording only: its attempt's place in [chat], the result it was graded as (so it
     * isn't shown with a different result) and the recording. Kept on the phone for Continue.
     */
    private var lastRecording: Triple<Int, Int, Audio>? = null
    private val recordingFile get() = File(getApplication<Application>().filesDir, "last-attempt.bin")

    private fun keepRecording(chatIndex: Int, recording: Audio, result: AttemptResult = (chat[chatIndex] as ChatItem.Attempt).result) {
        lastRecording = Triple(chatIndex, result.hashCode(), recording)
        val file = recordingFile
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val a = recording
                val buf = ByteBuffer.allocate(12 + a.samples.size * 4).order(ByteOrder.LITTLE_ENDIAN)
                buf.putInt(chatIndex).putInt(result.hashCode()).putInt(a.sampleRate)
                buf.asFloatBuffer().put(a.samples)
                file.writeBytes(buf.array())
            }
        }
    }

    private fun loadRecording(): Triple<Int, Int, Audio>? = runCatching {
        val buf = ByteBuffer.wrap(recordingFile.readBytes()).order(ByteOrder.LITTLE_ENDIAN)
        val index = buf.int
        val hash = buf.int
        val rate = buf.int
        val samples = FloatArray(buf.remaining() / 4).also { buf.asFloatBuffer().get(it) }
        Triple(index, hash, Audio(samples, rate))
    }.getOrNull()

    /** A word practised on its own in the window: the latest and best scores (percent) and what was heard. */
    data class WordTry(val latest: Int, val best: Int, val heard: String)

    /**
     * The practice window for the attempt at [chatIndex]: the result shown (the attempt's, or a
     * retry's), the word picked, what happened on the last whole-phrase retry, and the words
     * practised on their own.
     */
    data class Practice(
        val chatIndex: Int,
        val phrase: String,
        val result: AttemptResult,
        val position: Int,
        val hasRecording: Boolean,
        val note: String? = null,
        val wordTries: Map<Int, WordTry> = emptyMap(),
        /** The picked word's meaning, IPA and respelling, as the word bubble has them; null until found. */
        val info: WordLookup? = null,
    )

    var practice by mutableStateOf<Practice?>(null)
        private set

    /** What the next recording is for, when it's made in the practice window. */
    enum class PracticeTarget { Phrase, Word }

    /** The place in [chat] of the latest attempt: the only one whose recording is kept. */
    private fun latestAttemptIndex() = chat.indexOfLast { it is ChatItem.Attempt }

    private fun recordingFor(p: Practice): Audio? =
        lastRecording?.takeIf {
            it.first == p.chatIndex && it.first == latestAttemptIndex() && it.second == p.result.hashCode()
        }?.third

    /**
     * Opens the practice window for the try at [index], on the word at [position] (the first wrong
     * word if none is given), and says that word at normal speed.
     */
    fun openPractice(index: Int, position: Int? = null) {
        val item = chat.getOrNull(index) as? ChatItem.Attempt ?: return
        val words = item.result.words
        if (words.isEmpty()) return
        val at = position?.takeIf { it in words.indices } ?: words.indexOfFirst { !it.passed }.coerceAtLeast(0)
        val p = Practice(index, item.phrase, item.result, at, hasRecording = false)
        practice = p.copy(hasRecording = recordingFor(p) != null)
        refreshPracticeInfo()
        hearWord(words[at].word, slow = false)
    }

    fun closePractice() {
        practice = null
    }

    /** Picks the word at [position] in the practice window (wrapping around) and says it at normal speed. */
    fun practiceSelect(position: Int) {
        val p = practice ?: return
        val at = Math.floorMod(position, p.result.words.size.coerceAtLeast(1))
        practice = p.copy(position = at, info = null)
        refreshPracticeInfo()
        p.result.words.getOrNull(at)?.let { hearWord(it.word, slow = false) }
    }

    /** Plays back the learner's whole try. */
    fun playMyRecording() {
        val p = practice ?: return
        val clip = recordingFor(p) ?: return
        if (busy != Busy.Idle) return
        launchAction(Busy.Speaking) { withContext(Dispatchers.Default) { checkNotNull(tts).play(clip) } }
    }

    /** Starts recording in the practice window: the whole phrase again, or just the picked word. */
    fun startPracticeTalking(target: PracticeTarget) {
        if (practice == null || busy != Busy.Idle) return
        talkFor = TalkFor.Practice(target)
        startTalking()
    }

    /** Grades a try made in the practice window. Nothing is said back, and the conversation doesn't move on. */
    private suspend fun practiceTry(target: PracticeTarget, audio: Audio) {
        val p = practice ?: return
        val refWords = p.result.words.map { RefWord(it.word, it.reference, it.expected) }
        when (target) {
            PracticeTarget.Phrase -> {
                val graded = grade(p.phrase, refWords, audio)
                val r = graded.result
                val old = chat.getOrNull(p.chatIndex) as? ChatItem.Attempt
                // A try that gets the phrase right turns a wrong attempt into a right one; otherwise a
                // try replaces the attempt only if it scores better, and never turns a right one wrong.
                val better = old != null && when {
                    r.passed != old.result.passed -> r.passed
                    else -> r.wordScore + r.soundScore > old.result.wordScore + old.result.soundScore
                }
                if (better) chat[p.chatIndex] = old.copy(heard = graded.transcript, sounds = graded.heardText, result = r)
                // Only the latest attempt keeps a recording, so retries of older ones aren't kept.
                val latest = p.chatIndex == latestAttemptIndex()
                if (latest) keepRecording(p.chatIndex, graded.recording, r)
                // Getting a failed phrase right here closes the window, so its card shows as correct.
                // If it's the phrase being practised, that counts as getting it right: the
                // conversation moves on, as from the main button.
                if (r.passed && old?.result?.passed == false) {
                    val d = drill
                    val current = d != null && d.phrase == p.phrase &&
                        chat.drop(p.chatIndex + 1).none { it is ChatItem.Say }
                    practice = null
                    if (current) phraseDone(p.phrase)
                    return
                }
                val scores = "Words ${(r.wordScore * 100).toInt()}% · Sounds ${(r.soundScore * 100).toInt()}%"
                practice = p.copy(
                    result = r,
                    hasRecording = latest,
                    note = when {
                        better -> "New best: $scores. Saved to the conversation."
                        else -> "This try: $scores. Your best stays in the conversation."
                    },
                )
            }
            PracticeTarget.Word -> {
                val ref = refWords.getOrNull(p.position) ?: return
                val sounds = withContext(Dispatchers.Default) { checkNotNull(zipa).sounds(audio) }
                val (score, heard) = Matching.checkWord(ref, sounds)
                val percent = (score * 100).roundToInt()
                val before = p.wordTries[p.position]
                practice = p.copy(wordTries = p.wordTries + (p.position to WordTry(percent, maxOf(percent, before?.best ?: 0), heard)))
            }
        }
    }

    // ---- The quiz on the last conversation -------------------------------------------------------

    /** The quiz offered before a new conversation: on [saved], from the conversation page or the home page. */
    class QuizOffer(val saved: SavedConversation, val fromConversation: Boolean) {
        /** How many questions it has (left, for one under way). */
        val questions: Int = saved.quiz?.let { it.plan.size - it.position } ?: Quiz.length(saved.chat)
        val summary: String? = LANGUAGES.firstOrNull { it.code == saved.languageCode }?.let { lang ->
            listOfNotNull(lang.englishName, saved.scenario.title.takeIf { saved.scenario != Scenario.None }).joinToString(" · ")
        }
    }

    /** The quiz being offered, waiting for Quiz or Skip. */
    var quizOffer by mutableStateOf<QuizOffer?>(null)
        private set

    /** The quiz on screen. */
    var quiz by mutableStateOf<Quiz?>(null)
        private set

    /** How the question on screen was answered; null until it is. */
    var quizAnswer by mutableStateOf<QuizAnswer?>(null)
        private set

    /** Something that went wrong in the quiz, shown at its top. */
    var quizError by mutableStateOf<String?>(null)
        private set

    /** The saved conversation the quiz is on, kept up to date with the quiz as it goes. */
    private var quizBase: SavedConversation? = null

    /** How many phrases had been said when the quiz on the conversation on screen was last offered and taken or skipped. */
    private var quizOfferedAt = 0

    /** The expected sounds of the say-it-from-memory question's phrase, worked out as it's shown. */
    private var quizRefWords: Pair<String, List<RefWord>>? = null

    /** Meanings found for the quiz, by word (its dictionary key); null for a word with none. */
    private val quizMeanings = mutableMapOf<String, String?>()

    /** Whether [saved] has a quiz to offer: one left part way, or one on phrases said since it was last offered. */
    private fun quizDue(saved: SavedConversation): Boolean =
        saved.quiz?.finished == false ||
            (Quiz.length(saved.chat) > 0 && Quiz.phrases(saved.chat).size > saved.quizOfferedAt)

    fun takeQuiz() {
        val offer = quizOffer ?: return
        quizOffer = null
        // From the conversation page it's the conversation as it is once its work has stopped.
        openQuiz(if (offer.fromConversation) null else offer.saved)
    }

    /** Skips the quiz (it isn't offered again for these phrases) and goes on to the new conversation. */
    fun skipQuiz() {
        val offer = quizOffer ?: return
        quizOffer = null
        val said = Quiz.phrases(offer.saved.chat).size
        if (offer.fromConversation) {
            quizOfferedAt = said
            leaveForNewConversation()
        } else {
            writeSaved(offer.saved.copy(quiz = null, quizOfferedAt = said))
            register = Register.Formal
            screen = Screen.PickLanguage
        }
    }

    /** Neither Quiz nor Skip: stays where it was. */
    fun dismissQuizOffer() {
        quizOffer = null
    }

    /**
     * Opens the quiz on [given] (the conversation on screen if null): the one left part way, or a new
     * one. The page opens straight away; the questions are made one at a time behind it, the first
     * from what's at hand so it's ready at once, the rest while the learner answers.
     */
    private fun openQuiz(given: SavedConversation?) {
        error = null
        quizError = null
        viewModelScope.launch {
            stopConversationWork()
            val saved = given ?: currentConversation() ?: return@launch
            val lang = LANGUAGES.firstOrNull { it.code == saved.languageCode } ?: return@launch
            quizBase = saved
            quiz = saved.quiz ?: Quiz.start(saved.chat, mode, saved.band)
            quizAnswer = null
            quizRefWords = null
            quizMeanings.clear()
            own = LANGUAGES.firstOrNull { it.code == saved.ownCode } ?: ownSetting
            scenario = saved.scenario
            mood = saved.mood
            twist = saved.twist
            register = saved.register
            if (language != lang) {
                openDictionary(lang)
                language = lang
            }
            lookup = null
            screen = Screen.Quiz
            saveQuiz()
            conversationScope.launch {
                busy = Busy.Starting
                try {
                    // Text only's quiz has nothing to hear, so it goes without the voice.
                    val voice = if (checkNotNull(quiz).mode.speaks) voiceFor(lang) ?: run {
                        quizError = error
                        return@launch
                    } else null
                    modelsLoaded()
                    if (voice != null) loadVoice(lang, voice) else dropVoice()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    quizError = "Couldn't start the quiz: ${e.message}"
                    return@launch
                } finally {
                    busy = Busy.Idle
                }
                showQuizQuestion()
                makeQuizQuestions()
            }
        }
    }

    /** Saves the quiz with its conversation; a question answered counts as done, so it's not asked again. */
    private fun saveQuiz() {
        val base = quizBase ?: return
        val q = quiz ?: return
        writeSaved(base.copy(quiz = q.copy(position = if (quizAnswer != null) q.position + 1 else q.position)))
    }

    /** Makes the quiz's questions that aren't made yet, in order. */
    private suspend fun makeQuizQuestions() {
        while (true) {
            val q = quiz ?: return
            val at = q.questions.size
            if (at >= q.plan.size) return
            // Not while the learner is talking or their answer is being heard: that needs the phone.
            snapshotFlow { busy }.first { it != Busy.MicStarting && it != Busy.Listening && it != Busy.Transcribing }
            val question = makeQuizQuestion(q, q.phrases[q.plan[at]])
            val now = quiz ?: return
            // A question that can't be made is dropped.
            quiz = if (question != null) now.copy(questions = now.questions + question)
            else now.copy(plan = now.plan.filterIndexed { i, _ -> i != at })
            saveQuiz()
            if (question != null && now.position == at) showQuizQuestion()
        }
    }

    /**
     * A question on [source], of the kind asked least so far (at random among those), or the next
     * least if that can't be made of it; null if none can.
     */
    private suspend fun makeQuizQuestion(q: Quiz, source: QuizSource): QuizQuestion? {
        val lang = language ?: return null
        val asked = q.questions.groupingBy { it.kind }.eachCount()
        val kinds = QuizKind.entries
            .filter { it != QuizKind.Mistake || q.mode == Mode.Intermediate }
            .filter { it != QuizKind.Article || lang.articles.isNotEmpty() }
            .filter { it != QuizKind.Finals || lang.finalConsonants }
            .filter { it != QuizKind.Register }
            // Nothing to hear or say after Text only.
            .filter { q.mode.speaks || (it != QuizKind.Heard && it != QuizKind.Speak) }
            .filter { it != QuizKind.Match || asked[it] == null }
            .shuffled()
            .sortedBy { asked[it] ?: 0 }
            // The first question is one that needs no Gemma, so the quiz starts straight away.
            .let { kinds -> if (q.questions.isEmpty()) kinds.sortedBy { it.needsGemma } else kinds }
        for (kind in kinds) {
            val question = try {
                makeQuestion(kind, q, source, lang)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                diagnostics.log("Quiz: couldn't make a ${kind.name} question (${e.message})")
                null
            }
            if (question != null) return question
        }
        return null
    }

    /** A [kind] question on [source], or null if one can't be made of it. */
    private suspend fun makeQuestion(kind: QuizKind, q: Quiz, source: QuizSource, lang: Language): QuizQuestion? {
        val gemma = checkNotNull(tutor)
        val phrase = source.phrase
        return when (kind) {
            QuizKind.Register -> null
            QuizKind.Order -> QuizMaker.order(source, q.wordLimit, lang.capitalNouns)
            QuizKind.Speak -> QuizMaker.speak(source, q.wordLimit)
            QuizKind.PhraseMeaning -> QuizMaker.phraseMeaning(source, q.phrases)
            QuizKind.FillGap, QuizKind.Mistake -> {
                if (wordsOf(phrase).size < 3) return null
                val (position, wrong) = QuizMaker.parseForms(gemma.quizForms(lang, own, phrase), phrase) ?: return null
                val right = wordsOf(phrase)[position]
                when {
                    kind == QuizKind.Mistake -> MistakeQuestion(QuizMaker.replaceWord(phrase, position, wrong.first()), position, right, source.english)
                    wrong.size < 2 -> null
                    else -> QuizMaker.choice(kind, QuizMaker.replaceWord(phrase, position, "___"), source.english, null, right, wrong.take(2))
                }
            }
            QuizKind.Article -> {
                val asked = q.questions.filter { it.kind == QuizKind.Article }.map { (it as ChoiceQuestion).shown }
                val (noun, article) = QuizMaker.parseArticles(gemma.quizArticles(lang, own, phrase), lang.articles)
                    .filter { (noun, _) -> asked.none { QuizMaker.same(it, noun) } && isWord(noun) }
                    .randomOrNull() ?: return null
                ChoiceQuestion(kind, noun, null, null, lang.articles, lang.articles.indexOf(article))
            }
            QuizKind.Heard -> {
                val word = quizWords(phrase).randomOrNull() ?: return null
                val alike = QuizMaker.parseAlike(gemma.quizAlike(lang, own, word), word).filter { isWord(it) }
                if (alike.size < 2) null else QuizMaker.choice(kind, "", null, word, word, alike.take(2))
            }
            QuizKind.WordMeaning -> {
                val (word, meaning) = meaningsFrom(lang, listOf(source), 1).firstOrNull() ?: return null
                val others = meaningsFrom(lang, q.phrases.shuffled(), 2, except = word to meaning).map { it.second }
                if (others.size < 2) null else QuizMaker.choice(kind, word, null, null, meaning, others)
            }
            QuizKind.Finals -> withContext(Dispatchers.Default) {
                val words = wordsOf(phrase)
                val inPhrase = Phonemizer.inPhrase(store.espeakData, lang.espeakVoice, lang.espeakText(phrase), words.size)
                    ?: return@withContext null
                QuizMaker.finals(source, inPhrase) { i -> Phonemizer.alone(store.espeakData, lang.espeakVoice, lang.espeakText(words[i])) }
            }
            QuizKind.Match -> {
                val pairs = meaningsFrom(lang, listOf(source) + q.phrases.filter { it != source }.shuffled(), MATCH_PAIRS)
                if (pairs.size < MATCH_PAIRS) return null
                val order = (1..20).map { pairs.indices.shuffled() }.firstOrNull { it != pairs.indices.toList() } ?: return null
                MatchQuestion(pairs.map { it.first }, pairs.map { it.second }, order)
            }
        }
    }

    /** Whether [word] is a real word: in the dictionary, if there is one (Gemma sometimes makes words up). */
    private suspend fun isWord(word: String): Boolean =
        dictionary == null || withContext(Dispatchers.IO) { fromDictionary(word) } != null

    /** The words of [phrase] worth asking about: those of three letters or more, or else all of them. */
    private fun quizWords(phrase: String): List<String> {
        val words = wordsOf(phrase).distinctBy { Dictionary.key(it) }
        return words.filter { w -> w.count { it.isLetter() } >= 3 }.ifEmpty { words }
    }

    /**
     * Up to [count] words from [sources] (in that order) with their meanings, each word and meaning
     * different from the others and from [except]. A few words without a meaning are passed over.
     */
    private suspend fun meaningsFrom(
        lang: Language, sources: List<QuizSource>, count: Int, except: Pair<String, String>? = null,
    ): List<Pair<String, String>> {
        val out = mutableListOf<Pair<String, String>>()
        var tries = 0
        for ((word, sentence) in sources.flatMap { s -> quizWords(s.phrase).shuffled().map { it to s.phrase } }) {
            if (out.size >= count || tries >= count + MEANING_MISSES) break
            val taken = out + listOfNotNull(except)
            if (taken.any { QuizMaker.same(it.first, word) }) continue
            tries++
            val meaning = quizMeaning(lang, word, sentence) ?: continue
            if (taken.any { it.second.equals(meaning, ignoreCase = true) }) continue
            out += word to meaning
        }
        return out
    }

    /**
     * [word]'s meaning for the quiz, kept short. The meaning found (the dictionary's first, or else the
     * one Gemma gave when the word was looked up in [sentence]) is used if Gemma judges that it fits
     * the word there: the dictionary's first can be another sense ("j'aime", a like, for "J'aime", I
     * like). If it doesn't fit, or none was found, Gemma's own meaning in [sentence] is used; null if
     * Gemma gives none, and the word is passed over.
     */
    private suspend fun quizMeaning(lang: Language, word: String, sentence: String): String? {
        val key = Dictionary.key(word)
        if (key in quizMeanings) return quizMeanings[key]
        val gemma = checkNotNull(tutor)
        val found = (withContext(Dispatchers.IO) { fromDictionary(word) }?.groups?.firstOrNull { it.meanings.isNotEmpty() }?.meanings?.first()
            ?: lookupCache[word.lowercase() to sentence]?.takeIf { it.groups == null }?.meaning)
            ?.let(QuizMaker::shortMeaning)?.ifEmpty { null }
        val fits = found != null && LessonMaker.judged(gemma.quizMeaningCheck(lang, own, word, sentence, found))
        val meaning = if (fits) found else {
            Tutor.parseLookup(gemma.lookUp(lang, word, sentence, own))?.let(QuizMaker::shortMeaning)?.ifEmpty { null }
        }
        return meaning.also { quizMeanings[key] = it }
    }

    /** Gets the question on screen ready: says what's to be heard, or works out the sounds of the phrase to say. */
    private fun showQuizQuestion() {
        val question = quiz?.current ?: return
        if (busy != Busy.Idle || quizAnswer != null) return
        when (question) {
            is ChoiceQuestion -> question.spoken?.let { text ->
                launchAction(Busy.Speaking) { withContext(Dispatchers.Default) { checkNotNull(tts).play(wordAudio(text)) } }
            }
            is SpeakQuestion -> launchAction(Busy.Preparing) {
                val words = withContext(Dispatchers.Default) { expectedSounds(question.phrase, wordAudio(question.phrase)) }
                quizRefWords = question.phrase to words
            }
            else -> Unit
        }
    }

    /** Answers the question on screen; it can't be answered again. */
    fun answerQuiz(answer: QuizAnswer) {
        if (quiz?.current == null || quizAnswer != null) return
        quizAnswer = answer
        saveQuiz()
    }

    /** On to the next question; after the last, the quiz is done. */
    fun nextQuizQuestion() {
        val q = quiz ?: return
        if (busy != Busy.Idle) return
        val next = q.copy(position = q.position + 1)
        quizAnswer = null
        quizRefWords = null
        quizError = null
        if (next.finished) {
            finishQuiz()
            return
        }
        quiz = next
        saveQuiz()
        showQuizQuestion()
    }

    /** Ends the quiz (it isn't offered again for these phrases) and goes on to the new conversation. */
    fun finishQuiz() {
        val base = quizBase
        val q = quiz
        viewModelScope.launch {
            stopConversationWork()
            if (base != null && q != null) writeSaved(base.copy(quiz = null, quizOfferedAt = q.phrases.size))
            quizOfferedAt = q?.phrases?.size ?: quizOfferedAt
            quiz = null
            quizBase = null
            quizAnswer = null
            register = Register.Formal
            screen = Screen.PickLanguage
        }
    }

    /** For the screenshot tests: shows a conversation in [lang] of [items], in [chosen] mode. */
    @androidx.annotation.VisibleForTesting
    internal fun showConversationForTest(lang: Language, items: List<ChatItem>, chosen: Mode) {
        mode = chosen
        language = lang
        chat.clear()
        chat.addAll(items)
        screen = Screen.Conversation
    }

    /** For the tests: Repeat word's [phrase], translated from the learner's last line, waiting for Start learning. */
    @androidx.annotation.VisibleForTesting
    internal fun showPhraseWaitingForTest(phrase: String, words: List<RefWord>) {
        drill = Drill(phrase, Audio(FloatArray(0), 16000), CompletableDeferred(words))
        editableIndex = chat.indexOfLast { it is ChatItem.User }.takeIf { it >= 0 }
        walkPending = true
    }

    /** For the screenshot tests: shows [quiz] on [lang], with the question on screen answered [answer], or [offer] offered. */
    @androidx.annotation.VisibleForTesting
    internal fun showQuizForTest(lang: Language, quiz: Quiz?, answer: QuizAnswer? = null, offer: QuizOffer? = null) {
        language = lang
        this.quiz = quiz
        quizAnswer = answer
        quizOffer = offer
        screen = Screen.Quiz
    }

    /** Starts recording the answer to a say-it-from-memory question. */
    fun startQuizTalking() {
        if (quiz?.current !is SpeakQuestion || quizAnswer != null || busy != Busy.Idle) return
        talkFor = TalkFor.Quiz
        startTalking()
    }

    /** Grades the answer to a say-it-from-memory question, as a try at a phrase is graded. */
    private suspend fun quizTry(audio: Audio) {
        val question = quiz?.current as? SpeakQuestion ?: return
        val refWords = quizRefWords?.takeIf { it.first == question.phrase }?.second
            ?: withContext(Dispatchers.Default) { expectedSounds(question.phrase, wordAudio(question.phrase)) }
        val graded = grade(question.phrase, refWords, audio)
        if (quiz?.current == question) answerQuiz(QuizAnswer.Spoken(graded.result))
    }

    // ---- Lessons ---------------------------------------------------------------------------------

    private val lessonProgress = LessonProgress(app.getSharedPreferences("lessons", Context.MODE_PRIVATE))

    /** The language chosen on the Lessons page (remembered), else the one chosen for conversations. */
    var lessonLanguage by mutableStateOf(
        LANGUAGES.firstOrNull { it.code == lessonProgress.languageCode && it.code != ownSetting.code && it.bands.isNotEmpty() } ?: newLanguage,
    )
        private set

    /** The lessons done in [lessonLanguage], by id. */
    var lessonsDone by mutableStateOf(lessonLanguage?.let { lessonProgress.done(it.code) }.orEmpty())
        private set

    fun chooseLessonLanguage(lang: Language) {
        lessonLanguage = lang
        lessonProgress.languageCode = lang.code
        lessonsDone = lessonProgress.done(lang.code)
        if (screen == Screen.Lessons) startTourOnce()
    }

    /**
     * The first time the Lessons page has a language: the tour of how lessons work opens by itself,
     * after the page has shown for [TOUR_DELAY_MS] (it then fades in), unless the page was left.
     */
    private fun startTourOnce() {
        if (lessonProgress.tourShown) return
        val lang = lessonLanguage ?: return
        val tour = Lessons.all.firstOrNull { it.tour } ?: return
        viewModelScope.launch {
            delay(TOUR_DELAY_MS)
            if (screen != Screen.Lessons || lessonProgress.tourShown || lessonLanguage != lang) return@launch
            lessonProgress.tourShown = true
            startLesson(lang, tour)
        }
    }

    /** What Continue lesson goes back to, for the home page ("French · Hello"), or null if there's none. */
    var continueLessonSummary by mutableStateOf(lessonSummary())
        private set

    private fun lessonSummary(): String? {
        val place = lessonProgress.place ?: return null
        val lang = LANGUAGES.firstOrNull { it.code == place.code } ?: return null
        val lesson = Lessons.find(place.lessonId) ?: return null
        return "${lang.englishName} · ${lesson.title}"
    }

    /** A lesson under way: its pages ([steps]) and the one on screen ([position]; past the last, it's done). */
    data class LessonRun(val language: Language, val lesson: Lesson, val steps: List<LessonStep>, val position: Int = 0) {
        val step: LessonStep? get() = steps.getOrNull(position)
        val finished: Boolean get() = position >= steps.size
    }

    var lessonRun by mutableStateOf<LessonRun?>(null)
        private set

    /** Where a phrase being learned is up to. */
    enum class LearnStage {
        /** A personal phrase: the learner says their own version in their own language, for Gemma to translate. */
        Yours,
        /** The whole phrase said and graded. */
        Whole,
        /** Said right (or skipped): on to the next page. */
        Learned,
    }

    /**
     * The phrase being learned: [forms] are what's said (both of a gendered phrase; the learner's
     * own once a personal one is translated), and [words] their words' expected sounds, one list
     * per form.
     */
    data class Learning(
        val item: LessonItem,
        val forms: List<String>,
        val stage: LearnStage,
        val words: List<List<RefWord>> = emptyList(),
        val fails: Int = 0,
    )

    var learning by mutableStateOf<Learning?>(null)
        private set

    /** The answer to the exercise on screen. */
    var lessonAnswer by mutableStateOf<QuizAnswer?>(null)
        private set

    /** Whether the quiz question on screen has been answered. */
    var recalled by mutableStateOf(false)
        private set
    var lessonError by mutableStateOf<String?>(null)
        private set

    private enum class LessonTalk { Yours, Whole, Recall }

    /** The learner's own versions of the personal phrases made in this lesson, by phrase id, for its quiz. */
    private val ownPhrases = mutableMapOf<String, String>()

    // ---- The lesson's chat: one per topic and language, its lessons one after another -----------

    /** The chat of the lesson's topic: its lessons' lines so far. */
    val lessonChat = mutableStateListOf<LessonLine>()

    /** Where the page on screen starts in [lessonChat]: a lesson continued later goes back over that page. */
    private var stepStart = 0

    /** Whether the tutor is about to say something (the chat shows "…"). */
    var lessonTyping by mutableStateOf(false)
        private set

    /** Lines held back until Continue is tapped (the tour's), and what happens once they've all shown. */
    private val heldBeats = ArrayDeque<List<LessonLine>>()
    private var afterBeats: (suspend () -> Unit)? = null

    /** Whether lines are held back for Continue. */
    var lessonHeld by mutableStateOf(false)
        private set

    /** Whether the page on screen has said all it has to say first, and waits on the learner. */
    var lessonReady by mutableStateOf(false)
        private set

    private val lessonChatDir = File(app.filesDir, "lesson-chats")

    private fun lessonChatFile(lang: Language, lesson: Lesson): File? =
        Lessons.topicOf(lesson)?.let { LessonChat.file(lessonChatDir, lang.code, it.id) }

    private fun saveLessonChat() {
        val run = lessonRun ?: return
        val file = lessonChatFile(run.language, run.lesson) ?: return
        val chat = LessonChat(lessonChat.toList(), run.lesson.id, run.position, stepStart)
        viewModelScope.launch(savingDispatcher) {
            runCatching { chat.save(file) }.onFailure { diagnostics.log("Couldn't save the lesson chat: ${it.message}") }
        }
    }

    /** Shows [beats] of lines: the first now, each of the others when Continue is tapped; then [then]. */
    private suspend fun tell(beats: List<List<LessonLine>>, then: (suspend () -> Unit)? = null) {
        heldBeats.clear()
        heldBeats.addAll(beats.drop(1))
        afterBeats = then
        beats.firstOrNull()?.let { show(it) }
        endBeat()
    }

    private suspend fun endBeat() {
        if (heldBeats.isNotEmpty()) {
            lessonHeld = true
        } else {
            lessonHeld = false
            afterBeats?.also { afterBeats = null }?.invoke()
            lessonReady = true
        }
        saveLessonChat()
    }

    /** Continue: the next lines held back. */
    fun continueLessonChat() {
        if (busy != Busy.Idle || heldBeats.isEmpty()) return
        val beat = heldBeats.removeFirst()
        lessonHeld = false
        launchAction(Busy.Preparing) {
            show(beat)
            endBeat()
        }
    }

    /** Adds the tutor's [lines] to the chat one at a time, after a pause each ("…"); a phrase is said as it shows. */
    private suspend fun show(lines: List<LessonLine>) {
        for (line in lines) {
            // A tip with tips turned off isn't shown, so there's no "…" for it.
            if (line !is LessonLine.Start && (line !is LessonLine.Tip || tipsOn)) {
                lessonTyping = true
                try {
                    delay(LESSON_LINE_MS)
                } finally {
                    lessonTyping = false
                }
            }
            lessonChat += line
            if (line is LessonLine.Phrase) sayForms(line.forms)
        }
    }

    private suspend fun say(vararg lines: LessonLine) = show(lines.toList())

    /** Says [forms], one after the other (a personal phrase's model, with its gap, isn't said). */
    private suspend fun sayForms(forms: List<String>, slow: Boolean = false) {
        val said = forms.filter { '…' !in it }
        if (said.isEmpty()) return
        busy = Busy.Speaking
        withContext(Dispatchers.Default) { said.forEach { checkNotNull(tts).play(wordAudio(it, slow)) } }
    }

    /**
     * Phrases quoted in the tutor's lines, without a full stop: "“Hello” or “Good morning”" for a
     * meaning shared by two phrases that are the same ("Hello. / Good morning.").
     */
    private fun quoted(text: String) = text.split(" / ").joinToString(" or ") { "“${it.trim().removeSuffix(".")}”" }

    private fun listed(items: List<String>) =
        if (items.size <= 1) items.joinToString("") else items.dropLast(1).joinToString(", ") + " and " + items.last()

    /** From the home page: the Lessons page. */
    fun openLessons() {
        error = null
        lessonLanguage?.let { lessonsDone = lessonProgress.done(it.code) }
        screen = Screen.Lessons
        startTourOnce()
    }

    /** From the home page: back to the lesson last left unfinished, or the next one. */
    fun continueLesson() {
        val place = lessonProgress.place
        val lang = place?.let { p -> LANGUAGES.firstOrNull { it.code == p.code } }
        val lesson = place?.let { Lessons.find(it.lessonId) }
        if (place == null || lang == null || lesson == null) {
            continueLessonSummary = null
            return
        }
        chooseLessonLanguage(lang)
        startLesson(lang, lesson, place.position)
    }

    /**
     * Starts [lesson] in [lang] at page [position], in its topic's chat: below what's there, or, for
     * the page that chat was left on, in its place. The page opens once the voice is ready.
     */
    fun startLesson(lang: Language, lesson: Lesson, position: Int = 0) {
        if (progress != null) return
        error = null
        viewModelScope.launch {
            val previous = lessonRun
            stopConversationWork()
            val app = getApplication<Application>()
            val ownLang = ownSetting
            val (texts, ownTexts) = withContext(Dispatchers.IO) {
                Lessons.texts(app, lang.code) to (Lessons.texts(app, ownLang.code) ?: Lessons.texts(app, DEFAULT_OWN))
            }
            if (texts == null) {
                error = "There are no lessons in ${lang.englishName} yet."
                return@launch
            }
            val steps = LessonMaker.steps(lesson, lang, texts, ownTexts)
            val at = position.coerceIn(0, steps.size)
            // The topic's chat: the one on screen if it's the same, else the saved one.
            val sameChat = previous != null && previous.language == lang && Lessons.topicOf(previous.lesson) == Lessons.topicOf(lesson)
            val saved = if (sameChat) null else lessonChatFile(lang, lesson)?.let { withContext(savingDispatcher) { LessonChat.load(it) } }
            conversationScope.launch {
                val voice = voiceFor(lang) ?: return@launch
                own = ownLang
                language = lang
                ownPhrases.clear()
                yoursLines.clear()
                lessonError = null
                if (!sameChat) {
                    lessonChat.clear()
                    saved?.let { chat ->
                        val resume = chat.lessonId == lesson.id && chat.position == at && chat.stepStart <= chat.lines.size
                        lessonChat.addAll(if (resume) chat.lines.take(chat.stepStart) else chat.lines)
                    }
                }
                lessonRun = LessonRun(lang, lesson, steps, at)
                learning = null
                lessonAnswer = null
                recalled = false
                savePlace()
                screen = Screen.Lesson
                busy = Busy.Starting
                try {
                    step("Loading the voice…")
                    loadVoice(lang, voice)
                    if (modelsLoading?.isActive == true) step("Loading the models…")
                    modelsLoaded()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    lessonError = "Something went wrong: ${e.message}"
                    return@launch
                } finally {
                    busy = Busy.Idle
                }
                enterLessonStep()
            }
        }
    }

    /** Back to the Lessons page; the lesson is continued from the page it was left on. */
    fun leaveLesson() {
        viewModelScope.launch {
            stopConversationWork()
            savePlace()
            saveLessonChat()
            lessonRun = null
            learning = null
            lessonTyping = false
            heldBeats.clear()
            lessonHeld = false
            lessonLanguage?.let { lessonsDone = lessonProgress.done(it.code) }
            screen = Screen.Lessons
        }
    }

    /** Remembers the lesson and page on screen for Continue lesson. */
    private fun savePlace() {
        val run = lessonRun ?: return
        if (run.finished) return
        // A page added at the end for a question asked again isn't kept: the lesson goes on from where its own pages are.
        val position = run.position.coerceAtMost(run.steps.count { it !is LessonStep.Recall || !it.again })
        lessonProgress.place = LessonProgress.Place(run.language.code, run.lesson.id, position)
        continueLessonSummary = lessonSummary()
    }

    /** Starts the page on screen: what the tutor says first, and the phrase's sounds or what an exercise plays. */
    private fun enterLessonStep() {
        val run = lessonRun ?: return
        learning = null
        lessonAnswer = null
        recalled = false
        lessonError = null
        heldBeats.clear()
        afterBeats = null
        lessonHeld = false
        lessonReady = false
        stepStart = lessonChat.size
        val tour = run.lesson.tour
        when (val page = run.step) {
            LessonStep.Opening -> launchAction(Busy.Preparing) {
                tell(listOf(listOf(LessonLine.Start(run.lesson.title)) + openingLines(run)))
            }
            is LessonStep.Learn -> {
                val item = page.item
                val personal = item.personal
                if (personal != null) {
                    learning = Learning(item, item.forms, LearnStage.Yours)
                    launchAction(Busy.Preparing) {
                        tell(listOf(listOf(
                            LessonLine.Yours(
                                personal,
                                LessonLine.Yours.how(own.englishName, run.language.englishName),
                            ),
                        )))
                    }
                } else {
                    learning = Learning(item, item.forms, LearnStage.Whole)
                    val intro = (if (tour) "For example, " else "") + "${quoted(item.meaning)} in ${run.language.englishName} is:"
                    launchAction(Busy.Preparing) { introducePhrase(item, item.forms, intro) }
                }
            }
            is LessonStep.Exercise -> launchAction(Busy.Preparing) {
                val spoken = (page.question as? ChoiceQuestion)?.spoken
                tell(listOf(listOf(LessonLine.Tutor(exercisePrompt(page.question), play = spoken))))
                spoken?.let { sayForms(listOf(it)) }
            }
            is LessonStep.Recall -> launchAction(Busy.Preparing) {
                val prompt = page.prompt.prompt
                // The language is named, so the task isn't taken as English words to say.
                val inLanguage = "in ${run.language.englishName}"
                tell(listOf(
                    when {
                        page.again -> listOf(LessonLine.Tutor("Once more, from memory, $inLanguage. $prompt"))
                        tour -> listOf(
                            LessonLine.Tutor("Lessons end with a question or two, answered from memory $inLanguage. $prompt"),
                            LessonLine.Tip(
                                "Nothing is shown, so say any phrase that does it. A wrong answer shows what you " +
                                    "could say, and it's asked again at the end.",
                            ),
                        )
                        else -> listOf(LessonLine.Tutor("From memory now, $inLanguage. $prompt"))
                    },
                ))
            }
            null -> launchAction(Busy.Preparing) {
                val learned = run.steps.filterIsInstance<LessonStep.Learn>().map { lessonForms(it.item) to it.item.meaning }
                tell(listOf(
                    listOfNotNull(
                        LessonLine.Tutor(
                            if (tour) "That's the tour. Every lesson ends with what you learned, to hear again:"
                            else "That's the lesson done. Here's what you learned:",
                        ),
                        LessonLine.Learned(learned),
                        if (tour) LessonLine.Tip("A topic's lessons follow on in one chat, so you can scroll back to anything you've learned.") else null,
                    ),
                ))
            }
        }
        saveLessonChat()
    }

    /** What the tutor says as a lesson opens: what it teaches, and how it goes. The tour's is its first line. */
    private fun openingLines(run: LessonRun): List<LessonLine> {
        if (run.lesson.tour) return listOf(LessonLine.Tutor("Lessons introduce a new word or phrase, one at a time."))
        val items = run.steps.filterIsInstance<LessonStep.Learn>().map { it.item }
        val exercises = run.steps.count { it is LessonStep.Exercise }
        val recalls = run.steps.count { it is LessonStep.Recall }
        // A phrase taught once for each register has the same meaning twice: each is named by its register.
        val twice = items.groupingBy { it.meaning }.eachCount().filterValues { it > 1 }.keys
        val meanings = items.map { item ->
            quoted(item.meaning) + (item.register?.takeIf { item.meaning in twice }?.let { " (${it.title.lowercase()})" } ?: "")
        }
        val phrases = if (items.size == 1) "one phrase: ${meanings.first()}" else "${items.size} phrases: ${listed(meanings)}"
        // A personal phrase is said first in the learner's own language, then translated, and only then heard.
        val yours = items.filter { it.personal != null }.map { quoted(it.meaning) }
        val yoursFirst = if (yours.isEmpty()) "" else
            " For ${listed(yours)}, you'll first say your own in ${own.englishName}, and we'll translate it."
        val after = listOfNotNull(
            when (exercises) {
                0 -> null
                1 -> "an exercise to practise"
                else -> "$exercises exercises to practise"
            },
            if (recalls == 1) "a question to answer from memory" else "$recalls questions to answer from memory",
        )
        return listOf(
            LessonLine.Tutor(run.lesson.about),
            LessonLine.Tutor("You'll learn $phrases."),
            LessonLine.Tutor(
                "For each one, you'll hear it, then say it, and we'll grade how well you pronounce it.$yoursFirst " +
                    "After that, ${listed(after)}.",
            ),
        )
    }

    /** What the tutor asks for an exercise. */
    private fun exercisePrompt(q: QuizQuestion): String = when (q) {
        is ChoiceQuestion -> when (q.kind) {
            QuizKind.PhraseMeaning -> "Listen. What does it mean?"
            QuizKind.Heard -> "Listen. Which one did you hear?"
            else -> q.shown + (q.hint?.let { " To say ${quoted(it)}." } ?: "")
        }
        is OrderQuestion -> "Put the words in order" + (q.hint?.let { " to say ${quoted(it)}" } ?: "") + "."
        is MatchQuestion -> "Match each one with the one it goes with."
        else -> q.kind.title
    }

    /**
     * Introduces a phrase to learn: [intro], what to know about it (formal or casual, its two forms),
     * and the phrase with its IPA, said as it shows. Then it's made ready to try. The tour holds
     * back its next lines (what happens next, and a tip) until Continue.
     */
    private suspend fun introducePhrase(item: LessonItem, forms: List<String>, intro: String) {
        val run = lessonRun ?: return
        val ipa = withContext(Dispatchers.Default) { forms.map { if ('…' in it) null else wordIpa(run.language, it) } }
        val notes = listOfNotNull(
            when (item.register) {
                Register.Formal -> LessonLine.Tip("Formal: to someone you don't know, or to be polite.")
                Register.Casual -> LessonLine.Tip("Casual: to friends, family and children.")
                null -> null
            },
            LessonMaker.formLabels(forms, item.register)?.let { (first, second) ->
                LessonLine.Tip("Two forms. First: ${first.replaceFirstChar { it.lowercase() }}. Second: ${second.replaceFirstChar { it.lowercase() }}. Either one counts.")
            } ?: if (forms.size > 1) LessonLine.Tip("Two forms: say either one.") else null,
        )
        val first = listOf(LessonLine.Tutor(intro)) + notes + LessonLine.Phrase(forms, ipa, item.register)
        if (run.lesson.tour) {
            tell(
                listOf(
                    first,
                    listOf(
                        LessonLine.Tutor(
                            "Next, we'll have you say ${quoted(forms.first())}, and we'll grade how well you can pronounce it. " +
                                "No worries if you get it wrong: practise as many times as you want.",
                        ),
                        LessonLine.Tip(
                            "Tap the talk button, say it, and tap again to stop; it also stops when you go quiet. " +
                                "To hear it again, tap Normal or Slow, or tap a word to hear just that word. The IPA " +
                                "and “sounds like” under it show how it's said.",
                        ),
                    ),
                ),
            ) { prepareLearning(announce = false) }
        } else {
            tell(listOf(first)) { prepareLearning() }
        }
    }

    /**
     * Works out the phrase's expected sounds, word by word, and makes it ready to say whole, saying
     * so when [announce]d.
     */
    private suspend fun prepareLearning(announce: Boolean = true) {
        val l = learning ?: return
        step("Getting the sounds ready…")
        val words = withContext(Dispatchers.Default) { l.forms.map { expectedSounds(it, wordAudio(it)) } }
        if (learning?.item != l.item) return
        learning = l.copy(words = words, stage = LearnStage.Whole)
        if (announce) say(LessonLine.Tutor("Now you say it, and we'll grade how well you pronounce it."))
    }

    /** Says the phrase being learned: each form, one after the other. */
    private suspend fun sayLessonPhrase() {
        val l = learning ?: return
        step("Reading the phrase…")
        sayForms(l.forms)
    }

    /** Plays [texts] (a phrase in the chat, its forms, or a word the tutor asked for) again. */
    fun hearLesson(texts: List<String>, slow: Boolean = false) {
        if (busy != Busy.Idle) return
        launchAction(Busy.Speaking) { sayForms(texts, slow) }
    }

    /** A tap on the lesson's talk button: what's said depends on the page and where it's up to. */
    fun startLessonTalking() {
        if (busy != Busy.Idle || lessonHeld) return
        val run = lessonRun ?: return
        val talk = when (run.step) {
            is LessonStep.Learn -> when (learning?.stage) {
                LearnStage.Yours -> LessonTalk.Yours
                LearnStage.Whole -> LessonTalk.Whole.takeIf { learning?.words?.isNotEmpty() == true }
                else -> null
            }
            is LessonStep.Recall -> LessonTalk.Recall.takeIf { !recalled }
            else -> null
        } ?: return
        talkFor = TalkFor.Lesson(talk)
        startTalking()
    }

    private suspend fun lessonTry(talk: LessonTalk, audio: Audio) {
        when (talk) {
            LessonTalk.Yours -> makeYours(audio)
            LessonTalk.Whole -> wholeTry(audio)
            LessonTalk.Recall -> recallTry(audio)
        }
        saveLessonChat()
    }

    /**
     * In the lesson's chat, the lines holding the learner's own words a personal phrase was translated
     * from, by their phrase's id: they can be edited for the rest of the lesson ([yoursEditable]),
     * and deleted, as in Repeat word, on the phrase's own page ([yoursDeletable]).
     */
    val yoursLines = mutableStateMapOf<Int, String>()

    /** The line whose words are being translated, and the work translating them, which an edit stops. */
    private var translatingYours by mutableStateOf<Int?>(null)
    private var yoursWork: Job? = null

    /** Whether the line at [index] is the learner's own words for a personal phrase in the lesson under way. */
    fun yoursEditable(index: Int): Boolean =
        index in yoursLines && lessonRun?.finished == false && (busy == Busy.Idle || translatingYours == index)

    /** Whether the line at [index] can be deleted: editable, and on its phrase's own page. */
    fun yoursDeletable(index: Int): Boolean = yoursEditable(index) && learning?.item?.phraseId == yoursLines[index]

    /**
     * Replaces the learner's own words at [index] with [text] and translates them again, stopping a
     * translation under way. On the phrase's own page, what followed goes and the new phrase is
     * taught; later in the lesson, the phrase shown after the words is replaced, and the quiz uses it.
     */
    fun editYours(index: Int, text: String) {
        val said = text.trim()
        val id = yoursLines[index] ?: return
        if (!yoursEditable(index) || said.isEmpty()) return
        viewModelScope.launch {
            yoursWork?.let { work ->
                checkNotNull(tutor).cancelLookup()
                work.cancelAndJoin()
            }
            if (!yoursEditable(index)) return@launch
            val l = learning
            if (l != null && l.item.phraseId == id) {
                while (lessonChat.size > index + 1) lessonChat.removeAt(lessonChat.lastIndex)
                lessonChat[index] = LessonLine.Said(said)
                learning = l.copy(forms = l.item.forms, stage = LearnStage.Yours)
                launchAction(Busy.Thinking) {
                    translateYours(said, index)
                    saveLessonChat()
                }
            } else {
                lessonError = null
                val before = lessonChat[index]
                lessonChat[index] = LessonLine.Said(said)
                launchAction(Busy.Thinking) {
                    val phrase = translatedYours(said, index)
                    val shown = (index + 1 until lessonChat.size).firstOrNull { lessonChat[it] is LessonLine.Phrase }
                    if (phrase.isEmpty() || shown == null) {
                        lessonChat[index] = before
                        lessonError = "We couldn't translate that. Try saying it another way."
                    } else {
                        ownPhrases[id] = phrase
                        val register = (lessonChat[shown] as LessonLine.Phrase).register
                        val ipa = withContext(Dispatchers.Default) { if ('…' in phrase) null else language?.let { wordIpa(it, phrase) } }
                        lessonChat[shown] = LessonLine.Phrase(listOf(phrase), listOf(ipa), register)
                    }
                    saveLessonChat()
                }
            }
        }
    }

    /** Removes the learner's own words at [index] and what followed, to say something else. */
    fun deleteYours(index: Int) {
        val l = learning ?: return
        if (!yoursDeletable(index)) return
        viewModelScope.launch {
            yoursWork?.let { work ->
                checkNotNull(tutor).cancelLookup()
                work.cancelAndJoin()
            }
            while (lessonChat.size > index) lessonChat.removeAt(lessonChat.lastIndex)
            yoursLines.keys.removeAll { it >= index }
            ownPhrases.remove(l.item.phraseId)
            learning = l.copy(forms = l.item.forms, stage = LearnStage.Yours)
            launchAction(Busy.Preparing) { saveLessonChat() }
        }
    }

    /** The learner's own words [said], from the line at [index], translated; the translation can be stopped by an edit. */
    private suspend fun translatedYours(said: String, index: Int): String {
        val lang = language ?: return ""
        step("The tutor is translating…")
        translatingYours = index
        yoursWork = currentCoroutineContext().job
        return try {
            Tutor.parseSay(checkNotNull(tutor).translateForLesson(lang, own, said)).trim()
        } finally {
            translatingYours = null
            yoursWork = null
        }
    }

    /** A personal phrase: what the learner said about themselves, translated by Gemma, becomes the phrase to learn. */
    private suspend fun makeYours(audio: Audio) {
        step(heardStep(fastReply))
        val said = heardSaying(audio, own, lessonChat, correct = !fastReply) { LessonLine.Said(it) }
        if (said.isEmpty()) {
            say(LessonLine.Tutor("Nothing was heard. Try again."))
            return
        }
        val index = lessonChat.lastIndex
        learning?.let { yoursLines[index] = it.item.phraseId }
        translateYours(said, index)
    }

    /** Translates the learner's own words [said], from the line at [index], for a personal phrase, which becomes the phrase to learn. */
    private suspend fun translateYours(said: String, index: Int) {
        val l = learning ?: return
        val lang = language ?: return
        busy = Busy.Thinking
        val phrase = translatedYours(said, index)
        if (phrase.isEmpty()) {
            say(LessonLine.Tutor("We couldn't translate that. Try saying it another way."))
            return
        }
        ownPhrases[l.item.phraseId] = phrase
        learning = l.copy(forms = listOf(phrase), stage = LearnStage.Whole)
        introducePhrase(l.item, listOf(phrase), "In ${lang.englishName}, that's:")
    }

    /** Moves on from the phrase without getting it right (offered after [SKIP_AFTER_FAILS] failed tries). */
    fun skipLessonPhrase() {
        val l = learning ?: return
        if (busy != Busy.Idle) return
        learning = l.copy(stage = LearnStage.Learned)
        launchAction(Busy.Preparing) {
            say(LessonLine.Tutor("Let's move on. You can come back to it any time."))
            saveLessonChat()
        }
    }

    /** Grades what was heard against [phrase]: by words and sounds, then as it sounds (see [grade]). */
    private fun checkHeard(phrase: String, refWords: List<RefWord>, transcript: String, sounds: List<String>, transcriptSounds: Lazy<List<String>>): AttemptResult {
        val result = Matching.check(phrase, transcript, refWords, sounds)
        if (result.passed || transcript.isBlank()) return result
        return Matching.check(phrase, transcript, refWords, sounds, transcriptSounds.value)
    }

    /** What a try sounded like, for its card: each word's sounds as heard. */
    private fun heardText(result: AttemptResult) = result.words.map { it.heard }.filter { it.isNotEmpty() }.joinToString(" ")

    /** A try at the whole phrase: graded against each form, and right if it's right for either. */
    private suspend fun wholeTry(audio: Audio) {
        val l = learning ?: return
        val tour = lessonRun?.lesson?.tour == true
        step("Checking how you said it…")
        val (transcript, sounds) = hear(audio)
        val graded = withContext(Dispatchers.Default) {
            val transcriptSounds = lazy { soundsOf(transcript) }
            l.forms.zip(l.words).map { (form, words) -> form to checkHeard(form, words, transcript, sounds, transcriptSounds) }
        }
        withContext(Dispatchers.Default) { zipa?.releaseIfGrown() }
        val (form, result) = graded.firstOrNull { it.second.passed } ?: graded.maxByOrNull { it.second.soundScore } ?: return
        lessonChat += LessonLine.Tried(ChatItem.Attempt(transcript, heardText(result), result, form))
        if (result.passed) {
            learning = l.copy(stage = LearnStage.Learned)
            if (tour) {
                say(LessonLine.Tutor("Well done! That's how each new phrase goes."))
            }
        } else {
            learning = l.copy(fails = l.fails + 1)
            say(LessonLine.Tutor("No worries: practise as many times as you want.", play = form))
            if (tour && l.fails == 0) {
                say(
                    LessonLine.Tip(
                        "Words in green were heard right; words in red weren't. After ${SKIP_AFTER_FAILS} tries " +
                            "you can skip the phrase, or keep trying as long as you like.",
                    ),
                )
            }
            sayLessonPhrase()
        }
    }

    /**
     * A quiz answer: graded against each taught phrase as a try at a phrase is, and right if it's
     * right for any; else graded against the taught phrase closest in writing, if one is close; else
     * Gemma judges whether it does the task, and if it does, it's graded against what was heard.
     * Not right: a phrase that would have done it is shown and said, and it's asked again at the
     * end of the lesson (once).
     */
    private suspend fun recallTry(audio: Audio) {
        val run = lessonRun ?: return
        val recall = run.step as? LessonStep.Recall ?: return
        val lang = run.language
        step("Checking your answer…")
        val (transcript, sounds) = hear(audio)
        if (transcript.isBlank()) {
            say(LessonLine.Tutor("Nothing was heard. Try again."))
            return
        }
        val answers = recall.answers + recall.prompt.answers.mapNotNull { ownPhrases[it] }
        // Graded against each taught answer as a try at a phrase is (Omnilingual's words, ZIPA's sounds,
        // the sound-alike check), so a word Omnilingual misspells still counts when it sounded right.
        val transcriptSounds = lazy { soundsOf(transcript) }
        val graded = withContext(Dispatchers.Default) {
            answers.filter { '…' !in it }.distinct().map { a -> a to checkHeard(a, expectedSounds(a, wordAudio(a)), transcript, sounds, transcriptSounds) }
        }
        val passed = graded.firstOrNull { it.second.passed }
        // Else the taught answer closest in writing, if one is close; else Gemma judges whether it does the task.
        val taught = passed?.first ?: LessonMaker.closest(transcript, answers)
        // What was said as Gemma corrects the speech recognizer's transcript, for an answer shown as
        // said rather than as a taught phrase; with Fast reply, the speech recognizer's transcript.
        var heardByGemma: String? = null
        suspend fun gemmaHeard(): String =
            if (fastReply) transcript else heardByGemma ?: checkNotNull(tutor).transcribe(audio, transcript, lang).also { heardByGemma = it }
        val phrase = taught ?: run {
            step("The tutor is checking your answer…")
            if (LessonMaker.judged(checkNotNull(tutor).judgeLessonAnswer(lang, own, recall.prompt.prompt, transcript))) gemmaHeard().ifBlank { null } else null
        }
        val result = phrase?.let { p ->
            withContext(Dispatchers.Default) {
                (graded.firstOrNull { it.first == p }?.second
                    ?: checkHeard(p, expectedSounds(p, wordAudio(p)), transcript, sounds, transcriptSounds)).also { zipa?.releaseIfGrown() }
            }
        }
        // Shown as a try at a phrase is, never as the speech recognizer's raw text: when nothing was
        // matched, graded against the taught answer that came closest in sound.
        val shownTry = if (phrase != null && result != null) phrase to result else graded.maxByOrNull { it.second.soundScore }
        if (shownTry != null) {
            lessonChat += LessonLine.Tried(ChatItem.Attempt(transcript, heardText(shownTry.second), shownTry.second, shownTry.first))
        } else {
            // The speech recognizer's transcript at once, then as Gemma corrects it.
            lessonChat += LessonLine.Said(transcript)
            val shown = lessonChat.lastIndex
            lessonChat[shown] = LessonLine.Said(gemmaHeard().ifBlank { transcript })
        }
        val right = result?.passed == true
        recalled = true
        if (right) {
            say(LessonLine.Tutor("Right."))
        } else {
            if (!recall.again) lessonRun = run.copy(steps = run.steps + recall.copy(again = true))
            val first = (recall.answers + recall.prompt.answers.mapNotNull { ownPhrases[it] }).firstOrNull { '…' !in it }
            val again = if (recall.again) "" else " We'll come back to it at the end."
            say(LessonLine.Tutor((first?.let { "Not quite. You could say ${quoted(it)}." } ?: "Not quite.") + again, play = first))
            first?.let { sayForms(listOf(it)) }
        }
    }

    /** Answers the exercise on screen, as the learner's reply in the chat; it can't be answered again. */
    fun answerLesson(answer: QuizAnswer) {
        val q = (lessonRun?.step as? LessonStep.Exercise)?.question ?: return
        if (lessonAnswer != null) return
        lessonAnswer = answer
        lessonChat += LessonLine.Said(
            when {
                q is ChoiceQuestion && answer is QuizAnswer.Chosen -> q.options[answer.option]
                q is OrderQuestion && answer is QuizAnswer.Ordered -> answer.order.joinToString(" ") { q.words[it] }
                q is MatchQuestion -> q.words.indices.joinToString("\n") { "${q.words[it]} = ${q.meanings[it]}" }
                else -> ""
            },
        )
        val verdict = when {
            isRight(q, answer) -> "Right."
            q is ChoiceQuestion -> "Not quite. It's ${quoted(q.options[q.answer])}."
            q is OrderQuestion -> "Not quite. It's ${quoted(q.words.joinToString(" "))}."
            else -> "Not quite."
        }
        launchAction(Busy.Preparing) {
            say(LessonLine.Tutor(verdict))
            saveLessonChat()
        }
    }

    /** What [item] is said as: the learner's own version of a personal phrase, once they've made one. */
    fun lessonForms(item: LessonItem): List<String> = ownPhrases[item.phraseId]?.let(::listOf) ?: item.forms

    /** On to the next page; after the last, the lesson is done, and what it taught is shown. */
    fun nextLessonStep() {
        val run = lessonRun ?: return
        if (busy != Busy.Idle) return
        val next = run.copy(position = run.position + 1)
        lessonRun = next
        if (next.finished) {
            lessonProgress.markDone(run.language.code, run.lesson.id)
            lessonsDone = lessonProgress.done(run.language.code)
            lessonProgress.place = Lessons.next(run.language, run.lesson)?.let { LessonProgress.Place(run.language.code, it.id, 0) }
            continueLessonSummary = lessonSummary()
        } else {
            savePlace()
        }
        enterLessonStep()
    }

    /** From a finished lesson: the next one, in the same chat if it's in the same topic. */
    fun startNextLesson() {
        val run = lessonRun ?: return
        val next = Lessons.next(run.language, run.lesson) ?: return leaveLesson()
        startLesson(run.language, next)
    }

    /** For the screenshot tests: shows [run] with its chat so far, and [learning] and [recalled] as given. */
    @androidx.annotation.VisibleForTesting
    internal fun showLessonForTest(
        run: LessonRun,
        chat: List<LessonLine> = emptyList(),
        learning: Learning? = null,
        recalled: Boolean = false,
        held: Boolean = false,
        /** The line holding the learner's own words for a personal phrase, as if just said. */
        yours: Int? = null,
        /** That phrase's id, if it isn't the one being learned. */
        yoursPhrase: String? = learning?.item?.phraseId,
    ) {
        yoursLines.clear()
        if (yours != null && yoursPhrase != null) yoursLines[yours] = yoursPhrase
        language = run.language
        lessonRun = run
        lessonChat.clear()
        lessonChat.addAll(chat)
        this.learning = learning
        this.recalled = recalled
        lessonAnswer = null
        lessonHeld = held
        lessonReady = !held
        screen = Screen.Lesson
    }

    /** For the tests: the tutor's "…" while [line] is null; else the "…" goes and [line] is added, as a lesson's lines are. */
    @androidx.annotation.VisibleForTesting
    internal fun tellLessonForTest(line: LessonLine?) {
        if (line == null) {
            lessonTyping = true
        } else {
            lessonTyping = false
            lessonChat += line
        }
    }

    /** For the screenshot tests: the Lessons page in [lang]. */
    @androidx.annotation.VisibleForTesting
    internal fun showLessonsForTest(lang: Language, done: Set<String>) {
        lessonLanguage = lang
        lessonsDone = done
        screen = Screen.Lessons
    }

    // Startup comes last, after every field: viewModelScope runs coroutines straight away, so
    // anything started here during construction must not find a field still uninitialized.
    init {
        // Whenever the app becomes idle: resume background lookups, and save the conversation so
        // it can be continued later.
        viewModelScope.launch {
            snapshotFlow { busy }.collect {
                if (it == Busy.Idle) {
                    // A turn finished while the learner was away: nothing more to keep alive.
                    KeepWorkingService.stop(getApplication())
                    startBackground()
                    saveConversation()
                }
            }
        }
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { store.deleteUnused() }
            }
            refreshVoicesOnPhone()
            // Set up before E2B was removed: setup downloads E4B, for the languages already on the phone.
            if (screen == Screen.Setup && setupLanguages.isEmpty()) {
                setupLanguages = LANGUAGES.filter { it.code in voicesOnPhone }.take(SETUP_LANGUAGES)
            }
        }
        // A ZIPA model from before the switch to noisy student is deleted, so setup downloads the new one.
        runCatching { store.dropOldZipa() }
        crashReport = diagnostics.takeCrashReport()
        when {
            !enoughMemory() -> screen = Screen.TooLittleMemory
            crashReport != null -> screen = Screen.Crashed
            store.coreReady() -> loadModels()
            else -> screen = Screen.Setup
        }
    }

    override fun onCleared() {
        dictionary?.close()
        tutor?.close()
        stt?.release()
        zipa?.release()
        tts?.release()
    }
}
