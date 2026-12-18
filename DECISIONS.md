# Decisions

The decisions made about Pedant, grouped by area. Ideas not yet built are in [ROADMAP.md](ROADMAP.md).

## The app

- **Free.** No ads and no paid features. At most a voluntary "buy me a coffee" link that unlocks nothing.
- **Offline.** The models run on the phone.
- **Android only.** iOS feasibility is a roadmap item.
- **Open source.** GPL-3.0-or-later. espeak-ng is kept, which requires the app to be open source.
- **Gamified, with no monetization.** The app was first left without gamification, deliberately and for a time, so the
  learning came first. Streaks, milestones, tracking the phrases said and whether each word in them was
  right over time, and a test to pass a band are now open. See Progress; the rest is being worked out.
- **Technically correct.** What the app shows (sounds, meanings, rules) should be correct, since it's called Pedant.
- **Partly deterministic.** Not 100% LLM-based: grading, sounds and dictionary lookups don't depend on Gemma.

## Models

- **Language model:** Gemma 4, run with LiteRT-LM on the CPU. The GPU option was removed: on the test phone the CPU was faster and more responsive.
  - **E4B** is the only model. E2B was removed: its translations were poor in spot checks. Setup no longer offers a choice, and Settings has no model section.
  - E2B's files are deleted on startup. A phone set up with E2B goes back to setup, with its languages already chosen, to download E4B.
- **Phone memory:** at least 8 GB. On a phone with less, the app shows only a page saying so, before any download. Android reports less than the size on the box, since the system keeps some for itself, so the check is at 7 GB. A phone whose memory can't be read isn't turned away. Only 8 GB has been tested, on the test phone.
- **Speech recognition:** Meta Omnilingual ASR CTC 300M, for the words.
  - Whisper was rejected because it corrects grammar.
  - Vosk was rejected because it snaps to the closest word it knows ("mead").
- **Pronunciation:** ZIPA (Zipa-Cr-large with noisy-student training, `zipa-large-crctc-ns-800k`), for the sounds. It's used together with Omnilingual: one hears words, the other hears sounds. The noisy-student version replaced the plain one (`zipa-large-crctc-500k`): it let fewer wrong phrases pass on native speech and separated learners' mispronounced words better. Its license, CC BY-NC-SA 4.0, allows Pedant's free, non-commercial use; the app uses the authors' file unchanged. A phone with the earlier model deletes it and downloads this one.
- **ZIPA's and Omnilingual's scores** (built, not yet used for grading): both models are also run directly, for their log probability of every symbol in every frame, which sherpa-onnx doesn't return and goodness of pronunciation needs. They run on the ONNX Runtime sherpa-onnx brings, through a small piece of the app's native code (ort.c) that calls its C API, so the app holds one copy of ONNX Runtime. ONNX Runtime's own Android package was tried and can't share that copy: each library asks for its own exact version of ONNX Runtime's functions (1.28.0 against sherpa-onnx's 1.28.2), and Android holds them to it. The tests on a computer use ONNX Runtime's JVM package instead. ZIPA's audio features are a Kotlin port of sherpa-onnx's (kaldi-native-fbank's filterbank with KISS FFT, and Kaldi's resampler), checked against kaldi-native-fbank (tools/fbank_fixture.py, FbankTest). How often the two builds hear differently is in docs/research/stt.md ("The same models on different machines"). Grading stays on sherpa-onnx until the Scores test shows on the phone that both hear the same.
- **Voice:** Piper, chosen over MMS-TTS (clearer, though more robotic) and over Android's own text-to-speech.
  - One voice per language.
  - Ukrainian uses tetiana; lada was removed and is deleted on startup if present.
- **Phonemes:** espeak-ng, compiled into the app, for the expected sounds shown.
- **Downloads:** the models are downloaded on first run from Hugging Face, not bundled in the APK. The exception is Silero VAD (under 1 MB), which tells when the learner has stopped talking.
- **Memory:**
  - The speech recognizer loads only while the learner talks: for a try it grades, and for what's only shown (Free talk, the learner's own line, a personal phrase), whose transcript Gemma corrects. Not for a word tried in the practice window, which only ZIPA hears. It's given back once it has heard the learner, before Gemma corrects its transcript.
  - Gemma's audio input is on, for hearing the learner's recordings. Its memory and time on the phone haven't been measured; on a computer, Gemma took a median 9.1 s to write down a FLEURS sentence, against 1.8 s for the speech recognizer, and a median 5.8 s to correct the speech recognizer's transcript of a French FLEURS sentence.
  - ONNX Runtime's memory pool is off for the speech recognizer, ZIPA and Piper. With it on, Piper and ZIPA held 859 MB after a little use, against 453 MB with it off, and Piper's grew by about 160 MB at each of its first runs; none was slower without it.
  - When a model or a Gemma conversation is given back, the memory it freed is given back to the phone straight away. The memory allocator otherwise keeps it for a while: the speech recognizer's 358 MB took 5–10 s to reach the phone, while Gemma was already translating.
  - ZIPA is released after long audio, and isn't loaded in Free talk or Text only, which don't grade sounds (something there that needs it, such as the quiz, loads it then).
  - ZIPA isn't loaded for the learner's own line, which isn't graded: the tap loads only the speech recognizer, and ZIPA loads once Gemma has written the translation, while Piper reads the phrase. In the parts test that made the translation 0.6–1.1 s faster (the tap pushed 6–20 MB of Gemma's model out instead of 326–556 MB), and the speech recognizer was ready after 1.1–1.2 s instead of 1.9–2.3 s; with a 3.8 s phrase, the expected sounds were still ready before Piper finished reading it. Taps for a try load both.
  - ZIPA is given back while Gemma replies, and loaded again at the next tap, alongside the speech recognizer, while the learner speaks. In the parts test, with ZIPA kept loaded, loading it pushed 713 MB of Gemma's model out, and a three-sentence reply was written by 7.6 s and translated by 15.4 s; with ZIPA given back, by 5.5 s and 11.5 s. At the tap the speech recognizer is then ready after 1.7 s instead of 1.1 s, and ZIPA after 2.3 s.
  - Gemma keeps no spare copy of the conversation: it used to keep the conversation's start, so starting the same choices again was faster.
  - Gemma doesn't write a throwaway word before the first translation, to read in the part of its model used for writing. In the parts test that moved the read earlier, but the phone pushed about 300 MB of the app's working memory to swap to make room, and the translations after it were slower.
  - Gemma keeps the reply translation's instructions read too, in every mode, and copies them for each reply's translation: in the parts test that saved about 1 s per reply and next to no memory, since a reply translation set up fresh left as much behind until Gemma's next step.
  - Gemma keeps the translation instructions read, once, and copies them for each translation, so it doesn't read them (and their examples) again each time. It reads them as the conversation opens, while the opening plays, not while the learner talks, when the speech recognizer needs the phone. Not in Free talk, which doesn't translate.
  - Gemma's working memory stays at 2,048 tokens. Tested with each language's fullest conversation (the instructions and the 2,500 characters of history the app keeps): it takes 1,100–1,640 tokens before Gemma's reply (Czech the most), so 1,536 fails Czech and 1,024 fails every language, and 1,536 would save only about 45 MB. Where a conversation fits, the replies are identical at any limit.
