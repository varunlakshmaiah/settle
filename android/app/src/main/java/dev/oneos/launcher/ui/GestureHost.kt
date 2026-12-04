package dev.oneos.launcher.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.systemGestureExclusion
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.foundation.layout.widthIn
import dev.oneos.launcher.service.LockService
import dev.oneos.launcher.data.Speech
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.MutableStateFlow
import dev.oneos.launcher.ui.type.PauseScreen
import dev.oneos.launcher.ui.type.Pausing
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.CompositionLocalProvider
import android.widget.Toast
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.draggable2D
import androidx.compose.foundation.gestures.rememberDraggable2DState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import dev.oneos.launcher.R
import dev.oneos.launcher.data.Settings
import dev.oneos.launcher.data.SystemApps
import dev.oneos.launcher.ui.settings.SettingsScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.oneos.launcher.domain.Person
import dev.oneos.launcher.ui.people.PeopleScreen
import dev.oneos.launcher.ui.people.PeopleViewModel
import dev.oneos.launcher.ui.rest.LocalSwipeApps
import dev.oneos.launcher.ui.rest.LocalSwipeWidgets
import dev.oneos.launcher.ui.widgets.WidgetsScreen
import dev.oneos.launcher.data.WidgetOffer
import dev.oneos.launcher.data.WidgetsRepository
import dev.oneos.launcher.domain.WidgetColumn
import dev.oneos.launcher.ui.rest.RestScreen
import dev.oneos.launcher.ui.rest.RestViewModel
import dev.oneos.launcher.ui.theme.OneTheme
import dev.oneos.launcher.ui.theme.Text
import dev.oneos.launcher.ui.type.TypeScreen
import dev.oneos.launcher.ui.type.TypeViewModel
import dev.oneos.launcher.ui.waiting.WaitingScreen
import dev.oneos.launcher.ui.waiting.WaitingViewModel
import java.time.LocalDateTime
import kotlin.math.abs

/** TH-10: true while the phone's wallpaper shows behind the resting screen. */
val LocalWallpaper = staticCompositionLocalOf { false }

/** G-9: the swipes the user gave the Widgets screen, out of the map that also holds apps. */
fun widgetSwipes(swipeApps: Map<String, String>): Set<Destination> =
    Destination.entries.filter { swipeApps[it.name] == WidgetColumn.SWIPE_VALUE }.toSet()

/** Rest is the centre. Each of the others is one swipe away. Camera is a hand-off, not a screen. */
enum class Destination { Rest, Type, People, Waiting, Camera }

/**
 * Where the host is, as one two-axis offset in pixels. Zero is rest. A drag moves the offset along
 * one axis, and letting go picks the destination the offset then settles on.
 */
class GestureHostState {
    /** Where the host is settled, or heading once the finger lifts. */
    var destination by mutableStateOf(Destination.Rest)
    var offset by mutableStateOf(Offset.Zero)
        private set
    var dragging by mutableStateOf(false)
        private set
    var size = IntSize.Zero
        private set
    var flingSpeed = 0f

    /** The settings screen sits over everything. While it is open, swipes move nothing underneath. */
    var settingsOpen by mutableStateOf(false)

    /** T-45: the app that is waiting to open, over everything. */
    var pause by mutableStateOf<Pausing?>(null)

    /** G-8: the menu a hold opened, floating over whatever screen is showing. */
    var menu by mutableStateOf<HoldMenu?>(null)

    private var horizontal = false

    /** G-7: dragged far enough from rest that letting go goes there. */
    var crossed by mutableStateOf(false)

    /** While Back is being drawn nothing else moves the screen. */
    var leaning by mutableStateOf(false)

    /** Back is being drawn and not yet let go: the screen leans a little towards rest (Android 14 on). */
    fun lean(progress: Float) {
        leaning = true
        if (destination != Destination.Rest && !dragging) offset = position(destination) * (1f - 0.15f * progress.coerceIn(0f, 1f))
    }

    /** The phone was turned or unfolded: what is on screen stays there (N-11). */
    fun resized(to: IntSize) {
        if (to == size) return
        size = to
        if (!dragging) offset = position(destination)
    }

    fun position(destination: Destination): Offset = when (destination) {
        Destination.Rest -> Offset.Zero
        Destination.Type -> Offset(0f, -size.height.toFloat())
        Destination.People -> Offset(size.width.toFloat(), 0f)
        Destination.Waiting -> Offset(0f, size.height.toFloat())
        Destination.Camera -> Offset(-size.width.toFloat(), 0f)
    }

