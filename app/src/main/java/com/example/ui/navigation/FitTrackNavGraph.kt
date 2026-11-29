package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.ui.components.FitTrackTopBar
import com.example.ui.screens.AddEditActivityScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WorkoutHistoryScreen
import com.example.ui.viewmodel.ActivityFormViewModel
import com.example.ui.viewmodel.AppViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.FitTrackViewModelFactory
import com.example.ui.viewmodel.GoalsViewModel
import com.example.ui.viewmodel.ProfileViewModel
import com.example.ui.viewmodel.ProgressViewModel
import com.example.ui.viewmodel.WorkoutsViewModel

object FitTrackRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val WORKOUTS = "workouts"
    const val PROGRESS = "progress"
    const val GOALS = "goals"
    const val ADD_ACTIVITY = "add_activity"
    const val EDIT_ACTIVITY = "edit_activity/{activityId}"
    const val PROFILE = "profile"

    fun editActivity(activityId: Long) = "edit_activity/$activityId"
}

private data class BottomNavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainTabs = listOf(
    BottomNavTab(
        route = FitTrackRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_tab_home"
    ),
    BottomNavTab(
        route = FitTrackRoutes.WORKOUTS,
        labelRes = R.string.nav_workouts,
        selectedIcon = Icons.Rounded.FitnessCenter,
        unselectedIcon = Icons.Outlined.FitnessCenter,
        testTag = "nav_tab_workouts"
    ),
    BottomNavTab(
        route = FitTrackRoutes.PROGRESS,
        labelRes = R.string.nav_progress,
        selectedIcon = Icons.AutoMirrored.Rounded.ShowChart,
        unselectedIcon = Icons.AutoMirrored.Outlined.ShowChart,
        testTag = "nav_tab_progress"
    ),
    BottomNavTab(
        route = FitTrackRoutes.GOALS,
        labelRes = R.string.nav_goals,
        selectedIcon = Icons.Rounded.EmojiEvents,
        unselectedIcon = Icons.Outlined.EmojiEvents,
        testTag = "nav_tab_goals"
    )
)