- **From the learner's English to their try:**
  - A tap on the talk button never waits for a lookup in the background: the lookup stops, and its Gemma conversation is set up or closed apart from the tap.
  - Gemma's one-off conversations (lookups, translations, the translation instructions) are set up and closed one at a time, in order, so a new one waits for the last to close and two are never in memory at once.
  - The translation is said a sentence at a time, each as soon as Gemma has written it, as Gemma's replies are.
  - Gemma's text is redrawn four times a second as it writes, not at every word: redrawing used the processor Gemma writes with.
- **Rejected:** Gemini Nano. It can't be tested without a supported phone or measured in CI.
- **In the evals:**
  - Qwen3.5-4B and Ministral 3 3B were removed.
  - Tiny Aya Global was added, run on llama.cpp. It isn't adopted unless it's significantly better than Gemma.
- **Run a model on your own computer:** on the roadmap as something to explore.

## Languages

- **25 languages.** The list started at 28: languages well supported by Gemma, Omnilingual, ZIPA and Piper together.
  - **Arabic removed:** it's written without most vowels, so its expected sounds are guesses.
  - **Mandarin and Vietnamese removed:** the app doesn't hear tones. Bringing them back is on the roadmap.
  - **Slovak, Slovenian, Hungarian and Romanian disabled, and Czech at Independent:** as languages to learn, after the band evals showed Gemma writes them with errors in nearly every reply. All five, Czech included, are disabled as own languages too, since Gemma would write the translations and notes in them; someone who had chosen one goes back to English. They stay in the app's data, so a saved conversation in one can be continued, but their shipped openings are removed. Bringing them back is on the roadmap.
- **Serbian:** written in Latin script, and named "Srpski".
- **Learner's own language:** chosen in Settings on the home page. English is the default.
  - Dictionary meanings stay in English for now.
  - The English-style "sounds like" respelling is hidden for other own languages.
- **Dialects (such as Québécois French):** not on the roadmap for now.

## Conversations

- **Opening:** Gemma opens the conversation.
- **The loop:**
  1. The learner says or types what they want to say in their own language.
  2. Gemma translates it, and the app shows "Say: …".
  3. The learner repeats it until it's right.
  4. The tutor replies.
- **Modes:**
  - **Named for the help they give,** from the most to none: Repeat word, Repeat phrase, Free talk and Text only (Repeat word and Repeat phrase were Beginner and Intermediate). Chosen from a dropdown, in New conversation and the conversation's settings.
  - **Repeat word:** once the phrase is translated, the conversation waits on Start learning, in the talk button's place, so what was said can be edited first; the footer's hint line is empty meanwhile. The first time in a conversation, a tip below the phrase reads "Remember, you can edit the phrase above before moving on"; it goes once Start learning is tapped or the line is edited or deleted. Then word by word, on a full-screen page with the phrase at the top, each word's IPA, its "sounds like" respelling and its meaning. Skip is offered after 2 failed tries at a word. Then the whole phrase.
  - **Repeat phrase:** the whole phrase straight away.
  - **Free talk:** the learner says what they want in the language. What Gemma heard is shown, its words tappable, and goes straight to the tutor, who replies. Nothing is repeated or graded, there's no text box, and the quiz isn't made from it.
    - The speech recognizer's transcript, corrected by Gemma hearing the recording (see What the learner said, below).
    - **The learner's last line can be edited** from its three-dot menu (Edit), in Free talk and Text only, for when Gemma heard it wrong: what's typed replaces it as it is, without translating, and the tutor's reply to it is thrown away and written again. A long turn is recorded and heard whole; cutting it at pauses is on the roadmap, for if long turns fail.
    - **Words from the learner's own language** are welcome, as the CEFR counts them (see docs/research/bands.md): Gemma is told the learner is a speaker of their own language (from Settings) learning the language, and to write each word in the language it was said in. Tested with Piper's French and English voices on 8 mixed sentences: Gemma wrote all 8 as said ("Je cherche la train station"), once told to write a question down rather than answer it (without that line it answered "Comment dit-on lawnmower en français ?" with "lawn mower"); the speech recognizer garbled the English in all 8. Not yet tested on real learners' speech, nor whether Gemma replies to such words well.