    /** Moves with the finger and returns how much of [delta] was used. */
    fun dragBy(delta: Offset): Offset {
        if (settingsOpen || menu != null || pause != null) return Offset.Zero
        if (!dragging) {
            // Lock to one axis. From rest the first movement decides; a destination only moves back the way it came.
            horizontal = when (destination) {
                Destination.Rest -> abs(delta.x) > abs(delta.y)
                Destination.People, Destination.Camera -> true
                Destination.Type, Destination.Waiting -> false
            }
        }
        // From rest the whole axis is open. From a destination, only the stretch between it and rest.
        val end = position(destination)
        fun limit(value: Float, end: Float, max: Int) =
            if (destination == Destination.Rest) value.coerceIn(-max.toFloat(), max.toFloat())
            else value.coerceIn(minOf(0f, end), maxOf(0f, end))
        val moved =
            if (horizontal) Offset(limit(offset.x + delta.x, end.x, size.width), 0f)
            else Offset(0f, limit(offset.y + delta.y, end.y, size.height))
        val used = moved - offset
        if (used != Offset.Zero) {
            dragging = true
            offset = moved
            if (destination == Destination.Rest) crossed = if (horizontal) abs(moved.x) > size.width * 0.2f else abs(moved.y) > size.height * 0.2f
        }
        return used
    }

    /** The finger lifted: a quick flick decides by its direction, a slow drag by passing a fifth of the way. */
    fun settle(velocity: Offset) {
        if (!dragging) return
        val at = if (horizontal) offset.x else offset.y
        val speed = if (horizontal) velocity.x else velocity.y
        val length = if (horizontal) size.width else size.height
        // From rest, a fifth of the way goes there. From a screen, a fifth of the way back leaves it.
        val far = if (destination == Destination.Rest) 0.2f else 0.8f
        val outward = at != 0f && if (abs(speed) > flingSpeed) (speed > 0) == (at > 0) else abs(at) > length * far
        destination = when {
            !outward -> Destination.Rest
            horizontal -> if (at > 0) Destination.People else Destination.Camera
            else -> if (at > 0) Destination.Waiting else Destination.Type
        }
        dragging = false
    }

    suspend fun animateToDestination() {
        // Runs in the composition's clock, so it finishes at once when the system has animations removed (G-6).
        animate(Offset.VectorConverter, offset, position(destination), animationSpec = tween(200)) { value, _ ->
            offset = value
        }
    }

    /** Straight back to rest with no animation, for when the launcher is not on screen. */
    fun reset() {
        dragging = false
        destination = Destination.Rest
        offset = Offset.Zero
        settingsOpen = false
        menu = null
        pause = null
    }
}

