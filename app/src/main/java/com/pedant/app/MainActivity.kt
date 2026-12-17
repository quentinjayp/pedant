package com.pedant.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onPause() {
        super.onPause()
        // Leaving mid-turn: keep running until the turn is done. This has to start while the app
        // is still on screen; Android doesn't allow it once the app is in the background.
        if (vm.busy != Busy.Idle) KeepWorkingService.start(this)
    }

    override fun onStop() {
        super.onStop()
        vm.appHidden()
    }

    override fun onStart() {
        super.onStart()
        vm.appShown()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is light: dark icons in the status and navigation bars.
        val bars = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        Diagnostics(this).installCrashHandler()
        setContent {
            PedantTheme {
                Surface(Modifier.fillMaxSize(), color = Pastel.Bg, contentColor = Pastel.Ink) {
                    // Keep the screen on during long downloads so they aren't interrupted.
                    val downloading = vm.progress != null
                    LaunchedEffect(downloading) {
                        if (downloading) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    }
                    // The tour of how lessons work fades in; every other change of screen is at once.
                    val fade = vm.screen == Screen.Lesson && vm.lessonRun?.lesson?.tour == true
                    Crossfade(vm.screen, animationSpec = if (fade) tween(TOUR_FADE_MS) else snap(), label = "screen") { screen ->
                        when (screen) {
                            Screen.TooLittleMemory -> TooLittleMemoryScreen()
                            Screen.Setup -> SetupScreen(vm)
                            Screen.Crashed -> CrashScreen(vm)
                            Screen.Home -> HomeScreen(vm)
                            Screen.PickLanguage -> LanguageScreen(vm)
                            // Beginner's word-by-word step is a page of its own, in the conversation's place.
                            Screen.Conversation -> vm.walk?.let { WordWalkScreen(vm, it) } ?: ConversationScreen(vm)
                            Screen.Settings -> SettingsScreen(vm)
                            Screen.Quiz -> vm.quiz?.let { QuizScreen(vm, it) }
                            Screen.Lessons -> LessonsScreen(vm)
                            Screen.Lesson -> vm.lessonRun?.let { LessonScreen(vm, it) }
                            Screen.DragTest -> DragTestScreen(vm)
                            Screen.ScoresTest -> ScoresTestScreen(vm)
                        }
                    }
                    vm.quizOffer?.let { QuizOfferDialog(vm, it) }
                }
            }
        }
    }
}

// ---- Shared pieces --------------------------------------------------------------------------

/** How long the tour of how lessons work takes to fade in over the Lessons page, in milliseconds. */
private const val TOUR_FADE_MS = 700

private val HeaderShape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
private val DockShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)

/** A [SearchDropdown] of languages, by their English and their own names. */
@Composable
private fun LanguageDropdown(
    options: List<Language>,
    chosen: Language?,
    onChoose: (Language) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Choose a language",
    enabled: Boolean = true,
    background: Color = Pastel.White.copy(alpha = 0.9f),
    action: (@Composable (Language) -> Unit)? = null,
) = SearchDropdown(
    options,
    chosen,
    placeholder = placeholder,
    title = { it.englishName },
    detail = { it.nativeName },
    searchText = { "${it.englishName} ${it.nativeName} ${it.code}" },
    onChoose = onChoose,
    modifier = modifier,
    enabled = enabled,
    background = background,
    action = action,
)

/** The text boxes' colours: white, outlined, cyan when typing in them. */
@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Pastel.White,
    unfocusedContainerColor = Pastel.White,
    focusedBorderColor = Pastel.Primary,
    unfocusedBorderColor = Pastel.OutlineSoft,
    cursorColor = Pastel.PrimaryDark,
)

/** A short note in a page's header, on a pale card, like what a page is for. */
@Composable
private fun HeaderNote(text: String) {
    Text(
        text,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Pastel.White.copy(alpha = 0.8f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/**
 * A screen: a mist-coloured header that runs up behind the status bar, the content, and
 * optionally a mist-coloured dock at the bottom that rises with the keyboard.
 */
@Composable
private fun AppScreen(
    header: @Composable ColumnScope.() -> Unit,
    headerShape: Shape = HeaderShape,
    dock: (@Composable ColumnScope.() -> Unit)? = null,
    dockVisible: Boolean = true,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val sides = WindowInsetsSides.Horizontal
    val showDock = dock != null && dockVisible
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(headerShape)
                    .background(Pastel.SurfaceContainer)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(sides + WindowInsetsSides.Top))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                content = header,
            )
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(if (showDock) sides else sides + WindowInsetsSides.Bottom),
                    ),
                content = content,
            )
            if (dock != null) {
                AnimatedVisibility(
                    dockVisible,
                    enter = expandVertically(tween(FOOTER_FADE_MS), expandFrom = Alignment.Top) + fadeIn(tween(FOOTER_FADE_MS)),
                    exit = shrinkVertically(tween(FOOTER_FADE_MS), shrinkTowards = Alignment.Top) + fadeOut(tween(FOOTER_FADE_MS)),
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(DockShape)
                            .background(Pastel.SurfaceContainer)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(sides + WindowInsetsSides.Bottom))
                            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = dock,
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(sides + WindowInsetsSides.Bottom)), content = overlay)
    }
}

/** How long the conversation's footer takes to fold away or come back, and the talk button to fade. */
private const val FOOTER_FADE_MS = 200

/** A filled, optionally outlined, rounded surface. */
private fun Modifier.card(
    background: Color,
    border: Color? = Pastel.OutlineSoft,
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 1.dp,
): Modifier = clip(shape).background(background).then(if (border != null) Modifier.border(borderWidth, border, shape) else Modifier)

/** A title block for a header: the app's name (in Potta One, the logo's typeface) over a large title. */
@Composable
private fun HeaderTitle(label: String, title: String) {
    Column {
        Text(label, fontFamily = Potta, fontSize = 28.sp, color = Pastel.PrimaryDark)
        Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Pastel.VioletInk)
    }
}

/** A small upper-case label. */
@Composable
private fun SmallLabel(text: String, color: Color = Pastel.PrimaryDark, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        color = color,
        modifier = modifier,
    )
}

/** A small rounded tag, e.g. "Tutor" on a tutor's line. */
@Composable
private fun Tag(
    text: String,
    background: Color = Pastel.PrimaryContainer,
    color: Color = Pastel.PrimaryDark,
    /** Makes the tag a small button. */
    onClick: (() -> Unit)? = null,
) {
    SmallLabel(
        text,
        color,
        Modifier.clip(CircleShape).background(background)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 8.dp, vertical = if (onClick != null) 6.dp else 2.dp),
    )
}

private enum class PillStyle { Primary, Outline, Secondary, Cta }

/** A small pill-shaped button. */
@Composable
private fun PillButton(
    text: String,
    onClick: () -> Unit,
    style: PillStyle = PillStyle.Primary,
    enabled: Boolean = true,
) {
    val (container, content) = when (style) {
        PillStyle.Primary -> Pastel.Primary to Pastel.PrimaryInk
        PillStyle.Outline -> Pastel.White to Pastel.PrimaryDark
        PillStyle.Secondary -> Pastel.VioletContainer to Pastel.VioletDark
        PillStyle.Cta -> Pastel.Cta to Pastel.CtaInk
    }
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = Pastel.SurfaceLow,
            disabledContentColor = Pastel.Outline,
        ),
        border = when (style) {
            PillStyle.Outline -> BorderStroke(1.dp, Pastel.OutlineSoft)
            PillStyle.Secondary -> BorderStroke(1.dp, Pastel.Violet)
            else -> null
        },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** The main action on a page: a wide apricot button. */
@Composable
private fun CtaButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Pastel.Cta, contentColor = Pastel.CtaInk),
        contentPadding = PaddingValues(vertical = 14.dp),
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

/** A text-only button, in the darker blue so it reads on light surfaces. */
@Composable
private fun LinkButton(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.textButtonColors(contentColor = Pastel.PrimaryDark),
    ) {
        Text(text, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        progress = { fraction },
        modifier = modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
        color = Pastel.PrimaryDark,
        trackColor = Pastel.White.copy(alpha = 0.7f),
    )
}

/** A notice in the soft peach used for things that need attention. */
@Composable
private fun PeachNotice(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        fontSize = 13.sp,
        color = Pastel.CtaInk,
        modifier = modifier
            .fillMaxWidth()
            .card(Pastel.CtaContainer, Pastel.Cta, RoundedCornerShape(16.dp))
            .padding(12.dp),
    )
}

// ---- Setup, loading and crash ---------------------------------------------------------------

/** On a phone with less memory than Pedant needs (see [AppViewModel.MIN_MEMORY_BYTES]). */
@Composable
internal fun TooLittleMemoryScreen() {
    AppScreen(header = { HeaderTitle("Pedant", "Not enough memory") }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Pedant needs a phone with at least 8 GB of memory (RAM). This phone has less, so Pedant can't run on it.")
        }
    }
}

@Composable
internal fun SetupScreen(vm: AppViewModel) {
    AppScreen(header = { HeaderTitle("Pedant", "Set up") }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Pedant runs entirely on your phone. First it needs to download its models (about $SETUP_SIZE), " +
                    "and a voice and a dictionary for each language you'll learn.",
            )
            SetupLanguages(vm)
            listOf(
                GEMMA_TITLE to "the tutor: talks with you and explains",
                "Omnilingual ASR" to "hears the words you say",
                "ZIPA" to "hears the sounds you make",
            ).forEach { (name, role) ->
                Column(Modifier.fillMaxWidth().card(Pastel.White, shape = RoundedCornerShape(20.dp)).padding(14.dp)) {
                    Text(name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(role, fontSize = 13.sp, color = Pastel.InkSoft)
                }
            }
            PeachNotice("Use Wi-Fi. The download keeps going if you leave the app.")
            Spacer(Modifier.height(6.dp))
            // The download's progress shows in a notification too; permission is asked for as the
            // download starts (and it goes ahead either way).
            val askNotifications = rememberNotificationPermission()
            val p = vm.progress
            if (p != null) {
                ProgressBlock(p)
            } else {
                CtaButton("Download models", {
                    askNotifications()
                    vm.downloadCore()
                }, enabled = vm.setupLanguages.isNotEmpty())
            }
            vm.error?.let { PeachNotice(it) }
        }
    }
}

/** Setup's languages to learn: up to [AppViewModel.SETUP_LANGUAGES], chosen from a searchable list. */
@Composable
private fun SetupLanguages(vm: AppViewModel) {
    val idle = vm.progress == null
    Column(
        Modifier.fillMaxWidth().card(Pastel.White, shape = RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Languages to learn", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text("Choose up to ${AppViewModel.SETUP_LANGUAGES}. Others can be added later.", fontSize = 13.sp, color = Pastel.InkSoft)
        vm.setupLanguages.forEach { lang ->
            Row(
                Modifier.fillMaxWidth().card(Pastel.VioletContainer, shape = RoundedCornerShape(14.dp)).padding(start = 14.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(lang.englishName, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Pastel.VioletInk, modifier = Modifier.weight(1f))
                Text(lang.nativeName, fontSize = 13.sp, color = Pastel.InkSoft)
                TextButton(onClick = { vm.removeSetupLanguage(lang) }, enabled = idle) {
                    Text("✕", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Pastel.VioletInk, modifier = Modifier.semantics { contentDescription = "Remove ${lang.englishName}" })
                }
            }
        }
        if (vm.setupLanguages.size < AppViewModel.SETUP_LANGUAGES) {
            LanguageDropdown(
                vm.languagesToLearn - vm.setupLanguages.toSet(),
                null,
                onChoose = vm::addSetupLanguage,
                placeholder = if (vm.setupLanguages.isEmpty()) "Choose a language" else "Add a language",
                enabled = idle,
                background = Pastel.SurfaceContainer,
            )
        }
    }
}

@Composable
private fun ProgressBlock(p: Progress) {
    val fraction = if (p.total > 0) p.done.toFloat() / p.total else 0f
    ProgressBar(fraction)
    Spacer(Modifier.height(8.dp))
    Text("%.2f of %.2f GB · %s".format(p.done / 1e9, p.total / 1e9, p.label), fontSize = 13.sp, color = Pastel.InkSoft)
}

@Composable
private fun CrashScreen(vm: AppViewModel) {
    val clipboard = LocalClipboardManager.current
    val report = vm.crashReport ?: ""
    AppScreen(header = { HeaderTitle("Pedant", "Closed unexpectedly") }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Here's what happened. Copy it and send it so it can be fixed.")
            SelectionContainer {
                Text(
                    report,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    modifier = Modifier.fillMaxWidth().card(Pastel.White, shape = RoundedCornerShape(16.dp)).padding(12.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton("Copy report", { clipboard.setText(AnnotatedString(report)) })
                PillButton("Try again", vm::dismissCrash, PillStyle.Outline)
            }
        }
    }
}

/**
 * Shown while the models load behind the page: which one is loading and a rough progress bar.
 * Nothing waits on it; a conversation started meanwhile gets going once they're loaded.
 */
@Composable
private fun ModelLoadingNotice(vm: AppViewModel) {
    val step = vm.loadingStep ?: return
    val progress by animateFloatAsState(
        vm.loadProgress,
        animationSpec = tween(AppViewModel.LOADING_BAR_FILL_MS),
        label = "loading",
    )
    Column(
        Modifier.fillMaxWidth().card(Pastel.SurfaceContainer, shape = RoundedCornerShape(16.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Loading $step…", fontSize = 13.sp, color = Pastel.InkSoft)
        ProgressBar(progress)
    }
}

// ---- Home and new conversation --------------------------------------------------------------

/** The home page: continue the last conversation (when there is one) or start a new one. */
@Composable
internal fun HomeScreen(vm: AppViewModel) {
    AppScreen(header = { HeaderTitle("Pedant", "Ready to learn?") }) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            BatteryNotice()
            ModelLoadingNotice(vm)
            HomeButton(
                icon = { PlayIcon(it, Modifier.size(18.dp)) },
                title = "Continue conversation",
                subtitle = vm.continueSummary ?: "No conversation yet",
                color = Pastel.Cta,
                ink = Pastel.CtaInk,
                enabled = vm.canContinue,
                onClick = vm::continueConversation,
            )
            HomeButton(
                icon = { PlusIcon(it, Modifier.size(18.dp)) },
                title = "New conversation",
                subtitle = "Scenario · Language",
                color = Pastel.Primary,
                ink = Pastel.PrimaryInk,
                enabled = true,
                onClick = vm::startNewConversation,
                // Darker than the button's cyan, which is faint on white.
                iconColor = Pastel.Teal,
            )
            HomeButton(
                icon = { PlayIcon(it, Modifier.size(18.dp)) },
                title = "Continue lesson",
                subtitle = vm.continueLessonSummary ?: "No lesson yet",
                color = Pastel.Cta,
                ink = Pastel.CtaInk,
                enabled = vm.continueLessonSummary != null,
                onClick = vm::continueLesson,
            )
            HomeButton(
                icon = { MenuIcon(it, Modifier.size(18.dp)) },
                title = "Lessons",
                subtitle = "Everyday phrases · By topic",
                color = Pastel.Violet,
                ink = Pastel.VioletInk,
                enabled = true,
                onClick = vm::openLessons,
            )
            HomeButton(
                icon = { GearIcon(it, Modifier.size(20.dp)) },
                title = "Settings",
                subtitle = null,
                color = Pastel.White,
                ink = Pastel.Ink,
                enabled = true,
                onClick = vm::openSettings,
            )
        }
    }
}

// ---- Settings -------------------------------------------------------------------------------

@Composable
private fun SettingsScreen(vm: AppViewModel) {
    BackHandler(onBack = vm::closeSettings)
    AppScreen(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BackButton(vm::closeSettings)
                Text("Settings", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ModelLoadingNotice(vm)
            OwnLanguageSetting(vm)
            Spacer(Modifier.height(8.dp))
            TipsSetting(vm)
            FastReplySetting(vm)
            DebugModeSetting(vm)
            if (vm.debugMode && vm.profilesOffered) ProfileSetting(vm)
            if (vm.debugMode) DragTestSetting(vm)
            if (vm.debugMode) ScoresTestSetting(vm)
        }
    }
}

/** Fast reply: off unless turned on; on, what the learner says in conversations and lessons isn't corrected by Gemma. */
@Composable
private fun FastReplySetting(vm: AppViewModel, background: Color = Pastel.White, modifier: Modifier = Modifier, labelStart: Dp = 0.dp) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SmallLabel("Fast reply", Pastel.InkSoft, Modifier.padding(start = labelStart))
        Row(
            Modifier
                .fillMaxWidth()
                .card(background, shape = RoundedCornerShape(20.dp))
                .toggleable(value = vm.fastReply, onValueChange = vm::chooseFastReply, role = Role.Switch)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "The tutor replies to what Pedant heard, without correcting it first.",
                fontSize = 13.sp,
                color = Pastel.InkSoft,
                modifier = Modifier.weight(1f),
            )
            Switch(checked = vm.fastReply, onCheckedChange = null)
        }
    }
}