- **What the learner said, as shown, is the speech recognizer's transcript corrected by Gemma,** wherever it's shown as text: in Free talk, the learner's own line, a personal phrase, and a lesson answer shown as said (one that matched nothing taught, or that Gemma accepted). Gemma hears the recording in a one-off conversation, with the speech recognizer's transcript, and is told to correct its spelling without changing, adding or removing words. When the speech recognizer heard nothing, nothing was heard. The speech recognizer's transcript is shown as soon as it's written, and replaced by Gemma's correction when that's done; if Gemma writes nothing, the speech recognizer's transcript stays. The line can't be edited until it has been corrected. With Fast reply on (one setting, in Settings, the conversation settings and the new conversation form; off unless turned on), conversations and lessons skip Gemma's correction: the speech recognizer's transcript is what the learner said, and the tutor replies to it.
  - **Tested on a computer** against Gemma writing the transcript on its own, and three ways of giving Gemma both transcripts (the speech recognizer's as a hint while it writes its own; both side by side, unnamed; both, leaning towards the speech recognizer's). Word error rates, the share of words wrong:
    - 100 French FLEURS sentences, read with Free talk's instructions for an English speaker learning French: the speech recognizer 20.2%, Gemma on its own 7.4%, the hint 7.5%, side by side 8.1%, leaning 8.7%, **correcting 5.7%**.
    - The 8 mixed sentences above and 2 in French only, from Piper's voices: the speech recognizer 32.1%, Gemma on its own 8.3%, side by side 17.9%, leaning 15.5%, **correcting 3.6%**. Given both transcripts, Gemma often copied the speech recognizer's misspellings ("cop of ti", "lanmor"); correcting, it wrote them as said.
    - Correcting still changes words now and then: "est" to "is" in "Mon frère est really into le football", and "vous en rendez compte" to "vous en avez conscience".
  - **A line of the learner's that can be edited** is labelled "What the tutor heard", with an ⓘ at its top left. The ⓘ opens a small window: "While we strive for accuracy, no speech-to-text model is perfect. If you were misheard feel free to edit your reply." In Text only, where nothing is heard, a typed line has no label and no ⓘ: it's plainly the learner's. Once a line can no longer be edited, it's labelled as before ("You said in …", "You wrote in …", "You").
  - **Text only:** Free talk typed. The learner types in the language and the tutor replies in writing. The voice isn't downloaded or loaded (one left loaded is given back), and neither the speech recognizer nor ZIPA is loaded. Nothing is said: replies and tapped words aren't played, and the word lookup has no Hear it buttons. A word with no IPA from the dictionary or espeak-ng goes without one, rather than ZIPA's.
    - **Switching modes in a conversation:** a phrase under way when Text only is chosen is skipped, as Skip does; one saved under way is skipped when the conversation is continued in Text only. Switching out of Text only loads the voice once the app is idle.
    - **The quiz:** a quiz started in Text only has no "What did you hear?" or "Say it from memory" questions and goes without the voice. As in Free talk, a Text only conversation gives the quiz no phrases.
  - **Conversation-only mode:** removed.
- **Skip:** offered after 2 failed tries at a phrase.
- **Failed tries:** only the latest one is kept in the conversation.
- **Practice window (tapping a try):**
  - Retry the whole phrase, or practise single words.
  - Tries there are graded only; the tutor doesn't reply.
  - A better whole-phrase score replaces the one in the conversation.
  - Getting a failed phrase right there closes the window and marks the phrase as right.
  - Only the latest try keeps its recording.
- **Formal / Casual:** a per-conversation setting, in the conversation settings (the gear). Casual has its own opening.
  - Only for a language with a formal "you" in use (16 of the 21 learned, e.g. French tu and vous). English, Swedish, Danish, Norwegian and Swahili have none in use, so the choice isn't shown for them, and they're held in the formal register (languages.json's formal).
- **Gendered languages:** languages.json's gendered marks a language where what speakers say about themselves takes their gender (gender agreement with the speaker: French "enchanté" / "enchantée"): French, Spanish, Portuguese, Italian, Greek, Polish, Russian, Ukrainian, Czech, Serbian and Hindi (and Romanian, Slovak and Slovenian, disabled for now). The lessons use it: a phrase with a form for each gender has both, in these languages only. Grammatical gender of nouns (German has it, with no agreement with the speaker) would be a separate flag if something needs it.
- **How the phrase is given:** voice and text, voice only, or text only (never neither), set in the conversation settings.
- **Scenarios:** each band's own (see Levels and scenarios), or No Scenario.
  - The chosen scenario's card is above the conversation: labelled "Scenario" (like the chat's "Tutor"), with its title and the footer's chevron, opening to where it takes place, the situation and what the learner does.
  - Each opens with the same line every time. For English speakers the openings ship with the app (written by Claude); for other own languages Gemma writes one on the phone the first time and it's saved.
  - The five scenarios from before the bands (recommendations, coffee, first date, bus stop, airport) are retired, kept so a conversation saved with one can be continued.
  - Gemma's own limits apply to content; no extra restrictions are added.