@Composable
fun GestureHost(
    state: GestureHostState,
    now: LocalDateTime,
    typeViewModel: TypeViewModel,
    peopleViewModel: PeopleViewModel,
    restViewModel: RestViewModel,
    waitingViewModel: WaitingViewModel,
    systemApps: SystemApps,
    settings: Settings,
    onSettingsChange: (Settings) -> Unit,
    widgets: WidgetsRepository,
    onAddWidget: (WidgetOffer) -> Unit,
    shared: MutableStateFlow<String?>,
    spoken: MutableStateFlow<String?>,
    textTo: MutableStateFlow<Pair<List<String>, String>?>,
    onBecomeSmsApp: () -> Unit,
    speech: Speech,
    onSaveSettings: () -> Unit,
    onReadSettings: () -> Unit,
) {
    // G-9: a swipe given an app opens it, as the left swipe opens the camera. A person, or a key typed
    // on rest, still reaches the screen itself: that is the one destination [builtIn] lets through.
    val installed by typeViewModel.installed.collectAsStateWithLifecycle()
    val swipeApps = remember(settings.swipeApps, installed) {
        Destination.entries.mapNotNull { d -> settings.swipeApps[d.name]?.let { key -> installed.firstOrNull { it.key == key } }?.let { d to it } }.toMap()
    }
    var builtIn by remember { mutableStateOf<Destination?>(null) }
    val restFocus = remember { FocusRequester() }
    var typeFocused by remember { mutableStateOf(false) }
    fun appFor(destination: Destination) = if (destination == builtIn) null else swipeApps[destination]
    val widgetsAt = remember(settings.swipeApps) { widgetSwipes(settings.swipeApps) }
    fun widgetsFor(destination: Destination) = destination != builtIn && destination in widgetsAt

    val openPerson: (Person) -> Unit = {
        peopleViewModel.open(it)
        builtIn = Destination.People
        state.destination = Destination.People
    }
    val context = LocalContext.current
    state.flingSpeed = with(LocalDensity.current) { 125.dp.toPx() }

    // A drag that starts on a list reaches the host only through what the list does not use.
    val scrollConnection = remember(state) { HostScrollConnection(state) }

    // Restarting on a new drag cancels the animation, so the screen never fights the finger.
    LaunchedEffect(state.destination, state.dragging, state.settingsOpen, state.leaning) {
        if (state.dragging || state.leaning) return@LaunchedEffect
        state.animateToDestination()
        // T-15: keys reach rest only while something there has focus, and leaving Type clears it.
        if (state.destination == Destination.Rest && !state.settingsOpen) restFocus.requestFocus()
    }
    LaunchedEffect(state.destination) {
        state.menu = null
        // A screen can leave mid-fling, before the list reports that its scroll has ended.
        scrollConnection.listScrolled = false
        // Leaving Type clears what was typed. (Arriving at Type must not: T-15 arrives with a letter.)
        if (state.destination != Destination.Type) {
            typeViewModel.query.value = ""
            typeFocused = false
        }
        // People opens on its list each time. Rest is the one place nothing can be on its way to a person from.
        if (state.destination == Destination.Rest) {
            peopleViewModel.leave()
            builtIn = null
        }
        // N-3: the camera, or the app a swipe was given, opens the moment the swipe commits, not after the animation.
        val app = appFor(state.destination)
        if (widgetsFor(state.destination)) Unit
        else if (app != null) typeViewModel.open(app)
        else if (state.destination == Destination.Camera && !systemApps.openCamera()) {
            Toast.makeText(context, R.string.camera_not_found, Toast.LENGTH_LONG).show()
            state.destination = Destination.Rest
        }
    }
    // P-22: after the effects above, which clear People whenever rest is reached.
    // Only while this one is in front: Home can leave a second activity of Settle behind it (see [Front]), which
    // would otherwise take what was meant for this one.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(shared) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { shared.filterNotNull().collect { text ->
            shared.value = null
            state.settingsOpen = false
            state.pause = null
            builtIn = Destination.People
            state.destination = Destination.People
            peopleViewModel.close()
            peopleViewModel.sharing.value = text
        } }
    }
    LaunchedEffect(textTo) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { textTo.filterNotNull().collect { (numbers, words) ->
            textTo.value = null
            state.settingsOpen = false
            state.pause = null
            builtIn = Destination.People
            state.destination = Destination.People
            peopleViewModel.leave()
            if (words.isNotEmpty()) peopleViewModel.sharing.value = words
            // A reply to several would go to one of them and look as if it went to all. The words wait for someone to be chosen.
            if (numbers.size == 1) openPerson(peopleViewModel.whoHas(numbers.single()))
            else Toast.makeText(context, R.string.texts_one_at_a_time, Toast.LENGTH_LONG).show()
        } }
    }
    LaunchedEffect(spoken) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { spoken.filterNotNull().collect { words ->
            spoken.value = null
            typeViewModel.query.value = words
            builtIn = Destination.Type
            state.destination = Destination.Type
        } }
    }
    LaunchedEffect(typeViewModel) { typeViewModel.pauses.collect { state.pause = it } }
    // G-7: a short tick in the hand when a swipe commits, if the phone has touch feedback switched on.
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.crossed) { if (state.crossed && state.dragging) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate) }
    LaunchedEffect(state.destination) {
        // A flick, or a tap on the hint, has had no tick yet.
        if (state.destination != Destination.Rest && !state.crossed) haptics.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        state.crossed = false
    }
    // L-4: Back returns to rest, and does nothing on rest.
    PredictiveBackHandler { progress ->
        try {
            progress.collect { state.lean(it.progress) }
            state.destination = Destination.Rest
        } finally {
            // Let go or thought better of: the screen goes where it belongs, as after a drag.
            state.leaning = false
        }
    }

    val showType by remember { derivedStateOf { state.offset.y < 0f || state.destination == Destination.Type } }
    val showPeople by remember { derivedStateOf { state.offset.x > 0f || state.destination == Destination.People } }
    val showWaiting by remember { derivedStateOf { state.offset.y > 0f || state.destination == Destination.Waiting } }
    val showCamera by remember { derivedStateOf { state.offset.x < 0f || state.destination == Destination.Camera } }

    /** Places a layer where it rests relative to the resting screen, moved by the shared offset. */
    fun Modifier.layer(home: Destination) = graphicsLayer {
        val at = state.offset - state.position(home)
        translationX = at.x
        translationY = at.y
    }

    Box(
        Modifier
            .fillMaxSize()
            // With the wallpaper on, only the resting screen lets it through. Every other screen is opaque.
            .then(if (settings.wallpaper) Modifier else Modifier.background(OneTheme.current.colors.ground))
            .onSizeChanged(state::resized)
            // T-15: with a hardware keyboard, a letter or digit typed on rest starts a search with it.
            // Without this the first key press would land on whichever button happens to hold focus.
            .onPreviewKeyEvent { event ->
                val typed = event.utf16CodePoint.toChar()
                when {
                    state.settingsOpen || event.type != KeyEventType.KeyDown -> false
                    state.destination == Destination.Rest && typed.isLetterOrDigit() -> {
                        typeViewModel.query.value = typed.toString()
                        builtIn = Destination.Type
                        state.destination = Destination.Type
                        true
                    }
                    // Keys that come before Type's field has focus would be lost.
                    state.destination == Destination.Type && builtIn == Destination.Type && !typeFocused &&
                        (typed.isLetterOrDigit() || typed == ' ') -> {
                        typeViewModel.query.value += typed
                        true
                    }
                    else -> false
                }
            }
            .focusRequester(restFocus)
            .focusTarget()
            .nestedScroll(scrollConnection)
            .draggable2D(
                state = rememberDraggable2DState { state.dragBy(it) },
                onDragStopped = { state.settle(Offset(it.x, it.y)) },
            ),
    ) {
      CompositionLocalProvider(LocalHoldMenu provides { state.menu = it }, LocalWallpaper provides settings.wallpaper,
        LocalSwipeApps provides swipeApps, LocalSwipeWidgets provides widgetsAt,
      ) {
        /** A phone's width in the middle of a wide screen, on a ground that hides what is underneath. */
        @Composable
        fun Readable(content: @Composable () -> Unit) = Box(
            Modifier.fillMaxSize().background(OneTheme.current.colors.ground),
            contentAlignment = Alignment.TopCenter,
        ) { Box(Modifier.widthIn(max = 600.dp)) { content() } }
        @Composable
        fun Widgets() = Readable { WidgetsScreen(widgets, settings.widgets, { onSettingsChange(settings.copy(widgets = it)) }, onAddWidget) }
        // N-5: TalkBack says which screen it has come to. While a menu is open it sees only the menu.
        fun Modifier.pane(name: String) = semantics { paneTitle = name }
        // A pause (T-45) and settings replace the screens, not cover them, so the keyboard and TalkBack see only them.
        val pausing = state.pause
        if (pausing != null) {
            // Turning away goes back to rest, as Home does: the way in may have been a swipe with no screen of its own.
            PauseScreen(pausing) {
                state.pause = null
                state.destination = Destination.Rest
            }
        } else if (state.settingsOpen) {
            val access by waitingViewModel.access.collectAsStateWithLifecycle()
            val names by peopleViewModel.names.collectAsStateWithLifecycle()
            Readable { SettingsScreen(settings, now, access, systemApps, installed, names, onSettingsChange, onSaveSettings, onReadSettings, onClose = { state.settingsOpen = false }, onBecomeSmsApp = onBecomeSmsApp) }
        } else Box(Modifier.fillMaxSize().then(if (state.menu != null) Modifier.clearAndSetSemantics {} else Modifier)) {
            Box(Modifier.layer(Destination.Rest)) {
                RestScreen(
                    now,
                    restViewModel,
                    showHint = settings.gestureHint,
                    onOpenPerson = openPerson,
                    onOpenAppSettings = systemApps::openAppSettings,
                    onGo = { state.destination = it },
                    onOpenSettings = { state.settingsOpen = true },
                    onOpenHomeSettings = systemApps::openHomeSettings,
                    onOpenSystemSettings = systemApps::openSystemSettings,
                    onLock = if (!settings.doubleTapLock) null else ({
                        if (!LockService.lock()) Toast.makeText(context, R.string.lock_not_allowed, Toast.LENGTH_LONG).show()
                    }),
                    onAlarms = { if (!systemApps.showAlarms()) Toast.makeText(context, R.string.no_clock_app, Toast.LENGTH_LONG).show() },
                    onToday = {
                        typeViewModel.query.value = "today"
                        builtIn = Destination.Type
                        state.destination = Destination.Type
                    },
                )
                // G-11: Back does nothing on rest, so a swipe that starts at the very edge, at the height of a thumb, is Settle's.
                // Android gives up no more than 200 dp of each edge.
                if (state.destination == Destination.Rest && !state.dragging && state.menu == null) for (edge in listOf(Alignment.CenterStart, Alignment.CenterEnd)) {
                    Box(Modifier.align(edge).size(40.dp, 200.dp).systemGestureExclusion())
                }
            }
            if (showType) Box(Modifier.layer(Destination.Type).pane(stringResource(R.string.destination_type))) {
                if (widgetsFor(Destination.Type)) Widgets() else appFor(Destination.Type)?.let { HandOff(Glyph.Up, it.name, state.crossed) } ?: Readable { TypeScreen(
                    typeViewModel,
                    active = state.destination == Destination.Type,
                    onFocus = { typeFocused = it },
                    onDraft = { person, words ->
                        peopleViewModel.sharing.value = words
                        openPerson(person)
                    },
                    speech = speech,
                    onOpenPerson = openPerson,
                    onOpenAppSettings = systemApps::openAppSettings,
                    onOpenSettings = { state.settingsOpen = true },
                ) }
            }
            if (showPeople) Box(Modifier.layer(Destination.People).pane(stringResource(R.string.destination_people))) {
                if (widgetsFor(Destination.People)) Widgets()
                else appFor(Destination.People)?.let { HandOff(Glyph.Right, it.name, state.crossed) } ?: PeopleScreen(peopleViewModel, systemApps)
            }
            if (showWaiting) Box(Modifier.layer(Destination.Waiting).pane(stringResource(R.string.destination_waiting))) {
                if (widgetsFor(Destination.Waiting)) Widgets()
                else appFor(Destination.Waiting)?.let { HandOff(Glyph.Down, it.name, state.crossed) }
                    ?: Readable { WaitingScreen(waitingViewModel, systemApps, onOpenPerson = openPerson) }
            }
            if (showCamera) Box(Modifier.layer(Destination.Camera)) {
                if (widgetsFor(Destination.Camera)) Widgets()
                else HandOff(Glyph.Camera, appFor(Destination.Camera)?.name ?: stringResource(R.string.destination_camera), state.crossed)
            }
        }
        state.menu?.let { menu -> HoldMenuCard(menu) { state.menu = null } }
      }
    }
}