/** Tips: on unless turned off; off, the tips in conversations and lessons don't show. */
@Composable
private fun TipsSetting(vm: AppViewModel) {
    SmallLabel("Tips", Pastel.InkSoft)
    Row(
        Modifier
            .fillMaxWidth()
            .card(Pastel.White, shape = RoundedCornerShape(20.dp))
            .toggleable(value = vm.tipsOn, onValueChange = vm::chooseTips, role = Role.Switch)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Shows tips in conversations and lessons.", fontSize = 13.sp, color = Pastel.InkSoft, modifier = Modifier.weight(1f))
        Switch(checked = vm.tipsOn, onCheckedChange = null)
    }
}

/** A tip: in a lesson's chat, or a conversation's. */
@Composable
private fun TipCard(text: String) = Column(
    Modifier.padding(start = 12.dp).fillMaxWidth().card(Pastel.CtaContainer, Pastel.Cta, RoundedCornerShape(18.dp)).padding(14.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
) {
    SmallLabel("Tip", Pastel.CtaDark)
    Text(text, fontSize = 14.sp, color = Pastel.CtaInk)
}

/** A personal phrase's card: what to say about themselves, apart from the tutor's lines and the tips. */
@Composable
private fun YoursCard(ask: String, how: String) = Column(
    Modifier.fillMaxWidth().card(Pastel.VioletContainer, Pastel.Violet, RoundedCornerShape(18.dp)).padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
) {
    SmallLabel("Make it yours", Pastel.VioletDark)
    Text(ask, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Pastel.VioletInk)
    Text(how, fontSize = 14.sp, color = Pastel.VioletInk)
}

/** Debug mode: off unless something needs looking into, since recording slows the app a little. */
@Composable
private fun DebugModeSetting(vm: AppViewModel) {
    SmallLabel("Debug mode", Pastel.InkSoft)
    Row(
        Modifier
            .fillMaxWidth()
            .card(Pastel.White, shape = RoundedCornerShape(20.dp))
            .toggleable(value = vm.debugMode, onValueChange = vm::chooseDebugMode, role = Role.Switch)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Keeps a log of what the app is doing and, if it closes unexpectedly, shows a report the next time it opens. " +
                "Leave it off unless something needs looking into: recording slows the app a little.",
            fontSize = 13.sp,
            color = Pastel.InkSoft,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = vm.debugMode, onCheckedChange = null)
    }
}

/** Records a profile of how long each step takes, to share; see ProfileRecorder. */
@Composable
private fun ProfileSetting(vm: AppViewModel) {
    SmallLabel("Profile", Pastel.InkSoft)
    Row(
        Modifier
            .fillMaxWidth()
            .card(Pastel.White, shape = RoundedCornerShape(20.dp))
            .toggleable(value = vm.profiling, onValueChange = vm::recordProfile, role = Role.Switch)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            if (vm.profiling) "Recording. Do what's slow, then turn this off to share the profile."
            else "Records what the app does and how long each step takes, for up to three minutes, then shares " +
                "the file. Android allows only so many recordings, so record a turn or two at a time.",
            fontSize = 13.sp,
            color = Pastel.InkSoft,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = vm.profiling, onCheckedChange = null)
    }
    vm.profileProblem?.let { Text(it, fontSize = 13.sp, color = Pastel.InkSoft) }
}

/** The drag test (debug mode): put it in order, with where the app thinks each word and the finger are drawn over it. */
@Composable
private fun DragTestSetting(vm: AppViewModel) {
    SmallLabel("Drag test", Pastel.InkSoft)
    Column(
        Modifier
            .fillMaxWidth()
            .card(Pastel.White, shape = RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "Put it in order, with where the app thinks each word is, your finger is, and the dragged word's middle is " +
                "drawn over it, to record when a drag doesn't move a word.",
            fontSize = 13.sp,
            color = Pastel.InkSoft,
        )
        PillButton("Open the test", onClick = vm::openDragTest)
    }
}

/** The drag test's page: put it in order as in the quiz, with what the app sees drawn over it. */
@Composable
internal fun DragTestScreen(vm: AppViewModel) {
    BackHandler(onBack = vm::closeDragTest)
    val question = remember { OrderQuestion(listOf("je", "dois", "faire", "ça"), listOf(3, 0, 1, 2), "I have to do that") }
    var checked by remember { mutableStateOf<List<Int>?>(null) }
    AppScreen(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BackButton(vm::closeDragTest)
                Text("Drag test", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Red outlines: where the app thinks each word is. Blue dot: your finger. Green dot: where the app has " +
                    "tracked your finger to. Red dot: the dragged word's middle, which decides the word it's dropped on.",
                fontSize = 13.sp,
                color = Pastel.InkSoft,
            )
            Column(
                Modifier.fillMaxWidth().card(Pastel.White, Pastel.OutlineSoft, RoundedCornerShape(22.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SmallLabel("Put it in order", Pastel.VioletDark)
                DragToOrder(question, null, debug = true) { checked = it }
            }
            checked?.let { order -> Text("Checked: " + order.joinToString(" ") { question.words[it] }, fontSize = 14.sp) }
        }
    }
}

/** The scores test (debug mode): what ZIPA and Omnilingual hear through sherpa-onnx and run directly. */
@Composable
private fun ScoresTestSetting(vm: AppViewModel) {
    SmallLabel("Scores test", Pastel.InkSoft)
    Column(
        Modifier
            .fillMaxWidth()
            .card(Pastel.White, shape = RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "Record yourself, then see what ZIPA and Omnilingual hear through sherpa-onnx, as the app grades now, and " +
                "when run directly for their scores in every frame, with the time and memory each takes.",
            fontSize = 13.sp,
            color = Pastel.InkSoft,
        )
        PillButton("Open the test", onClick = vm::openScoresTest)
    }
}

/** The scores test's page: record, then the four results. */
@Composable
internal fun ScoresTestScreen(vm: AppViewModel) {
    BackHandler(onBack = vm::closeScoresTest)
    val state = vm.scoresTest
    AppScreen(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BackButton(vm::closeScoresTest)
                Text("Scores test", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                "Tap Record and say something in the conversation's language, then tap Stop. The recording is heard " +
                    "four times, one model in memory at a time.",
                fontSize = 13.sp,
                color = Pastel.InkSoft,
            )
            when (state) {
                AppViewModel.ScoresTestState.Recording -> PillButton("Stop", onClick = vm::stopScoresTest)
                is AppViewModel.ScoresTestState.Working -> Text("${state.step}…", fontSize = 14.sp)
                else -> PillButton("Record", onClick = vm::startScoresTest)
            }
            if (state is AppViewModel.ScoresTestState.Done) {
                Column(
                    Modifier.fillMaxWidth().card(Pastel.White, Pastel.OutlineSoft, RoundedCornerShape(22.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    state.report.forEach { Text(it, fontSize = 13.sp, fontFamily = FontFamily.Monospace) }
                }
            }
        }
    }
}

/**
 * The learner's own language: a row showing it, which opens the list of the app's languages to
 * choose from. It applies to new conversations.
 */
@Composable
private fun OwnLanguageSetting(vm: AppViewModel) {
    var choosing by remember { mutableStateOf(false) }
    SmallLabel("Your language", Pastel.InkSoft)
    Text(
        "The language you speak: you say what you want in it, and translations, explanations and notes are in it. " +
            "Word meanings from the dictionaries stay in English. A change applies to new conversations.",
        fontSize = 13.sp,
        color = Pastel.InkSoft,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .card(Pastel.White, shape = RoundedCornerShape(20.dp))
            .clickable { choosing = true }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(vm.ownSetting.englishName, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(vm.ownSetting.nativeName, fontSize = 14.sp, color = Pastel.InkSoft)
        Spacer(Modifier.width(8.dp))
        Text("›", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Pastel.InkSoft)
    }
    if (choosing) {
        PopupCard("Your language", onClose = { choosing = false }, closeStyle = PillStyle.Outline) {
            LANGUAGES.filter { it.ownOffered }.forEach { lang ->
                val chosen = lang == vm.ownSetting
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (chosen) Pastel.VioletContainer else Color.Transparent)
                        .clickable {
                            vm.chooseOwnLanguage(lang)
                            choosing = false
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        lang.englishName,
                        fontSize = 15.sp,
                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (chosen) Pastel.VioletInk else Pastel.Ink,
                        modifier = Modifier.weight(1f),
                    )
                    Text(lang.nativeName, fontSize = 13.sp, color = Pastel.InkSoft)
                }
            }
        }
    }
}

/**
 * A notice, shown until it's done, that Pedant's battery use isn't unrestricted, so Android may stop
 * it while it finishes a reply in the background. Tapping it asks for unrestricted use (or, where
 * that can't be asked, opens Pedant's settings). Checked again whenever the app comes back.
 */
@Composable
private fun BatteryNotice() {
    val context = LocalContext.current
    fun unrestricted() =
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    var ok by remember { mutableStateOf(unrestricted()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { ok = unrestricted() }
    if (ok) return
    PeachNotice(
        "Battery use is restricted, so Android may stop Pedant in the background. Tap to make it unrestricted.",
        Modifier.clip(RoundedCornerShape(16.dp)).clickable {
            val app = Uri.fromParts("package", context.packageName, null)
            runCatching {
                context.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, app))
            }.recoverCatching {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
            }
        },
    )
}

/**
 * A large home-page button with a mark, a title and, optionally, a line of explanation: [color]
 * lightened, with the mark's square in [color] itself.
 */
@Composable
private fun HomeButton(
    /** The mark, drawn in the colour it's given. */
    icon: @Composable (Color) -> Unit,
    title: String,
    subtitle: String?,
    color: Color,
    ink: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    /** The mark's colour, if not [color]. */
    iconColor: Color = color,
) {
    val content = if (enabled) ink else Pastel.Outline
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(if (enabled) Pastel.White.copy(alpha = 0.5f).compositeOver(color) else Pastel.SurfaceContainer)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Pastel.White.copy(alpha = if (enabled) 1f else 0.6f)),
            contentAlignment = Alignment.Center,
        ) {
            // In the button's own colour, on white; the white Settings button's in its ink.
            icon(if (enabled && color != Pastel.White) iconColor else content)
        }
        // The space above the title's capitals and below the subtitle's descenders is trimmed, and the
        // lines raised a little (the typeface sits low in its line), so the text sits in the middle of
        // the button, level with the mark.
        Column(Modifier.weight(1f).offset(y = (-2.5).dp)) {
            Text(
                title,
                color = content,
                fontSize = 18.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.02).em,
                style = LocalTextStyle.current.copy(lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.FirstLineTop)),
            )
            subtitle?.let {
                Text(
                    it,
                    color = content.copy(alpha = 0.7f),
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    style = LocalTextStyle.current.copy(lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.LastLineBottom)),
                )
            }
        }
        Text("›", color = content, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * Asks for permission to show notifications (needed on Android 13 and later), if it hasn't been
 * given; nothing waits on the answer.
 */
@Composable
private fun rememberNotificationPermission(): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** A round white button, as in the headers. */
@Composable
private fun RoundButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier.size(36.dp).clip(CircleShape).background(Pastel.White.copy(alpha = 0.85f)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** A round white button with a back arrow. */
@Composable
private fun BackButton(onClick: () -> Unit) = ChevronButton(Chevron.Left, onClick)

private enum class Chevron(val degrees: Float) { Left(0f), Up(90f), Right(180f), Down(270f) }

/** A round white button with an arrow. */
@Composable
private fun ChevronButton(direction: Chevron, onClick: () -> Unit, modifier: Modifier = Modifier) {
    RoundButton(onClick, modifier) {
        // Drawn pointing left, then turned.
        Canvas(Modifier.size(14.dp).rotate(direction.degrees)) {
            val stroke = size.width * 0.16f
            val tip = Offset(size.width * 0.25f, size.height / 2)
            drawLine(Pastel.Ink, Offset(size.width * 0.7f, size.height * 0.1f), tip, stroke, StrokeCap.Round)
            drawLine(Pastel.Ink, tip, Offset(size.width * 0.7f, size.height * 0.9f), stroke, StrokeCap.Round)
        }
    }
}

/** One of a row of choices, like the scenarios: violet when picked. */
@Composable
private fun ChoiceChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    unselected: Color = Pastel.White.copy(alpha = 0.85f),
) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
        color = if (selected) Pastel.VioletInk else Pastel.Ink,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Pastel.Violet else unselected)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

/** A choice among a few [options]: one control on a [track], the chosen part filled in violet. */
@Composable
private fun <T> SegmentedChoice(
    options: List<T>,
    chosen: T,
    title: (T) -> String,
    onChoose: (T) -> Unit,
    modifier: Modifier = Modifier,
    track: Color = Pastel.White.copy(alpha = 0.85f),
) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(track).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { option ->
            val selected = option == chosen
            val fill by animateColorAsState(if (selected) Pastel.Violet else Color.Transparent, tween(150), label = "segment")
            Text(
                title(option),
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) Pastel.VioletInk else Pastel.Ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(fill)
                    .clickable { onChoose(option) }
                    .padding(vertical = 9.dp),
            )
        }
    }
}

/** Basic or Independent. */
@Composable
private fun BandChoice(vm: AppViewModel, modifier: Modifier = Modifier) =
    SegmentedChoice(vm.bandsOffered, vm.band, { it.title }, vm::chooseBand, modifier)

/** Repeat word, Repeat phrase, Free talk or Text only. */
@Composable
private fun ModeChoice(vm: AppViewModel, modifier: Modifier = Modifier, background: Color = Pastel.White.copy(alpha = 0.9f)) =
    SearchDropdown(
        Mode.entries,
        vm.mode,
        placeholder = "Choose a mode",
        title = { it.title },
        searchText = { it.title },
        onChoose = vm::chooseMode,
        modifier = modifier,
        searchable = false,
        background = background,
    )

/** Formal or casual. */
@Composable
private fun RegisterChoice(vm: AppViewModel, modifier: Modifier = Modifier, track: Color = Pastel.White.copy(alpha = 0.85f)) =
    SegmentedChoice(Register.entries, vm.register, { it.title }, { vm.register = it }, modifier, track)

/** The conversation's settings, from the gear in its header. */
@Composable
private fun ConversationSettings(vm: AppViewModel, onClose: () -> Unit) {
    PopupCard("Conversation settings", onClose) {
        SmallLabel("Mode", Pastel.InkSoft)
        ModeChoice(vm, background = Pastel.SurfaceContainer)
        Text(vm.mode.about, fontSize = 12.sp, color = Pastel.InkSoft)
        // Only for a language with a formal "you" in use; the others are held in the formal register.
        if (vm.language?.formal != false) {
            SmallLabel("Style", Pastel.InkSoft)
            RegisterChoice(vm, track = Pastel.SurfaceContainer)
        }
        SmallLabel("The phrase to say", Pastel.InkSoft)
        PhraseGuide.entries.forEach { guide ->
            ChoiceChip(guide.title, vm.phraseGuide == guide, { vm.choosePhraseGuide(guide) }, Modifier.fillMaxWidth(), Pastel.SurfaceLow)
        }
        FastReplySetting(vm, Pastel.SurfaceLow)
    }
}