- **Gemma's mood:** each new conversation in a scenario gets a mood, drawn at random by the app (not by Gemma) from instructions.json's moods. No Scenario has none. A continued conversation keeps its mood.
  - The mood shows in the conversation's Scenario box when it's opened, as a short label ("Mood: Very sarcastic").
  - The openings stay mood-free: the mood shows from Gemma's first reply. An opening Gemma writes on the phone is written without the mood, then the conversation is read again with it.
  - Moods are written as extremes: tested with Gemma, mild ones ("you're tired; you've had a long day") barely changed its replies.
  - The moods in the app are the ones that showed in most test conversations, at both levels, in a role and in About You. Moods that showed only in a role, or barely, were left out.
  - Moods that make Gemma gloomy, tired enough to wrap up, nitpicky (correcting the learner's French) or flirtatious are kept: these happen in real conversations.
- **Stage directions:** text in brackets in Gemma's reply ("(soupir)", "[Il sourit]") is removed before the reply is shown, spoken or kept in the conversation. Some moods made Gemma write them, and the voice would read them out.
- **Twists at Independent:** each new conversation at Independent gets something that goes wrong ("there are no tow trucks free for four hours"), drawn at random by the app from the scenario's twists in scenarios.json, with no twist as one more outcome. None at Basic.
  - It's part of Gemma's role, and Gemma brings it up when it fits. Tested with Gemma as a note on a set turn: delivered on that turn, but forced in where the conversation hadn't got there (a card declined before any payment).
  - The learner isn't shown it. A continued conversation keeps it. Openings stay twist-free, as with the mood.
- **No "friendly tutor" line:** Gemma's instructions no longer begin "You are a friendly {language} tutor running a speaking drill". Tested with Gemma, the line evened out its tone and moods showed more strongly without it.
- **Gemma's memory:** the main conversation holds only the language being learned. Translations are separate one-off steps, made when needed.
- **Your own line:** while its phrase is being practised, it can be edited or deleted from its three-dot menu (no long press).
- **Tutor's note on expressions:** removed for now, for the memory it used; on the roadmap.
- **Continue:** one saved conversation, replaced when a new one starts. It continues exactly where it was left. If Android closes the app, it opens on the home page, with Continue.

## Quiz

- **Offered:** when New conversation is tapped, the app asks "Quiz on your last conversation?" with Quiz and Skip. It's offered again only after more phrases have been said.
- **Format:** full screen. Leaving it part way and continuing picks it up where it was left.
- **Length:** one question per 2 phrases said, up to 10.
- **Question types:**
  - fill the gap;
  - match the pairs: 5 pairs, each matched pair in a colour of its own;
  - the article, in languages whose articles show gender;
  - what did you hear;
  - what does it mean;
  - what does this word mean: the meaning found (the dictionary's first, or else the one Gemma gave when the word was looked up in its phrase) is used if Gemma judges that it fits the word in the phrase the word came from; the dictionary's first can be another sense ("j'aime", a like, for "J'aime", I like). If it doesn't fit, or none was found, Gemma's own meaning in the phrase is used; a word Gemma gives no meaning for isn't used, and another word from the phrases is tried. The check is scored by tools/eval_meaning_check.py on evals/meaning_check.json;
  - put it in order: the first word is lower-cased, except in German;
  - say it from memory;
  - spot the mistake: Repeat phrase only;
  - said or silent: whether each word's last consonant letter is said, liaisons included ("chers", /ʃɛʁ/, is silent: its r is said, its s isn't), French only.
- **Rejected:** "pick the reply".
- **Word limits:** put it in order and say it from memory use 5 words or fewer at the Basic band and 8 or fewer at Independent.
- **No score at the end.** Each question shows Right or Not quite.

## Grading

- **Graded against one voice.** Each sound is graded against one voice's pronunciation (the
  language's Piper voice), as a clear model to learn from. Grading's leniency by band and prosody are
  on the roadmap.
- **A word passes if:**
  - the speech recognizer heard it; or
  - its sounds are close enough to espeak-ng's expected sounds, or to ZIPA's hearing of Piper (whichever is closer); or
  - the sound-alike check passes: Piper says what was heard, and ZIPA compares it, so "sava" counts as "Ça va".

  Sounds alone can't pass words after the last word the recognizer heard anything for.
- **g and ɡ** count as the same sound.
- **Short words** (1–3 sounds) said on their own forgive one extra sound.
- **Recordings aren't trimmed.** Trimming and trimming with a buffer were evaluated against no trimming, with no difference.
- **Expected sounds come from espeak-ng's reading of the whole phrase,** which includes liaisons.
- **Rejected:** expected sounds from the dictionary (options B and B2), after calibration showed no gain.
- **Calibration:** grading changes are checked on real speech (FLEURS recordings in French, Spanish, German and English).
- **Sounds are compared as they are now:** ZIPA's sounds lined up with the expected sounds, with the
  table of close sounds and the cost for a differing mark. Goodness of pronunciation doesn't replace
  this comparison, panphon's articulatory distances aren't used, and marks aren't dropped.
- **Free talk** (decided, not built):
  - **The expected words come from Gemma's transcript** of the recording, not Omnilingual's.
  - **Words that weren't said are dropped before grading:** words in the transcript that Gemma or the
    recognizer wrote but the learner didn't say. They're found with alignment-free goodness of
    pronunciation, together with each word's frames per sound and the sound comparison.
- **Word stress** (decided, not built): shown as feedback only, for now. A word stressed on the wrong
  syllable is pointed out, but it doesn't fail the word.

## Words and dictionary

- **Tappable words:** every word can be tapped, with a dotted underline.
- **When Gemma explains words:** only for words the dictionary lacks, and only when asked for: a tapped word, then the other words of its sentence the dictionary lacks; and the phrase's words as the word-by-word page or the practice window opens, the word shown first. Nothing is looked up ahead for new sentences.
- **The word bubble:**
  - shows the meaning, the IPA and an English-style "sounds like" respelling;
  - plays the word at normal speed on opening and on switching words;
  - switches words with looping arrows or a sideways swipe;
  - has Normal and Slow; Slow is 40% speed.
- **Dictionaries:** built from English Wiktionary via kaikki.org.
  - **Contents:** cut down to spelling, part of speech, IPA, English meanings and the word a form belongs to.
  - **Distribution:** one per language, downloaded separately from the app, from a GitHub Release.
  - **Rebuilds:** monthly. Each run commits a small manifest (versions and checksums), which keeps the schedule active. The dictionaries themselves aren't committed.
  - **Credit:** CC BY-SA, credited to Wiktionary contributors and Wiktextract.
- **The dictionary is the source of truth for display.**
  - Gemma is the fallback for words the dictionary lacks; its meanings are labelled as generated.
  - espeak-ng's IPA is used where the dictionary has none, labelled as generated.
- **The most common meaning shows first,** using part-of-speech counts from Universal Dependencies treebanks.
- **Every meaning is shown.** The dictionaries keep every meaning Wiktionary lists, and the bubble's scrolling meanings area shows them all, for now in place of Gemma choosing the meaning that fits the sentence.
  - Obsolete, archaic, dated, rare and historical meanings come last, labelled ("(archaic) …").
  - Meanings longer than 160 characters are cut.
- **Splitting words:** a word the dictionary doesn't have is looked up in parts, split at an apostrophe or hyphens. Words with their own entries aren't split.
- **Inflected forms:** added for every language except Finnish.
  - In Russian, Ukrainian, Serbian and Slovenian, Wiktionary's inflection tables mark stress or tone, which normal writing leaves out. Those forms are filed under their plain spelling, so text finds them, and are shown with their marks.
  - Every word under a spelling is shown: a spelling that is a form of two words ("замка", of за́мок and замо́к) shows both.
- **Kept and left out:** definitions aren't removed to tidy entries; phrase-level definitions aren't used.

## Look and feel

- **Palette:** soft pastel, with a mist-blue background, pastel cyan as the main colour, pastel violet as the second and pastel orange for the main action.
- **Mockups:** used for style only. They add no functionality.
- **Logo:** the capital P from Potta One, in white, with an even shadow on all sides, on a vibrant three-way gradient (violet top left, cyan top right, orange at the bottom). The logo is vibrant; the app is pastel.
- **Header:** the app's name, "Pedant", in Potta One over the page's title ("Ready to learn?" on the home page). The logo isn't shown in the app, only as its icon.
- **Home page:** Continue conversation (greyed out when there's none), New conversation and Settings. The Settings button says only "Settings".
  - **Continue conversation's subtitle:** the language and the style ("French · Formal"), without the scenario, whose title is long enough to run onto a second line.
- **New conversation:** the mode's description at the top; below it, the whole page scrolls: Language, Style (only for a language with a formal "you"), Level, Mode, Scenario, then Start. The language comes first because the style and the levels offered follow it (Czech only at Basic).
  - **Dropdowns:** a choice with more than three options is a dropdown, with a search box at the top of its menu. Scenario and Language are.
  - **Language:** chosen, then started with Start, and remembered for the next conversation.
  - **Languages on the phone** (their voice downloaded) are listed first, each with a trash can on
    the right that deletes its voice and dictionary straight away, without asking. They download
    again the next time the language is used.
- **Setup:** the setup page asks first for the languages to learn: at least one and up to three,
  from a searchable list. Their voices and dictionaries download after the models, so the first
  conversation or lesson in them downloads nothing. Other languages' voices and dictionaries
  download on first use. A dictionary that can't be downloaded in setup is left to download on
  first use. The languages chosen aren't preselected anywhere.
- **Loading:** an estimated loading bar. The app opens without a loading screen while the models load behind it. Gemma and ZIPA load side by side.
- **Tips:** in Settings, on by default. Turned off, the tips in conversations and lessons (their tip cards) don't show.
- **Debug mode:** in Settings, off by default. Only with it on does the app record its steps and an event log, and report a crash the next time it opens: recording writes to storage before each step, which slows the app a little.
  - **Profiles:** with debug mode on (Android 15 and later), Settings can record a profile: Android's system trace of the app, with each of the app's steps as a named block and its memory, for up to three minutes. It's shared from the share sheet, to be read with Perfetto. Android limits how often an app may record.
  - The app is profileable, so Android's profilers (such as System Tracing's stack samples) can read its threads' call stacks in the release build.
  - **Drag test:** with debug mode on, Settings opens a put-it-in-order question on a page of its own, with what the app sees drawn over it: an outline where it thinks each word is, dots for the finger (where the last touch event put it), where the app has tracked the finger to, and the dragged word's middle, and the same as numbers. It's for recording a drag that doesn't move a word. The parts test that was there (each model's memory and time) was taken out.
  - **Scores test:** with debug mode on, Settings opens a page that records the learner and hears the recording four times, one model in memory at a time: ZIPA and Omnilingual through sherpa-onnx, as the app grades now, and each run directly with ONNX Runtime for its scores in every frame. It shows what each heard, how many sounds or characters the two ways differ by, how long each took to load and hear, and how much memory each took. It's for checking on the phone that running them directly hears what sherpa-onnx hears before grading uses it.
