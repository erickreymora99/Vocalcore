package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppTab
import com.example.model.CoachMode
import com.example.model.TuningSystem
import com.example.model.UserRole
import com.example.ui.MicPurpose
import com.example.ui.VocalCorUiState
import com.example.ui.VocalCorViewModel
import com.example.ui.components.ChordPadSheet
import com.example.ui.components.ControlsBottomSheet
import com.example.ui.components.CustomRoutineDialog
import com.example.ui.components.ExercisePickerSheet
import com.example.ui.components.ImportRoutineDialog
import com.example.ui.components.LecternModeView
import com.example.ui.components.MicrophoneRationaleDialog
import com.example.ui.components.OnboardingDialog
import com.example.ui.components.PianoBottomSheet
import com.example.ui.components.PrivacyPolicyDialog
import com.example.ui.components.RootNotePickerDialog
import com.example.ui.components.ShareRoutineDialog
import com.example.ui.components.ToolsBottomSheet
import com.example.ui.screens.RoutinesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.TunerScreen
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.SerifFontFamily
import com.example.ui.theme.VocalCorTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    private val viewModel: VocalCorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            LaunchedEffect(uiState.settingsLoaded) {
                if (!showSplash) return@LaunchedEffect
                if (uiState.settingsLoaded) {
                    val audioMgr = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    val isRingerNormal = audioMgr?.ringerMode == AudioManager.RINGER_MODE_NORMAL
                    viewModel.maybeTriggerWelcomeChime(isRingerNormal)
                    delay(if (uiState.introIsCinematic) 1850L else 300L)
                    showSplash = false
                }
            }

            // Safety fallback if settings take longer on slow cold start
            LaunchedEffect(Unit) {
                delay(2400L)
                showSplash = false
            }

            VocalCorTheme(themeMode = uiState.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    VocalCorAppRoot(
                        activity = this@MainActivity,
                        viewModel = viewModel,
                        uiState = uiState
                    )
                    CelebrationOverlay(
                        trigger = uiState.celebrationTrigger,
                        message = uiState.celebrationMessage,
                        onDismiss = viewModel::consumeCelebration
                    )
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(tween(120)),
                        exit = fadeOut(tween(380, easing = FastOutSlowInEasing)) +
                            scaleOut(targetScale = 1.03f, animationSpec = tween(380))
                    ) {
                        VocalCorLaunchSplash(
                            isCinematic = uiState.introIsCinematic,
                            onDismiss = { showSplash = false }
                        )
                    }
                }
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

