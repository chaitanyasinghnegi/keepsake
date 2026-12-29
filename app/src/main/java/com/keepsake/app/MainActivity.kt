package com.keepsake.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.keepsake.app.data.db.dao.PomodoroDao
import com.keepsake.app.data.db.entities.PomodoroSessionEntity
import com.keepsake.app.data.repository.SettingRepository
import com.keepsake.app.domain.Clock
import com.keepsake.app.ui.components.DotMatrixBackground
import com.keepsake.app.ui.components.KeepsakeBottomBar
import com.keepsake.app.ui.components.KeepsakeTab
import com.keepsake.app.ui.components.MiniTimerPill
import com.keepsake.app.ui.navigation.KeepsakeRoute
import com.keepsake.app.ui.screens.editor.EntryEditorScreen
import com.keepsake.app.ui.screens.events.EventsScreen
import com.keepsake.app.ui.screens.focus.FocusScreen
import com.keepsake.app.ui.screens.focus.formatMinutesAsHHMM
import com.keepsake.app.ui.screens.home.HomeScreen
import com.keepsake.app.ui.screens.manage.NamedEntityManageScreen
import com.keepsake.app.ui.screens.manage.TrashManageScreen
import com.keepsake.app.ui.screens.notes.NotesScreen
import com.keepsake.app.ui.screens.profile.ProfileScreen
import com.keepsake.app.ui.screens.search.SearchScreen
import com.keepsake.app.ui.theme.KeepsakeTheme
import com.keepsake.app.ui.theme.textScaleToMultiplier
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var pomodoroDao: PomodoroDao

    @Inject
    lateinit var settingRepository: SettingRepository

    @Inject
    lateinit var clock: Clock

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )
        setContent {
            val textScaleKey by settingRepository.observe(SettingRepository.KEY_TEXT_SCALE)
                .collectAsStateWithLifecycle(initialValue = "small")
            KeepsakeTheme(fontScaleMultiplier = textScaleToMultiplier(textScaleKey)) {
                KeepsakeAppShell(
                    pomodoroDao = pomodoroDao,
                    clock = clock
                )
            }
        }
    }
}