- **Battery:** a notice asks for unrestricted battery use and opens that setting.
- **Footer:** the conversation footer folds away with a chevron, leaving the talk button.
- **Talk buttons:** a tap starts listening and a second tap stops it, on every talk button (the conversation's, the practice window's, the word-by-word page's and the quiz's).
  - **Busy:** while the app is busy the conversation's talk button is greyed out, with a spinner in place of everything in it. The line above it says exactly what the app is doing, as AI chatbots do ("The tutor is reading…", "The tutor is translating…", "Reading the phrase…", "Getting the sounds ready…", "The tutor is replying…", "Finishing a lookup…"), and counts the seconds once a step has taken 3 s. Opening a conversation, it says each step too: "Loading the voice…", "Loading the tutor…", "The tutor is reading the conversation…", "Reading the opening…", "The tutor is reading how to translate…". The other screens' talk buttons are different and are left as they are.
  - **Getting ready:** a spinner shows from the tap until the microphone is recording, then the button says "Tap to stop". There's no beep: it was removed after English speech came out in Arabic letters, suspected to be the beep ending up in the recording.
  - **Stopping on its own:** 1.25 seconds after the learner stops speaking, counted from when Silero VAD last heard speech (it waits 0.25 seconds of silence itself before deciding speech is over, so 1.5 seconds in all); or after 5 seconds if no speech has been heard since the microphone started. Silero VAD tells speech from silence.

## Levels and scenarios

- **One scale for every language: the CEFR.** Pedant's levels are modelled on the CEFR's bands, the
  same for every language. They structure the conversations and give the app guidance and goals at
  each band.
