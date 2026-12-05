package com.pranshulgg.clockmaster.expressive

import android.content.Intent
import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.pranshulgg.clockmaster.expressive.core.Alarm
import com.pranshulgg.clockmaster.expressive.core.ClockTimer
import com.pranshulgg.clockmaster.expressive.core.Lap
import com.pranshulgg.clockmaster.expressive.core.Stopwatch
import com.pranshulgg.clockmaster.expressive.core.TimerState as ExprTimerState
import com.pranshulgg.clockmaster.expressive.core.WorldCity
import com.pranshulgg.clockmaster.expressive.core.alarmConfirmationUntil
import com.pranshulgg.clockmaster.expressive.data.DEFAULT_TIMER_PRESETS
import com.pranshulgg.clockmaster.expressive.data.SILENT
import com.pranshulgg.clockmaster.expressive.data.WeekStart
import com.pranshulgg.clockmaster.expressive.ui.AlarmConfirmation
import com.pranshulgg.clockmaster.expressive.ui.AlarmConfirmationPresenter
import com.pranshulgg.clockmaster.expressive.ui.ClockDock
import com.pranshulgg.clockmaster.expressive.ui.DOCK_HEIGHT
import com.pranshulgg.clockmaster.expressive.ui.GlassBackdrop
import com.pranshulgg.clockmaster.expressive.ui.LocalAlarmCards24Hour
import com.pranshulgg.clockmaster.expressive.ui.Tab
import com.pranshulgg.clockmaster.expressive.ui.rememberElapsedTicker
import com.pranshulgg.clockmaster.expressive.ui.responsive.LocalAppWindowSizeInfo
import com.pranshulgg.clockmaster.expressive.ui.responsive.rememberAppWindowSizeInfo
import com.pranshulgg.clockmaster.expressive.ui.screens.AlarmsScreen
import com.pranshulgg.clockmaster.expressive.ui.screens.ClockHandMotion
import com.pranshulgg.clockmaster.expressive.ui.screens.ClockHandMotionSaver
import com.pranshulgg.clockmaster.expressive.ui.screens.LocalClockHandMotion
import com.pranshulgg.clockmaster.expressive.ui.screens.LocalWorldClockCallbacks
import com.pranshulgg.clockmaster.expressive.ui.screens.LocalWorldClockPresentation
import com.pranshulgg.clockmaster.expressive.ui.screens.SelectionToolbar
import com.pranshulgg.clockmaster.expressive.ui.screens.StopwatchScreen
import com.pranshulgg.clockmaster.expressive.ui.screens.TimersScreen
import com.pranshulgg.clockmaster.expressive.ui.screens.WideClockPages
import com.pranshulgg.clockmaster.expressive.ui.screens.WorldClockCallbacks
import com.pranshulgg.clockmaster.expressive.ui.screens.WorldClockPanel
import com.pranshulgg.clockmaster.expressive.ui.screens.WorldClockPresentation
import com.pranshulgg.clockmaster.expressive.ui.screens.useWideClockPages
import com.pranshulgg.clockmaster.expressive.ui.sheets.AddCitySheet
import com.pranshulgg.clockmaster.expressive.ui.sheets.AlarmEditSheet
import com.pranshulgg.clockmaster.expressive.ui.sheets.NewAlarmPickerSheet
import com.pranshulgg.clockmaster.expressive.ui.sheets.prettify
import com.pranshulgg.clockmaster.helpers.AlarmScheduler
import com.pranshulgg.clockmaster.helpers.PreferencesHelper
import com.pranshulgg.clockmaster.models.AlarmViewModel
import com.pranshulgg.clockmaster.models.HomeViewModel
import com.pranshulgg.clockmaster.models.TimerItem
import com.pranshulgg.clockmaster.models.TimerState as CmTimerState
import com.pranshulgg.clockmaster.models.TimersViewModel
import com.pranshulgg.clockmaster.models.TimezoneViewModel
import com.pranshulgg.clockmaster.repository.StopwatchRepository
import com.pranshulgg.clockmaster.roomDB.AlarmEntity
import com.pranshulgg.clockmaster.roomDB.Timezone
import com.pranshulgg.clockmaster.services.StopwatchForegroundService
import com.pranshulgg.clockmaster.services.TimerAlarmService
import com.pranshulgg.clockmaster.services.TimerForegroundService
import com.pranshulgg.clockmaster.ui.components.DropdownMenu
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private val DOCK_CLEARANCE = 20.dp
private val DOCK_RESERVE = DOCK_HEIGHT + DOCK_CLEARANCE + 12.dp