/**
 * The conversation's scenario, above it: its title and where it takes place, which opens to the
 * whole card (the situation and what the learner does) and Gemma's [mood].
 */
@Composable
private fun ScenarioHeader(scenario: Scenario, language: Language?, mood: String?) {
    var open by remember(scenario) { mutableStateOf(false) }
    Column(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Pastel.White.copy(alpha = 0.8f))
            .clickable { open = !open }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // Labelled like the chat's "Tutor"; where it takes place shows with the rest when it's opened.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Tag("Scenario")
                Text(scenario.title, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            // The same chevron as the footer's.
            ChevronButton(if (open) Chevron.Up else Chevron.Down, { open = !open }, Modifier.size(28.dp))
        }
        if (open) {
            language?.let { scenario.setting(it) }?.let { Text("Where: $it", fontSize = 12.sp, color = Pastel.InkSoft) }
            mood?.let(Instructions::moodLabel)?.let { Text("Mood: $it", fontSize = 12.sp, color = Pastel.InkSoft) }
            Text(scenario.situation, fontSize = 12.sp, color = Pastel.Ink)
            scenario.prompts.forEach { Text("• $it", fontSize = 12.sp, color = Pastel.InkSoft) }
        }
    }
}

/** A round white button with a gear. */
@Composable
private fun GearButton(onClick: () -> Unit) {
    RoundButton(onClick) {
        GearIcon(Pastel.Ink, Modifier.size(20.dp).semantics { contentDescription = "Conversation settings" })
    }
}

@Composable
internal fun LanguageScreen(vm: AppViewModel) {
    BackHandler(onBack = vm::goHome)
    AppScreen(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BackButton(vm::goHome)
                Text("New conversation", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(10.dp))
            HeaderNote(vm.mode.about)
        },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 14.dp, bottom = 16.dp)) {
            // The language first: the style and the levels offered follow it.
            val language = vm.newLanguage
            LaunchedEffect(language) { vm.fitBandToLanguage() }
            SmallLabel("Language", Pastel.InkSoft, Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(6.dp))
            // Languages with their voice on the phone come first, each with a trash can that
            // deletes its voice and dictionary.
            LanguageDropdown(
                vm.newConversationLanguages,
                language,
                onChoose = vm::chooseNewLanguage,
                modifier = Modifier.padding(horizontal = 16.dp),
                enabled = vm.progress == null,
                action = { lang ->
                    if (lang.code in vm.voicesOnPhone) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { vm.deleteLanguage(lang) }
                                .semantics { contentDescription = "Delete the ${lang.englishName} voice and dictionary" },
                            contentAlignment = Alignment.Center,
                        ) { TrashIcon(Pastel.InkSoft, Modifier.size(20.dp)) }
                    }
                },
            )
            Spacer(Modifier.height(12.dp))
            // Formal / Casual, only for a language with a formal "you" in use (French "vous"); a
            // language without one (English, Swedish) is held in the formal register.
            if (language?.formal == true) {
                SmallLabel("Style", Pastel.InkSoft, Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(6.dp))
                RegisterChoice(vm, Modifier.padding(horizontal = 16.dp))
                Spacer(Modifier.height(12.dp))
            }
            SmallLabel("Level", Pastel.InkSoft, Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(6.dp))
            BandChoice(vm, Modifier.padding(horizontal = 16.dp))
            Text(
                vm.band.about,
                fontSize = 12.sp,
                color = Pastel.InkSoft,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp),
            )
            Spacer(Modifier.height(12.dp))
            SmallLabel("Mode", Pastel.InkSoft, Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(6.dp))
            ModeChoice(vm, Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(12.dp))
            FastReplySetting(vm, modifier = Modifier.padding(horizontal = 16.dp), labelStart = 4.dp)
            Spacer(Modifier.height(12.dp))
            SmallLabel("Scenario", Pastel.InkSoft, Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(6.dp))
            SearchDropdown(
                listOf(ScenarioChoice.None, ScenarioChoice.Random, ScenarioChoice.TwoCard) +
                    Scenario.forBand(vm.band).map { ScenarioChoice.One(it) },
                vm.scenarioChoice,
                placeholder = "Choose a scenario",
                title = { it.title },
                searchText = { if (it is ScenarioChoice.One) it.title + " " + it.scenario.situation else it.title },
                onChoose = vm::chooseScenario,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            val note = when (val c = vm.scenarioChoice) {
                ScenarioChoice.None -> Scenario.None.situation
                ScenarioChoice.Random -> "One of the ${vm.band.title} scenarios, drawn at random when you start."
                ScenarioChoice.TwoCard -> "Two of the ${vm.band.title} scenarios, drawn at random. Pick one."
                is ScenarioChoice.One -> c.scenario.situation
            }
            Text(
                note,
                fontSize = 12.sp,
                color = Pastel.InkSoft,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp),
            )
            if (vm.scenarioChoice == ScenarioChoice.TwoCard) {
                Column(
                    Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    vm.cards.forEach { card ->
                        ScenarioCard(card, language, selected = card == vm.pickedCard, onClick = { vm.pickCard(card) })
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            CtaButton(
                "Start",
                onClick = { language?.let(vm::pickLanguage) },
                modifier = Modifier.padding(horizontal = 16.dp),
                enabled = language != null && vm.scenarioReady && vm.progress == null,
            )
            VoiceDownload(vm)
        }
    }
}

/** The voice downloading before a conversation or lesson starts, with Cancel; and what went wrong, if anything did. */
@Composable
private fun VoiceDownload(vm: AppViewModel) {
    vm.progress?.let {
        BackHandler(onBack = vm::cancelVoiceDownload)
        Column(
            Modifier
                .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                .fillMaxWidth()
                .card(Pastel.PrimaryContainer, Pastel.Primary, RoundedCornerShape(20.dp))
                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp),
        ) {
            Text("Downloading the voice…", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Pastel.PrimaryInk)
            Spacer(Modifier.height(8.dp))
            ProgressBlock(it)
            LinkButton("Cancel", vm::cancelVoiceDownload)
        }
    }
    vm.error?.let { PeachNotice(it, Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)) }
}

/**
 * A scenario's card: its title, the situation, where it takes place in [language] (once one is
 * chosen) and what the learner does. With [onClick] it's one of 2 Card's two, violet when [selected].
 */
@Composable
private fun ScenarioCard(
    scenario: Scenario,
    language: Language?,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .card(
                if (selected) Pastel.VioletContainer else Pastel.White.copy(alpha = 0.9f),
                if (selected) Pastel.Violet else Pastel.OutlineSoft,
                RoundedCornerShape(16.dp),
                if (selected) 2.dp else 1.dp,
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(scenario.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (selected) Pastel.VioletInk else Pastel.Ink)
        Text(scenario.situation, fontSize = 13.sp, color = Pastel.Ink)
        language?.let { scenario.setting(it) }?.let { Text("Where: $it", fontSize = 12.sp, color = Pastel.InkSoft) }
        scenario.prompts.forEach { Text("• $it", fontSize = 12.sp, color = Pastel.InkSoft) }
    }
}

/**
 * A choice among many [options]: a row showing the chosen one, which opens a menu of them under
 * it, with a search box at the top (if [searchable]) that narrows the menu to what matches,
 * ignoring accents.
 */
@Composable
private fun <T> SearchDropdown(
    options: List<T>,
    chosen: T?,
    placeholder: String,
    title: (T) -> String,
    searchText: (T) -> String,
    onChoose: (T) -> Unit,
    modifier: Modifier = Modifier,
    /** A second, quieter text beside the title, like a language's own name for itself. */
    detail: (T) -> String? = { null },
    enabled: Boolean = true,
    /** Whether the menu has the search box, which a short list doesn't need. */
    searchable: Boolean = true,
    background: Color = Pastel.White.copy(alpha = 0.9f),
    /** Something to tap at the end of an option's row in the menu, like a trash can. */
    action: (@Composable (T) -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var width by remember { mutableIntStateOf(0) }
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { width = it.width }
                .card(background, shape = RoundedCornerShape(16.dp))
                .clickable(enabled = enabled) {
                    query = ""
                    open = true
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                chosen?.let(title) ?: placeholder,
                fontSize = 15.sp,
                fontWeight = if (chosen != null) FontWeight.Bold else FontWeight.SemiBold,
                color = if (chosen != null) Pastel.Ink else Pastel.InkSoft,
                modifier = Modifier.weight(1f),
            )
            chosen?.let(detail)?.let { Text(it, fontSize = 14.sp, color = Pastel.InkSoft) }
            Text("▾", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Pastel.InkSoft)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            modifier = Modifier.width(with(LocalDensity.current) { width.toDp() }).heightIn(max = 420.dp),
            shape = RoundedCornerShape(16.dp),
            containerColor = Pastel.White,
        ) {
            if (searchable) OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search", color = Pastel.InkSoft) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            )
            val words = Matching.normalize(query).split(' ').filter { it.isNotEmpty() }
            val shown = options.filter { option -> Matching.normalize(searchText(option)).let { text -> words.all { it in text } } }
            if (shown.isEmpty()) {
                Text("Nothing matches", fontSize = 14.sp, color = Pastel.InkSoft, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp))
            }
            shown.forEach { option ->
                val selected = option == chosen
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                title(option),
                                fontSize = 15.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) Pastel.VioletInk else Pastel.Ink,
                                modifier = Modifier.weight(1f),
                            )
                            detail(option)?.let { Text(it, fontSize = 13.sp, color = Pastel.InkSoft) }
                            action?.invoke(option)
                        }
                    },
                    onClick = {
                        onChoose(option)
                        open = false
                    },
                    modifier = if (selected) Modifier.background(Pastel.VioletContainer) else Modifier,
                )
            }
        }
    }
}

// ---- Conversation ---------------------------------------------------------------------------

@Composable
internal fun ConversationScreen(vm: AppViewModel) {
    // The "finishing a reply" notice needs permission to show.
    val askNotifications = rememberNotificationPermission()
    LaunchedEffect(Unit) { askNotifications() }
    // Starts at the latest item, so coming back from the word-by-word page doesn't scroll the whole chat.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (vm.chat.size - 1).coerceAtLeast(0))
    LaunchedEffect(vm.chat.size, vm.chat.lastOrNull(), vm.editTipShown) {
        // To the last line, or to the tip below it.
        val last = vm.chat.size - (if (vm.editTipShown) 0 else 1)
        if (last >= 0) listState.animateScrollToItem(last)
    }

    // Repeat word's phrase is ready: Start learning takes the talk button's place until word by word starts.
    val startLearning = vm.walkPending && vm.mode == Mode.Beginner
    // Folding the footer: it goes, then the talk button fades in on its own. Unfolding: that fades out
    // first, then the footer comes back with it.
    var dockShown by remember { mutableStateOf(!vm.dockCollapsed) }
    var floatingShown by remember { mutableStateOf(vm.dockCollapsed) }
    LaunchedEffect(vm.dockCollapsed) {
        if (vm.dockCollapsed) {
            dockShown = false
            delay(FOOTER_FADE_MS.toLong())
            floatingShown = true
        } else {
            floatingShown = false
            delay(FOOTER_FADE_MS.toLong())
            dockShown = true
        }
    }

    BackHandler(onBack = vm::goHome)
    vm.practice?.let { PracticeWindow(vm, it) }
    vm.lookup?.let {
        WordBubble(
            it,
            appBusy = vm.busy != Busy.Idle,
            own = vm.own,
            onLookUp = vm::lookUp,
            onHear = if (vm.mode.speaks) vm::hearWord else null,
            onClose = vm::closeLookup,
        )
    }
    var settingsOpen by remember { mutableStateOf(false) }
    if (settingsOpen) ConversationSettings(vm) { settingsOpen = false }
    var editing by remember { mutableStateOf<Pair<Int, String>?>(null) }
    editing?.let { (index, original) ->
        EditLineDialog(
            original,
            vm.own,
            onSave = { vm.editEnglish(index, it); editing = null },
            onCancel = { editing = null },
        )
    }
    // The learner's last line in Free talk or Text only, in the language: kept as typed, not translated.
    var editingSpoken by remember { mutableStateOf<Pair<Int, String>?>(null) }
    editingSpoken?.let { (index, original) ->
        vm.language?.let { lang ->
            EditLineDialog(
                original,
                lang,
                onSave = { vm.editSpoken(index, it); editingSpoken = null },
                onCancel = { editingSpoken = null },
                saveLabel = "Save",
            )
        }
    }

    AppScreen(
        headerShape = RectangleShape,
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(Pastel.PrimaryDark))
                        Text(
                            vm.language?.let { "${it.englishName} · ${it.nativeName}" } ?: "",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    if (vm.scenario == Scenario.None) Text(vm.scenario.situation, fontSize = 12.sp, color = Pastel.InkSoft)
                }
                PillButton("New conversation", vm::newConversation, PillStyle.Outline)
                Spacer(Modifier.width(8.dp))
                GearButton { settingsOpen = true }
            }
            if (vm.scenario != Scenario.None) ScenarioHeader(vm.scenario, vm.language, vm.mood)
            DictionaryStatus(vm)
        },
        dockVisible = dockShown,
        dock = {
            // The controls and the chevron that folds the footer away share a row, to keep it short.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { LearningControls(vm) }
                Spacer(Modifier.width(8.dp))
                ChevronButton(Chevron.Down, vm::toggleDock, Modifier.size(28.dp))
            }
            HintLine(vm, Modifier.padding(top = 6.dp, bottom = 4.dp))
            if (startLearning) {
                CtaButton("Start learning", vm::startWalk, Modifier.padding(vertical = 4.dp), enabled = vm.busy == Busy.Idle)
            } else if (vm.mode.speaks) {
                MicButton(vm)
            }
        },
        overlay = {
            // Folded away: the talk button alone, where it sits in the footer, and a chevron to unfold it.
            AnimatedVisibility(
                floatingShown && vm.mode.speaks,
                Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                enter = fadeIn(tween(FOOTER_FADE_MS)),
                exit = fadeOut(tween(FOOTER_FADE_MS)),
            ) {
                if (startLearning) CtaButton("Start learning", vm::startWalk, enabled = vm.busy == Busy.Idle) else MicButton(vm)
            }
            AnimatedVisibility(
                floatingShown,
                Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 12.dp),
                enter = fadeIn(tween(FOOTER_FADE_MS)),
                exit = fadeOut(tween(FOOTER_FADE_MS)),
            ) {
                ChevronButton(Chevron.Up, vm::toggleDock, Modifier.border(1.dp, Pastel.OutlineSoft, CircleShape))
            }
        },
    ) {
        HorizontalDivider(color = Pastel.OutlineSoft)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            // Room at the bottom for the talk button when it floats over the conversation.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (dockShown) 16.dp else 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(vm.chat) { index, item ->
                when (item) {
                    // The learner's lines are English, so they aren't tappable; the line being practised
                    // has a menu (the three dots) to edit or delete it instead.
                    is ChatItem.User -> {
                        val editable = index == vm.editableIndex && vm.busy == Busy.Idle
                        Bubble(
                            item.text,
                            mine = true,
                            label = if (editable) HEARD_LABEL else "You said in ${vm.own.englishName}",
                            info = HEARD_INFO.takeIf { editable },
                            menu = if (!editable) null else listOf(
                                "Edit" to { editing = index to item.text },
                                "Delete" to { vm.deleteEnglish(index) },
                            ),
                        )
                    }
                    // What the learner said in the language, as it was heard: tappable, like the tutor's.
                    // The last one has a menu to edit it, for when Gemma heard it wrong.
                    is ChatItem.Spoken -> {
                        val editable = index == vm.spokenEditableIndex && vm.busy == Busy.Idle
                        // In Text only nothing was heard, and a typed line is plainly the learner's: no label.
                        val typedOnly = item.typed && vm.mode == Mode.TextOnly
                        Bubble(
                            item.text,
                            mine = true,
                            label = when {
                                typedOnly -> null
                                editable -> HEARD_LABEL
                                else -> (if (item.typed) "You wrote in " else "You said in ") + (vm.language?.englishName ?: "the language")
                            },
                            info = HEARD_INFO.takeIf { editable && !typedOnly },
                            onWord = vm::openWord,
                            menu = if (!editable) null else listOf(
                                "Edit" to { editingSpoken = index to item.text },
                            ),
                        )
                    }
                    is ChatItem.Tutor -> if (item.reply.isNotEmpty()) {
                        Bubble(item.reply, mine = false, label = "Tutor", detail = item.english, onWord = vm::openWord)
                    }
                    is ChatItem.Say ->
                        SayCard(item, vm.language?.englishName, hidden = index == vm.hiddenPhraseIndex, onWord = vm::openWord)
                    is ChatItem.Attempt -> AttemptCard(item, enabled = vm.busy == Busy.Idle, onOpen = { at -> vm.openPractice(index, at) })
                    is ChatItem.Note -> Text(
                        item.text,
                        fontSize = 13.sp,
                        color = Pastel.InkSoft,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Pastel.White.copy(alpha = 0.75f))
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
            if (vm.editTipShown) item(key = "edit-tip") { TipCard("Remember, you can edit the phrase above before moving on") }
        }
    }
}