@Composable
fun FitTrackApp(
    factory: FitTrackViewModelFactory,
    appViewModel: AppViewModel
) {
    val navController = rememberNavController()
    val appState by appViewModel.uiState.collectAsStateWithLifecycle()
    val dashboardViewModel: DashboardViewModel = viewModel(factory = factory)
    val workoutsViewModel: WorkoutsViewModel = viewModel(factory = factory)
    val progressViewModel: ProgressViewModel = viewModel(factory = factory)
    val goalsViewModel: GoalsViewModel = viewModel(factory = factory)
    val profileViewModel: ProfileViewModel = viewModel(factory = factory)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isMainTab = mainTabs.any { it.route == currentRoute }
    val snackbarHostState = remember { SnackbarHostState() }

    val pendingMessage = navBackStackEntry?.savedStateHandle?.get<String>("snackbar_msg")
    LaunchedEffect(pendingMessage) {
        if (!pendingMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(pendingMessage)
            navBackStackEntry?.savedStateHandle?.remove<String>("snackbar_msg")
        }
    }

    val userInitials = remember(appState.currentUser) {
        appState.currentUser?.fullName
            ?.split(" ")
            ?.filter { it.isNotBlank() }
            ?.take(2)
            ?.joinToString("") { it.first().uppercase() }
            .orEmpty()
    }

    val firstName = appState.currentUser?.fullName?.substringBefore(" ").orEmpty().ifBlank { "there" }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(FitTrackRoutes.HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                if (isMainTab) {
                    val (title, subtitle) = when (currentRoute) {
                        FitTrackRoutes.HOME -> "Hi, $firstName" to "Here is your daily movement"
                        FitTrackRoutes.WORKOUTS -> "Workouts" to "History & logged sessions"
                        FitTrackRoutes.PROGRESS -> "Progress" to "Daily, weekly & monthly trends"
                        FitTrackRoutes.GOALS -> "Goals & Badges" to "Targets & achievements"
                        else -> "FitTrack" to null
                    }
                    FitTrackTopBar(
                        title = title,
                        subtitle = subtitle,
                        userInitials = userInitials,
                        onProfileClick = { navController.navigate(FitTrackRoutes.PROFILE) }
                    )
                }
            },
            bottomBar = {
                if (isMainTab && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == FitTrackRoutes.HOME || currentRoute == FitTrackRoutes.WORKOUTS) {
                    ExtendedFloatingActionButton(
                        onClick = { navController.navigate(FitTrackRoutes.ADD_ACTIVITY) },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.cd_add_activity)) },
                        text = { Text("Log Activity") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_activity")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isMainTab && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = navBackStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = FitTrackRoutes.SPLASH
                    ) {
                        composable(FitTrackRoutes.SPLASH) {
                            SplashScreen(
                                isSessionReady = appState.isReady,
                                onNavigateToHome = {
                                    navController.navigate(FitTrackRoutes.HOME) {
                                        popUpTo(FitTrackRoutes.SPLASH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable(FitTrackRoutes.HOME) {
                            HomeDashboardScreen(
                                dashboardViewModel = dashboardViewModel,
                                appViewModel = appViewModel,
                                snackbarHostState = snackbarHostState,
                                onAddActivity = { navController.navigate(FitTrackRoutes.ADD_ACTIVITY) },
                                onEditActivity = { id -> navController.navigate(FitTrackRoutes.editActivity(id)) },
                                onOpenGoals = { navigateToTab(FitTrackRoutes.GOALS) }
                            )
                        }

                        composable(FitTrackRoutes.WORKOUTS) {
                            WorkoutHistoryScreen(
                                viewModel = workoutsViewModel,
                                snackbarHostState = snackbarHostState,
                                onAddActivity = { navController.navigate(FitTrackRoutes.ADD_ACTIVITY) },
                                onEditActivity = { id -> navController.navigate(FitTrackRoutes.editActivity(id)) }
                            )
                        }

                        composable(FitTrackRoutes.PROGRESS) {
                            ProgressScreen(
                                viewModel = progressViewModel,
                                onAddActivity = { navController.navigate(FitTrackRoutes.ADD_ACTIVITY) }
                            )
                        }

                        composable(FitTrackRoutes.GOALS) {
                            GoalsScreen(
                                goalsViewModel = goalsViewModel,
                                appViewModel = appViewModel,
                                snackbarHostState = snackbarHostState
                            )
                        }

                        composable(FitTrackRoutes.ADD_ACTIVITY) {
                            val formViewModel: ActivityFormViewModel = viewModel(factory = factory)
                            AddEditActivityScreen(
                                activityId = null,
                                viewModel = formViewModel,
                                onNavigateBack = { msg ->
                                    if (!msg.isNullOrBlank()) {
                                        navController.previousBackStackEntry?.savedStateHandle?.set("snackbar_msg", msg)
                                    }
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(
                            route = FitTrackRoutes.EDIT_ACTIVITY,
                            arguments = listOf(navArgument("activityId") { type = NavType.LongType })
                        ) { entry ->
                            val activityId = entry.arguments?.getLong("activityId")
                            val formViewModel: ActivityFormViewModel = viewModel(factory = factory)
                            AddEditActivityScreen(
                                activityId = activityId,
                                viewModel = formViewModel,
                                onNavigateBack = { msg ->
                                    if (!msg.isNullOrBlank()) {
                                        navController.previousBackStackEntry?.savedStateHandle?.set("snackbar_msg", msg)
                                    }
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(FitTrackRoutes.PROFILE) {
                            ProfileScreen(
                                profileViewModel = profileViewModel,
                                appViewModel = appViewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onOpenGoals = {
                                    navController.popBackStack()
                                    navigateToTab(FitTrackRoutes.GOALS)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
