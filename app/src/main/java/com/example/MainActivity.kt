package com.example

import android.Manifest
import android.content.ActivityNotFoundException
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
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.window.Dialog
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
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
import com.example.ui.BreathAnimState
import com.example.ui.MicPurpose
import com.example.ui.PlaybackAnimState
import com.example.ui.VocalCorUiState
import com.example.ui.VocalCorViewModel
import com.example.ui.components.ChordPadSheet
import com.example.ui.components.ControlsBottomSheet
import com.example.ui.components.CustomPatternDialog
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
import com.example.ui.theme.directionalBorder
import com.example.ui.theme.paperGrainBackground
import com.example.widget.PianoWidgetAudioController
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    companion object {
        const val ACTION_OPEN_PIANO = "com.example.action.OPEN_PIANO"
    }

    private val viewModel: VocalCorViewModel by viewModels()
    private val openPianoRequestState = mutableStateOf(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_OPEN_PIANO) {
            openPianoRequestState.value = true
            viewModel.openPianoFromWidget()
        } else {
            PianoWidgetAudioController.stopIfActive(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val launchedForPiano = savedInstanceState == null && intent?.action == ACTION_OPEN_PIANO
        if (launchedForPiano) {
            openPianoRequestState.value = true
            viewModel.openPianoFromWidget()
        } else {
            PianoWidgetAudioController.stopIfActive(this)
        }
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val openPianoRequested by openPianoRequestState
            var showSplash by rememberSaveable { mutableStateOf(!launchedForPiano) }

            LaunchedEffect(openPianoRequested) {
                if (openPianoRequested) {
                    showSplash = false
                    openPianoRequestState.value = false
                }
            }

            LaunchedEffect(uiState.settingsLoaded) {
                if (!showSplash) return@LaunchedEffect
                if (uiState.settingsLoaded) {
                    val audioMgr = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                    val isRingerNormal = audioMgr?.ringerMode == AudioManager.RINGER_MODE_NORMAL
                    viewModel.maybeTriggerWelcomeChime(isRingerNormal)
                    delay(if (uiState.introIsCinematic) 2250L else 320L)
                    showSplash = false
                }
            }

            LaunchedEffect(uiState.replayIntroTrigger) {
                if (uiState.replayIntroTrigger > 0) {
                    showSplash = true
                    delay(2250L)
                    showSplash = false
                }
            }

            // Safety fallback only if DataStore settings ever stall on cold start
            LaunchedEffect(Unit) {
                delay(4200L)
                if (!uiState.settingsLoaded) {
                    showSplash = false
                }
            }

            VocalCorTheme(themeMode = uiState.themeMode) {
                var topBarLogoCenter by remember { mutableStateOf<Offset?>(null) }
                Box(modifier = Modifier.fillMaxSize()) {
                    VocalCorAppRoot(
                        activity = this@MainActivity,
                        viewModel = viewModel,
                        uiState = uiState,
                        onLogoSlotPositioned = { center -> topBarLogoCenter = center }
                    )
                    CelebrationOverlay(
                        trigger = uiState.celebrationTrigger,
                        message = uiState.celebrationMessage,
                        onDismiss = viewModel::consumeCelebration
                    )
                    AnimatedVisibility(
                        visible = showSplash,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(180, easing = FastOutSlowInEasing))
                    ) {
                        VocalCorLaunchSplash(
                            isCinematic = uiState.introIsCinematic || uiState.replayIntroTrigger > 0,
                            replayKey = uiState.replayIntroTrigger,
                            targetLogoCenter = topBarLogoCenter,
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
    uiState: VocalCorUiState,
    onLogoSlotPositioned: (Offset) -> Unit = {}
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
        !uiState.showCustomPatternDialog &&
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

    val ext = LocalVocalCorColors.current
    val activeShift = viewModel.activeShift(uiState)
    val hasModalOpen = uiState.showOnboarding ||
        uiState.showQuickRolePicker ||
        uiState.showToolsSheet ||
        uiState.showControlsSheet ||
        uiState.showPianoSheet ||
        uiState.showChordPadSheet ||
        uiState.showExercisePicker ||
        uiState.showRootPicker ||
        uiState.showCustomRoutineDialog ||
        uiState.showCustomPatternDialog ||
        uiState.showImportRoutineDialog ||
        uiState.shareRoutineTarget != null ||
        uiState.showPrivacyDialog ||
        showMicRationale
    val modalBlurDp by animateDpAsState(
        targetValue = if (hasModalOpen) 8.dp else 0.dp,
        animationSpec = tween(220),
        label = "modalBackdropBlur"
    )
    val backdropModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && modalBlurDp > 0.dp) {
        Modifier.blur(modalBlurDp)
    } else {
        Modifier
    }

    if (uiState.isLecternMode) {
        LecternModeView(
            uiState = uiState,
            activeShift = activeShift,
            fitsVoice = { idx -> viewModel.fits(uiState.voices[idx], uiState.rootMidi, uiState) },
            onStepPitch = viewModel::stepPitch,
            onTogglePlay = viewModel::togglePlay,
            onPlayOnce = viewModel::playOnce,
            onGiveReference = { viewModel.giveReferenceNote() },
            onStartHoldReference = viewModel::startHoldReferenceNote,
            onStopHoldReference = viewModel::stopHoldReferenceNote,
            onExit = { viewModel.setLecternMode(false) },
            satbDisplayMidi = { idx -> viewModel.satbDisplayMidi(uiState, idx) },
            onContinueBriefing = viewModel::continueRoutineAfterBriefing,
            onPlayBriefingDemo = viewModel::playRoutineBriefingDemo,
            onSkipBriefingStep = viewModel::skipRoutineBriefingStep,
            onTogglePauseBetweenSteps = viewModel::setDirectorStepPauseEnabled,
            onNextRoutineStep = viewModel::nextRoutineStep,
            onReverseHere = viewModel::reverseHere,
            onToggleLockPitch = viewModel::toggleLockPitch,
            zoneOfVoice = { idx -> viewModel.zoneOf(uiState.voices[idx], uiState.rootMidi, uiState) },
            onToggleSatbVoice = viewModel::toggleSatbVoice,
            onStepPedagogicalExercise = viewModel::stepPedagogicalExercise,
            onContinueRecommendedExercise = viewModel::continueToRecommendedExercise,
            onRestartPedagogicalWarmup = viewModel::restartPedagogicalWarmup,
            onDismissFreeCompletion = viewModel::dismissFreeCompletionSummary,
            onSelectSyllableOverride = viewModel::setSyllableOverride,
            onToggleVowelMod = viewModel::setVowelModificationEnabled,
            playbackAnimFlow = viewModel.playbackAnimState,
            breathAnimFlow = viewModel.breathAnimState,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .paperGrainBackground(ext.isDark)
        )
    } else {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .paperGrainBackground(ext.isDark)
                .then(backdropModifier)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    VocalCorTopBar(
                        uiState = uiState,
                        playbackAnimFlow = viewModel.playbackAnimState,
                        breathAnimFlow = viewModel.breathAnimState,
                        tunerVuLevelFlow = viewModel.tunerVuLevel,
                        onRolePillClick = { viewModel.setShowQuickRolePicker(true) },
                        onLogoClick = { viewModel.giveReferenceNote() },
                        onSettingsClick = {
                            if (uiState.activeTab == AppTab.SETTINGS) viewModel.selectTab(AppTab.STUDIO)
                            else viewModel.selectTab(AppTab.SETTINGS)
                        },
                        onLogoSlotPositioned = onLogoSlotPositioned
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
                                    onToggleSatbVoice = viewModel::toggleSatbVoice,
                                    onSoloSatbVoice = viewModel::soloSatbVoice,
                                    onStepPitch = viewModel::stepPitch,
                                    onTogglePlay = viewModel::togglePlay,
                                    onPlayOnce = viewModel::playOnce,
                                    onGiveReference = { viewModel.giveReferenceNote() },
                                    onToggleLockPitch = viewModel::toggleLockPitch,
                                    onToggleCoach = viewModel::requestToggleCoach,
                                    onSetCoachMode = viewModel::setCoachMode,
                                    onTogglePlaySelfRecording = viewModel::togglePlaySelfRecording,
                                    onOpenControls = { viewModel.setShowControlsSheet(true) },
                                    onOpenTools = { viewModel.setShowToolsSheet(true) },
                                    onNextRoutineStep = viewModel::nextRoutineStep,
                                    onPrevRoutineStep = viewModel::prevRoutineStep,
                                    onStopRoutine = viewModel::stopRoutine,
                                    satbDisplayMidi = { idx -> viewModel.satbDisplayMidi(uiState, idx) },
                                    onContinueBriefing = viewModel::continueRoutineAfterBriefing,
                                    onPlayBriefingDemo = viewModel::playRoutineBriefingDemo,
                                    onSkipBriefingStep = viewModel::skipRoutineBriefingStep,
                                    onTogglePauseBetweenSteps = viewModel::setDirectorStepPauseEnabled,
                                    onStartHoldReference = viewModel::startHoldReferenceNote,
                                    onStopHoldReference = viewModel::stopHoldReferenceNote,
                                    onSetBreathInhale = viewModel::setBreathInhaleBeats,
                                    onSetBreathHold = viewModel::setBreathHoldBeats,
                                    onSetBreathExhale = viewModel::setBreathExhaleBeats,
                                    onSetBreathRest = viewModel::setBreathRestBeats,
                                    onSetBreathContinuous = viewModel::setBreathContinuousMode,
                                    onApplyBreathPreset = viewModel::applyBreathPreset,
                                    onAcceptBreathProgression = viewModel::acceptBreathProgressionPlus2,
                                    onSetDirectorSessionNote = viewModel::setDirectorSessionNote,
                                    onSaveCurrentSession = viewModel::saveCurrentSessionAsCustomRoutine,
                                    onSetAutoDemoFirstRep = viewModel::setAutoDemoFirstRep,
                                    onSetSatbVoiceWeight = viewModel::setSatbVoiceWeight,
                                    onResetSatbVoiceWeights = viewModel::resetSatbVoiceWeights,
                                    onOpenCustomPatternBuilder = { viewModel.setShowCustomPatternDialog(true) },
                                    onStepPedagogicalExercise = viewModel::stepPedagogicalExercise,
                                    onContinueRecommendedExercise = viewModel::continueToRecommendedExercise,
                                    onRestartPedagogicalWarmup = viewModel::restartPedagogicalWarmup,
                                    onDismissFreeCompletion = viewModel::dismissFreeCompletionSummary,
                                    onSelectSyllableOverride = viewModel::setSyllableOverride,
                                    onToggleVowelMod = viewModel::setVowelModificationEnabled,
                                    playbackAnimFlow = viewModel.playbackAnimState,
                                    breathAnimFlow = viewModel.breathAnimState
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
                                    onClearHistory = viewModel::clearSessionHistory,
                                    onGenerateTimedRoutine = viewModel::generateTimeBoxedRoutine,
                                    onOpenCustomPatternBuilder = { viewModel.setShowCustomPatternDialog(true) },
                                    onDeleteCustomPattern = viewModel::deleteCustomPattern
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
                                    onSetEarHarmonic = viewModel::setEarHarmonicMode,
                                    onToggleJustBlend = viewModel::toggleJustBlendDrill,
                                    onStepJustBlendRoot = viewModel::stepJustBlendRoot,
                                    onSetJustBlendMinor = viewModel::setJustBlendMinor,
                                    tunerVuLevelFlow = viewModel.tunerVuLevel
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
                                    onReplayWelcomeIntro = {
                                        val audioMgr = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                                        viewModel.replayWelcomeIntro(audioMgr?.ringerMode == AudioManager.RINGER_MODE_NORMAL)
                                    },
                                    onToggleBackgroundPlayback = viewModel::setBackgroundPlaybackEnabled,
                                    onToggleBluetoothSpeaker = viewModel::setBluetoothSpeakerMode,
                                    onToggleMonoSpeaker = viewModel::setMonoSpeakerOutput,
                                    onSelectBluetoothLatencyMs = viewModel::setBluetoothLatencyMs,
                                    onCalibrateBluetoothLatency = {
                                        if (uiState.btLatencyCalibrating) viewModel.cancelBluetoothCalibration()
                                        else viewModel.requestStartBtLatencyCalibration()
                                    },
                                    onToggleDirectorStepPause = viewModel::setDirectorStepPauseEnabled,
                                    onToggleAutoDemoFirstRep = viewModel::setAutoDemoFirstRep,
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
            onSkip = viewModel::dismissOnboardingSkip,
            notation = uiState.noteNotation
        )
    }

    if (uiState.showExercisePicker) {
        ExercisePickerSheet(
            selectedIndex = uiState.exerciseIndex,
            onSelectExercise = viewModel::selectExercise,
            onDismiss = { viewModel.setShowExercisePicker(false) },
            exercises = uiState.allExercises,
            onCreateCustomPattern = {
                viewModel.setShowExercisePicker(false)
                viewModel.setShowCustomPatternDialog(true)
            },
            onDeleteCustomPattern = viewModel::deleteCustomPattern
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
            availableExercises = uiState.allExercises,
            onSave = viewModel::saveCustomRoutine,
            onDismiss = { viewModel.setShowCustomRoutineDialog(false) }
        )
    }

    if (uiState.showCustomPatternDialog) {
        CustomPatternDialog(
            onSave = viewModel::saveCustomPattern,
            onPreviewPattern = viewModel::previewCustomPattern,
            onStopPreview = viewModel::stopPreviewCustomPattern,
            onDismiss = { viewModel.setShowCustomPatternDialog(false) }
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
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Rutina VocalCor", shareCode))
                }
                viewModel.setShareRoutineTarget(null)
                coroutineScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        if (cm != null) "Código copiado al portapapeles."
                        else "No se pudo acceder al portapapeles."
                    )
                }
            },
            onShareExternal = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Rutina VocalCor: ${shareTarget.name}")
                    putExtra(Intent.EXTRA_TEXT, shareCode)
                }
                try {
                    context.startActivity(Intent.createChooser(sendIntent, "Compartir rutina"))
                } catch (_: ActivityNotFoundException) {
                    coroutineScope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar("No hay aplicación disponible para compartir texto.")
                    }
                }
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

    if (uiState.showQuickRolePicker) {
        QuickRolePickerDialog(
            currentRole = uiState.role,
            onPickRole = viewModel::pickQuickRole,
            onOpenFullOnboarding = {
                viewModel.setShowQuickRolePicker(false)
                viewModel.openOnboarding()
            },
            onDismiss = { viewModel.setShowQuickRolePicker(false) }
        )
    }

    if (uiState.showChordPadSheet) {
        ChordPadSheet(
            uiState = uiState,
            chordNotes = viewModel.chordPadNotes(uiState),
            onSelectRootMidi = viewModel::setChordPadRootMidi,
            onSelectQuality = viewModel::setChordPadQuality,
            onPlayFullChord = viewModel::playChordPad,
            onPlayArpeggiatedChord = viewModel::playArpeggiatedChordPad,
            onStartHoldChord = viewModel::startHoldChordPad,
            onStopHoldChord = viewModel::stopHoldChordPad,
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
            onStartHoldReference = viewModel::startHoldReferenceNote,
            onStopHoldReference = viewModel::stopHoldReferenceNote,
            onPlayOnce = viewModel::playOnce,
            onToggleLockPitch = viewModel::toggleLockPitch,
            onReverseHere = viewModel::reverseHere,
            onToggleVowelMod = viewModel::setVowelModificationEnabled,
            onToggleBluetoothSpeaker = viewModel::setBluetoothSpeakerMode,
            onToggleDirectorStepPause = viewModel::setDirectorStepPauseEnabled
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
                when (purpose) {
                    MicPurpose.TUNER -> viewModel.toggleTunerDemo()
                    MicPurpose.COACH -> {
                        viewModel.setCoachMode(CoachMode.DEMO)
                        viewModel.requestToggleCoach()
                    }
                    else -> if (purpose != null) viewModel.onMicPermissionDenied(purpose)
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
private fun QuickRolePickerDialog(
    currentRole: UserRole,
    onPickRole: (UserRole) -> Unit,
    onOpenFullOnboarding: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val ext = LocalVocalCorColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.lineSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_role_picker_dialog")
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Cambiar rol o cuerda",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                UserRole.entries.forEach { role ->
                    val selected = role == currentRole
                    val dotColor = when (role) {
                        UserRole.BASS -> ext.bass
                        UserRole.TENOR -> ext.tenor
                        UserRole.MEZZO -> ext.mezzo
                        UserRole.SOPRANO -> ext.soprano
                        UserRole.DIRECTOR -> ext.accentAmber
                        UserRole.SOLO -> ext.inTune
                    }
                    Surface(
                        onClick = { onPickRole(role) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) ext.accentAmber.copy(alpha = 0.14f) else ext.surfaceHigh.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, if (selected) ext.accentAmber else ext.lineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("quick_role_item_${role.key}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = role.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (selected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Seleccionado",
                                    tint = ext.accentAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = ext.lineSubtle)
                OutlinedButton(
                    onClick = onOpenFullOnboarding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("quick_role_open_onboarding_button"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Abrir asistente inicial completo")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

@Composable
private fun VocalCorLaunchSplash(
    isCinematic: Boolean,
    replayKey: Int = 0,
    targetLogoCenter: Offset? = null,
    onDismiss: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    val progress = remember(isCinematic, replayKey) { Animatable(0f) }
    var emblemHomeCenter by remember { mutableStateOf<Offset?>(null) }
    val forkPath = remember { Path() }
    val forkDrawnPath = remember { Path() }
    val forkMeasure = remember { PathMeasure() }

    LaunchedEffect(isCinematic, replayKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (isCinematic) 2150 else 300,
                easing = if (isCinematic) LinearEasing else FastOutSlowInEasing
            )
        )
    }

    val p = progress.value
    val handoffT = if (isCinematic && p > 0.78f) {
        FastOutSlowInEasing.transform(((p - 0.78f) / 0.22f).coerceIn(0f, 1f))
    } else 0f
    val sceneAlpha = (1f - handoffT).coerceIn(0f, 1f)
    val staveAlpha = if (isCinematic) (p / 0.28f).coerceIn(0f, 1f) else p
    val forkTrace = if (isCinematic) ((p - 0.05f) / 0.34f).coerceIn(0f, 1f) else 1f
    val logoPop = if (isCinematic) ((p - 0.16f) / 0.22f).coerceIn(0f, 1f) else 1f
    val vibAmp = if (isCinematic && p >= 0.18f && handoffT < 0.1f) {
        val vt = (p - 0.18f) / 0.60f
        sin(vt * 26f) * exp(-vt * 3.4f) * 4.2f
    } else 0f
    val textReveal = if (isCinematic) ((p - 0.40f) / 0.24f).coerceIn(0f, 1f) else p
    val bgColor = MaterialTheme.colorScheme.background
    val lineColor = ext.lineAccessible
    val amber = ext.accentAmber
    val inTuneColor = ext.inTune

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor.copy(alpha = sceneAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("vocalcor_launch_splash"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = sceneAlpha }
        ) {
            val w = size.width
            val h = size.height
            val centerY = h * 0.44f
            val centerX = w * 0.5f

            // Subtle warm halo behind the tuning fork
            val auraAlpha = if (isCinematic) (0.22f * logoPop) else 0.14f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(amber.copy(alpha = auraAlpha), Color.Transparent),
                    center = Offset(centerX, centerY),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(centerX, centerY)
            )

            // Act 1: 5 choral staff lines drawing across the paper
            val lineSpan = if (isCinematic) staveAlpha else 1f
            for (g in -2..2) {
                val ly = centerY + g * 26f
                val drawLen = w * 0.88f * lineSpan
                val leftX = centerX - drawLen / 2f
                drawLine(
                    color = lineColor.copy(alpha = 0.34f * staveAlpha),
                    start = Offset(leftX, ly),
                    end = Offset(leftX + drawLen, ly),
                    strokeWidth = if (g == 0) 2.4f else 1.5f
                )
            }

            // Calligraphic vector tuning-fork stroke revealed via PathMeasure
            if (isCinematic && forkTrace > 0.01f) {
                forkPath.reset()
                val fw = 68f
                val fh = 128f
                forkPath.moveTo(centerX - fw * 0.52f, centerY - fh * 0.55f)
                forkPath.lineTo(centerX - fw * 0.52f, centerY - fh * 0.02f)
                forkPath.cubicTo(
                    centerX - fw * 0.52f, centerY + fh * 0.24f,
                    centerX + fw * 0.52f, centerY + fh * 0.24f,
                    centerX + fw * 0.52f, centerY - fh * 0.02f
                )
                forkPath.lineTo(centerX + fw * 0.52f, centerY - fh * 0.55f)
                forkPath.moveTo(centerX, centerY + fh * 0.16f)
                forkPath.lineTo(centerX, centerY + fh * 0.56f)

                forkMeasure.setPath(forkPath, false)
                forkDrawnPath.reset()
                forkMeasure.getSegment(0f, forkMeasure.length * forkTrace, forkDrawnPath, true)
                drawPath(
                    path = forkDrawnPath,
                    color = amber.copy(alpha = 0.58f * (1f - (logoPop * 0.5f))),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Act 2: Three acoustic concentric waves expanding from the tuning fork
            if (isCinematic && p >= 0.18f) {
                for (wIdx in 0..2) {
                    val waveT = ((p - 0.18f - wIdx * 0.12f) / 0.52f).coerceIn(0f, 1f)
                    if (waveT > 0f && waveT < 1f) {
                        val radius = 64f + waveT * 290f
                        val waveAlpha = (1f - waveT) * (1f - waveT) * 0.52f
                        drawCircle(
                            color = amber.copy(alpha = waveAlpha),
                            radius = radius,
                            center = Offset(centerX, centerY),
                            style = Stroke(width = (4.2f - wIdx * 0.9f).coerceAtLeast(1.4f))
                        )
                    }
                }
            }

            // Act 3: Rising warm copper-bronze & sage atmospheric dust motes
            if (isCinematic && p >= 0.26f) {
                val moteT = ((p - 0.26f) / 0.74f).coerceIn(0f, 1f)
                for (m in 0 until 16) {
                    val seedAngle = m * 2.39996f
                    val spreadX = centerX + cos(seedAngle) * (w * 0.34f) * ((m % 5 + 2) / 6f)
                    val baseY = centerY + 130f - moteT * (160f + (m % 4) * 58f)
                    val sway = sin(moteT * PI.toFloat() * 2f + m) * 16f
                    val mAlpha = sin(moteT * PI.toFloat()).coerceIn(0f, 1f) * 0.52f
                    drawCircle(
                        color = if (m % 4 == 0) inTuneColor.copy(alpha = mAlpha) else amber.copy(alpha = mAlpha),
                        radius = 3.4f + (m % 3) * 1.5f,
                        center = Offset(spreadX + sway, baseY)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .onGloballyPositioned { coords ->
                        emblemHomeCenter = coords.boundsInRoot().center
                    }
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, ext.accentAmber.copy(alpha = 0.55f * logoPop)),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val home = emblemHomeCenter
                            val dest = targetLogoCenter
                            val dx = if (home != null && dest != null) (dest.x - home.x) * handoffT else 0f
                            val dy = if (home != null && dest != null) (dest.y - home.y) * handoffT else 0f
                            val baseScale = 0.76f + 0.24f * logoPop
                            val targetRatio = 48f / 104f
                            val finalScale = baseScale + (targetRatio - baseScale) * handoffT
                            translationX = dx
                            translationY = dy
                            scaleX = finalScale
                            scaleY = finalScale
                            rotationZ = vibAmp * (1f - handoffT)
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
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = textReveal * sceneAlpha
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
    playbackAnimFlow: StateFlow<PlaybackAnimState>? = null,
    breathAnimFlow: StateFlow<BreathAnimState>? = null,
    tunerVuLevelFlow: StateFlow<Float>? = null,
    onRolePillClick: () -> Unit,
    onLogoClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLogoSlotPositioned: (Offset) -> Unit = {}
) {
    val ext = LocalVocalCorColors.current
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
                    VocalCorLogoPulseButton(
                        isPlaying = uiState.isPlaying,
                        tunerMicActive = uiState.tunerMicActive,
                        coachEnabled = uiState.coachEnabled,
                        fallbackStudioLevel = uiState.studioSoundLevel,
                        fallbackTunerLevel = uiState.tunerVuLevel,
                        playbackAnimFlow = playbackAnimFlow,
                        breathAnimFlow = breathAnimFlow,
                        tunerVuLevelFlow = tunerVuLevelFlow,
                        onLogoClick = onLogoClick,
                        onLogoSlotPositioned = onLogoSlotPositioned
                    )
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

@Composable
private fun VocalCorLogoPulseButton(
    isPlaying: Boolean,
    tunerMicActive: Boolean,
    coachEnabled: Boolean,
    fallbackStudioLevel: Float,
    fallbackTunerLevel: Float,
    playbackAnimFlow: StateFlow<PlaybackAnimState>?,
    breathAnimFlow: StateFlow<BreathAnimState>?,
    tunerVuLevelFlow: StateFlow<Float>?,
    onLogoClick: () -> Unit,
    onLogoSlotPositioned: (Offset) -> Unit
) {
    val ext = LocalVocalCorColors.current
    val livePlayback = playbackAnimFlow?.collectAsStateWithLifecycle()?.value
    val liveBreath = breathAnimFlow?.collectAsStateWithLifecycle()?.value
    val liveTuner = tunerVuLevelFlow?.collectAsStateWithLifecycle()?.value
    val studioLevel = maxOf(
        livePlayback?.soundLevel ?: 0f,
        liveBreath?.soundLevel ?: 0f,
        fallbackStudioLevel
    )
    val tunerLevel = liveTuner ?: fallbackTunerLevel
    val soundLevel = maxOf(studioLevel, tunerLevel)
    val logoLive = isPlaying || tunerMicActive || coachEnabled || soundLevel > 0.08f
    val animatedLevel by animateFloatAsState(
        targetValue = if (logoLive) soundLevel.coerceIn(0.18f, 1f) else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "logoPulseLevel"
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .onGloballyPositioned { coords ->
                onLogoSlotPositioned(coords.boundsInRoot().center)
            },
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
            border = directionalBorder(accentColor = if (logoLive) ext.accentAmber else null),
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