/**
 * The talk button: apricot when ready, a spinner from the tap until the microphone is recording,
 * pressed in while listening (a second tap stops it), pale while the app is busy.
 */
@Composable
private fun MicButton(vm: AppViewModel, onStart: () -> Unit = vm::startTalking) {
    val askPermission = rememberMicPermission()
    val listening = vm.busy == Busy.Listening
    val starting = vm.busy == Busy.MicStarting
    val enabled = vm.busy == Busy.Idle || listening || starting
    val scale by animateFloatAsState(if (listening) 0.92f else 1f, label = "mic")
    val shape = RoundedCornerShape(28.dp)
    val content = if (enabled) Pastel.CtaInk else Pastel.Outline
    Column(
        Modifier
            .scale(scale)
            .size(88.dp)
            .card(
                background = when {
                    listening -> Pastel.CtaPressed
                    enabled -> Pastel.Cta
                    else -> Pastel.White
                },
                border = if (enabled) Pastel.White else Pastel.OutlineSoft,
                shape = shape,
                borderWidth = 2.dp,
            )
            .clickable(enabled = enabled) { if (askPermission()) vm.tapTalk(onStart) },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!enabled) {
            // Greyed out, the app is busy: a spinner in place of everything, since there's nothing to
            // tap for. The line above says what it's busy with.
            CircularProgressIndicator(Modifier.size(30.dp), color = content, strokeWidth = 3.dp)
        } else {
            if (starting) {
                CircularProgressIndicator(Modifier.size(26.dp), color = content, strokeWidth = 3.dp)
                Spacer(Modifier.height(6.dp))
            } else {
                MicIcon(content, Modifier.size(30.dp))
                Spacer(Modifier.height(2.dp))
            }
            Text(
                when {
                    starting -> "Wait…"
                    listening -> "Tap to stop"
                    else -> "Tap to talk"
                },
                color = content,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Asks for the microphone if it isn't allowed yet. Returns a check to call on a tap: true if the
 * microphone may be used now, false if it has just been asked for.
 */
@Composable
private fun rememberMicPermission(): () -> Boolean {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) permission.launch(Manifest.permission.RECORD_AUDIO)
        granted
    }
}

@Composable
private fun MicIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.09f
        // The capsule, the cradle under it, and the stem.
        drawRoundRect(color, Offset(w * 0.36f, h * 0.08f), Size(w * 0.28f, h * 0.5f), CornerRadius(w * 0.14f))
        drawArc(
            color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.2f),
            size = Size(w * 0.56f, h * 0.52f),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
        drawLine(color, Offset(w * 0.5f, h * 0.72f), Offset(w * 0.5f, h * 0.92f), stroke, StrokeCap.Round)
    }
}

/** A padlock: the shackle's arch over a rounded body, with a keyhole. */
@Composable
private fun LockIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.13f
        drawArc(
            color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.27f, h * 0.08f),
            size = Size(w * 0.46f, h * 0.46f),
            style = Stroke(stroke),
        )
        drawLine(color, Offset(w * 0.27f, h * 0.31f), Offset(w * 0.27f, h * 0.46f), stroke)
        drawLine(color, Offset(w * 0.73f, h * 0.31f), Offset(w * 0.73f, h * 0.46f), stroke)
        drawRoundRect(color, Offset(w * 0.14f, h * 0.44f), Size(w * 0.72f, h * 0.5f), CornerRadius(w * 0.1f))
        drawCircle(Pastel.White, w * 0.07f, Offset(w * 0.5f, h * 0.66f))
    }
}

/** A play triangle, pointing right, with rounded corners; nudged right so it looks centred. */
@Composable
private fun PlayIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val triangle = Path().apply {
            moveTo(w * 0.22f, h * 0.1f)
            lineTo(w * 0.92f, h * 0.5f)
            lineTo(w * 0.22f, h * 0.9f)
            close()
        }
        drawPath(triangle, color)
        drawPath(triangle, color, style = Stroke(w * 0.12f, join = StrokeJoin.Round))
    }
}

/** Three thick bars with round ends: a list. */
@Composable
private fun MenuIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.height * 0.16f
        val inset = stroke / 2
        for (y in listOf(0.18f, 0.5f, 0.82f)) {
            drawLine(color, Offset(inset, size.height * y), Offset(size.width - inset, size.height * y), stroke, StrokeCap.Round)
        }
    }
}

/** A plus, drawn so it sits in the middle (the font's sits low): two thick bars with round ends. */
@Composable
private fun PlusIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.22f
        val inset = stroke / 2
        drawLine(color, Offset(inset, center.y), Offset(size.width - inset, center.y), stroke, StrokeCap.Round)
        drawLine(color, Offset(center.x, inset), Offset(center.x, size.height - inset), stroke, StrokeCap.Round)
    }
}

/** A gear, for settings: a solid wheel with eight broad teeth and a hole in the middle. */
@Composable
private fun GearIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2
        val teeth = Path()
        for (i in 0 until 8) {
            val tooth = Path().apply {
                addRoundRect(RoundRect(c.x - r * 0.17f, c.y - r, c.x + r * 0.17f, c.y, CornerRadius(r * 0.06f)))
                transform(Matrix().apply {
                    translate(c.x, c.y)
                    rotateZ(i * 45f)
                    translate(-c.x, -c.y)
                })
            }
            teeth.op(teeth, tooth, PathOperation.Union)
        }
        val wheel = Path().apply { addOval(Rect(c, r * 0.74f)) }
        val hole = Path().apply { addOval(Rect(c, r * 0.3f)) }
        val gear = Path().apply { op(teeth, wheel, PathOperation.Union) }
        drawPath(Path().apply { op(gear, hole, PathOperation.Difference) }, color)
    }
}

/** A trash can: a lid with a handle, over a bin with two slots. */
@Composable
private fun TrashIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.11f
        // The handle and the lid.
        drawRoundRect(color, Offset(w * 0.37f, h * 0.06f), Size(w * 0.26f, h * 0.14f), CornerRadius(stroke / 2))
        drawRoundRect(color, Offset(w * 0.1f, h * 0.17f), Size(w * 0.8f, stroke), CornerRadius(stroke / 2))
        // The bin, with two slots cut out of it.
        val bin = Path().apply {
            addRoundRect(RoundRect(w * 0.2f, h * 0.34f, w * 0.8f, h * 0.95f, CornerRadius(w * 0.1f)))
        }
        val slots = Path().apply {
            addRoundRect(RoundRect(w * 0.37f, h * 0.45f, w * 0.37f + stroke * 0.8f, h * 0.84f, CornerRadius(stroke)))
            addRoundRect(RoundRect(w * 0.63f - stroke * 0.8f, h * 0.45f, w * 0.63f, h * 0.84f, CornerRadius(stroke)))
        }
        drawPath(Path().apply { op(bin, slots, PathOperation.Difference) }, color)
    }
}

/** Three dots, one above another: the sign that there's a menu. Tapping them calls [onClick]. */
@Composable
private fun MenuDots(color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick).semantics { contentDescription = "More" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) {
            for (dot in 0..2) drawCircle(color, size.width * 0.1f, Offset(size.width / 2, size.height * (0.2f + 0.3f * dot)))
        }
    }
}

/** The label of a line of the learner's that can be edited. */
private const val HEARD_LABEL = "What the tutor heard"

/** Shown from the ⓘ on a line of the learner's that can be edited. */
private const val HEARD_INFO =
    "While we strive for accuracy, no speech-to-text model is perfect. If you were misheard feel free to edit your reply."

/** An i in a circle, opening [info] in a small window. */
@Composable
private fun InfoButton(info: String, color: Color) {
    var open by remember { mutableStateOf(false) }
    Box(
        Modifier.size(24.dp).clip(CircleShape).clickable { open = true }.semantics { contentDescription = "About this" },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(16.dp).border(1.5.dp, color, CircleShape), contentAlignment = Alignment.Center) {
            Text("i", fontSize = 11.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
    if (open) {
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Text(
                info,
                fontSize = 15.sp,
                color = Pastel.Ink,
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
                    .card(Pastel.White, Pastel.Violet, RoundedCornerShape(30.dp), borderWidth = 2.dp)
                    .padding(20.dp),
            )
        }
    }
}

@Composable
private fun Bubble(
    text: String,
    mine: Boolean,
    label: String?,
    detail: String? = null,
    onWord: ((word: String, sentence: String) -> Unit)? = null,
    /** Actions offered in a menu, opened from three dots at the bubble's top right. */
    menu: List<Pair<String, () -> Unit>>? = null,
    /** Shown in a small window from an ⓘ at the bubble's top left. */
    info: String? = null,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val shape = if (mine) {
        RoundedCornerShape(topStart = 24.dp, topEnd = 6.dp, bottomEnd = 24.dp, bottomStart = 24.dp)
    } else {
        RoundedCornerShape(topStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 24.dp)
    }
    val ink = if (mine) Pastel.VioletInk else Pastel.Ink
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Box {
            Column(
                Modifier
                    .widthIn(max = 310.dp)
                    .card(
                        background = if (mine) Pastel.VioletSoft else Pastel.White,
                        border = if (mine) Pastel.Violet else Pastel.OutlineSoft,
                        shape = shape,
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // The label leaves room for the menu's dots beside it.
                if (label != null || info != null) {
                    Row(Modifier.padding(end = if (menu != null) 28.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (info != null) {
                            InfoButton(info, Pastel.VioletDark)
                            Spacer(Modifier.width(4.dp))
                        }
                        if (label != null) {
                            if (mine) SmallLabel(label, Pastel.VioletDark) else Tag(label)
                        }
                    }
                }
                // With no label above it, the text leaves room for the menu's dots instead.
                Box(Modifier.padding(end = if (menu != null && label == null && info == null) 28.dp else 0.dp)) {
                    if (onWord != null) {
                        TappableText(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ink, onWord = { w, sentence, _ -> onWord(w, sentence) })
                    } else {
                        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ink)
                    }
                }
                detail?.takeIf { it.isNotBlank() }?.let {
                    if (!mine) HorizontalDivider(Modifier.padding(top = 4.dp), color = Pastel.SurfaceLow)
                    Text(it, fontSize = 13.sp, color = if (mine) Pastel.VioletDark else Pastel.InkSoft)
                }
            }
            if (menu != null) {
                Box(Modifier.align(Alignment.TopEnd).padding(top = 2.dp, end = 2.dp)) {
                    MenuDots(ink, { menuOpen = true })
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        menu.forEach { (label, action) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = { menuOpen = false; action() })
                        }
                    }
                }
            }
        }
    }
}

/**
 * The conversation's line above the talk button: what to do, or, while the app is busy, exactly what
 * it's doing, with the seconds counting up once it has taken 3 s (not while listening).
 */
@Composable
private fun HintLine(vm: AppViewModel, modifier: Modifier = Modifier) {
    val counting = vm.busy != Busy.Idle && vm.busy != Busy.Listening
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(counting, vm.status) {
        while (counting) {
            now = SystemClock.elapsedRealtime()
            delay(200)
        }
    }
    val seconds = (now - vm.status.since) / 1000
    Text(
        if (counting && seconds >= 3) "${vm.hint} $seconds s" else vm.hint,
        fontSize = 12.sp,
        color = Pastel.InkSoft,
        modifier = modifier,
    )
}

/** The phrase to say; with [hidden], its text is kept back so it's repeated by ear. */
@Composable
private fun SayCard(item: ChatItem.Say, language: String?, hidden: Boolean, onWord: (word: String, sentence: String) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .card(Pastel.PrimaryContainer, Pastel.Primary, RoundedCornerShape(26.dp), borderWidth = 2.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Pastel.PrimaryDark))
            SmallLabel(if (language == null) "Say:" else "Say in $language:")
        }
        if (item.phrase.isEmpty()) {
            Text("…", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Pastel.PrimaryInk)
        } else if (hidden) {
            Text("Listen, then say what you heard.", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Pastel.PrimaryInk)
        } else {
            TappableText(item.phrase, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Pastel.PrimaryInk, onWord = { w, sentence, _ -> onWord(w, sentence) })
        }
        Text("“${item.english}”", fontSize = 13.sp, color = Pastel.PrimaryDark)
    }
}

/** How many runs of missed words a try's card spells out. */
private const val MISSED_RUNS_SHOWN = 3

/** How one try at the phrase went; tapping it opens the practice window. */
@Composable
private fun AttemptCard(item: ChatItem.Attempt, enabled: Boolean, onOpen: (position: Int?) -> Unit) {
    val r = item.result
    val accent = if (r.passed) Pastel.Primary else Pastel.Cta
    val ink = if (r.passed) Pastel.PrimaryInk else Pastel.CtaInk
    Column(
        Modifier
            .fillMaxWidth()
            .card(if (r.passed) Pastel.PrimarySoft else Pastel.CtaContainer, accent, RoundedCornerShape(26.dp), borderWidth = if (r.passed) 2.dp else 1.dp)
            .clickable(enabled = enabled) { onOpen(null) }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.size(28.dp).clip(if (r.passed) CircleShape else RoundedCornerShape(10.dp))
                    .background(if (r.passed) Pastel.PrimaryDark else Pastel.Cta),
                contentAlignment = Alignment.Center,
            ) {
                Text(if (r.passed) "✓" else "!", color = if (r.passed) Pastel.White else Pastel.CtaInk, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                if (r.passed) "Correct!" else "Not quite. Listen and try again.",
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ink,
            )
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Pastel.White.copy(alpha = 0.75f)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // The phrase, its right words green and its wrong words red; a word opens the practice
            // window on it.
            TappableText(
                item.phrase,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = ink,
                right = r.words.indices.filter { r.words[it].passed }.toSet(),
                wrong = r.words.indices.filter { !r.words[it].passed }.toSet(),
                onWord = { _, _, at -> if (enabled) onOpen(at) },
            )
            // The sounds only for the words missed: each run of neighbouring wrong words, with what
            // was expected and what was heard. The rest is in the practice window.
            val missed = buildList {
                var from = 0
                while (from < r.words.size) {
                    var to = from
                    while (to < r.words.size && !r.words[to].passed) to++
                    if (to > from) add(r.words.subList(from, to))
                    from = to + 1
                }
            }
            missed.take(MISSED_RUNS_SHOWN).forEach { run ->
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(color = Pastel.Wrong, fontWeight = FontWeight.Bold)) { append(run.joinToString(" ") { it.word }) }
                        withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp)) {
                            withStyle(SpanStyle(color = Pastel.PrimaryDark)) {
                                append("  expected /${run.joinToString(" ") { it.expected.joinToString("").replace("▁", "") }}/")
                            }
                            withStyle(SpanStyle(color = Pastel.VioletDark)) {
                                append("  heard /${run.joinToString(" ") { it.heard }.trim().ifEmpty { "—" }}/")
                            }
                        }
                    },
                    fontSize = 13.sp,
                )
            }
            if (missed.size > MISSED_RUNS_SHOWN) {
                Text("and ${missed.size - MISSED_RUNS_SHOWN} more", fontSize = 12.sp, color = Pastel.InkSoft)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScoreMeter("Words", r.wordScore, Pastel.PrimaryDark, Modifier.weight(1f))
            ScoreMeter("Sounds", r.soundScore, Pastel.VioletDark, Modifier.weight(1f))
        }
        if (enabled) Text("Tap for word by word and practice ›", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Pastel.InkSoft)
    }
}