@Composable
private fun VocalCorAppRoot(
    activity: ComponentActivity,
    viewModel: VocalCorViewModel,
    uiState: VocalCorUiState
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var pendingMicPurpose by remember { mutableStateOf<MicPurpose?>(null) }
    var showMicRationale by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val purpose = pendingMicPurpose
        pendingMicPurpose = null
        if (purpose != null) {
            if (granted) viewModel.onMicPermissionGranted(purpose)
            else viewModel.onMicPermissionDenied(purpose)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    val sf2PickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importSoundFont(uri)
    }

    val keepScreenOn = uiState.isPlaying ||
        uiState.tunerMicActive ||
        uiState.tunerDemoActive ||
        uiState.rangeTestActive ||
        uiState.isLecternMode

    DisposableEffect(keepScreenOn) {
        if (keepScreenOn) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.onAppPaused()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.hapticEvents.collect { ms ->
            performHaptic(context, ms.toLong())
        }
    }

    LaunchedEffect(Unit) {
        viewModel.notificationPermissionRequests.collect {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.micPermissionRequests.collect { purpose ->
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.onMicPermissionGranted(purpose)
            } else {
                pendingMicPurpose = purpose
                if (ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.RECORD_AUDIO)) {
                    showMicRationale = true
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    if (uiState.activeTab != AppTab.STUDIO &&
        uiState.previewRoutine == null &&
        !uiState.isLecternMode &&
        !uiState.rangeTestActive &&
        !uiState.showToolsSheet &&
        !uiState.showControlsSheet &&
        !uiState.showPianoSheet &&
        !uiState.showChordPadSheet &&
        !uiState.showCustomRoutineDialog &&
        !uiState.showImportRoutineDialog &&
        uiState.shareRoutineTarget == null
    ) {
        BackHandler {
            viewModel.selectTab(AppTab.STUDIO)
        }
    }

    // Strictly 3 top-level destinations; Ajustes lives in TopBar action button
    val destinations = remember {
        listOf(
            NavDestination(AppTab.STUDIO, "Ensayo", Icons.Filled.MusicNote, Icons.Outlined.MusicNote, "nav_tab_studio"),
            NavDestination(AppTab.ROUTINES, "Biblioteca", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_tab_routines"),
            NavDestination(AppTab.TUNER, "Voz", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_tab_tuner")
        )
    }

    val activeShift = viewModel.activeShift(uiState)

    if (uiState.isLecternMode) {
        LecternModeView(
            uiState = uiState,
            activeShift = activeShift,
            fitsVoice = { idx -> viewModel.fits(uiState.voices[idx], uiState.rootMidi, uiState) },
            onStepPitch = viewModel::stepPitch,
            onTogglePlay = viewModel::togglePlay,
            onPlayOnce = viewModel::playOnce,
            onGiveReference = { viewModel.giveReferenceNote() },
            onExit = { viewModel.setLecternMode(false) }
        )
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    VocalCorTopBar(
                        uiState = uiState,
                        onRolePillClick = { viewModel.openOnboarding() },
                        onLogoClick = { viewModel.giveReferenceNote() },
                        onSettingsClick = {
                            if (uiState.activeTab == AppTab.SETTINGS) viewModel.selectTab(AppTab.STUDIO)
                            else viewModel.selectTab(AppTab.SETTINGS)
                        }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .navigationBarsPadding()
                                .testTag("bottom_navigation_bar")
                        ) {
                            destinations.forEach { dest ->
                                val selected = uiState.activeTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.tag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .testTag("side_navigation_rail")
                        ) {
                            destinations.forEach { dest ->
                                val selected = uiState.activeTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag(dest.tag)
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        AnimatedContent(
                            targetState = uiState.activeTab,
                            transitionSpec = {
                                (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                    slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 28 })
                                    .togetherWith(fadeOut(tween(150)))
                            },
                            label = "tabTransition"
                        ) { targetTab ->
                            when (targetTab) {
                                AppTab.STUDIO -> StudioScreen(
                                    uiState = uiState,
                                    activeShift = activeShift,
                                    fitsVoice = { idx -> viewModel.fits(uiState.voices[idx], uiState.rootMidi, uiState) },
                                    zoneOfVoice = { idx -> viewModel.zoneOf(uiState.voices[idx], uiState.rootMidi, uiState) },
                                    onOpenExercisePicker = { viewModel.setShowExercisePicker(true) },
                                    onOpenRootPicker = { viewModel.setShowRootPicker(true) },
                                    onOpenLectern = { viewModel.setLecternMode(true) },
                                    onTogglePedagogy = viewModel::togglePedagogy,
                                    onSelectTimbre = viewModel::setTimbre,
                                    onToggleBridge = { viewModel.setBridgeEnabled(!uiState.bridgeEnabled) },
                                    onSetDirectorFocus = viewModel::setDirectorFocus,
                                    onSelectDirectorSection = viewModel::selectDirectorSection,
                                    onToggleSatbVoice = viewModel::toggleSatbVoice,
                                    onSoloSatbVoice = viewModel::soloSatbVoice,
                                    onStepPitch = viewModel::stepPitch,
                                    onTogglePlay = viewModel::togglePlay,
                                    onPlayOnce = viewModel::playOnce,
                                    onReverseHere = viewModel::reverseHere,
                                    onGiveReference = { viewModel.giveReferenceNote() },
                                    onToggleLockPitch = viewModel::toggleLockPitch,
                                    onToggleCoach = viewModel::requestToggleCoach,
                                    onSetCoachMode = viewModel::setCoachMode,
                                    onTogglePlaySelfRecording = viewModel::togglePlaySelfRecording,
                                    onOpenChordPad = { viewModel.setShowChordPadSheet(true) },
                                    onOpenControls = { viewModel.setShowControlsSheet(true) },
                                    onOpenPiano = { viewModel.setShowPianoSheet(true) },
                                    onOpenTools = { viewModel.setShowToolsSheet(true) },
                                    onNextRoutineStep = viewModel::nextRoutineStep,
                                    onStopRoutine = viewModel::stopRoutine
                                )

                                AppTab.ROUTINES -> RoutinesScreen(
                                    uiState = uiState,
                                    onOpenPreview = viewModel::openRoutinePreview,
                                    onClosePreview = viewModel::closeRoutinePreview,
                                    onStartRoutine = viewModel::startRoutine,
                                    onOpenCustomBuilder = { viewModel.setShowCustomRoutineDialog(true) },
                                    onOpenImportDialog = { viewModel.setShowImportRoutineDialog(true) },
                                    onShareRoutine = { routine -> viewModel.setShareRoutineTarget(routine) },
                                    onDeleteCustomRoutine = viewModel::deleteCustomRoutine,
                                    onClearHistory = viewModel::clearSessionHistory
                                )

                                AppTab.TUNER -> TunerScreen(
                                    uiState = uiState,
                                    onStepTarget = viewModel::stepTunerTarget,
                                    onToggleMic = viewModel::requestToggleTunerMic,
                                    onHearTarget = { viewModel.giveReferenceNote(uiState.tunerTargetMidi) },
                                    onSetListenBeforeMeasure = viewModel::setTunerListenBeforeMeasure,
                                    onSetShowAfterPhrase = viewModel::setTunerShowAfterPhrase,
                                    onToggleDemo = viewModel::toggleTunerDemo,
                                    onTogglePlaySelfRecording = viewModel::togglePlaySelfRecording,
                                    onStartRangeTest = viewModel::requestRangeTest,
                                    onCaptureRangeStep = viewModel::captureRangeStep,
                                    onCancelRangeTest = viewModel::cancelRangeTest,
                                    onAdjustPassaggio = viewModel::adjustPassaggioZone,
                                    onPlayEarInterval = viewModel::playEarInterval,
                                    onSubmitEarAnswer = viewModel::submitEarAnswer,
                                    onNextEarQuestion = viewModel::nextEarQuestion,
                                    onSetEarHarmonic = viewModel::setEarHarmonicMode
                                )

                                AppTab.SETTINGS -> SettingsScreen(
                                    uiState = uiState,
                                    onSelectRole = { role -> viewModel.setRole(role, applyDefaults = true) },
                                    onSelectTheme = viewModel::setThemeMode,
                                    onSelectNotation = viewModel::setNoteNotation,
                                    onOpenOnboarding = viewModel::openOnboarding,
                                    onSelectTimbre = viewModel::setTimbre,
                                    onSelectAmbience = viewModel::setAmbience,
                                    onSelectTuningSystem = viewModel::setTuningSystem,
                                    onPickSoundFont = { sf2PickerLauncher.launch(arrayOf("*/*")) },
                                    onClearSoundFont = viewModel::clearCustomSoundFont,
                                    onSelectA4Hz = viewModel::setA4Hz,
                                    onSetGuideMix = viewModel::setGuideMix,
                                    onSelectTunerTolerance = viewModel::setTunerToleranceCents,
                                    onSelectSovtDuration = viewModel::setSovtDurationSec,
                                    onToggleShowEvidence = viewModel::setShowEvidenceLevel,
                                    onSelectVowelIpa = viewModel::setVowelIpaPreference,
                                    onToggleVowelMod = viewModel::setVowelModificationEnabled,
                                    onAdjustPassaggio = viewModel::adjustPassaggioZone,
                                    onToggleBridge = viewModel::setBridgeEnabled,
                                    onToggleCadence = { enabled -> viewModel.updateToolToggles(cadence = enabled) },
                                    onToggleManualJumpAlert = { enabled -> viewModel.updateToolToggles(manualAlert = enabled) },
                                    onToggleHaptic = { enabled -> viewModel.updateToolToggles(haptic = enabled) },
                                    onToggleWelcomeChime = viewModel::setWelcomeChimeEnabled,
                                    onToggleWideStereoChoir = viewModel::setWideStereoChoirEnabled,
                                    onTogglePortamento = viewModel::setPortamentoEnabled,
                                    onToggleBreathPulse = viewModel::setBreathPulseAudioEnabled,
                                    onToggleBackgroundPlayback = viewModel::setBackgroundPlaybackEnabled,
                                    onUpdateVoiceBound = viewModel::updateVoiceBound,
                                    onRestoreDefaults = viewModel::restoreDefaultRanges,
                                    onOpenPrivacy = { viewModel.setShowPrivacyDialog(true) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showOnboarding) {
        OnboardingDialog(
            onPickRole = viewModel::pickOnboardingRole,
            onPreviewRole = viewModel::previewRoleSample,
            onOpenRangeTest = viewModel::openOnboardingRangeTest,
            onSkip = viewModel::dismissOnboardingSkip
        )
    }

    if (uiState.showExercisePicker) {
        ExercisePickerSheet(
            selectedIndex = uiState.exerciseIndex,
            onSelectExercise = viewModel::selectExercise,
            onDismiss = { viewModel.setShowExercisePicker(false) }
        )
    }

    if (uiState.showRootPicker) {
        RootNotePickerDialog(
            currentRootMidi = uiState.rootMidi,
            activeShift = activeShift,
            notation = uiState.noteNotation,
            fitsRoot = { r -> viewModel.anyFit(r, uiState) },
            onSelectRoot = viewModel::jumpToRootMidi,
            onDismiss = { viewModel.setShowRootPicker(false) }
        )
    }

    if (uiState.showCustomRoutineDialog) {
        CustomRoutineDialog(
            onSave = viewModel::saveCustomRoutine,
            onDismiss = { viewModel.setShowCustomRoutineDialog(false) }
        )
    }

    if (uiState.showImportRoutineDialog) {
        ImportRoutineDialog(
            onImport = viewModel::importRoutineFromCode,
            onDismiss = { viewModel.setShowImportRoutineDialog(false) }
        )
    }

    val shareTarget = uiState.shareRoutineTarget
    if (shareTarget != null) {
        val shareCode = remember(shareTarget) { viewModel.exportRoutineShareCode(shareTarget) }
        ShareRoutineDialog(
            routine = shareTarget,
            shareCode = shareCode,
            onCopyCode = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Rutina VocalCor", shareCode))
                viewModel.setShareRoutineTarget(null)
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar("Código copiado al portapapeles.")
                }
            },
            onShareExternal = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Rutina VocalCor: ${shareTarget.name}")
                    putExtra(Intent.EXTRA_TEXT, shareCode)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Compartir rutina"))
                viewModel.setShareRoutineTarget(null)
            },
            onDismiss = { viewModel.setShareRoutineTarget(null) }
        )
    }

    if (uiState.showControlsSheet) {
        ControlsBottomSheet(
            uiState = uiState,
            onSetBpm = viewModel::setBpm,
            onTapTempo = viewModel::tapTempo,
            onSetStepSemitones = viewModel::setStepSemitones,
            onSetSweepDirection = viewModel::setSweepDirection,
            onSetGuideMix = viewModel::setGuideMix,
            onSetGuideMode = viewModel::setGuideMode,
            onSetSatbChordMode = viewModel::setSatbChordMode,
            onToggleBridge = viewModel::setBridgeEnabled,
            onDismiss = { viewModel.setShowControlsSheet(false) }
        )
    }

    if (uiState.showPianoSheet) {
        PianoBottomSheet(
            uiState = uiState,
            activeShift = activeShift,
            onKeyDown = viewModel::onPianoKeyDown,
            onKeyUp = viewModel::onPianoKeyUp,
            onDismiss = { viewModel.setShowPianoSheet(false) }
        )
    }

    if (uiState.showChordPadSheet) {
        ChordPadSheet(
            uiState = uiState,
            chordNotes = viewModel.chordPadNotes(uiState),
            onSelectRootMidi = viewModel::setChordPadRootMidi,
            onSelectQuality = viewModel::setChordPadQuality,
            onPlayFullChord = viewModel::playChordPad,
            onPlayVoice = viewModel::playChordVoicePad,
            onDismiss = { viewModel.setShowChordPadSheet(false) }
        )
    }

    if (uiState.showToolsSheet) {
        ToolsBottomSheet(
            uiState = uiState,
            onDismiss = { viewModel.setShowToolsSheet(false) },
            onToggleCoach = viewModel::requestToggleCoach,
            onOpenPiano = { viewModel.setShowPianoSheet(true) },
            onToggleSatb = { viewModel.updateToolToggles(showSatb = it) },
            onOpenControls = { viewModel.setShowControlsSheet(true) },
            onToggleAccompaniment = { viewModel.updateToolToggles(accompaniment = it) },
            onToggleBackgroundPlayback = viewModel::setBackgroundPlaybackEnabled,
            onOpenLectern = { viewModel.setLecternMode(true) },
            onOpenChordPad = { viewModel.setShowChordPadSheet(true) },
            onGiveReference = { viewModel.giveReferenceNote() },
            onPlayOnce = viewModel::playOnce,
            onToggleLockPitch = viewModel::toggleLockPitch,
            onReverseHere = viewModel::reverseHere,
            onToggleVowelMod = viewModel::setVowelModificationEnabled
        )
    }

    if (showMicRationale) {
        MicrophoneRationaleDialog(
            onGrant = {
                showMicRationale = false
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onUseDemo = {
                val purpose = pendingMicPurpose
                showMicRationale = false
                pendingMicPurpose = null
                if (purpose == MicPurpose.TUNER) {
                    viewModel.toggleTunerDemo()
                } else {
                    viewModel.setCoachMode(CoachMode.DEMO)
                    viewModel.requestToggleCoach()
                }
            },
            onDismiss = {
                val purpose = pendingMicPurpose
                showMicRationale = false
                pendingMicPurpose = null
                if (purpose != null) viewModel.onMicPermissionDenied(purpose)
            }
        )
    }

    if (uiState.showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { viewModel.setShowPrivacyDialog(false) })
    }
}

@Composable
private fun VocalCorLaunchSplash(
    isCinematic: Boolean,
    onDismiss: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val progress = remember { Animatable(0f) }

    LaunchedEffect(isCinematic) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (isCinematic) 1750 else 280,
                easing = if (isCinematic) LinearEasing else FastOutSlowInEasing
            )
        )
    }

    val p = progress.value
    val staveAlpha = if (isCinematic) (p / 0.28f).coerceIn(0f, 1f) else p
    val logoPop = if (isCinematic) ((p - 0.16f) / 0.24f).coerceIn(0f, 1f) else 1f
    val vibAmp = if (isCinematic && p >= 0.20f) {
        val vt = (p - 0.20f) / 0.65f
        sin(vt * 28f) * exp(-vt * 3.8f) * 3.5f
    } else 0f
    val textReveal = if (isCinematic) ((p - 0.44f) / 0.24f).coerceIn(0f, 1f) else p
    val bgColor = MaterialTheme.colorScheme.background
    val lineColor = ext.lineAccessible
    val amber = ext.accentAmber
    val inTuneColor = ext.inTune

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("vocalcor_launch_splash"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val centerY = h * 0.44f
            val centerX = w * 0.5f

            // Act 1: 5 choral staff lines drawing across the paper
            val lineSpan = if (isCinematic) staveAlpha else 1f
            for (g in -2..2) {
                val ly = centerY + g * 24f
                val drawLen = w * 0.86f * lineSpan
                val leftX = centerX - drawLen / 2f
                drawLine(
                    color = lineColor.copy(alpha = 0.26f * staveAlpha),
                    start = Offset(leftX, ly),
                    end = Offset(leftX + drawLen, ly),
                    strokeWidth = if (g == 0) 2.0f else 1.3f
                )
            }

            // Act 2: Three acoustic concentric waves expanding from the tuning fork
            if (isCinematic && p >= 0.20f) {
                for (wIdx in 0..2) {
                    val waveT = ((p - 0.20f - wIdx * 0.11f) / 0.48f).coerceIn(0f, 1f)
                    if (waveT > 0f && waveT < 1f) {
                        val radius = 58f + waveT * 240f
                        val waveAlpha = (1f - waveT) * (1f - waveT) * 0.42f
                        drawCircle(
                            color = amber.copy(alpha = waveAlpha),
                            radius = radius,
                            center = Offset(centerX, centerY),
                            style = Stroke(width = (3.4f - wIdx * 0.8f).coerceAtLeast(1.2f))
                        )
                    }
                }
            }

            // Act 3: Rising warm gold & sage atmospheric dust motes
            if (isCinematic && p >= 0.30f) {
                val moteT = ((p - 0.30f) / 0.70f).coerceIn(0f, 1f)
                for (m in 0 until 14) {
                    val seedAngle = m * 2.39996f
                    val spreadX = centerX + cos(seedAngle) * (w * 0.32f) * ((m % 5 + 2) / 6f)
                    val baseY = centerY + 120f - moteT * (140f + (m % 4) * 55f)
                    val sway = sin(moteT * PI.toFloat() * 2f + m) * 14f
                    val mAlpha = sin(moteT * PI.toFloat()).coerceIn(0f, 1f) * 0.45f
                    drawCircle(
                        color = if (m % 4 == 0) inTuneColor.copy(alpha = mAlpha) else amber.copy(alpha = mAlpha),
                        radius = 3.0f + (m % 3) * 1.4f,
                        center = Offset(spreadX + sway, baseY)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .padding(horizontal = 32.dp)
                .graphicsLayer {
                    val lift = if (isCinematic && p > 0.84f) ((p - 0.84f) / 0.16f) * -18f else 0f
                    translationY = lift
                }
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, ext.accentAmber.copy(alpha = 0.55f * logoPop)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(104.dp)
                    .graphicsLayer {
                        val s = 0.76f + 0.24f * logoPop
                        scaleX = s
                        scaleY = s
                        rotationZ = vibAmp
                        alpha = logoPop
                    }
            ) {
                Image(
                    painter = painterResource(R.drawable.img_vocalcor_icon),
                    contentDescription = stringResource(R.string.cd_tuning_fork_logo),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = textReveal
                    translationY = (1f - textReveal) * 18f
                }
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = SerifFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Partitura de ensayo · SATB · Afinación",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.accentAmber
                )
                if (isCinematic) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Toca para entrar",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.inkSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun CelebrationOverlay(
    trigger: Int,
    message: String?,
    onDismiss: () -> Unit
) {
    if (trigger <= 0 || message == null) return
    val ext = LocalVocalCorColors.current
    val anim = remember(trigger) { Animatable(0f) }

    LaunchedEffect(trigger) {
        anim.snapTo(0f)
        anim.animateTo(1f, animationSpec = tween(2200, easing = LinearEasing))
        onDismiss()
    }

    val t = anim.value
    val bannerAlpha = when {
        t < 0.14f -> t / 0.14f
        t > 0.80f -> ((1f - t) / 0.20f).coerceIn(0f, 1f)
        else -> 1f
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.24f
            for (i in 0 until 24) {
                val angle = (i / 24.0) * 2.0 * PI + (i % 3) * 0.18
                val dist = (28f + (i % 5) * 42f) * (0.25f + t * 1.4f)
                val px = cx + (cos(angle) * dist).toFloat()
                val py = cy + (sin(angle) * dist * 0.72f + t * t * 165f).toFloat()
                val pAlpha = ((1f - t) * 1.3f).coerceIn(0f, 1f) * 0.75f
                val color = when (i % 3) {
                    0 -> ext.accentAmber
                    1 -> ext.inTune
                    else -> ext.soprano
                }
                drawCircle(
                    color = color.copy(alpha = pAlpha),
                    radius = (4.5f - t * 2f).coerceAtLeast(1.8f),
                    center = Offset(px, py)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.accentAmber.copy(alpha = 0.75f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 68.dp, start = 20.dp, end = 20.dp)
                .graphicsLayer {
                    alpha = bannerAlpha
                    translationY = (1f - bannerAlpha) * -14f
                }
                .testTag("celebration_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = ext.accentAmber,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun VocalCorTopBar(
    uiState: VocalCorUiState,
    onRolePillClick: () -> Unit,
    onLogoClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val soundLevel = maxOf(uiState.studioSoundLevel, uiState.tunerVuLevel)
    val logoLive = uiState.isPlaying || uiState.tunerMicActive || uiState.coachEnabled || soundLevel > 0.08f
    val animatedLevel by animateFloatAsState(
        targetValue = if (logoLive) soundLevel.coerceIn(0.18f, 1f) else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "logoPulseLevel"
    )
    val roleDotColor = when (uiState.role) {
        UserRole.BASS -> ext.bass
        UserRole.TENOR -> ext.tenor
        UserRole.MEZZO -> ext.mezzo
        UserRole.SOPRANO -> ext.soprano
        UserRole.DIRECTOR -> ext.accentAmber
        UserRole.SOLO -> ext.inTune
    }
    val rolePillText = when (uiState.role) {
        UserRole.DIRECTOR -> "Director"
        UserRole.SOLO -> "Corista"
        UserRole.BASS -> "Bajos"
        UserRole.TENOR -> "Tenor"
        UserRole.MEZZO -> "Mezzo"
        UserRole.SOPRANO -> "Soprano"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (animatedLevel > 0.02f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = (size.minDimension * 0.48f) + animatedLevel * 5f
                                drawCircle(
                                    color = ext.accentAmber.copy(alpha = 0.25f * animatedLevel),
                                    radius = r,
                                    style = Stroke(width = 2.4f)
                                )
                            }
                        }
                        Surface(
                            onClick = onLogoClick,
                            shape = RoundedCornerShape(10.dp),
                            color = if (logoLive) ext.accentAmber.copy(alpha = 0.16f) else ext.surfaceHigh,
                            border = BorderStroke(1.dp, if (logoLive) ext.accentAmber else ext.lineSubtle),
                            modifier = Modifier
                                .size(48.dp)
                                .scale(1f + animatedLevel * 0.05f)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_vocalcor_icon),
                                contentDescription = stringResource(R.string.cd_tuning_fork_logo),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(6.dp))
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = SerifFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val engineBadge = buildString {
                            append(if (uiState.customSoundFontName != null) "SF2" else "Motor VST")
                            if (uiState.tuningSystem == TuningSystem.JUST) append(" · Justa")
                        }
                        Text(
                            text = engineBadge,
                            style = MaterialTheme.typography.labelMedium,
                            color = ext.inkSecondary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("nav_tab_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Ajustes",
                            tint = if (uiState.activeTab == AppTab.SETTINGS) ext.accentAmber else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Surface(
                        onClick = onRolePillClick,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("header_role_pill"),
                        shape = RoundedCornerShape(999.dp),
                        color = ext.surfaceHigh,
                        border = BorderStroke(1.dp, ext.lineSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(roleDotColor)
                            )
                            Text(
                                text = rolePillText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = ext.lineSubtle)
        }
    }
}

private fun performHaptic(context: Context, ms: Long) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    } ?: return
    if (!vibrator.hasVibrator()) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(ms.coerceIn(5L, 40L), VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(ms.coerceIn(5L, 40L))
    }
}