/** What slides in under the finger on a swipe that opens an app. The app itself replaces it. */
@Composable
private fun HandOff(glyph: Glyph, name: String, crossed: Boolean = false) {
    val theme = OneTheme.current
    val alpha by animateFloatAsState(if (crossed) 1f else 0.55f, tween(140), label = "handOffAlpha")
    val scale by animateFloatAsState(if (crossed) 1.06f else 0.94f, tween(140), label = "handOffScale")
    Column(
        Modifier.fillMaxSize().background(theme.colors.ground).graphicsLayer {
            this.alpha = alpha
            scaleX = scale
            scaleY = scale
        },
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Glyph(glyph, if (crossed) theme.colors.accent else theme.colors.ink, size = 48.dp)
        Text(name, style = theme.type.headline)
    }
}

/** Lets a drag that starts on a list reach the host, through what the list does not use. */
private class HostScrollConnection(private val state: GestureHostState) : NestedScrollConnection {

    // Once a drag has scrolled the list, reaching the list's end must not carry on into
    // leaving the screen. Only a drag that starts with the list already at its end moves the host.
    var listScrolled = false

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (state.dragging && source == NestedScrollSource.UserInput) state.dragBy(available) else Offset.Zero

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput) return Offset.Zero
        // Compared by distance: a list at its end reports a consumed offset of minus zero.
        if (!state.dragging && consumed.getDistanceSquared() > 0f) listScrolled = true
        return if (listScrolled) Offset.Zero else state.dragBy(available)
    }

    override suspend fun onPreFling(available: Velocity): Velocity {
        if (!state.dragging) return Velocity.Zero
        state.settle(Offset(available.x, available.y))
        return available
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        listScrolled = false
        return Velocity.Zero
    }
}