/**
 * The practice window for an attempt: each word's expected and heard sounds and its score, with
 * the correct word and what was heard to play, the learner's whole try to play back, and hold-to-talk
 * buttons to say the picked word or the whole phrase again. Tries here are graded only.
 */
@Composable
private fun PracticeWindow(vm: AppViewModel, p: AppViewModel.Practice) {
    val words = p.result.words
    val i = p.position.coerceIn(0, (words.size - 1).coerceAtLeast(0))
    val w = words.getOrNull(i) ?: return
    val idle = vm.busy == Busy.Idle
    PopupCard(
        if (p.result.passed) "Practice · Correct" else "Practice · Not quite",
        vm::closePractice,
        closeStyle = PillStyle.Outline,
        headerSpacing = 8.dp,
        // Swiping moves between the words, as the arrows do.
        onSwipe = if (words.size > 1) { onwards -> vm.practiceSelect(if (onwards) i + 1 else i - 1) } else null,
        header = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ScoreMeter("Words", p.result.wordScore, Pastel.PrimaryDark, Modifier.weight(1f))
                ScoreMeter("Sounds", p.result.soundScore, Pastel.VioletDark, Modifier.weight(1f))
            }
            p.note?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Pastel.PrimaryInk) }
            if (p.hasRecording) PillButton("▶ My whole try", { vm.playMyRecording() }, PillStyle.Outline, idle)
        },
    ) {
        val heardWord = w.heardWord
        // Omnilingual heard a different word in its place.
        val heardOther = heardWord != null && Matching.normalize(heardWord) != Matching.normalize(w.word)
        // The picked word.
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(w.word, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Pastel.PrimaryInk, modifier = Modifier.weight(1f))
            if (words.size > 1) {
                ChevronButton(Chevron.Left, onClick = { vm.practiceSelect(i - 1) })
                ChevronButton(Chevron.Right, onClick = { vm.practiceSelect(i + 1) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Sounds ${(w.score * 100).roundToInt()}%",
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Pastel.VioletDark,
            )
            when {
                w.passed -> Tag("right", Pastel.PrimaryContainer, Pastel.PrimaryDark)
                heardWord == null -> Tag("not heard", Pastel.SurfaceContainer, Pastel.InkSoft)
                // Tapping it says the word that was heard.
                heardOther -> Tag("▶ heard “$heardWord”", Pastel.CtaContainer, Pastel.CtaDark) {
                    if (idle) vm.hearWord(heardWord, false)
                }
                else -> Tag("word right, sounds off", Pastel.CtaContainer, Pastel.CtaDark)
            }
        }
        // The expected sounds beside the heard ones; tapping either says it.
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SoundBox(
                "Expected", w.expected.joinToString("").replace("▁", ""), Pastel.PrimaryContainer, Pastel.PrimaryDark,
                Modifier.weight(1f).fillMaxHeight(), enabled = idle, onPlay = { vm.hearWord(w.word, false) },
            )
            SoundBox(
                "Heard", w.heard, Pastel.VioletContainer, Pastel.VioletDark,
                Modifier.weight(1f).fillMaxHeight(), enabled = idle, onPlay = if (w.heard.isEmpty()) null else ({ vm.saySounds(w.heard) }),
            )
        }
        p.wordTries[i]?.let { t ->
            Column(
                Modifier.fillMaxWidth().card(Pastel.VioletContainer, Pastel.Violet, RoundedCornerShape(16.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("This word on its own: ${t.latest}% · best ${t.best}%", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Pastel.VioletInk)
                Text("Heard /${t.heard.ifEmpty { "—" }}/", fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Pastel.VioletDark)
            }
        }
        // The word itself: how it's said on its own, and what it means.
        p.info?.let { info ->
            Column(
                Modifier.fillMaxWidth().card(Pastel.White, shape = RoundedCornerShape(16.dp)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WordPronunciation(info, respell = vm.own.code == DEFAULT_OWN)
                // Scrolls on its own, so a long entry never pushes the rest of the window away.
                WordMeaning(info, appBusy = !idle, vm.own, maxHeight = 200.dp)
            }
        }
        // The phrase: tap a word to pick it.
        Column(Modifier.fillMaxWidth().card(Pastel.SurfaceLow, shape = RoundedCornerShape(16.dp)).padding(12.dp)) {
            SmallLabel("The phrase:", Pastel.InkSoft)
            Spacer(Modifier.height(4.dp))
            TappableText(
                p.phrase,
                fontSize = 15.sp,
                color = Pastel.Ink,
                highlight = i,
                wrong = words.indices.filter { !words[it].passed }.toSet(),
                onWord = { _, _, at -> vm.practiceSelect(at) },
            )
        }
        // Practise: the picked word on its own, or the whole phrase again.
        Text(
            if (idle) "Tap a button and speak" else vm.busy.label,
            fontSize = 12.sp,
            color = Pastel.InkSoft,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TapToTalk(
                "Say “${w.word}”", Pastel.Cta, Pastel.CtaInk, vm, Modifier.weight(1f),
            ) { vm.startPracticeTalking(AppViewModel.PracticeTarget.Word) }
            TapToTalk(
                "Say the phrase", Pastel.Primary, Pastel.PrimaryInk, vm, Modifier.weight(1f),
            ) { vm.startPracticeTalking(AppViewModel.PracticeTarget.Phrase) }
        }
    }
}

/**
 * Beginner's word-by-word step, a page of its own in the conversation's place: the phrase at the
 * top with the words done in green, then the word to say, how it's said (respelling, IPA) and what
 * it means, and the sounds the app expects and the sounds it heard in the last try. There's no closing it:
 * each word said right moves on to the next (Skip is offered after two failed tries), and after
 * the last the conversation comes back for the whole phrase. Back leaves the conversation; the
 * word reached is kept for continuing.
 */
@Composable
private fun WordWalkScreen(vm: AppViewModel, w: AppViewModel.WordWalk) {
    BackHandler(onBack = vm::goHome)
    val idle = vm.busy == Busy.Idle
    val word = w.word
    AppScreen(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Pastel.PrimaryDark))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Word by word" + (vm.language?.let { " · ${it.englishName}" } ?: ""),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                Text("${w.position + 1} of ${w.words.size}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Pastel.InkSoft)
            }
            Spacer(Modifier.height(10.dp))
            ProgressBar(w.position.toFloat() / w.words.size)
        },
        dock = {
            Text(
                if (idle) "Tap the button and say “${word.word}”" else vm.busy.label,
                fontSize = 12.sp,
                color = Pastel.InkSoft,
                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
            )
            MicButton(vm, onStart = vm::startWalkTalking)
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // At the top, the phrase: the words done in green and the one to say picked out.
            Column(Modifier.fillMaxWidth().card(Pastel.SurfaceLow, shape = RoundedCornerShape(18.dp)).padding(14.dp)) {
                SmallLabel("The phrase", Pastel.InkSoft)
                Spacer(Modifier.height(6.dp))
                TappableText(
                    w.phrase,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Pastel.Ink,
                    highlight = w.position,
                    right = (0 until w.position).toSet(),
                    onWord = { _, _, _ -> },
                )
            }
            w.note?.let {
                Text(
                    it,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Pastel.InkSoft,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
            // The word, and how it's said.
            Text(
                word.word,
                fontSize = 44.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Pastel.PrimaryInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
            Column(
                Modifier.align(Alignment.CenterHorizontally),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                w.info?.let { WordPronunciation(it, respell = vm.own.code == DEFAULT_OWN, large = true) }
            }
            Box(Modifier.align(Alignment.CenterHorizontally)) {
                HearButtons("Hear it:", onHear = { slow -> vm.hearWord(word.word, slow) })
            }
            // The sounds the app expects, and those it heard in the last try; tapping either says it.
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SoundBox(
                    "Expected", word.shown.joinToString("").replace("▁", ""), Pastel.PrimaryContainer, Pastel.PrimaryDark,
                    Modifier.weight(1f).fillMaxHeight(), enabled = idle, onPlay = vm::hearWalkWord,
                )
                if (w.heard.isNotEmpty()) {
                    SoundBox(
                        "Heard", w.heard, Pastel.VioletContainer, Pastel.VioletDark,
                        Modifier.weight(1f).fillMaxHeight(), enabled = idle, onPlay = { vm.saySounds(w.heard) },
                    )
                }
            }
            if (w.fails >= AppViewModel.SKIP_AFTER_FAILS) {
                Box(Modifier.align(Alignment.CenterHorizontally)) { LinkButton("Skip this word", vm::skipWalkWord) }
            }
            // What the word means.
            w.info?.let { info ->
                Column(
                    Modifier.fillMaxWidth().card(Pastel.White, shape = RoundedCornerShape(18.dp)).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SmallLabel("Meaning", Pastel.InkSoft)
                    WordMeaning(info, appBusy = !idle, vm.own)
                }
            }
        }
    }
}

/**
 * A talk button for the practice window: a tap starts listening (with a spinner until the
 * microphone is recording), a second tap stops it, then [vm] grades it. Of the window's buttons,
 * only the one tapped shows that it's listening.
 */
@Composable
private fun TapToTalk(label: String, fill: Color, ink: Color, vm: AppViewModel, modifier: Modifier, onStart: () -> Unit) {
    val askPermission = rememberMicPermission()
    var mine by remember { mutableStateOf(false) }
    LaunchedEffect(vm.busy) { if (vm.busy != Busy.MicStarting && vm.busy != Busy.Listening) mine = false }
    val listening = mine && vm.busy == Busy.Listening
    val starting = mine && vm.busy == Busy.MicStarting
    val enabled = vm.busy == Busy.Idle || listening || starting
    val currentStart by rememberUpdatedState(onStart)
    Column(
        modifier
            .height(72.dp)
            .card(
                background = when {
                    listening -> if (fill == Pastel.Cta) Pastel.CtaPressed else Pastel.PrimarySoft
                    enabled -> fill
                    else -> Pastel.White
                },
                border = if (enabled) Pastel.White else Pastel.OutlineSoft,
                shape = RoundedCornerShape(22.dp),
                borderWidth = 2.dp,
            )
            .clickable(enabled = enabled) {
                if (askPermission()) {
                    vm.tapTalk {
                        mine = true
                        currentStart()
                    }
                }
            },
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val content = if (enabled) ink else Pastel.Outline
        if (starting) {
            CircularProgressIndicator(Modifier.size(20.dp), color = content, strokeWidth = 2.5.dp)
        } else {
            MicIcon(content, Modifier.size(22.dp))
        }
        Text(
            when {
                starting -> "Wait…"
                listening -> "Tap to stop"
                else -> label
            },
            color = content,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun ScoreMeter(label: String, score: Double, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(16.dp)).background(Pastel.White).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Pastel.InkSoft)
        Text("${(score * 100).toInt()}%", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = color)
    }
}

/**
 * A box of sounds (IPA) under a [label], in the fixed-width face. With [onPlay] it's a button that
 * says them, marked with a play triangle.
 */
@Composable
private fun SoundBox(
    label: String,
    sounds: String,
    background: Color,
    ink: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onPlay: (() -> Unit)?,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(background)
            .then(if (onPlay != null) Modifier.clickable(enabled = enabled, onClick = onPlay) else Modifier)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SmallLabel(label, ink, Modifier.weight(1f))
            if (onPlay != null) Text("▶", fontSize = 13.sp, color = ink.copy(alpha = if (enabled) 1f else 0.4f))
        }
        Text("/${sounds.ifEmpty { "—" }}/", fontSize = 15.sp, fontFamily = FontFamily.Monospace, color = ink)
    }
}

/**
 * Text whose words can be tapped. Each tap reports the word and the whole text (its sentence).
 * Languages written without spaces (such as Chinese) are tappable character by character.
 */
@Composable
private fun TappableText(
    text: String,
    fontSize: TextUnit,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    /** The position (among the words) of a word to pick out, if any. */
    highlight: Int? = null,
    /** The positions of words said right: written and underlined in green. */
    right: Set<Int> = emptySet(),
    /** The positions of words said wrong: written and underlined in red. */
    wrong: Set<Int> = emptySet(),
    onWord: (word: String, sentence: String, position: Int) -> Unit,
) {
    val currentOnWord by rememberUpdatedState(onWord)
    // The colour that marks the word at a position as right or wrong, if it's marked.
    fun mark(position: Int): Color? = when (position) {
        in wrong -> Pastel.Wrong
        in right -> Pastel.Right
        else -> null
    }
    val (annotated, wordRanges) = remember(text, highlight, right, wrong) {
        tappableAnnotated(text, highlight, ::mark) { word, position -> currentOnWord(word, text, position) }
    }
    // A dotted underline under each tappable word, so it's clear they can be tapped.
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val density = LocalDensity.current
    Text(
        annotated,
        fontSize = fontSize,
        fontWeight = fontWeight,
        color = color,
        lineHeight = fontSize * 1.45f,
        onTextLayout = { layout = it },
        modifier = Modifier.drawBehind {
            val l = layout ?: return@drawBehind
            if (l.layoutInput.text.text != annotated.text) return@drawBehind
            val stroke = with(density) { 2.dp.toPx() }
            val dots = PathEffect.dashPathEffect(floatArrayOf(stroke, stroke * 1.5f))
            for ((position, range) in wordRanges.withIndex()) {
                if (range.isEmpty()) continue
                val line = l.getLineForOffset(range.first)
                val left = l.getHorizontalPosition(range.first, usePrimaryDirection = true)
                val right = l.getHorizontalPosition(range.last + 1, usePrimaryDirection = true)
                val y = l.getLineBottom(line) - stroke
                drawLine(
                    color = mark(position) ?: Pastel.VioletDark,
                    start = Offset(minOf(left, right), y),
                    end = Offset(maxOf(left, right), y),
                    strokeWidth = stroke,
                    pathEffect = dots,
                )
            }
        },
    )
}

/**
 * [text] with each word a link that calls [onWord] with the word and its position among the
 * words (the order of [wordsOf]), plus the range of each word. The word at [highlight] is
 * picked out, and a word [mark] gives a colour for is written in it.
 */
private fun tappableAnnotated(
    text: String,
    highlight: Int?,
    mark: (position: Int) -> Color?,
    onWord: (word: String, position: Int) -> Unit,
): Pair<AnnotatedString, List<IntRange>> {
    val linkStyle = TextLinkStyles(style = SpanStyle(textDecoration = TextDecoration.None))
    val picked = SpanStyle(fontWeight = FontWeight.Bold, color = Pastel.VioletDark, background = Pastel.VioletContainer)
    val wordRanges = mutableListOf<IntRange>()
    val annotated = buildAnnotatedString {
        var last = 0
        for ((range, word) in wordSpans(text)) {
            append(text.substring(last, range.first))
            val position = wordRanges.size
            withLink(LinkAnnotation.Clickable(word, linkStyle) { onWord(word, position) }) {
                val colour = mark(position)
                val style = when {
                    position == highlight -> if (colour != null) picked.copy(color = colour) else picked
                    colour != null -> SpanStyle(color = colour)
                    else -> null
                }
                if (style != null) withStyle(style) { append(word) } else append(word)
            }
            wordRanges += range
            last = range.last + 1
        }
        append(text.substring(last))
    }
    return annotated to wordRanges
}