- **Two bands: Basic (A1–A2) and Independent (B1–B2).** The Proficient band (C1–C2) is on the
  roadmap only: a learner at that level can talk with a general assistant such as Claude directly,
  and it would need models other than the phone's.
  - The CEFR was written to be language-neutral and is used for non-European languages too (Turkey's TYS, Indonesia's BIPA framework, Russia's TORFL mapping).
- **Choosing the band:** first in New conversation ("Level"), remembered for the next one, and saved with the conversation. Nothing places the learner in a band or tracks progress through them.
- **Gemma at each band** (instructions.json's bands):
  - **Basic:** short sentences of common everyday words and set phrases, mostly the present tense, simple linking, everyday topics, one question at a time. It helps: asked to repeat, it says it again more slowly and simply; after a mistake, it answers what was meant. One or two short sentences a reply.
  - **Independent:** connected sentences and some complex ones, familiar topics and now and then something less routine, asking for opinions and reasons and giving its own. It rephrases briefly when the learner is lost. Two to four sentences a reply.
  - **Names:** where a scene needs one, Gemma makes up a plausible name, never a placeholder.
  - **Tested** in French, in a session: two conversations per band with E4B, judged against the band descriptors in docs/research/bands.md.
  - **Tested in every language** (the band and scenario evals, Claude's, not Gemma's): 50 conversations with E4B, one per band per language, each in a scenario. Gemma held both bands and the scenarios everywhere; it kept the register in 44 of 50, repeated more simply when asked in 5 of 8, and wrote Slovak, Slovenian, Hungarian, Romanian and (at Independent) Czech with errors in nearly every reply. See evals/bands/judgments.md.
- **Translations follow the band:** the learner's lines are translated into what they can say at it, keeping the whole meaning.
  - **How:** each band's instructions say how to translate at it, with five examples shown in English, the same for every language.
  - **Tested in French** (the 20 eval sentences, judged by Claude in a session): at Basic, 16 of 20 translations were at the level with the examples, against 9 without. But a detail was lost in 12 of 20, against 5 without, even though the instructions say not to leave anything out.
  - **French examples** did no better than the English ones. Telling Gemma to say it "as simply as you would explain it to a child, but as an adult speaking to adults" added little, with or without the examples.
- **Gemma isn't the judge of translations at a band.** Gemma E4B judged the same French translations as Claude, against the same criteria from the CEFR descriptors, with and without examples of judgments. It missed most of the meaning lost and the unnatural French that Claude found, marked Basic translations down for what A1–A2 allows (the passé composé), and sometimes judged the English instead of the French.
- **Openings:** the shipped openings are written for each band, by Claude (see the scenarios below).
- **One set of task shapes per band, for every language.** The conversation tasks for each band come
  from the oral exams' shapes, generalised once and applied to every language, not taken from each
  language's own exam. Only the setting of each scene differs by language. See
  [docs/research/bands.md](docs/research/bands.md).
- **Each band's scenarios are the exams' scenarios.** A fixed list for each band, of the situations
  the oral exams use at its levels (A1–A2 for Basic, B1–B2 for Independent), from the research. The
  exams are only the source: nothing is tested or graded. A scenario at a level both bands cover is
  in both lists. The lists are still to be reviewed.
- **Choosing a scenario:** a dropdown of No Scenario, Random, 2 Card, then each of the band's
  scenarios by name. Random picks one; 2 Card draws two as cards and the learner picks one. The app's
  random numbers draw them, never Gemma: Gemma picking "at random" isn't random.
- **No scenes from Gemma or the learner.** "Gemma asks for the scene" and "your own scenarios" are
  dropped: the fixed scenarios replace them.
- **Written by Claude, ahead:** each scenario's situation, Gemma's role and the card's prompts, and
  its setting for each language (where the language is spoken), are written by Claude in a session,
  not generated by Gemma. So are the scenarios' openings, for each band, register and language.

## Pre-A1 lessons

Decided in discussion, for "Investigate LLM and/or non-LLM backed guided lessons for pre-A1" on the
roadmap. Research: docs/research/bands.md, Pre-A1.

- **Beside conversations, not a level of them:** the home page has, in order, Continue
  conversation, New conversation, Continue lesson and Lessons (then Settings); conversations and their
  levels are unchanged.
- **Exercises shaped like the courses':** listen and choose the meaning, match questions with answers,
  complete an exchange, put words in order, hear and pick, formal or informal. The shapes are borrowed;
  the content is written for Pedant.
- **Lessons, grouped into topics,** introducing things in the order courses do. Fifteen topics, from
  the research's sources (the classroom ones left out): greeting and taking leave; polite words;
  introducing yourself; how are you; numbers; days and time; buying and asking for things; when you
  don't understand; what is it?; how you feel; finding your way; accepting and refusing; likes and
  free time; family; health and the body.
- **The learner hears a phrase and says it back,** rather than saying it in their own language first.
  The phrases are written ahead for each language, so a lesson needs no Gemma; Gemma isn't ruled out,
  it's used where it's needed.
- **Before each phrase, a short explanation of its words:** what they mean ("Bonsoir means good
  evening"), not rules for when to use them, with a short grammar label where it applies: formal or
  informal, or the speaker's gender.
- **Quizzes are free recall:** a prompt ("Give me a greeting"), answered from memory and graded on
  pronunciation. Any answer that does the task counts, however rare or casual; Gemma judges answers
  that aren't among the phrases taught.
  - **What was said is graded against each phrase taught** as a try at a phrase is (Omnilingual's
    words, ZIPA's sounds and the sound-alike check), and is right if it's right for any of them, so a
    phrase Omnilingual misspells still counts when it sounded right. Only if none passes is it
    matched in writing to the closest phrase taught, and failing that judged by Gemma.
  - **The answer shows as a try at a phrase does** (each word right or wrong, ZIPA's sounds below),
    never as the speech recognizer's raw text: an answer that matched nothing is shown against the
    taught phrase it came closest to in sound, marked wrong.
  - **Prompts never give the English words to say,** so they aren't said in English: a task or a
    situation ("Greet someone", "Someone is leaving. What do you say?"), numbers as digits ("Say the
    number 7"), and the tutor names the language ("From memory now, in French.").
  - **The lesson's chat can't be scrolled** while a question is waiting for its answer, so the phrases
    above can't be looked at; it can again once the question is answered, right or wrong. Lines
    already on screen stay shown. A small padlock at the top of the chat shows while it's locked.
  - **An exercise** (choose, put in order, match the pairs) is locked the same way. An exercise, and
    a question answered from memory, is shown at the top of the screen with the tutor's line asking
    it, so the chat above it, which may hold its answers, is out of sight.
- **Formal and informal** are taught and quizzed only for a language with a formal "you"
  (languages.json's formal). Where the lesson's opening lists a phrase taught in both with the same
  meaning, each is named by its register ("Where are you from?" (casual) and "Where are you from?" (formal)).
- **Personal statements,** about the learners themselves:
  - **Content only they know** (their name, age, where they're from) is translated by Gemma in the
    lesson, from what they say about themselves in their own language, as Repeat word does. As in
    Repeat word, what they said can be edited (translated again) from the three dots on its bubble
    for the rest of the lesson, even while it's being translated (the translation under way stops)
    and after the phrase is practised. On the phrase's own page, an edit removes what followed and
    teaches the new phrase, and what they said can also be deleted (to say something else). Later in
    the lesson, an edit replaces the phrase shown below what they said, and the quiz uses the new
    one. Lines from a lesson already left can't be edited.
  - **Asked on its own card** ("Make it yours"), apart from the tutor's lines and the tips: the
    question or instruction in bold ("Which country are you from?", "Which city do you live in?"),
    then "Say it as a whole sentence in <own language>, and we'll translate it into <language>." The
    model phrase ("I'm from the country of …") isn't shown with it, so it isn't read out as part of
    the answer; "a whole sentence" is so the answer isn't just a name ("Germany"), which would be
    taught as the phrase. The lesson's opening says these phrases are said first in the learner's
    own language.
  - **Fixed phrases with a form for each gender** in a gendered language (languages.json's gendered),
    like "enchanté / enchantée" or "je suis fatigué / fatiguée", are written ahead, the man's form
    first: both forms are shown, each labelled ("The speaker is a man or boy", "The speaker is a woman or girl"),
    with a note that either counts, and whichever the learner says is graded. The app doesn't ask
    their gender.
  - Either form counts, in a lesson or a quiz.
- **No review schedule** to track: the quizzes show what hasn't stuck.
- **Inspired by the research, written fresh:** the topics, their order and the way lessons run come
  from the courses and frameworks researched; ideas like these, and common phrases ("Bonjour", "Je
  m'appelle…"), are free to use. The courses' own material isn't copied: their dialogues, characters,
  exercises, illustrations and recordings. The lessons' phrases, explanations and exchanges are
  written for Pedant, as the scenarios and openings were. Pedant doesn't prepare for or grant any
  certification (DELF, DILF, Cambridge), and doesn't present itself as doing so.
- **As built** (judgement calls made in building it, open to change):
  - **The data:** assets/lessons.json (the English source: 15 topics, 43 lessons, 169 phrases, each
    lesson's quiz prompts and which phrases answer them, and a line on what each lesson teaches;
    before them, Start here, with the tour) and assets/lessons/<code>.json, each learned
    language's phrases, written by Claude. Portuguese is Brazil's (the voice is), Spanish is Spain's,
    Serbian is in Latin script; prices are in the language's own currency, at the same amounts
    (Indonesian and Swahili in thousands, having no cents); Swahili tells the time in Swahili time
    ("saa tisa" for three o'clock). Polish's formal "you" is "pan" or "pani" by who's spoken to, so
    its formal phrases have both forms, shown as a gendered phrase's are, labelled "When addressing a
    man" and "When addressing a woman" (pan and pani are for adults; a child is addressed with "ty").
  - **A phrase said to someone,** in a language with a formal "you", is taught twice: casual, then
    formal, each with its label.
  - **Meanings** are the same phrase in the learner's own language (Settings), from that language's
    phrases; English's if it has none.
  - **A lesson is a chat,** and a topic's lessons are one chat, per language: each lesson starts
    below the last, under its title, and the chat can be scrolled back through. It's saved; a
    lesson left partway goes back over the step it was left on. Its steps, in order:
    - **The opening:** the tutor says what the lesson teaches, the phrases' meanings, and how it
      goes; then Start.
    - **Each phrase:** the tutor gives its meaning, and the phrase shows on a card with its IPA, an
      English-style "sounds like" respelling, Normal and Slow, and its words to tap and hear; it's
      said as it shows. Tips say whether it's formal or casual, and when it has two forms. Then the
      whole phrase, not word by word. Each try is the learner's reply: a graded card for the phrase.
    - **The exercises:** the tutor asks; the exercise shows below to answer; the answer is the
      learner's reply, and the tutor says whether it's right.
    - **The quiz:** the tutor asks; the answer is the learner's reply; a wrong answer gets a phrase
      that would have done it, said, and the question asked again at the end.
    - **The summary:** what was learned, each phrase with its meaning, to hear again.
    - The tutor's lines show one at a time, each after a short "…". A phrase can be skipped after
      two failed tries.
  - **The tutor's help is written in the style of the user's wording for the tour:** plain,
    encouraging, saying what comes next ("No worries if you get it wrong: practise as many times as
    you want."). Tip cards add context.
  - **Phrases that are the same** in a language ("Bonjour." for hello and good morning) are taught
    once in a lesson, with their meanings together ("Hello. / Good morning.").
  - **The tour:** Start here's one lesson, How lessons work, teaches hello, in the user's wording:
    "Lessons introduce a new word or phrase, one at a time." "For example, “Hello” in French is:"
    the phrase, with its IPA and "sounds like", said as it shows. "Next, we'll have you say
    “Bonjour”, and we'll grade how well you can pronounce it. No worries if you get it wrong:
    practise as many times as you want." Each of its lines waits for Continue. Tips cover the talk
    button, Normal and Slow, tapping a word, the IPA, the green and red words, skipping, the quiz
    and the chat. It opens by itself the
    first time Lessons is opened with a language chosen, once: the Lessons page shows for 0.8 s,
    then the tour fades in over 0.7 s. The tour fades in whenever it opens; other changes of
    screen are at once.
  - **The exercises:** hear a phrase and pick its meaning; hear a phrase and pick it out; match
    questions with their answers (or, in a lesson without exchanges, phrases with their meanings);
    put a phrase's words in order; and, with a formal "you", which form to say to a friend. Up to
    four of the first, two each of the second and fourth, one each of the others, mixed so that the
    same kind doesn't come twice in a row unless nothing else is left. Complete
    the exchange isn't built: matching covers the lesson's exchanges. Exercises don't count towards
    a lesson being done.
  - **The quiz:** an answer within 60% of a taught phrase's letters (by edit distance, without accents
    or punctuation) is graded against that phrase; any other answer goes to Gemma, which answers YES
    or NO, and if YES it's graded against what was heard. A question answered wrong shows and plays
    the taught answers, and is asked once more at the end of the lesson. Gemma's judging hasn't been
    evaluated yet.
  - **Personal phrases:** the learner says theirs in their own language; Gemma translates it at Basic.
    Their version is accepted in the lesson's quiz; it isn't kept after the lesson.
  - **Done** is reaching the end of the lesson. Done lessons are ticked on the Lessons page, per
    language. Continue lesson goes back to the page left; after a lesson is done, to the next one.

## Progress

Decided, not yet built. Milestones, the band test, where a word's record is looked up and how lesson
progress is shown are still being worked out.

- **Days practised this week,** Sunday to Saturday, instead of a streak that resets. A day counts
  once a phrase has been tried, in a lesson or a conversation.
- **What's tracked:** each phrase the learner tries in a conversation, with the language, the date
  and whether each of its words was right. Lessons have their own progression and aren't tracked
  this way; the quiz isn't tracked.
- **New words:** a word in a phrase tried in a conversation, right or wrong, for the first time.
- **Improved words:** a word right more often in its last 15 tries than in the 15 before (30 tries
  in all). Only the most improved word is shown.
- **Where it's shown:**
  - a summary of this week on the home page;
  - a modal on the home page, the first time the app is opened each day, when there's something to
    show: days practised this week, the most improved word, and the count of new words this week
    with the 5 most recent.
- **Judging speaking** (for the band test):
  - Gemma checks each answer for concrete things, each a yes or no (such as: answers the question,
    gives a reason, adds detail, links clauses).
  - Gemma is also asked whether the learner is at B1 or above. What counts is the probability Gemma
    gives to answering yes, scored by the engine, not the answer it writes.
  - Gemma gives its answers straight away, with no reason written before them.
  - Each of the learner's answers is judged on its own, not the whole conversation at once.
  - The things Gemma checks count equally.
  - Speech rate is measured alongside Gemma's judgement: the words per second of the recording,
    worked out without Gemma.
  - So are pauses inside sentences, measured from the recording.
  - Novelty across answers (new words in later answers) and the number of grammar corrections
    aren't used to judge the band.
- **The band over time** (with a trained scorer; see ROADMAP.md). For now: this can change if the
  data shows it's the wrong approach.
  - **Each recording is graded,** and the band comes from an average of recent recordings, older
    ones counting less. It's shown as a range, rough from the first few recordings and narrowing as
    more are added. It narrows only as far as the scorer's accuracy allows, so a learner near a band
    line may stay between two bands.
  - **Moving up:** when the bottom of the range clears the band line, not the average, so a lucky
    run of recordings doesn't promote the learner.
  - **No moving down:** once promoted, the band doesn't drop. The score within the band still moves.
  - **Review instead:** when the top of the range falls below the band line, the app suggests
    review, so one bad session or a noisy room doesn't set it off.

## Development

- **Commits:** authored as quentinjayp with the GitHub noreply address (9011291+quentinjayp@users.noreply.github.com), with no Claude co-author or attribution lines.
  - The history was rewritten to remove the personal email.
  - The environment's setup script sets this identity for new sessions.
  - The environment's hook asking for the Anthropic address is ignored.
- **Builds:** GitHub Actions builds the APK and publishes it as a release. https://github.com/quentinjayp/pedant/releases/latest/download/pedant.apk is always the latest.
- **Evals:** translation evals run as non-blocking CI jobs and never mark a run as failed.
  - Each model translates at both bands; the report gives chrF and the words per translation for each.
  - Scored against human reference translations (chrF), with a promptfoo report. Langfuse isn't used.
  - Cross-language evals cover own languages other than English.
- **Quiz tests:** unit tests and screenshots of the quiz screens run as a non-blocking CI job, published on the "screenshots" pre-release. Robolectric's copy of Android is fetched by Gradle and kept in its cache, and Robolectric reads it offline: Robolectric's own download often failed, for the whole runner. The tests are still tried up to three times if Robolectric's download fails; any other failure is reported at once.
- **Working with Claude:**
  - Ask rather than assume, and remind about unanswered questions.
  - Don't start work without a go-ahead, and don't add functionality that wasn't asked for.
  - Discussions don't need multiple-choice prompts.

## Discussed, not decided

- **Branches and releases:** dev and main branches with releases cut from main, or trunk-based with release branches. Semantic version tags, a fixed link to the latest development build, and main as the default branch.
