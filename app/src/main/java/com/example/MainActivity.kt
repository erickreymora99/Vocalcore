package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin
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
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.VocalCorTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val viewModel: VocalCorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                if (showSplash) {
                    delay(2350L)
                    showSplash = false
                }
            }

            VocalCorTheme(themeMode = uiState.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    VocalCorAppRoot(
                        activity = this@MainActivity,
                        viewModel = viewModel,
                        uiState = uiState
                    )
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(460))
                    ) {
                        VocalCorLaunchSplash(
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
            if (granted) {
                viewModel.onMicPermissionGranted(purpose)
            } else {
                viewModel.onMicPermissionDenied(purpose)
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Service runs regardless; notification is displayed when granted */ }

    val sf2PickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importSoundFont(uri)
        }
    }

    // Keep screen awake during active rehearsal, tuner, range test, or lectern mode
    val keepScreenOn = uiState.isPlaying ||
        uiState.tunerMicActive ||
        uiState.tunerDemoActive ||
        uiState.rangeTestActive ||
        uiState.isLecternMode

    DisposableEffect(keepScreenOn) {
        if (keepScreenOn) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Pause audio and mic cleanly when app leaves foreground
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.onAppPaused()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Collect toast events into Snackbar
    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Collect haptic events
    LaunchedEffect(Unit) {
        viewModel.hapticEvents.collect { ms ->
            performHaptic(context, ms.toLong())
        }
    }

    // Collect notification permission requests (Android 13+) for background media controls
    LaunchedEffect(Unit) {
        viewModel.notificationPermissionRequests.collect {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    // Collect microphone permission requests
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

    // Return to Studio tab on Back when no modal overlay or sub-flow is capturing Back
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

    val destinations = remember {
        listOf(
            NavDestination(AppTab.STUDIO, "Estudio", Icons.Filled.MusicNote, Icons.Outlined.MusicNote, "nav_tab_studio"),
            NavDestination(AppTab.ROUTINES, "Rutinas", Icons.Filled.PlaylistPlay, Icons.Outlined.PlaylistPlay, "nav_tab_routines"),
            NavDestination(AppTab.TUNER, "Afinar", Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_tab_tuner"),
            NavDestination(AppTab.SETTINGS, "Ajustes", Icons.Filled.Tune, Icons.Outlined.Tune, "nav_tab_settings")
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
                        onLogoClick = { viewModel.giveReferenceNote() }
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            modifier = Modifier.testTag("bottom_navigation_bar")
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
                                (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                    slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 28 })
                                    .togetherWith(fadeOut(tween(170)))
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
                                    onToggleDemo = viewModel::toggleTunerDemo,
                                    onTogglePlaySelfRecording = viewModel::togglePlaySelfRecording,
                                    onStartRangeTest = viewModel::requestRangeTest,
                                    onCaptureRangeStep = viewModel::captureRangeStep,
                                    onCancelRangeTest = viewModel::cancelRangeTest,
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
                                    onToggleBridge = viewModel::setBridgeEnabled,
                                    onToggleCadence = { enabled -> viewModel.updateToolToggles(cadence = enabled) },
                                    onToggleManualJumpAlert = { enabled -> viewModel.updateToolToggles(manualAlert = enabled) },
                                    onToggleHaptic = { enabled -> viewModel.updateToolToggles(haptic = enabled) },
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
            onOpenLectern = { viewModel.setLecternMode(true) }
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
private fun VocalCorLaunchSplash(onDismiss: () -> Unit) {
    val ext = LocalVocalCorColors.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val logoScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.56f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessLow),
        label = "splashLogoScale"
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(650, easing = FastOutSlowInEasing),
        label = "splashAlpha"
    )
    val inf = rememberInfiniteTransition(label = "splashWaves")
    val waveClock by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "waveClock"
    )
    val breathScale by inf.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1150, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathLogo"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        ext.concertMonitorElevated,
                        ext.concertMonitorBg
                    ),
                    radius = 1300f
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("vocalcor_launch_splash"),
        contentAlignment = Alignment.Center
    ) {
        // Flowing Acoustic Hall Wave Ribbons Across Backdrop
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val phase = waveClock * (2f * PI.toFloat())
            for (ribbon in 0..3) {
                val path = Path()
                val amp = 18f + ribbon * 12f
                val baseY = h * (0.44f + ribbon * 0.045f)
                val freq = 1.7f + ribbon * 0.45f
                var x = 0f
                while (x <= w) {
                    val norm = x / w
                    val y = baseY + sin(norm * freq * 2f * PI.toFloat() + phase + ribbon * 0.9f) * amp
                    if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                    x += 12f
                }
                drawPath(
                    path = path,
                    color = if (ribbon % 2 == 0) {
                        ext.concertMonitorGold.copy(alpha = 0.22f - ribbon * 0.03f)
                    } else {
                        ext.concertMonitorPrimary.copy(alpha = 0.24f - ribbon * 0.03f)
                    },
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier
                .alpha(contentAlpha)
                .padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val baseR = size.minDimension * 0.26f
                    val maxExpand = size.minDimension * 0.25f
                    listOf(0f, 0.33f, 0.66f).forEachIndexed { idx, offset ->
                        val p = (waveClock + offset) % 1f
                        drawCircle(
                            color = (if (idx % 2 == 0) ext.concertMonitorGold else ext.concertMonitorPrimary)
                                .copy(alpha = (1f - p) * 0.48f),
                            radius = baseR + p * maxExpand,
                            style = Stroke(width = 3.5f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = ext.concertMonitorElevated,
                    border = BorderStroke(1.5.dp, ext.concertMonitorGold.copy(alpha = 0.55f)),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .size(118.dp)
                        .scale(logoScale * breathScale)
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_vocalcor_icon),
                        contentDescription = stringResource(R.string.cd_tuning_fork_logo),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(RoundedCornerShape(29.dp))
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = OutfitFontFamily,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = ext.concertMonitorInk
                )
                Text(
                    text = "Director coral · Registros · Afinación",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ext.concertMonitorGold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Toca para entrar",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.concertMonitorMuted.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun VocalCorTopBar(
    uiState: VocalCorUiState,
    onRolePillClick: () -> Unit,
    onLogoClick: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val logoLive = uiState.isPlaying || uiState.tunerMicActive || uiState.coachEnabled
    val inf = rememberInfiniteTransition(label = "topBarLogoPulse")
    val livePulse by inf.animateFloat(
        initialValue = 0.98f,
        targetValue = if (logoLive) 1.14f else 1.03f,
        animationSpec = infiniteRepeatable(
            tween(if (logoLive) 720 else 1800, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "logoPulse"
    )
    val ripplePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "logoRipple"
    )
    val roleDotColor = when (uiState.role) {
        UserRole.BASS -> ext.bass
        UserRole.TENOR -> ext.tenor
        UserRole.MEZZO -> ext.mezzo
        UserRole.SOPRANO -> ext.soprano
        UserRole.DIRECTOR -> MaterialTheme.colorScheme.primary
        UserRole.SOLO -> ext.ok
    }
    val rolePillText = when (uiState.role) {
        UserRole.DIRECTOR -> "Director"
        UserRole.SOLO -> "Coralista"
        UserRole.BASS -> "Bajos"
        UserRole.TENOR -> "Tenor"
        UserRole.MEZZO -> "Mezzo"
        UserRole.SOPRANO -> "Soprano"
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onLogoClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (logoLive) {
                                val r = size.minDimension * (0.36f + ripplePhase * 0.22f)
                                drawCircle(
                                    color = ext.concertMonitorGold.copy(alpha = (1f - ripplePhase) * 0.45f),
                                    radius = r,
                                    style = Stroke(width = 2.5f)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .scale(livePulse)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    (if (logoLive) ext.concertMonitorGold else MaterialTheme.colorScheme.primary)
                                        .copy(alpha = if (logoLive) 0.28f else 0.14f)
                                )
                        )
                        Image(
                            painter = painterResource(R.drawable.img_vocalcor_icon),
                            contentDescription = stringResource(R.string.cd_tuning_fork_logo),
                            modifier = Modifier
                                .size(34.dp)
                                .scale(livePulse)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        val engineBadge = buildString {
                            append(if (uiState.customSoundFontName != null) "SF2" else "Motor VST")
                            if (uiState.tuningSystem == TuningSystem.JUST) append(" · Justa")
                        }
                        Text(
                            text = engineBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.customSoundFontName != null) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Surface(
                    onClick = onRolePillClick,
                    modifier = Modifier.testTag("header_role_pill"),
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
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
            HorizontalDivider(color = ext.outlineSubtle)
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