private fun AlarmEntity.toExpressiveAlarm(): Alarm = Alarm(
    id = id.toLong(),
    time = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59)),
    label = label,
    days = repeatDays.mapNotNull { code ->
        when (code) {
            0 -> DayOfWeek.SUNDAY
            1 -> DayOfWeek.MONDAY
            2 -> DayOfWeek.TUESDAY
            3 -> DayOfWeek.WEDNESDAY
            4 -> DayOfWeek.THURSDAY
            5 -> DayOfWeek.FRIDAY
            6 -> DayOfWeek.SATURDAY
            else -> null
        }
    }.toSet(),
    enabled = enabled,
    vibrate = vibrate,
    soundUri = if (sound == null && enabled) null else sound,
)

private fun Alarm.toAlarmEntity(snoozeMins: Int = 10): AlarmEntity = AlarmEntity(
    id = if (id <= 0L) 0 else id.toInt(),
    hour = time.hour,
    minute = time.minute,
    repeatDays = days.map { it.value % 7 }.sorted(),
    label = label,
    enabled = enabled,
    sound = soundUri,
    vibrate = vibrate,
    snoozeTime = snoozeMins,
)

private fun Timezone.toWorldCity(): WorldCity {
    val base = prettify(zone.id)
    val parts = displayName.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    val cityName = parts.firstOrNull() ?: base.city
    val regionName = parts.drop(1).joinToString(", ").ifBlank { base.region }
    return base.copy(city = cityName, region = regionName, catalogueId = zoneId)
}