/** A dictionary download in progress, or the offer of a newer dictionary. */
@Composable
private fun DictionaryStatus(vm: AppViewModel) {
    val progress = vm.dictionaryProgress
    val offer = vm.dictionaryOffer
    if (progress != null) {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text("Downloading the dictionary…", fontSize = 12.sp, color = Pastel.InkSoft)
            ProgressBar(progress, Modifier.padding(top = 4.dp))
        }
    } else if (offer != null) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "A newer dictionary is available (${"%.0f".format(offer.bytes / 1e6)} MB).",
                fontSize = 12.sp,
                color = Pastel.InkSoft,
                modifier = Modifier.weight(1f),
            )
            LinkButton("Update", vm::updateDictionary)
        }
    }
}

/** How a [PopupCard] is coloured: its border, its header's background, and the header's label. */
private data class PopupStyle(val border: Color, val header: Color, val ink: Color)

/**
 * A bubble laid over the screen, nearly as wide as it: a coloured header with a [label] and
 * [header] content, then the [body] and a Close button. The word bubble, the practice window and
 * the conversation settings are all one of these.
 */
@Composable
private fun PopupCard(
    label: String,
    onClose: () -> Unit,
    style: PopupStyle = PopupStyle(Pastel.Primary, Pastel.PrimaryContainer, Pastel.PrimaryDark),
    closeStyle: PillStyle = PillStyle.Cta,
    headerSpacing: Dp = 6.dp,
    /** Called when the bubble is swiped sideways: true for a swipe to the left (onwards), false to the right (back). */
    onSwipe: ((onwards: Boolean) -> Unit)? = null,
    header: @Composable ColumnScope.() -> Unit = {},
    body: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .card(Pastel.White, style.border, RoundedCornerShape(30.dp), borderWidth = 2.dp)
                .sidewaysSwipe(onSwipe)
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                Modifier.fillMaxWidth().background(style.header).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(headerSpacing),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(style.ink))
                    SmallLabel(label, style.ink)
                }
                header()
            }
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                body()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PillButton("Close", onClose, closeStyle)
                }
            }
        }
    }
}

/**
 * Calls [onSwipe] when a finger is dragged sideways across this and let go: true for a swipe to the
 * left (onwards), false to the right (back). Does nothing without [onSwipe].
 */
@Composable
private fun Modifier.sidewaysSwipe(onSwipe: ((onwards: Boolean) -> Unit)?): Modifier {
    if (onSwipe == null) return this
    val current by rememberUpdatedState(onSwipe)
    val far = with(LocalDensity.current) { 56.dp.toPx() }
    return pointerInput(Unit) {
        var dragged = 0f
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd = { if (abs(dragged) >= far) current(dragged < 0) },
            onDragCancel = { dragged = 0f },
        ) { _, amount -> dragged += amount }
    }
}

/**
 * The bubble for a tapped word: meaning, pronunciation guide and Normal/Slow playback. The other
 * words of the sentence can be tapped in it, or stepped through with the arrows or by swiping
 * sideways (both wrap around).
 */
@Composable
private fun WordBubble(
    lookup: WordLookup,
    appBusy: Boolean,
    /** The learner's own language: English gets the "Sounds like" respelling. */
    own: Language,
    onLookUp: (word: String, sentence: String) -> Unit,
    /** Says a word, slowly or not; null where nothing is said (Text only). */
    onHear: ((String, Boolean) -> Unit)?,
    onClose: () -> Unit,
) {
    val words = remember(lookup.sentence) { wordsOf(lookup.sentence) }
    // Where the shown word is in the sentence; kept here so a word that appears twice is told apart.
    var position by remember(lookup.sentence) {
        mutableStateOf(words.indexOfFirst { it.equals(lookup.word, ignoreCase = true) }.coerceAtLeast(0))
    }
    // Shows the word at [i] (wrapping around) and says it at normal speed.
    fun show(i: Int) {
        if (words.isEmpty()) return
        position = Math.floorMod(i, words.size)
        onLookUp(words[position], lookup.sentence)
        onHear?.invoke(words[position], false)
    }
    PopupCard(
        "Word lookup",
        onClose,
        // Swiping moves between the words, as the arrows do.
        onSwipe = if (words.size > 1) { onwards -> show(if (onwards) position + 1 else position - 1) } else null,
        header = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    lookup.word,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Pastel.PrimaryInk,
                    modifier = Modifier.weight(1f),
                )
                if (words.size > 1) {
                    ChevronButton(Chevron.Left, onClick = { show(position - 1) })
                    ChevronButton(Chevron.Right, onClick = { show(position + 1) })
                }
            }
            WordPronunciation(lookup, respell = own.code == DEFAULT_OWN)
        },
    ) {
        // Scrolls on its own, so a long entry never pushes the rest of the bubble away.
        WordMeaning(lookup, appBusy, own, maxHeight = 240.dp)
        if (onHear != null) Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Pastel.Bg)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HearButtons("Hear it:", onHear = { slow -> onHear(lookup.word, slow) })
        }
        Column(Modifier.fillMaxWidth().card(Pastel.SurfaceLow, shape = RoundedCornerShape(16.dp)).padding(12.dp)) {
            SmallLabel("From the conversation:", Pastel.InkSoft)
            Spacer(Modifier.height(4.dp))
            TappableText(
                lookup.sentence,
                fontSize = 15.sp,
                color = Pastel.Ink,
                highlight = position,
                onWord = { _, _, i -> show(i) },
            )
        }
    }
}

/**
 * How a word is said: its English-style respelling ("Sounds like"), only when the learner's own
 * language is English ([respell]), and its IPA, labelled if generated.
 */
@Composable
private fun WordPronunciation(lookup: WordLookup, respell: Boolean, large: Boolean = false) {
    val size = if (large) 15.sp else 12.sp
    lookup.soundsLike?.takeIf { respell }?.let {
        Text(
            buildAnnotatedString {
                append("Sounds like: ")
                withStyle(SpanStyle(color = Pastel.Ink)) { append(it) }
            },
            fontSize = size,
            fontWeight = FontWeight.Bold,
            color = Pastel.PrimaryDark,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Pastel.White).padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
    lookup.sounds?.let {
        Text(
            if (lookup.soundsGenerated) "IPA (generated): /$it/" else "IPA: /$it/",
            fontSize = size,
            fontFamily = FontFamily.Monospace,
            color = Pastel.VioletDark,
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(Pastel.VioletContainer)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/**
 * A word's meaning: the dictionary's, a group per part of speech (in italics, then each meaning on
 * its own line), or Gemma's, labelled as generated; or a note while it's being looked up.
 */
@Composable
internal fun WordMeaning(lookup: WordLookup, appBusy: Boolean, own: Language, maxHeight: Dp? = null) {
    when {
        lookup.groups != null || lookup.meaning != null -> Box(Modifier.fillMaxWidth()) {
            // With [maxHeight], the meanings scroll on their own, so a long entry never pushes the
            // rest of the window away.
            val scroll = rememberScrollState()
            Column(
                Modifier.fillMaxWidth()
                    .then(if (maxHeight != null) Modifier.heightIn(max = maxHeight).verticalScroll(scroll) else Modifier),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val groups = lookup.groups
                if (groups == null) {
                    Text(lookup.meaning.orEmpty(), fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Pastel.Ink)
                } else {
                    groups.forEach { g ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            g.label?.let { Text(it, fontSize = 13.sp, fontStyle = FontStyle.Italic, color = Pastel.InkSoft) }
                            g.meanings.forEach { Text(it, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Pastel.Ink) }
                        }
                    }
                }
            }
            // Not before the first layout, when the scroll's extent isn't known yet.
            val overflowing = scroll.maxValue in 1 until Int.MAX_VALUE
            if (maxHeight != null) ScrollHint(overflowing && scroll.canScrollForward, Modifier.align(Alignment.BottomCenter))
        }
        lookup.loading -> Text(
            if (appBusy) "Will look this up once the app is free…" else "Looking up the meaning…",
            fontSize = 14.sp,
            color = Pastel.InkSoft,
        )
    }
    lookup.error?.let { PeachNotice(it) }
    if (lookup.fromDictionary) {
        HorizontalDivider(color = Pastel.SurfaceLow)
        // The dictionaries are English Wiktionary's, so their meanings are in English.
        Text(
            if (own.code == "en") Dictionary.CREDIT else "${Dictionary.CREDIT} · in English",
            fontSize = 11.sp,
            color = Pastel.InkSoft,
        )
    } else if (lookup.meaning != null) {
        HorizontalDivider(color = Pastel.SurfaceLow)
        Text("Meaning generated by Gemma", fontSize = 11.sp, color = Pastel.InkSoft)
    }
}

/**
 * A small "Scroll" pill with a down arrow, floating over the bottom of an area that scrolls: shown
 * only while there's more below, so it's gone when the area is scrolled to the bottom, or when
 * everything fits.
 */
@Composable
private fun ScrollHint(visible: Boolean, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible, modifier.padding(bottom = 4.dp), enter = fadeIn(tween(SCROLL_HINT_MS)), exit = fadeOut(tween(SCROLL_HINT_MS))) {
        Text(
            "Scroll ↓",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Pastel.PrimaryDark,
            modifier = Modifier
                .card(Pastel.White.copy(alpha = 0.95f), Pastel.OutlineSoft, CircleShape)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        )
    }
}

/** How long the scroll hint takes to fade in or out. */
private const val SCROLL_HINT_MS = 200

/** Edits the English line being practised; saving translates it again. */
@Composable
private fun EditLineDialog(
    original: String,
    /** The language the line is in, named in the field's placeholder. */
    own: Language,
    onSave: (String) -> Unit,
    onCancel: () -> Unit,
    saveLabel: String = "Translate again",
) {
    var text by remember { mutableStateOf(original) }
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = Pastel.White,
        titleContentColor = Pastel.Ink,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Edit what you said", fontWeight = FontWeight.ExtraBold) },
        text = { TypeField(text, { text = it }, own, Modifier.fillMaxWidth(), singleLine = false) },
        confirmButton = {
            PillButton(saveLabel, { onSave(text) }, enabled = text.isNotBlank() && text.trim() != original)
        },
        dismissButton = { LinkButton("Cancel", onCancel) },
    )
}

@Composable
private fun TypeField(
    value: String,
    onValueChange: (String) -> Unit,
    /** The language to type in, named in the placeholder. */
    own: Language,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text("Type in ${own.englishName}", color = Pastel.InkSoft) },
        singleLine = singleLine,
        shape = RoundedCornerShape(16.dp),
        colors = fieldColors(),
        modifier = modifier,
    )
}

/**
 * The text box in the learner's own language, or Hear again / Skip while practising a phrase. Free
 * talk has no text box: the learner speaks in the language. Text only's is in the language.
 */
@Composable
private fun LearningControls(vm: AppViewModel) {
    if (vm.busy != Busy.Idle) return
    if (vm.drillPhrase == null && vm.mode == Mode.FreeTalk) return
    // A phrase under way is skipped on the way into Text only (see AppViewModel.chooseMode).
    if (vm.drillPhrase != null && vm.mode == Mode.TextOnly) return
    if (vm.drillPhrase == null) {
        val textOnly = vm.mode == Mode.TextOnly
        var text by remember { mutableStateOf("") }
        fun send() {
            if (textOnly) vm.submitTyped(text) else vm.submitEnglish(text)
            text = ""
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TypeField(text, { text = it }, if (textOnly) vm.language ?: vm.own else vm.own, Modifier.weight(1f))
            PillButton("Send", ::send, enabled = text.isNotBlank())
        }
    } else {
        // Skip sits outside the scrolling row so it's always on screen.
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // With the voice turned off for the phrase, there's nothing to hear again.
            Box(Modifier.weight(1f)) { if (vm.phraseSpoken) HearButtons("Hear it:", vm::hearAgain) }
            if (vm.drillAttempts >= AppViewModel.SKIP_AFTER_FAILS) LinkButton("Skip", vm::skip)
        }
    }
}

/** A label with Normal and Slow playback buttons. */
@Composable
private fun HearButtons(label: String, onHear: (slow: Boolean) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Pastel.InkSoft)
        Spacer(Modifier.width(2.dp))
        PillButton("▶ Normal", { onHear(false) })
        PillButton("Slow", { onHear(true) }, PillStyle.Secondary)
    }
}

// ---- The quiz on the last conversation --------------------------------------------------------

/** Offers the quiz on the last conversation before a new one: Quiz or Skip. */
@Composable
internal fun QuizOfferDialog(vm: AppViewModel, offer: AppViewModel.QuizOffer) {
    // As wide as the app's other bubbles (see PopupCard).
    Dialog(onDismissRequest = vm::dismissQuizOffer, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .padding(16.dp)
                .fillMaxWidth()
                .card(Pastel.White, Pastel.Violet, RoundedCornerShape(30.dp), borderWidth = 2.dp)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("✦", fontSize = 14.sp, color = Pastel.VioletDark)
                SmallLabel("Quiz", Pastel.VioletDark)
            }
            Text("Quiz on your last conversation?", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = Pastel.Ink)
            val questions = if (offer.questions == 1) "1 question" else "${offer.questions} questions"
            Text(
                listOfNotNull(offer.summary, "$questions on the phrases you said.").joinToString(": "),
                fontSize = 13.sp,
                color = Pastel.InkSoft,
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                PillButton("Skip", vm::skipQuiz, PillStyle.Outline)
                PillButton("Quiz", vm::takeQuiz, PillStyle.Cta)
            }
        }
    }
}

/** The quiz: a page of its own, a question at a time. Back leaves it, and continuing comes back to it. */
@Composable
internal fun QuizScreen(vm: AppViewModel, q: Quiz) {
    BackHandler(onBack = vm::goHome)
    val idle = vm.busy == Busy.Idle
    val question = q.current
    val answer = vm.quizAnswer
    val language = vm.language
    AppScreen(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(Pastel.VioletDark))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Quiz" + (language?.let { " · ${it.englishName}" } ?: ""),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                )
                if (!q.finished) {
                    Text("${q.position + 1} of ${q.plan.size}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Pastel.InkSoft)
                }
            }
            Spacer(Modifier.height(10.dp))
            ProgressBar(if (q.plan.isEmpty()) 1f else q.position.toFloat() / q.plan.size)
        },
        dock = {
            when {
                q.finished -> CtaButton("Start a new conversation", vm::finishQuiz, Modifier.padding(vertical = 4.dp))
                question == null -> Text(
                    if (idle) "Preparing the question…" else vm.busy.label,
                    fontSize = 12.sp,
                    color = Pastel.InkSoft,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
                answer != null -> CtaButton(
                    if (q.position + 1 >= q.plan.size) "Done" else "Next",
                    vm::nextQuizQuestion,
                    Modifier.padding(vertical = 4.dp),
                    enabled = idle,
                )
                question is SpeakQuestion -> {
                    Text(
                        if (idle) "Tap the button and say it" else vm.busy.label,
                        fontSize = 12.sp,
                        color = Pastel.InkSoft,
                        modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                    )
                    MicButton(vm, onStart = vm::startQuizTalking)
                }
                else -> Text(
                    when (question) {
                        is OrderQuestion -> "Drag the words into order, then check"
                        is MatchQuestion -> "Tap a word, then its meaning"
                        is MistakeQuestion -> "Tap the word that's wrong"
                        is FinalsQuestion -> "Tap the words whose last consonant is said, then check"
                        else -> if (idle) "Pick an answer" else vm.busy.label
                    },
                    fontSize = 12.sp,
                    color = Pastel.InkSoft,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            vm.quizError?.let { PeachNotice(it) }
            when {
                q.finished -> Text(
                    "That's the end of the quiz.",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Pastel.Ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                )
                question != null -> {
                    SmallLabel(
                        if (question.kind == QuizKind.Article && language != null) articleTitle(language.articles) else question.kind.title,
                        Pastel.VioletDark,
                    )
                    when (question) {
                        is ChoiceQuestion -> ChoiceBody(vm, question, answer as? QuizAnswer.Chosen, idle)
                        is OrderQuestion -> DragToOrder(question, (answer as? QuizAnswer.Ordered)?.order) { vm.answerQuiz(QuizAnswer.Ordered(it)) }
                        is MatchQuestion -> MatchBody(question, answered = answer != null) { vm.answerQuiz(QuizAnswer.Matched) }
                        is SpeakQuestion -> SpeakBody(vm, question, answer as? QuizAnswer.Spoken, idle)
                        is MistakeQuestion -> MistakeBody(question, answer as? QuizAnswer.Tapped) { vm.answerQuiz(QuizAnswer.Tapped(it)) }
                        is FinalsQuestion -> FinalsBody(question, (answer as? QuizAnswer.Picked)?.positions) { vm.answerQuiz(QuizAnswer.Picked(it)) }
                    }
                    if (answer != null) QuizVerdict(isRight(question, answer))
                }
            }
        }
    }
}

/** Right or not, once a question is answered. */
@Composable
private fun QuizVerdict(right: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(if (right) Pastel.Right else Pastel.Wrong),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (right) "✓" else "✗", color = Pastel.White, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(if (right) "Right" else "Not quite", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = if (right) Pastel.Right else Pastel.Wrong)
    }
}