@Composable
private fun KeepsakeAppShell(
    pomodoroDao: PomodoroDao,
    clock: Clock
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // 0 = Stories, 1 = Events under the Journal tab
    var journalMode by rememberSaveable { mutableIntStateOf(0) }
    var pendingEditEventId by rememberSaveable { mutableStateOf<String?>(null) }

    // Hoisted Focus & Pomodoro timer state so countdown continues across tabs
    var focusMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Habits, 1 = Timer
    var selectedPresetMinutes by rememberSaveable { mutableIntStateOf(25) }
    var totalSeconds by rememberSaveable { mutableIntStateOf(25 * 60) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(25 * 60) }
    var isTimerRunning by rememberSaveable { mutableStateOf(false) }
    var sessionStartedAtUtc by rememberSaveable { mutableLongStateOf(0L) }

    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning) {
            delay(1000L)
            if (remainingSeconds > 0) {
                remainingSeconds -= 1
                if (remainingSeconds == 0) {
                    isTimerRunning = false
                    val completedAt = clock.nowEpochMs()
                    val startedAt = if (sessionStartedAtUtc == 0L) completedAt else sessionStartedAtUtc
                    scope.launch {
                        pomodoroDao.insert(
                            PomodoroSessionEntity(
                                id = UUID.randomUUID().toString(),
                                label = formatMinutesAsHHMM(selectedPresetMinutes),
                                focusMinutes = selectedPresetMinutes,
                                breakMinutes = 0,
                                startedAtUtc = startedAt,
                                completedAtUtc = completedAt,
                                wasCompleted = 1
                            )
                        )
                    }
                    sessionStartedAtUtc = 0L
                }
            } else {
                isTimerRunning = false
            }
        }
    }

    val isFullScreenRoute =
        currentDestination?.hasRoute<KeepsakeRoute.EntryNew>() == true ||
            currentDestination?.hasRoute<KeepsakeRoute.EntryDetail>() == true ||
            currentDestination?.hasRoute<KeepsakeRoute.Tags>() == true ||
            currentDestination?.hasRoute<KeepsakeRoute.People>() == true ||
            currentDestination?.hasRoute<KeepsakeRoute.Trash>() == true

    val selectedTab: KeepsakeTab? = when {
        currentDestination?.hasRoute<KeepsakeRoute.Journal>() == true -> KeepsakeTab.Journal
        currentDestination?.hasRoute<KeepsakeRoute.Notes>() == true -> KeepsakeTab.Notes
        currentDestination?.hasRoute<KeepsakeRoute.Focus>() == true -> KeepsakeTab.Focus
        currentDestination?.hasRoute<KeepsakeRoute.Profile>() == true -> KeepsakeTab.Profile
        else -> null
    }

    val showMiniTimer = !isFullScreenRoute && isTimerRunning && (selectedTab != KeepsakeTab.Focus || focusMode != 1)

    DotMatrixBackground(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = KeepsakeRoute.Journal,
                modifier = Modifier.fillMaxSize()
            ) {
                composable<KeepsakeRoute.Journal> {
                    AnimatedContent(
                        targetState = journalMode,
                        transitionSpec = {
                            (fadeIn(tween(200)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220))) togetherWith
                                fadeOut(tween(140))
                        },
                        label = "journal_mode_transition"
                    ) { mode ->
                        if (mode == 0) {
                            HomeScreen(
                                onSwitchToEvents = { journalMode = 1 },
                                onCreateStory = {
                                    navController.navigate(KeepsakeRoute.EntryNew(kind = "story"))
                                },
                                onOpenStory = { storyId ->
                                    navController.navigate(KeepsakeRoute.EntryDetail(id = storyId))
                                }
                            )
                        } else {
                            EventsScreen(
                                onSwitchToStories = { journalMode = 0 },
                                initialEditEventId = pendingEditEventId,
                                onConsumeInitialEdit = { pendingEditEventId = null }
                            )
                        }
                    }
                }

                composable<KeepsakeRoute.Notes> {
                    NotesScreen(
                        onSearchClick = {
                            navController.navigate(KeepsakeRoute.Search) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onCreateNote = {
                            navController.navigate(KeepsakeRoute.EntryNew(kind = "note"))
                        },
                        onOpenNote = { noteId ->
                            navController.navigate(KeepsakeRoute.EntryDetail(id = noteId))
                        }
                    )
                }

                composable<KeepsakeRoute.Search> {
                    SearchScreen(
                        onBack = { navController.popBackStack() },
                        onOpenEntry = { entryId ->
                            navController.navigate(KeepsakeRoute.EntryDetail(id = entryId))
                        },
                        onOpenEvent = { eventId ->
                            pendingEditEventId = eventId
                            journalMode = 1
                            navController.navigate(KeepsakeRoute.Journal) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable<KeepsakeRoute.Focus> {
                    FocusScreen(
                        focusMode = focusMode,
                        onFocusModeChange = { focusMode = it },
                        selectedPresetMinutes = selectedPresetMinutes,
                        onPresetSelected = { minutes ->
                            selectedPresetMinutes = minutes
                            val presetSeconds = minutes.coerceIn(1, 599) * 60
                            totalSeconds = presetSeconds
                            remainingSeconds = presetSeconds
                            isTimerRunning = false
                            sessionStartedAtUtc = 0L
                        },
                        totalSeconds = totalSeconds,
                        remainingSeconds = remainingSeconds,
                        isRunning = isTimerRunning,
                        onToggleRunning = {
                            if (remainingSeconds == 0) {
                                remainingSeconds = totalSeconds
                                sessionStartedAtUtc = 0L
                            }
                            if (!isTimerRunning && sessionStartedAtUtc == 0L) {
                                sessionStartedAtUtc = clock.nowEpochMs()
                            }
                            isTimerRunning = !isTimerRunning
                        },
                        onResetTimer = {
                            isTimerRunning = false
                            sessionStartedAtUtc = 0L
                            remainingSeconds = totalSeconds
                        }
                    )
                }

                composable<KeepsakeRoute.Profile> {
                    ProfileScreen(
                        onOpenTags = { navController.navigate(KeepsakeRoute.Tags) },
                        onOpenPeople = { navController.navigate(KeepsakeRoute.People) },
                        onOpenTrash = { navController.navigate(KeepsakeRoute.Trash) }
                    )
                }

                composable<KeepsakeRoute.Tags> {
                    NamedEntityManageScreen(
                        title = "Tags",
                        emptyMessage = "No tags yet. Add tags inside any Story or Note.",
                        prefix = "#",
                        onBack = { navController.popBackStack() },
                        isPeople = false
                    )
                }

                composable<KeepsakeRoute.People> {
                    NamedEntityManageScreen(
                        title = "People",
                        emptyMessage = "No people yet. Link people inside any Story or Note.",
                        prefix = "",
                        onBack = { navController.popBackStack() },
                        isPeople = true
                    )
                }

                composable<KeepsakeRoute.Trash> {
                    TrashManageScreen(
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<KeepsakeRoute.EntryNew> { entry ->
                    val route = entry.toRoute<KeepsakeRoute.EntryNew>()
                    EntryEditorScreen(
                        entryId = null,
                        entryKind = route.kind,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable<KeepsakeRoute.EntryDetail> { entry ->
                    val route = entry.toRoute<KeepsakeRoute.EntryDetail>()
                    EntryEditorScreen(
                        entryId = route.id,
                        entryKind = "story",
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Compact floating Mini-Timer Pill docked above the bottom bar
            AnimatedVisibility(
                visible = showMiniTimer,
                enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp)
            ) {
                MiniTimerPill(
                    remainingSeconds = remainingSeconds,
                    isRunning = isTimerRunning,
                    onTogglePause = { isTimerRunning = !isTimerRunning },
                    onOpenTimer = {
                        focusMode = 1
                        navController.navigate(KeepsakeRoute.Focus) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            // Persistent 5-slot floating bottom bar (hidden in full-screen routes)
            if (!isFullScreenRoute) {
                KeepsakeBottomBar(
                    selectedTab = selectedTab,
                    onTabSelected = { tab ->
                        val route: KeepsakeRoute = when (tab) {
                            KeepsakeTab.Journal -> KeepsakeRoute.Journal
                            KeepsakeTab.Notes -> KeepsakeRoute.Notes
                            KeepsakeTab.Focus -> KeepsakeRoute.Focus
                            KeepsakeTab.Profile -> KeepsakeRoute.Profile
                        }
                        if (tab == KeepsakeTab.Journal && selectedTab == KeepsakeTab.Journal) {
                            journalMode = if (journalMode == 0) 1 else 0
                        } else if (tab == KeepsakeTab.Focus && selectedTab == KeepsakeTab.Focus) {
                            focusMode = if (focusMode == 0) 1 else 0
                        } else {
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    onSearchClick = {
                        navController.navigate(KeepsakeRoute.Search) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