private fun TimerItem.toClockTimer(nowElapsed: Long): ClockTimer {
    val st = when (state) {
        CmTimerState.Running -> if (remainingMillis <= 0L) ExprTimerState.FINISHED else ExprTimerState.RUNNING
        CmTimerState.Paused -> ExprTimerState.PAUSED
        CmTimerState.Finished -> ExprTimerState.FINISHED
    }
    return ClockTimer(
        id = id.hashCode().toLong(),
        label = label,
        total = Duration.ofMillis(initialMillis.coerceAtLeast(1000L)),
        state = st,
        deadlineElapsedMillis = if (st == ExprTimerState.RUNNING) nowElapsed + remainingMillis else 0L,
        pausedRemaining = Duration.ofMillis(remainingMillis.coerceAtLeast(0L)),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveHomeShell(
    navController: NavController,
    homeViewModel: HomeViewModel,
    alarmViewModel: AlarmViewModel,
    timezoneViewModel: TimezoneViewModel,
    timersViewModel: TimersViewModel,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val windowSizeInfo = rememberAppWindowSizeInfo()

    val alarmEntities by alarmViewModel.alarms.collectAsStateWithLifecycle(initialValue = emptyList())
    val alarms = remember(alarmEntities) { alarmEntities.map { it.toExpressiveAlarm() } }

    val tzList by timezoneViewModel.timezones.collectAsStateWithLifecycle()
    val cities = remember(tzList) { tzList.map { it.toWorldCity() } }

    var draftDuration by remember { mutableStateOf(Duration.ZERO) }
    var newlyAddedCityId by remember { mutableStateOf<String?>(null) }

    val worldGrid = rememberLazyGridState()
    val worldCollapse = rememberSaveable { mutableFloatStateOf(0f) }
    val worldPresentation = remember(worldGrid) { WorldClockPresentation(worldGrid, worldCollapse) }
    val analogueMotion = rememberSaveable(stateSaver = ClockHandMotionSaver) {
        mutableStateOf(ClockHandMotion(ZoneId.systemDefault()))
    }

    var activeTab by rememberSaveable {
        mutableStateOf(Tab.entries.getOrElse(homeViewModel.selectedItem) { Tab.ALARMS })
    }
    LaunchedEffect(activeTab) {
        homeViewModel.selectedItem = activeTab.ordinal
        if (activeTab != Tab.WORLD) {
            worldPresentation.deletionSelection.value = emptySet()
            worldPresentation.deletionConfirmation.value = false
        }
    }

    var editing by remember { mutableStateOf<Alarm?>(null) }
    var alarmEditorCancelling by remember { mutableStateOf(false) }
    var alarmEditorRequest by remember { mutableIntStateOf(0) }
    var showNewAlarmPicker by remember { mutableStateOf(false) }
    var showAddCitySheet by rememberSaveable { mutableStateOf(false) }
    var selectedWorldCityId by rememberSaveable { mutableStateOf<String?>(null) }
    var alarmSelectionCount by remember { mutableIntStateOf(0) }
    var clearSelectionSignal by remember { mutableIntStateOf(0) }
    var deleteClickSignal by remember { mutableIntStateOf(0) }

    val cards24Hour = PreferencesHelper.getBool("is24hr") ?: false
    val snoozeMinutes = PreferencesHelper.getInt("snooze_time") ?: 10
    val alarmConfirmations = remember(scope) { AlarmConfirmationPresenter(scope) }
    val snackbar = alarmConfirmations.hostState

    fun confirmAlarm(saved: Alarm) {
        if (!saved.enabled) return
        val now = ZonedDateTime.now()
        saved.nextFire(now)?.let { next ->
            alarmConfirmations.show("Alarm in ${alarmConfirmationUntil(now, next)}")
        }
    }

    fun saveAlarmDraft(draft: Alarm, onDone: () -> Unit) {
        val enabledDraft = draft.copy(enabled = true)
        val existing = alarmEntities.firstOrNull { it.id.toLong() == draft.id }
        val entity = enabledDraft.toAlarmEntity(snoozeMinutes)
        if (existing == null || draft.id <= 0L) {
            alarmViewModel.addAlarm(context, entity)
        } else {
            alarmViewModel.updateAlarm(entity)
            try {
                AlarmScheduler.scheduleAlarm(
                    context = context,
                    id = entity.id,
                    dayOfWeek = entity.repeatDays,
                    hour = entity.hour,
                    minute = entity.minute,
                    label = entity.label,
                    soundUri = entity.sound,
                    vibrate = entity.vibrate,
                    snoozeTime = entity.snoozeTime,
                )
            } catch (_: SecurityException) {
            }
        }
        confirmAlarm(enabledDraft)
        onDone()
    }

    val wideClockPages = useWideClockPages(
        windowSizeInfo.screenWidthDp.value,
        windowSizeInfo.screenHeightDp.value,
        LocalDensity.current.fontScale,
    )

    val worldCallbacks = remember(tzList, newlyAddedCityId) {
        WorldClockCallbacks(
            newlyAddedCity = newlyAddedCityId,
            onFinishCityEntrance = { newlyAddedCityId = null },
            onRemoveCities = { ids ->
                tzList.filter { it.zoneId in ids || it.toWorldCity().id in ids }
                    .forEach { timezoneViewModel.removeTimezone(it.zoneId) }
                if (selectedWorldCityId in ids) selectedWorldCityId = null
            },
        )
    }

    CompositionLocalProvider(
        LocalAppWindowSizeInfo provides windowSizeInfo,
        LocalWorldClockPresentation provides worldPresentation,
        LocalClockHandMotion provides analogueMotion,
        LocalWorldClockCallbacks provides worldCallbacks,
        LocalAlarmCards24Hour provides cards24Hour,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            snackbarHost = {
                SnackbarHost(snackbar, Modifier.padding(bottom = DOCK_RESERVE)) { AlarmConfirmation(it) }
            },
            topBar = {
                if ((activeTab == Tab.ALARMS && alarmSelectionCount > 0) ||
                    (activeTab == Tab.WORLD && worldPresentation.deletionSelection.value.isNotEmpty())
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .height(52.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        SelectionToolbar(
                            selectedCount = if (activeTab == Tab.WORLD) worldPresentation.deletionSelection.value.size else alarmSelectionCount,
                            onClearSelection = {
                                if (activeTab == Tab.WORLD) worldPresentation.deletionSelection.value = emptySet()
                                else clearSelectionSignal++
                            },
                            onDeleteClick = {
                                if (activeTab == Tab.WORLD) worldPresentation.deletionConfirmation.value = true
                                else deleteClickSignal++
                            },
                            deleteDescription = if (activeTab == Tab.WORLD) "Delete selected locations" else "Delete selected alarms",
                        )
                    }
                } else {
                    TopAppBar(
                        title = {},
                        actions = { DropdownMenu(navController) },
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    )
                }
            },
        ) { padding ->
            val ld = LocalLayoutDirection.current
            val underDock = padding.calculateBottomPadding() + DOCK_RESERVE
            val body = PaddingValues(
                start = padding.calculateStartPadding(ld) + 16.dp,
                end = padding.calculateEndPadding(ld) + 16.dp,
                top = padding.calculateTopPadding(),
                bottom = underDock,
            )
            val edgeToEdge = PaddingValues(
                top = padding.calculateTopPadding(),
                bottom = underDock,
            )

            GlassBackdrop(Modifier.fillMaxSize()) {
                val pagerState = rememberPagerState(initialPage = activeTab.ordinal, pageCount = { Tab.entries.size })
                var pagerNavigationTarget by remember { mutableStateOf<Int?>(null) }
                var pagerNavigationRequest by remember { mutableIntStateOf(0) }

                LaunchedEffect(activeTab, pagerNavigationRequest) {
                    val destination = activeTab.ordinal
                    pagerNavigationTarget = destination
                    val request = pagerNavigationRequest
                    try {
                        if (pagerState.currentPage != destination || pagerState.currentPageOffsetFraction != 0f) {
                            pagerState.animateScrollToPage(
                                destination,
                                animationSpec = tween(140, easing = FastOutSlowInEasing),
                            )
                        }
                    } finally {
                        if (request == pagerNavigationRequest) pagerNavigationTarget = null
                    }
                }

                LaunchedEffect(pagerState) {
                    snapshotFlow { Triple(pagerState.settledPage, pagerNavigationTarget, pagerState.isScrollInProgress) }
                        .distinctUntilChanged().drop(1).collect { (page, requested, scrolling) ->
                            if (requested == null && !scrolling) activeTab = Tab.entries[page]
                        }
                }

                val pageContent: @Composable (Tab) -> Unit = { current ->
                    when (if (current == Tab.WORLD) Tab.ALARMS else current) {
                        Tab.ALARMS -> {
                            val alarmCards: @Composable (Modifier, Boolean, PaddingValues) -> Unit = { layout, single, insets ->
                                AlarmsScreen(
                                    alarms = alarms,
                                    weekStart = WeekStart.SYSTEM,
                                    onToggle = { id ->
                                        val entity = alarmEntities.firstOrNull { it.id.toLong() == id } ?: return@AlarmsScreen
                                        val nextEnabled = !entity.enabled
                                        val updated = entity.copy(enabled = nextEnabled)
                                        alarmViewModel.updateAlarm(updated)
                                        if (nextEnabled) {
                                            try {
                                                AlarmScheduler.scheduleAlarm(
                                                    context, updated.id, updated.repeatDays, updated.hour,
                                                    updated.minute, updated.label, updated.sound, updated.vibrate, updated.snoozeTime,
                                                )
                                            } catch (_: SecurityException) {
                                            }
                                            confirmAlarm(updated.toExpressiveAlarm())
                                        } else {
                                            AlarmScheduler.cancelAlarm(context, updated.id)
                                        }
                                    },
                                    onEdit = { alarmEditorCancelling = false; editing = it },
                                    onAddAlarm = { showNewAlarmPicker = true },
                                    onDeleteAlarms = { ids ->
                                        alarmEntities.filter { it.id.toLong() in ids }.forEach {
                                            alarmViewModel.removeAlarm(context, it)
                                        }
                                    },
                                    onSelectionCountChange = { alarmSelectionCount = it },
                                    clearSelectionSignal = clearSelectionSignal,
                                    deleteClickSignal = deleteClickSignal,
                                    editingAlarm = editing.takeUnless { alarmEditorCancelling },
                                    widePane = single,
                                    contentPadding = insets,
                                    modifier = layout,
                                )
                            }
                            if (wideClockPages) {
                                WideClockPages(
                                    worldSelected = current == Tab.WORLD,
                                    panesOnly = true,
                                    cities = cities,
                                    selectedCityId = selectedWorldCityId,
                                    onSelectCity = { selectedWorldCityId = it.id },
                                    onShowLocalTime = { selectedWorldCityId = null },
                                    alarmContent = { alarmCards(it, true, PaddingValues(top = 8.dp, bottom = 64.dp)) },
                                    showAlarmEditor = false,
                                    alarmEditor = {},
                                    modifier = Modifier.padding(body),
                                )
                            } else {
                                androidx.compose.runtime.key(current) {
                                    if (current == Tab.WORLD) {
                                        WorldClockPanel(
                                            flatPortrait = true,
                                            cities = cities,
                                            selectedCityId = selectedWorldCityId,
                                            onSelectCity = { selectedWorldCityId = it.id },
                                            onShowLocalTime = { selectedWorldCityId = null },
                                            modifier = Modifier.padding(body),
                                        )
                                    } else {
                                        alarmCards(
                                            Modifier,
                                            false,
                                            PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding(), bottom = underDock),
                                        )
                                    }
                                }
                            }
                        }

                        Tab.WORLD -> Unit

                        Tab.TIMERS -> {
                            val timerItems by timersViewModel.timers.collectAsStateWithLifecycle()
                            val activeTimerItem = timerItems.firstOrNull { it.state == CmTimerState.Running }
                                ?: timerItems.firstOrNull { it.state == CmTimerState.Finished }
                                ?: timerItems.firstOrNull()
                            val nowElapsed by rememberElapsedTicker(active = activeTimerItem?.state == CmTimerState.Running)
                            val clockTimer = remember(activeTimerItem, nowElapsed) {
                                activeTimerItem?.toClockTimer(nowElapsed)
                            }
                            TimersScreen(
                                timer = clockTimer,
                                draft = draftDuration,
                                nowElapsedMillis = nowElapsed,
                                presets = DEFAULT_TIMER_PRESETS,
                                onDigit = { ch ->
                                    val totalSec = draftDuration.seconds.coerceAtLeast(0)
                                    val h = totalSec / 3600
                                    val m = (totalSec % 3600) / 60
                                    val s = totalSec % 60
                                    val digits = "%02d%02d%02d".format(h, m, s)
                                    val next = (digits.drop(1) + ch)
                                    val nh = next.substring(0, 2).toLong()
                                    val nm = next.substring(2, 4).toLong()
                                    val ns = next.substring(4, 6).toLong()
                                    draftDuration = Duration.ofSeconds((nh * 3600) + (nm * 60) + ns)
                                },
                                onBackspace = {
                                    val totalSec = draftDuration.seconds.coerceAtLeast(0)
                                    val h = totalSec / 3600
                                    val m = (totalSec % 3600) / 60
                                    val s = totalSec % 60
                                    val digits = "%02d%02d%02d".format(h, m, s)
                                    val next = "0" + digits.dropLast(1)
                                    val nh = next.substring(0, 2).toLong()
                                    val nm = next.substring(2, 4).toLong()
                                    val ns = next.substring(4, 6).toLong()
                                    draftDuration = Duration.ofSeconds((nh * 3600) + (nm * 60) + ns)
                                },
                                onResetDraft = { draftDuration = Duration.ZERO },
                                onPreset = { seconds ->
                                    draftDuration = Duration.ofSeconds(seconds.toLong())
                                },
                                onEditPreset = { _, _ -> },
                                onStart = {
                                    val ms = draftDuration.toMillis()
                                    if (ms > 0L) {
                                        val item = TimerItem(
                                            label = "Timer",
                                            initialMillis = ms,
                                            remainingMillis = ms,
                                            state = CmTimerState.Running,
                                            originalMillis = ms,
                                        )
                                        scope.launch {
                                            timersViewModel.addTimer(item)
                                            TimerForegroundService.startServiceIfTimersExist(context)
                                        }
                                        draftDuration = Duration.ZERO
                                    }
                                },
                                onPauseResume = {
                                    val cur = activeTimerItem ?: return@TimersScreen
                                    if (cur.state == CmTimerState.Running) {
                                        timersViewModel.pauseTimer(cur.id)
                                    } else if (cur.state == CmTimerState.Paused) {
                                        timersViewModel.resumeTimer(cur.id)
                                        TimerForegroundService.startServiceIfTimersExist(context)
                                    }
                                },
                                onAddTen = {
                                    val cur = activeTimerItem ?: return@TimersScreen
                                    timersViewModel.updateRemaining(cur.id, cur.remainingMillis + 60_000L)
                                    timersViewModel.updateInitial(cur.id, maxOf(cur.initialMillis, cur.remainingMillis + 60_000L))
                                },
                                onCancel = {
                                    val cur = activeTimerItem ?: return@TimersScreen
                                    TimerAlarmService.stopAlarm(context, cur.id)
                                    timersViewModel.removeTimer(cur.id)
                                },
                                contentPadding = edgeToEdge,
                            )
                        }

                        Tab.STOPWATCH -> {
                            val swRunning by StopwatchRepository.isRunning.collectAsStateWithLifecycle()
                            val swElapsedMs by StopwatchRepository.elapsedMs.collectAsStateWithLifecycle()
                            val swLapsRaw by StopwatchRepository.laps.collectAsStateWithLifecycle()
                            val nowElapsed by rememberElapsedTicker(active = swRunning)
                            val baseNow = SystemClock.elapsedRealtime()
                            val mappedLaps = remember(swLapsRaw) {
                                val chronological = swLapsRaw.reversed()
                                chronological.mapIndexed { idx, totalMs ->
                                    val prev = if (idx == 0) 0L else chronological[idx - 1]
                                    Lap(
                                        index = idx + 1,
                                        split = Duration.ofMillis((totalMs - prev).coerceAtLeast(0L)),
                                        total = Duration.ofMillis(totalMs.coerceAtLeast(0L)),
                                    )
                                }.reversed()
                            }
                            val swModel = remember(swRunning, swElapsedMs, mappedLaps, baseNow) {
                                Stopwatch(
                                    running = swRunning,
                                    startedAtElapsed = baseNow,
                                    accumulated = Duration.ofMillis(swElapsedMs.coerceAtLeast(0L)),
                                    laps = mappedLaps,
                                )
                            }
                            StopwatchScreen(
                                stopwatch = swModel,
                                nowElapsedMillis = if (swRunning) baseNow else nowElapsed,
                                onToggle = {
                                    val act = if (swRunning) StopwatchForegroundService.ACTION_PAUSE else StopwatchForegroundService.ACTION_RESUME
                                    val i = Intent(context, StopwatchForegroundService::class.java).apply { action = act }
                                    ContextCompat.startForegroundService(context, i)
                                },
                                onLap = {
                                    val i = Intent(context, StopwatchForegroundService::class.java).apply {
                                        action = StopwatchForegroundService.ACTION_LAP
                                    }
                                    context.startService(i)
                                },
                                onReset = {
                                    val i = Intent(context, StopwatchForegroundService::class.java).apply {
                                        action = StopwatchForegroundService.ACTION_RESET
                                    }
                                    context.startService(i)
                                },
                                contentPadding = edgeToEdge,
                            )
                        }
                    }
                }

                val pageGesturesEnabled = !showAddCitySheet && !showNewAlarmPicker && editing == null &&
                    alarmSelectionCount == 0 && worldPresentation.deletionSelection.value.isEmpty()

                Box(
                    Modifier.fillMaxSize().scrollable(
                        pagerState,
                        Orientation.Horizontal,
                        enabled = pageGesturesEnabled,
                        reverseDirection = ld == androidx.compose.ui.unit.LayoutDirection.Ltr,
                        flingBehavior = PagerDefaults.flingBehavior(
                            pagerState,
                            snapAnimationSpec = tween(140, easing = FastOutSlowInEasing),
                        ),
                    ),
                ) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 0,
                        key = { Tab.entries[it].key },
                        userScrollEnabled = pageGesturesEnabled,
                        flingBehavior = PagerDefaults.flingBehavior(
                            pagerState,
                            snapAnimationSpec = tween(140, easing = FastOutSlowInEasing),
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) { pageContent(Tab.entries[it]) }

                    if (wideClockPages) {
                        val isWorldSelected by remember { derivedStateOf { pagerState.currentPage >= Tab.WORLD.ordinal } }
                        val hideWideClock by remember { derivedStateOf { pagerState.currentPage >= 2 } }
                        WideClockPages(
                            worldSelected = isWorldSelected,
                            clockOnly = true,
                            clockProgress = { (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f) },
                            cities = cities,
                            selectedCityId = selectedWorldCityId,
                            onSelectCity = { selectedWorldCityId = it.id },
                            onShowLocalTime = { selectedWorldCityId = null },
                            alarmContent = {},
                            showAlarmEditor = false,
                            alarmEditor = {},
                            modifier = Modifier
                                .graphicsLayer {
                                    val page = pagerState.currentPage + pagerState.currentPageOffsetFraction
                                    translationX = -(page - 1f).coerceAtLeast(0f) * size.width
                                    alpha = if (page >= 2f) 0f else 1f
                                }
                                .then(if (hideWideClock) Modifier.clearAndSetSemantics {} else Modifier)
                                .padding(body),
                        )
                    }
                }

                val settledPageTab by remember { derivedStateOf { Tab.entries[pagerState.currentPage] } }
                val dockTab = if (pagerNavigationTarget == null) settledPageTab else activeTab
                ClockDock(
                    destinations = listOf(Tab.ALARMS, Tab.WORLD, Tab.TIMERS, Tab.STOPWATCH),
                    selected = dockTab,
                    pagePosition = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                    onSelect = {
                        pagerNavigationTarget = it.ordinal
                        pagerNavigationRequest++
                        activeTab = it
                    },
                    showAdd = dockTab == Tab.ALARMS || dockTab == Tab.WORLD,
                    addLabel = if (dockTab == Tab.WORLD) "Add Location" else "Add alarm",
                    onAdd = { if (dockTab == Tab.WORLD) showAddCitySheet = true else showNewAlarmPicker = true },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = DOCK_CLEARANCE),
                    enableGlow = false,
                )
            }
        }
    }

    editing?.let { draft ->
        androidx.compose.runtime.key(draft.id, alarmEditorRequest) {
            AlarmEditSheet(
                initial = draft,
                weekStart = WeekStart.SYSTEM,
                onCancelStarted = { alarmEditorCancelling = true },
                onDismiss = { editing = null; alarmEditorCancelling = false },
                onSave = { saveAlarmDraft(it) { editing = null } },
                onDelete = if (draft.id <= 0L) null else ({ id ->
                    alarmEntities.firstOrNull { it.id.toLong() == id }?.let {
                        alarmViewModel.removeAlarm(context, it)
                    }
                }),
            )
        }
    }

    if (showNewAlarmPicker) {
        val nowTime = LocalTime.now().plusMinutes(1).withSecond(0).withNano(0)
        NewAlarmPickerSheet(
            initial = Alarm(id = 0L, time = nowTime, vibrate = true, soundUri = null),
            weekStart = WeekStart.SYSTEM,
            onDismiss = { showNewAlarmPicker = false },
            onSave = { alarm -> saveAlarmDraft(alarm) { showNewAlarmPicker = false } },
        )
    }

    if (showAddCitySheet) {
        AddCitySheet(
            existing = cities,
            nowUtcMillis = System.currentTimeMillis(),
            onAdd = { city ->
                val inst = Instant.now()
                val off = city.zone.rules.getOffset(inst).toString()
                val display = if (city.region.isNotBlank()) "${city.city}, ${city.region}" else city.city
                timezoneViewModel.addTimezone(
                    Timezone(
                        zoneId = city.zone.id,
                        displayName = display,
                        offset = off,
                        zone = city.zone,
                    )
                )
                newlyAddedCityId = city.id
                selectedWorldCityId = city.id
            },
            onDismiss = { showAddCitySheet = false },
        )
    }
}