/** A tile's colours: right (green), wrong (red), picked (violet) or as it starts. */
private enum class TileState { Plain, Picked, Right, Wrong }

private fun Modifier.quizTile(state: TileState, shape: Shape = RoundedCornerShape(18.dp)): Modifier = when (state) {
    TileState.Plain -> card(Pastel.White, Pastel.OutlineSoft, shape)
    TileState.Picked -> card(Pastel.VioletContainer, Pastel.Violet, shape, borderWidth = 2.dp)
    TileState.Right -> card(Pastel.RightContainer, Pastel.Right, shape, borderWidth = 2.dp)
    TileState.Wrong -> card(Pastel.WrongContainer, Pastel.Wrong, shape, borderWidth = 2.dp)
}

private fun TileState.ink(): Color = when (this) {
    TileState.Right -> Pastel.Right
    TileState.Wrong -> Pastel.Wrong
    TileState.Picked -> Pastel.VioletDark
    TileState.Plain -> Pastel.Ink
}

/** A multiple-choice question: what's asked (shown, or said by the voice) and its options. */
@Composable
private fun ChoiceBody(
    vm: AppViewModel,
    question: ChoiceQuestion,
    answer: QuizAnswer.Chosen?,
    idle: Boolean,
    /** Whether to show what's asked; a lesson's tutor asks it instead. */
    showPrompt: Boolean = true,
    onChoose: (Int) -> Unit = { vm.answerQuiz(QuizAnswer.Chosen(it)) },
) {
    val spoken = question.spoken
    if (!showPrompt) {
        Unit
    } else if (spoken != null) {
        HearButtons("Hear it:", onHear = { slow -> vm.hearWord(spoken, slow) })
    } else {
        Text(
            question.shown,
            fontSize = if (wordsOf(question.shown).size > 1) 22.sp else 36.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Pastel.PrimaryInk,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
    }
    if (showPrompt) question.hint?.let { Text("“$it”", fontSize = 13.sp, color = Pastel.PrimaryDark, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
    question.options.forEachIndexed { i, option ->
        val state = when {
            answer == null -> TileState.Plain
            i == question.answer -> TileState.Right
            i == answer.option -> TileState.Wrong
            else -> TileState.Plain
        }
        Text(
            option,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = state.ink(),
            modifier = Modifier
                .fillMaxWidth()
                .quizTile(state)
                .clickable(enabled = answer == null && idle) { onChoose(i) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
        )
    }
}

/**
 * Put a sentence's words in order by dragging them: a word dropped onto another takes its place.
 * Once [answered] (the order checked), each word is green if it's in its place and red if not, and
 * the sentence is shown as it should be.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DragToOrder(question: OrderQuestion, answered: List<Int>?, debug: Boolean = false, onCheck: (List<Int>) -> Unit) {
    val order = remember(question) { mutableStateListOf<Int>().apply { addAll(question.start) } }
    // Where each place in the row is, in the row's coordinates, by position, not by word: the words
    // are drawn place by place in their order, so a word moved is drawn in its new place. (Drawn by
    // word, as keyed children, the row didn't lay out its words again when they were moved.)
    val slots = remember(question) { mutableStateMapOf<Int, Rect>() }
    var dragging by remember(question) { mutableStateOf<Int?>(null) }
    var pointer by remember(question) { mutableStateOf(Offset.Zero) }
    var grab by remember(question) { mutableStateOf(Offset.Zero) }
    // The word last swapped with: it's passed over until the finger leaves it, so the two don't
    // swap back and forth while the row lays itself out again.
    var lastSwap by remember(question) { mutableStateOf<Int?>(null) }
    // The drag test's (debug) view of a drag: the finger where the last event put it, the dragged
    // word's middle, the word under it, and how many moves there have been.
    var finger by remember(question) { mutableStateOf<Offset?>(null) }
    var middleSeen by remember(question) { mutableStateOf<Offset?>(null) }
    var overSeen by remember(question) { mutableStateOf<Int?>(null) }
    var moves by remember(question) { mutableStateOf(0) }
    val shown = answered ?: order
    question.hint?.let { Text("“$it”", fontSize = 14.sp, color = Pastel.PrimaryDark) }
    FlowRow(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 120.dp)
            .card(Pastel.SurfaceLow, shape = RoundedCornerShape(18.dp))
            .padding(12.dp)
            .pointerInput(question, answered == null) {
                if (answered != null) return@pointerInput
                detectDragGestures(
                    onDragStart = { at ->
                        val slot = slots.entries.firstOrNull { it.value.contains(at) }?.key
                        if (debug) {
                            finger = at
                            moves = 0
                        }
                        if (slot != null && slot in order.indices) {
                            dragging = order[slot]
                            pointer = at
                            grab = at - slots.getValue(slot).topLeft
                            lastSwap = null
                        }
                    },
                    onDrag = { change, amount ->
                        val id = dragging ?: return@detectDragGestures
                        change.consume()
                        pointer += amount
                        val mine = order.indexOf(id)
                        val rect = slots[mine] ?: return@detectDragGestures
                        // The word across from the middle of the dragged word, on the nearest line, not
                        // the word under the finger: a finger drifts up or down as it moves across.
                        val middle = pointer - grab + (rect.center - rect.topLeft)
                        val overSlot = slots.entries
                            .filter { (at, b) -> at != mine && at in order.indices && middle.x in b.left..b.right && abs(middle.y - b.center.y) < b.height }
                            .minByOrNull { abs(middle.y - it.value.center.y) }?.key
                        val over = overSlot?.let { order[it] }
                        if (debug) {
                            finger = change.position
                            middleSeen = middle
                            overSeen = over
                            moves++
                        }
                        if (over == null) {
                            lastSwap = null
                        } else if (over != lastSwap) {
                            val to = order.indexOf(over)
                            order.remove(id)
                            order.add(to, id)
                            lastSwap = over
                        }
                    },
                    onDragEnd = { dragging = null },
                    onDragCancel = { dragging = null },
                )
            }
            .drawWithContent {
                drawContent()
                if (debug) {
                    slots.values.forEach { drawRect(Color.Red, it.topLeft, it.size, style = Stroke(2.dp.toPx())) }
                    finger?.let { drawCircle(Color.Blue, 7.dp.toPx(), it) }
                    if (dragging != null) drawCircle(Color.Green, 5.dp.toPx(), pointer)
                    middleSeen?.let { drawCircle(Color.Red, 5.dp.toPx(), it) }
                }
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        shown.forEachIndexed { at, id ->
            val state = when {
                answered == null -> if (id == dragging) TileState.Picked else TileState.Plain
                question.words[id] == question.words[at] -> TileState.Right
                else -> TileState.Wrong
            }
            Text(
                question.words[id],
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (state == TileState.Plain) Pastel.PrimaryInk else state.ink(),
                modifier = Modifier
                    .onGloballyPositioned { slots[at] = it.boundsInParent() }
                    .zIndex(if (id == dragging) 1f else 0f)
                    .graphicsLayer {
                        // The dragged word follows the finger.
                        val b = slots[at]
                        if (id == dragging && b != null) {
                            translationX = pointer.x - grab.x - b.left
                            translationY = pointer.y - grab.y - b.top
                        }
                    }
                    .quizTile(state, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
    if (debug) {
        fun Offset?.shown() = this?.let { "(${it.x.roundToInt()}, ${it.y.roundToInt()})" } ?: "–"
        Text(
            "finger ${finger.shown()}  tracked ${pointer.shown()}  middle ${middleSeen.shown()}\n" +
                "dragging ${dragging?.let { question.words[it] } ?: "–"}  over ${overSeen?.let { question.words[it] } ?: "–"}  moves $moves\n" +
                "order ${order.joinToString(" ") { question.words[it] }}\n" +
                slots.entries.sortedBy { it.key }.joinToString("\n") { (at, r) ->
                    "place ${at + 1} (${order.getOrNull(at)?.let { question.words[it] } ?: "–"}): " +
                        "x ${r.left.roundToInt()}–${r.right.roundToInt()}, y ${r.top.roundToInt()}–${r.bottom.roundToInt()}"
                },
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            color = Pastel.Ink,
        )
    }
    if (answered == null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            PillButton("Check", { onCheck(order.toList()) }, PillStyle.Cta)
        }
    } else if (answered.map { question.words[it] } != question.words) {
        // As a sentence: its first word lower-cased for the question gets its capital back.
        Text(
            question.words.joinToString(" ").replaceFirstChar { it.uppercase() },
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Pastel.Right,
        )
    }
}

/** Match each word to its meaning: tap a word, then a meaning. A wrong pair flashes red. */
@Composable
private fun MatchBody(question: MatchQuestion, answered: Boolean, onDone: () -> Unit) {
    var word by remember(question) { mutableStateOf<Int?>(null) }
    var meaning by remember(question) { mutableStateOf<Int?>(null) }
    val matched = remember(question) { mutableStateListOf<Int>() }
    var wrong by remember(question) { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(wrong) {
        if (wrong != null) {
            delay(MATCH_WRONG_MS)
            wrong = null
        }
    }
    fun pair(w: Int, m: Int) {
        word = null
        meaning = null
        if (w == m) {
            matched += w
            if (matched.size == question.words.size) onDone()
        } else {
            wrong = w to m
        }
    }
    fun state(index: Int, picked: Int?, inWrong: Int?): TileState = when {
        index == inWrong -> TileState.Wrong
        index == picked -> TileState.Picked
        else -> TileState.Plain
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(0.8f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            question.words.forEachIndexed { i, w ->
                val s = state(i, word, wrong?.first)
                val pairColours = MATCH_COLOURS[i % MATCH_COLOURS.size].takeIf { answered || i in matched }
                Text(
                    w,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = pairColours?.ink ?: if (s == TileState.Plain) Pastel.PrimaryInk else s.ink(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(pairColours?.let { Modifier.pairTile(it) } ?: Modifier.quizTile(s, RoundedCornerShape(14.dp)))
                        .clickable(enabled = !answered && i !in matched) {
                            word = i
                            meaning?.let { pair(i, it) }
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
        }
        Column(Modifier.weight(1.2f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            question.shuffled.forEach { m ->
                val s = state(m, meaning, wrong?.second)
                val pairColours = MATCH_COLOURS[m % MATCH_COLOURS.size].takeIf { answered || m in matched }
                Text(
                    question.meanings[m],
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pairColours?.ink ?: s.ink(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(pairColours?.let { Modifier.pairTile(it) } ?: Modifier.quizTile(s, RoundedCornerShape(14.dp)))
                        .clickable(enabled = !answered && m !in matched) {
                            meaning = m
                            word?.let { pair(it, m) }
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                )
            }
        }
    }
}

/** A matched pair's colours: its tiles' background, border and text. */
private data class PairColours(val background: Color, val border: Color, val ink: Color)

/**
 * The colours matched pairs take, one per pair, so the word and its meaning are clearly together.
 * Not violet, which marks the tile picked.
 */
private val MATCH_COLOURS = listOf(
    PairColours(Pastel.PrimaryContainer, Pastel.Primary, Pastel.PrimaryDark),
    PairColours(Pastel.CtaContainer, Pastel.Cta, Pastel.CtaDark),
    PairColours(Pastel.RightContainer, Pastel.Right, Pastel.Right),
    PairColours(Pastel.PinkContainer, Pastel.Pink, Pastel.PinkDark),
    PairColours(Pastel.YellowContainer, Pastel.Yellow, Pastel.YellowDark),
)

private fun Modifier.pairTile(colours: PairColours): Modifier =
    card(colours.background, colours.border, RoundedCornerShape(14.dp), borderWidth = 2.dp)

/** How long a wrong pair stays red in a match-the-pairs question. */
private const val MATCH_WRONG_MS = 600L

/** Say a phrase from memory, given the learner's own line for it; once said, the phrase with its words marked. */
@Composable
private fun SpeakBody(vm: AppViewModel, question: SpeakQuestion, answer: QuizAnswer.Spoken?, idle: Boolean) {
    SmallLabel(vm.language?.let { "Say in ${it.englishName}:" } ?: "Say:", Pastel.InkSoft)
    Text("“${question.english}”", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Pastel.PrimaryInk)
    if (answer != null) {
        val r = answer.result
        Column(
            Modifier.fillMaxWidth().card(Pastel.SurfaceLow, shape = RoundedCornerShape(18.dp)).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // A word says itself when tapped.
            TappableText(
                question.phrase,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Pastel.PrimaryInk,
                right = r.words.indices.filter { r.words[it].passed }.toSet(),
                wrong = r.words.indices.filter { !r.words[it].passed }.toSet(),
                onWord = { w, _, _ -> if (idle) vm.hearWord(w, slow = false) },
            )
            HearButtons("Hear it:", onHear = { slow -> vm.hearWord(question.phrase, slow) })
        }
    }
}

/** Tap the word in the wrong form; once tapped, it's marked red and what it should be is shown. */
@Composable
private fun MistakeBody(question: MistakeQuestion, answer: QuizAnswer.Tapped?, onTap: (Int) -> Unit) {
    Column(
        Modifier.fillMaxWidth().card(Pastel.SurfaceLow, shape = RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TappableText(
            question.sentence,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Pastel.PrimaryInk,
            highlight = answer?.position?.takeIf { it != question.wrong },
            wrong = if (answer != null) setOf(question.wrong) else emptySet(),
            onWord = { _, _, at -> if (answer == null) onTap(at) },
        )
        question.hint?.let { Text("“$it”", fontSize = 13.sp, color = Pastel.PrimaryDark) }
    }
    if (answer != null) {
        val wrongWord = wordsOf(question.sentence).getOrNull(question.wrong) ?: ""
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = Pastel.Wrong, fontWeight = FontWeight.Bold)) { append(wrongWord) }
                append(" should be ")
                withStyle(SpanStyle(color = Pastel.Right, fontWeight = FontWeight.Bold)) { append(question.right) }
            },
            fontSize = 16.sp,
            color = Pastel.Ink,
        )
    }
}

/**
 * Tap the words whose last consonant is said: the words ending in a consonant are tiles that toggle.
 * Once checked, each tile is green if it was picked right (said and tapped, or silent and left) and
 * red if not, and each word's sounds in the sentence are listed with how its last consonant comes out.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinalsBody(question: FinalsQuestion, answered: Set<Int>?, onCheck: (Set<Int>) -> Unit) {
    val picked = remember(question) { mutableStateListOf<Int>() }
    val chosen = answered ?: picked.toSet()
    val words = wordsOf(question.sentence)
    Text("Tap the words whose last consonant is said.", fontSize = 14.sp, color = Pastel.InkSoft)
    FlowRow(
        Modifier.fillMaxWidth().card(Pastel.SurfaceLow, shape = RoundedCornerShape(18.dp)).padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        words.forEachIndexed { i, word ->
            if (i in question.candidates) {
                val state = when {
                    answered == null -> if (i in chosen) TileState.Picked else TileState.Plain
                    (i in chosen) == (i in question.said) -> TileState.Right
                    else -> TileState.Wrong
                }
                Text(
                    word,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state == TileState.Plain) Pastel.PrimaryInk else state.ink(),
                    modifier = Modifier
                        .quizTile(state, RoundedCornerShape(14.dp))
                        .clickable(enabled = answered == null) { if (i in picked) picked.remove(i) else picked.add(i) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            } else {
                Text(
                    word,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Pastel.InkSoft,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
    question.hint?.let { Text("“$it”", fontSize = 13.sp, color = Pastel.PrimaryDark) }
    if (answered == null) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            PillButton("Check", { onCheck(picked.toSet()) }, PillStyle.Cta)
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            question.candidates.forEachIndexed { n, i ->
                val outcome = question.finals[n]
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Pastel.PrimaryInk)) { append(words[i]) }
                        withStyle(SpanStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Pastel.PrimaryDark)) {
                            append("  /${question.sounds[n]}/  ")
                        }
                        append(
                            if (outcome == FinalSound.CarriedOver) {
                                words.getOrNull(i + 1)?.let { "carried onto “$it”" } ?: outcome.title
                            } else {
                                outcome.title
                            },
                        )
                    },
                    fontSize = 14.sp,
                    color = if (outcome == FinalSound.Silent) Pastel.InkSoft else Pastel.Ink,
                )
            }
        }
    }
}

// ---- Lessons --------------------------------------------------------------------------------

/** The Lessons page: the language first, then the topics and their lessons, done ones ticked. */
@Composable
internal fun LessonsScreen(vm: AppViewModel) {
    BackHandler(onBack = vm::goHome)
    AppScreen(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BackButton(vm::goHome)
                Text("Lessons", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.height(10.dp))
            HeaderNote("Everyday phrases for a first start: hear each one, say it, then say it from memory.")
        },
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 14.dp, bottom = 16.dp)) {
            val language = vm.lessonLanguage
            SmallLabel("Language", Pastel.InkSoft, Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(6.dp))
            LanguageDropdown(
                vm.languagesToLearn,
                language,
                onChoose = vm::chooseLessonLanguage,
                modifier = Modifier.padding(horizontal = 16.dp),
                enabled = vm.progress == null,
            )
            VoiceDownload(vm)
            if (language != null) {
                Lessons.topics.forEachIndexed { i, topic ->
                    val lessons = Lessons.offered(language, topic.lessons)
                    Spacer(Modifier.height(16.dp))
                    SmallLabel("${i + 1}. ${topic.title}", Pastel.InkSoft, Modifier.padding(horizontal = 20.dp))
                    Spacer(Modifier.height(6.dp))
                    Column(
                        Modifier.padding(horizontal = 16.dp).fillMaxWidth().card(Pastel.White, shape = RoundedCornerShape(20.dp)),
                    ) {
                        lessons.forEachIndexed { j, lesson ->
                            if (j > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(Pastel.SurfaceContainer))
                            LessonRow(lesson, done = lesson.id in vm.lessonsDone, enabled = vm.progress == null) {
                                vm.startLesson(language, lesson)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A lesson on the Lessons page: its title and how many phrases it has, ticked once it's done. */
@Composable
private fun LessonRow(lesson: Lesson, done: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(24.dp).clip(CircleShape).background(if (done) Pastel.Right else Pastel.SurfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (done) Text("✓", color = Pastel.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
        Column(Modifier.weight(1f)) {
            Text(lesson.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Pastel.Ink)
            val n = lesson.phrases.size
            Text(if (n == 1) "1 phrase" else "$n phrases", fontSize = 12.sp, color = Pastel.InkSoft)
        }
        Text("›", color = Pastel.InkSoft, fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

/**
 * A lesson under way, in its topic's chat: the tutor's lines, tips, the phrases taught and the
 * learner's replies, one after another, with the exercise to answer at the bottom.
 */
@Composable
internal fun LessonScreen(vm: AppViewModel, run: AppViewModel.LessonRun) {
    BackHandler(onBack = vm::leaveLesson)
    val idle = vm.busy == Busy.Idle
    val exercise = (run.step as? LessonStep.Exercise)?.takeIf { vm.lessonAnswer == null && vm.lessonReady }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (vm.lessonChat.size - 1).coerceAtLeast(0))
    // With tips turned off (Settings), the tip cards are left out.
    val shown = vm.lessonChat.withIndex().filter { vm.tipsOn || it.value !is LessonLine.Tip }
    // The learner's own words for a personal phrase, being edited.
    var editing by remember { mutableStateOf<Pair<Int, String>?>(null) }
    editing?.let { (index, original) ->
        EditLineDialog(original, vm.own, onSave = { vm.editYours(index, it); editing = null }, onCancel = { editing = null })
    }
    // A question waiting for its answer: an exercise, or one answered from memory once the tutor has asked it.
    val recalling = run.step is LessonStep.Recall && !vm.recalled && vm.lessonReady && !vm.lessonTyping
    val asking = exercise != null || recalling
    // Follows the chat as it grows, to the "…"; a question goes to the top of the screen with the
    // tutor's line asking it, so the chat above it, which may hold its answers, is out of sight.
    LaunchedEffect(vm.lessonChat.size, vm.lessonTyping, asking) {
        val target = if (asking) shown.size - 1 else listState.layoutInfo.totalItemsCount - 1
        if (target >= 0) listState.animateScrollToItem(target)
    }
    AppScreen(
        header = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BackButton(vm::leaveLesson)
                Column(Modifier.weight(1f)) {
                    SmallLabel("Lesson · ${run.language.englishName}", Pastel.InkSoft)
                    Text(run.lesson.title, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                }
                if (!run.finished) {
                    Text("${run.position + 1} of ${run.steps.size}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Pastel.InkSoft)
                }
            }
            Spacer(Modifier.height(10.dp))
            ProgressBar(if (run.steps.isEmpty()) 1f else run.position.toFloat() / run.steps.size)
        },
        dock = { LessonDock(vm, run, idle) },
    ) {
        // A question answered from memory, or an exercise, can't be scrolled back to the phrases until it's answered.
        val locked = (run.step is LessonStep.Recall && !vm.recalled) || exercise != null
        Box(Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                userScrollEnabled = !locked,
            ) {
                items(shown, key = { it.index }) { (index, line) ->
                    LessonLineView(
                        vm,
                        line,
                        idle,
                        onEdit = if (vm.yoursEditable(index)) { text -> editing = index to text } else null,
                        onDelete = if (vm.yoursDeletable(index)) { { vm.deleteYours(index) } } else null,
                    )
                }
                // Nothing in the chat fades in or out: a removed item fading out could be left drawn where it was.
                if (vm.lessonTyping) item(key = "typing") { TypingBubble() }
                if (exercise != null) {
                    item(key = "exercise-${run.position}") {
                        Column(
                            Modifier.fillMaxWidth().card(Pastel.White, Pastel.OutlineSoft, RoundedCornerShape(22.dp)).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            SmallLabel(exercise.question.kind.title, Pastel.VioletDark)
                            when (val question = exercise.question) {
                                is ChoiceQuestion -> ChoiceBody(vm, question, null, idle, showPrompt = false) { vm.answerLesson(QuizAnswer.Chosen(it)) }
                                is OrderQuestion -> DragToOrder(question, null) { vm.answerLesson(QuizAnswer.Ordered(it)) }
                                is MatchQuestion -> MatchBody(question, answered = false) { vm.answerLesson(QuizAnswer.Matched) }
                                else -> Unit
                            }
                        }
                    }
                }
                vm.lessonError?.let { item(key = "error") { PeachNotice(it) } }
                // Room below a question, so its line can be scrolled to the top of the screen.
                if (asking) item(key = "room") { Spacer(Modifier.fillParentMaxHeight()) }
            }
            if (locked) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                        .card(Pastel.White, Pastel.OutlineSoft, CircleShape)
                        .padding(7.dp),
                ) {
                    LockIcon(Pastel.InkSoft, Modifier.size(16.dp))
                }
            }
        }
    }
}

/** A line of a lesson's chat. */
@Composable
private fun LessonLineView(vm: AppViewModel, line: LessonLine, idle: Boolean, onEdit: ((String) -> Unit)? = null, onDelete: (() -> Unit)? = null) {
    when (line) {
        is LessonLine.Start -> Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.weight(1f).height(1.dp).background(Pastel.OutlineSoft))
            SmallLabel("Lesson · ${line.title}", Pastel.VioletDark)
            Box(Modifier.weight(1f).height(1.dp).background(Pastel.OutlineSoft))
        }
        is LessonLine.Tutor -> TutorLine(line.text, line.play?.let { play -> { vm.hearLesson(listOf(play)) } }, idle)
        is LessonLine.Tip -> TipCard(line.text)
        is LessonLine.Yours -> YoursCard(line.ask, line.how)
        is LessonLine.Phrase -> PhraseCard(vm, line, idle)
        // The learner's own words for a personal phrase have a menu to edit or delete them, as in Repeat word.
        is LessonLine.Said -> Bubble(
            line.text,
            mine = true,
            label = if (onEdit != null) HEARD_LABEL else "You",
            info = HEARD_INFO.takeIf { onEdit != null },
            menu = onEdit?.let { edit -> listOf("Edit" to { edit(line.text) }) + listOfNotNull(onDelete?.let { "Delete" to it }) },
        )
        is LessonLine.Tried -> AttemptCard(line.attempt, enabled = false, onOpen = {})
        is LessonLine.Learned -> Column(
            Modifier.fillMaxWidth().card(Pastel.White, Pastel.OutlineSoft, RoundedCornerShape(22.dp)).padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmallLabel("What you learned", Pastel.VioletDark)
            line.phrases.forEach { (forms, meaning) ->
                Column {
                    forms.forEach { form ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(form, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Pastel.PrimaryInk, modifier = Modifier.weight(1f))
                            if ('…' !in form) PillButton("▶", { vm.hearLesson(listOf(form)) }, enabled = idle)
                        }
                    }
                    Text(meaning, fontSize = 13.sp, color = Pastel.InkSoft)
                }
            }
        }
    }
}

/** The tutor's line in a lesson, with a ▶ to hear what it asks for when there's something to hear. */
@Composable
private fun TutorLine(text: String, onPlay: (() -> Unit)?, idle: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Row(
            Modifier
                .widthIn(max = 320.dp)
                .card(Pastel.White, Pastel.OutlineSoft, RoundedCornerShape(topStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 24.dp))
                .padding(start = 16.dp, end = if (onPlay != null) 8.dp else 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text, fontSize = 15.sp, color = Pastel.Ink, modifier = Modifier.weight(1f, fill = false))
            onPlay?.let { PillButton("▶", it, enabled = idle) }
        }
    }
}

/** The tutor about to say something: three dots that pulse in turn. */
@Composable
private fun TypingBubble(modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "typing")
    val phase by pulse.animateFloat(0f, 3f, infiniteRepeatable(tween(TYPING_CYCLE_MS, easing = LinearEasing)), label = "phase")
    Row(
        modifier
            .card(Pastel.White, Pastel.OutlineSoft, RoundedCornerShape(topStart = 6.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 24.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        repeat(3) { i ->
            val lit = phase.toInt() == i
            Box(Modifier.size(7.dp).clip(CircleShape).background(if (lit) Pastel.InkSoft else Pastel.OutlineSoft))
        }
    }
}

/** How long the typing dots take to pulse once each, in milliseconds. */
private const val TYPING_CYCLE_MS = 900

/**
 * A phrase taught: each form (a tap on a word says it), its IPA and English-style respelling,
 * Normal and Slow to hear it again, and its register.
 */
@Composable
private fun PhraseCard(vm: AppViewModel, line: LessonLine.Phrase, idle: Boolean) {
    Column(
        Modifier.fillMaxWidth().card(Pastel.PrimaryContainer, Pastel.Primary, RoundedCornerShape(26.dp), borderWidth = 2.dp).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (line.register != null || line.forms.size > 1) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                line.register?.let { Tag(it.title) }
                if (line.forms.size > 1) Tag("Two forms", Pastel.PinkContainer, Pastel.PinkDark)
            }
        }
        val labels = LessonMaker.formLabels(line.forms, line.register)
        line.forms.forEachIndexed { i, form ->
            labels?.getOrNull(i)?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Pastel.PinkDark) }
            TappableText(
                form,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Pastel.PrimaryInk,
                onWord = { w, _, _ -> if (idle && '…' !in form) vm.hearLesson(listOf(w)) },
            )
            line.ipa.getOrNull(i)?.let { ipa ->
                Text("/$ipa/", fontSize = 15.sp, color = Pastel.PrimaryDark)
                Respell.fromIpa(ipa).takeIf { it.isNotEmpty() }?.let {
                    Text("Sounds like “$it”", fontSize = 13.sp, color = Pastel.InkSoft)
                }
            }
        }
        val heard = line.forms.filter { '…' !in it }
        if (heard.isNotEmpty()) HearButtons("Hear it:", onHear = { slow -> vm.hearLesson(heard, slow) })
    }
}

/** The lesson's dock: Continue, Start or Next lesson, or the talk button where something's to be said. */
@Composable
private fun ColumnScope.LessonDock(vm: AppViewModel, run: AppViewModel.LessonRun, idle: Boolean) {
    @Composable
    fun line(text: String) = Text(text, fontSize = 12.sp, color = Pastel.InkSoft, modifier = Modifier.padding(vertical = 6.dp))
    val ready = vm.lessonReady && idle
    val continueButton = @Composable { CtaButton("Continue", vm::nextLessonStep, Modifier.padding(vertical = 4.dp), enabled = ready) }
    if (vm.lessonHeld) {
        CtaButton("Continue", vm::continueLessonChat, Modifier.padding(vertical = 4.dp), enabled = idle)
        return
    }
    if (!vm.lessonReady) {
        // The tutor is still saying what comes first.
        line(if (vm.lessonTyping || idle) " " else vm.status.text.ifEmpty { vm.busy.label })
        return
    }
    val busyText = vm.status.text.ifEmpty { vm.busy.label }
    when (val step = run.step) {
        LessonStep.Opening -> CtaButton("Start", vm::nextLessonStep, Modifier.padding(vertical = 4.dp), enabled = ready)
        null -> {
            if (Lessons.next(run.language, run.lesson) != null) {
                CtaButton("Next lesson", vm::startNextLesson, Modifier.padding(vertical = 4.dp), enabled = idle)
            }
            LinkButton("All lessons", vm::leaveLesson)
        }
        is LessonStep.Learn -> {
            val l = vm.learning
            if (l?.stage == AppViewModel.LearnStage.Learned) {
                continueButton()
            } else {
                line(
                    when {
                        !idle -> busyText
                        l == null -> " "
                        l.stage == AppViewModel.LearnStage.Yours -> "Tap the button and say it in ${vm.own.englishName}"
                        else -> "Tap the button and say the whole phrase"
                    },
                )
                MicButton(vm, onStart = vm::startLessonTalking)
                when {
                    l?.stage == AppViewModel.LearnStage.Yours ||
                        (l?.stage == AppViewModel.LearnStage.Whole && l.fails >= AppViewModel.SKIP_AFTER_FAILS) -> LinkButton("Skip this phrase", vm::skipLessonPhrase)
                }
            }
        }
        is LessonStep.Exercise -> if (vm.lessonAnswer != null) continueButton() else line(
            when {
                !idle -> busyText
                step.question is OrderQuestion -> "Drag the words into order, then check"
                step.question is MatchQuestion -> "Tap one, then the one it goes with"
                else -> "Pick an answer"
            },
        )
        is LessonStep.Recall -> if (vm.recalled) continueButton() else {
            line(if (idle) "Tap the button and answer" else busyText)
            MicButton(vm, onStart = vm::startLessonTalking)
        }
    }
}
