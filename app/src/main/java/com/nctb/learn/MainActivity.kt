package com.nctb.learn

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nctb.learn.core.i18n.LocalAppLanguage
import com.nctb.learn.core.i18n.withLanguage
import com.nctb.learn.feature.admin.AdminCqEditorScreen
import com.nctb.learn.feature.admin.AdminCqsScreen
import com.nctb.learn.feature.admin.AdminHomeScreen
import com.nctb.learn.feature.admin.AdminQuestionEditorScreen
import com.nctb.learn.feature.admin.AdminQuestionsScreen
import com.nctb.learn.feature.admin.AdminUsersScreen
import com.nctb.learn.feature.auth.AuthScreen
import com.nctb.learn.feature.auth.PendingScreen
import com.nctb.learn.feature.auth.RejectedScreen
import com.nctb.learn.feature.battle.BattleScreen
import com.nctb.learn.feature.cq.CqDetailScreen
import com.nctb.learn.feature.cq.CqListScreen
import com.nctb.learn.feature.curriculum.ChapterDetailScreen
import com.nctb.learn.feature.curriculum.SubjectDetailScreen
import com.nctb.learn.feature.curriculum.SubjectsScreen
import com.nctb.learn.feature.exam.ExamListScreen
import com.nctb.learn.feature.exam.ExamRunnerScreen
import com.nctb.learn.feature.exam.ExamsTabScreen
import com.nctb.learn.feature.home.HomeScreen
import com.nctb.learn.feature.mcq.PracticeMode
import com.nctb.learn.feature.mcq.PracticeScreen
import com.nctb.learn.feature.mistakes.MistakesScreen
import com.nctb.learn.feature.notifications.NotificationsScreen
import com.nctb.learn.feature.practice.PracticeTabScreen
import com.nctb.learn.feature.profile.MeScreen
import com.nctb.learn.feature.session.PrefsViewModel
import com.nctb.learn.feature.session.SessionUiState
import com.nctb.learn.feature.session.SessionViewModel
import com.nctb.learn.feature.settings.SettingsScreen
import com.nctb.learn.feature.social.SocialScreen
import com.nctb.learn.feature.splash.ShikkhaSplash
import com.nctb.learn.ui.components.BrandMark
import com.nctb.learn.ui.components.SkButton
import com.nctb.learn.ui.components.SkButtonKind
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkNav
import com.nctb.learn.ui.components.SkNavTab
import com.nctb.learn.ui.theme.Geist
import com.nctb.learn.ui.theme.HindSiliguri
import com.nctb.learn.ui.theme.NctbTheme
import com.nctb.learn.ui.theme.tones
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefsViewModel: PrefsViewModel = hiltViewModel()
            // Create the session VM while LocalContext is still the Activity: Hilt needs
            // an activity context to build the HiltViewModelFactory. The localised
            // context below keeps the Activity as its base, so screens that call
            // hiltViewModel() inside it also work.
            val sessionViewModel: SessionViewModel = hiltViewModel()
            val language by prefsViewModel.language.collectAsStateWithLifecycle()
            val savedDark by prefsViewModel.darkMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val dark = savedDark ?: systemDark

            // Providing a localised context switches every stringResource at once.
            val baseContext = LocalContext.current
            val localised = remember(language) { baseContext.withLanguage(language) }

            CompositionLocalProvider(
                LocalAppLanguage provides language,
                LocalContext provides localised,
                LocalConfiguration provides localised.resources.configuration
            ) {
                NctbTheme(darkTheme = dark) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        if (BuildConfig.SUPABASE_URL.isBlank() || BuildConfig.SUPABASE_KEY.isBlank()) {
                            SetupNeededScreen()
                        } else {
                            AppRoot(
                                isDark = dark,
                                onToggleTheme = { prefsViewModel.setDarkMode(!dark) },
                                language = language,
                                onToggleLanguage = { prefsViewModel.toggleLanguage() },
                                session = sessionViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupNeededScreen() {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        BrandMark(44.dp)
        Text(
            stringResource(R.string.common_soon).let { "Almost there" },
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(top = 14.dp)
        )
        Text(
            "This build has no Supabase keys yet.\n\n" +
                "1. Open local.properties in the project\n" +
                "2. Paste SUPABASE_URL and SUPABASE_KEY (publishable key) from Supabase → Project Settings → API\n" +
                "3. Run supabase/schema.sql, supabase/admin.sql, supabase/stats.sql and supabase/foundation.sql\n" +
                "4. Rebuild and install the app again",
            style = MaterialTheme.typography.bodySmall,
            color = tones.muted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
fun AppRoot(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    language: String,
    onToggleLanguage: () -> Unit,
    session: SessionViewModel
) {
    val state by session.state.collectAsStateWithLifecycle()

    // The app's own animation replaces the old spinner on launch. It runs once
    // per process and hands over as soon as it has played.
    var splashDone by rememberSaveable { mutableStateOf(false) }
    if (!splashDone) {
        ShikkhaSplash(
            onFinished = { splashDone = true },
            latinFont = Geist,
            banglaFont = HindSiliguri
        )
        return
    }

    // A role change made in Postgres (promoted to admin, or demoted) must land
    // without a cold start, so re-check the role whenever the app returns.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { session.refreshRole() }

    when {
        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        state.status == "approved" -> MainScaffold(
            state = state,
            isDark = isDark,
            onToggleTheme = onToggleTheme,
            language = language,
            onToggleLanguage = onToggleLanguage,
            onSignOut = { session.signOut() }
        )

        state.status == "pending" -> PendingScreen(
            onRefresh = { session.refresh() },
            onSignOut = { session.signOut() }
        )

        state.status == "rejected" -> RejectedScreen(onSignOut = { session.signOut() })

        // Still signed in, but the profile call failed: keep the user here
        // instead of pretending they were logged out.
        state.status == "unreachable" -> UnreachableScreen(
            onRetry = { session.refresh() },
            onSignOut = { session.signOut() }
        )

        state.status == "signed_out" -> AuthScreen(onLoggedIn = { session.refresh() })

        else -> BlockedScreen(status = state.status, onSignOut = { session.signOut() })
    }
}

@Composable
private fun UnreachableScreen(onRetry: () -> Unit, onSignOut: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        SkCard {
            Text("You are still logged in", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Your account could not be loaded — the network request failed. " +
                    "This is not a logout; retry now.",
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted,
                modifier = Modifier.padding(top = 6.dp)
            )
            SkButton("Try again", modifier = Modifier.padding(top = 14.dp), onClick = onRetry)
            SkButton(
                "Log out",
                kind = SkButtonKind.Outline,
                modifier = Modifier.padding(top = 10.dp),
                onClick = onSignOut
            )
        }
    }
}

@Composable
private fun BlockedScreen(status: String, onSignOut: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        SkCard {
            Text("Account $status", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Your account is $status. Please contact an administrator.",
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted,
                modifier = Modifier.padding(top = 6.dp)
            )
            SkButton(
                "Log out",
                kind = SkButtonKind.Outline,
                modifier = Modifier.padding(top = 14.dp),
                onClick = onSignOut
            )
        }
    }
}

/** Bottom navigation, in the demo's order and with localised labels. */
@Composable
private fun appTabs(): List<SkNavTab> = listOf(
    SkNavTab("home", stringResource(R.string.tab_home), Icons.Filled.Home),
    SkNavTab("practice", stringResource(R.string.tab_practice), Icons.Filled.MenuBook),
    SkNavTab("battle", stringResource(R.string.tab_battle), Icons.Filled.SportsKabaddi),
    SkNavTab("social", stringResource(R.string.tab_social), Icons.Filled.People),
    SkNavTab("me", stringResource(R.string.tab_me), Icons.Filled.Person)
)

private fun tabFor(route: String?): String = when {
    route == null -> "home"
    route.startsWith("battle") -> "battle"
    route.startsWith("social") -> "social"
    route.startsWith("subject") || route.startsWith("chapter") ||
        route.startsWith("practice") || route.startsWith("cq") ||
        route.startsWith("mistakes") || route.startsWith("exams") ||
        route.startsWith("exam/") -> "practice"
    route.startsWith("me") || route.startsWith("notifications") ||
        route.startsWith("settings") || route.startsWith("admin") -> "me"
    else -> "home"
}

@Composable
fun MainScaffold(
    state: SessionUiState,
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    language: String,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val classLevel = state.profile?.classLevel ?: 9
    val tabs = appTabs()

    fun go(route: String) {
        navController.navigate(route) { launchSingleTop = true }
    }

    androidx.compose.material3.Scaffold(
        topBar = {},
        bottomBar = {
            Box(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                SkNav(tabs = tabs, current = tabFor(currentRoute)) { route ->
                    // Every tab pops back to home and pushes a single entry.
                    // The old saveState/restoreState pair could restore the
                    // admin back stack instead of home, which left the Home
                    // tab dead after a visit to the admin panel.
                    if (route == "home") {
                        navController.popBackStack("home", inclusive = false)
                    } else if (tabFor(currentRoute) != route) {
                        navController.navigate(route) {
                            popUpTo("home") { inclusive = false; saveState = false }
                            launchSingleTop = true
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                HomeScreen(
                    profile = state.profile,
                    isAdmin = state.isAdmin,
                    onOpenSubject = { go("subject/${it.id}") },
                    onOpenChapter = { go("chapter/$it") },
                    onStartPractice = { go("practice/$it") },
                    onMixedPractice = { go("practice-subject/$it") },
                    onOpenExams = { go("exams") },
                    onOpenMistakes = { go("mistakes") },
                    onOpenCq = { go("cq") },
                    onOpenAdmin = { go("admin") }
                )
            }

            composable("practice") {
                PracticeTabScreen(
                    profile = state.profile,
                    onOpenSubject = { go("subject/${it.id}") },
                    onOpenChapter = { go("chapter/$it") },
                    onMixedPractice = { go("practice-subject/$it") },
                    onOpenExams = { go("exams") },
                    onOpenCq = { go("cq") },
                    onOpenMistakes = { go("mistakes") }
                )
            }

            composable("battle") { BattleScreen() }

            composable("social") { SocialScreen(profile = state.profile) }

            composable("me") {
                MeScreen(
                    profile = state.profile,
                    isAdmin = state.isAdmin,
                    onOpenMistakes = { go("mistakes") },
                    onOpenExams = { go("exams") },
                    onOpenAdmin = { go("admin") },
                    onOpenNotifications = { go("notifications") },
                    onOpenSettings = { go("settings") },
                    onSignOut = onSignOut
                )
            }

            composable("notifications") {
                NotificationsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLink = { link ->
                        val route = link.trimStart('/')
                        if (route.isNotEmpty()) runCatching { go(route) }
                    }
                )
            }

            composable("settings") {
                SettingsScreen(
                    profile = state.profile,
                    isDark = isDark,
                    language = language,
                    onBack = { navController.popBackStack() },
                    onToggleDark = onToggleTheme,
                    onToggleLanguage = onToggleLanguage
                )
            }

            composable("exams") {
                ExamsTabScreen(
                    onStartExam = { examId -> go("exam/$examId") },
                    onOpenCq = { go("cq") }
                )
            }

            composable("subject/{subjectId}") { entry ->
                SubjectDetailScreen(
                    subjectId = entry.arguments?.getString("subjectId")?.toLongOrNull() ?: 0L,
                    classLevel = classLevel,
                    onBack = { navController.popBackStack() },
                    onOpenChapter = { go("chapter/${it.id}") },
                    onMixedPractice = { go("practice-subject/$it") },
                    onOpenCq = { go("cq") }
                )
            }

            composable("chapter/{chapterId}") { entry ->
                ChapterDetailScreen(
                    chapterId = entry.arguments?.getString("chapterId")?.toLongOrNull() ?: 0L,
                    classLevel = classLevel,
                    onBack = { navController.popBackStack() },
                    onStartPractice = { go("practice/$it") },
                    onOpenCq = { go("cq/$it") },
                    onOpenExams = { go("exams") }
                )
            }

            composable("practice/{chapterId}") { entry ->
                PracticeScreen(
                    chapterId = entry.arguments?.getString("chapterId")?.toLongOrNull() ?: 0L,
                    subjectId = 0L,
                    classLevel = classLevel,
                    mode = PracticeMode.Chapter,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("practice-subject/{subjectId}") { entry ->
                PracticeScreen(
                    chapterId = 0L,
                    subjectId = entry.arguments?.getString("subjectId")?.toLongOrNull() ?: 0L,
                    classLevel = classLevel,
                    mode = PracticeMode.Mixed,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("practice-mistakes") {
                PracticeScreen(
                    chapterId = 0L,
                    subjectId = 0L,
                    classLevel = classLevel,
                    mode = PracticeMode.Mistakes,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("exam/{examId}") { entry ->
                ExamRunnerScreen(
                    examId = entry.arguments?.getString("examId")?.toLongOrNull() ?: 0L,
                    onBack = { navController.popBackStack() }
                )
            }

            composable("mistakes") {
                MistakesScreen(onPractise = { go("practice-mistakes") })
            }

            composable("cq") {
                CqListScreen(classLevel = classLevel, onOpen = { go("cq/$it") })
            }

            composable("cq/{cqId}") { entry ->
                CqDetailScreen(
                    cqId = entry.arguments?.getString("cqId")?.toLongOrNull() ?: 0L,
                    classLevel = classLevel,
                    onBack = { navController.popBackStack() }
                )
            }

            // ----- admin-only section -----
            composable("admin") {
                AdminHomeScreen(
                    onOpenUsers = { go("admin/users") },
                    onOpenQuestions = { go("admin/questions") },
                    onOpenCqs = { go("admin/cqs") },
                    onAddQuestion = { go("admin/mcq/new") },
                    onAddCq = { go("admin/cq/new") }
                )
            }
            composable("admin/users") {
                AdminUsersScreen(onBack = { navController.popBackStack() })
            }
            composable("admin/questions") {
                AdminQuestionsScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> go("admin/mcq/$id") },
                    onNew = { go("admin/mcq/new") }
                )
            }
            composable("admin/cqs") {
                AdminCqsScreen(
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> go("admin/cq/$id") },
                    onNew = { go("admin/cq/new") }
                )
            }
            composable("admin/mcq/new") {
                AdminQuestionEditorScreen(
                    questionId = null,
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() }
                )
            }
            composable("admin/mcq/{id}") { entry ->
                AdminQuestionEditorScreen(
                    questionId = entry.arguments?.getString("id")?.toLongOrNull(),
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() }
                )
            }
            composable("admin/cq/new") {
                AdminCqEditorScreen(
                    cqId = null,
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() }
                )
            }
            composable("admin/cq/{id}") { entry ->
                AdminCqEditorScreen(
                    cqId = entry.arguments?.getString("id")?.toLongOrNull(),
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() }
                )
            }
        }
    }
}
