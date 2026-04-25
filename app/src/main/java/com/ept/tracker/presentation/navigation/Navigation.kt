package com.ept.tracker.presentation.navigation

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.presentation.screen.AnalyticsScreen
import com.ept.tracker.presentation.screen.AttendanceScreen
import com.ept.tracker.presentation.screen.DashboardScreen
import com.ept.tracker.presentation.screen.EmployeeDetailScreen
import com.ept.tracker.presentation.screen.EmployeeFormScreen
import com.ept.tracker.presentation.screen.EmployeeListScreen
import com.ept.tracker.presentation.screen.EmployeeSectionScreen
import com.ept.tracker.presentation.screen.EvaluationFormScreen
import com.ept.tracker.presentation.screen.LoginScreen
import com.ept.tracker.presentation.screen.NotificationScreen
import com.ept.tracker.presentation.screen.PerformanceScreen
import com.ept.tracker.presentation.screen.ProfileScreen
import com.ept.tracker.presentation.screen.ReportsScreen
import com.ept.tracker.presentation.screen.RoleSelectScreen
import com.ept.tracker.presentation.screen.SplashScreen
import com.ept.tracker.presentation.screen.TaskFormScreen
import com.ept.tracker.presentation.screen.TaskListScreen
import com.ept.tracker.presentation.viewmodel.AuthViewModel

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object RoleSelect : Screen("role-select")
    data object Login : Screen("login/{role}") {
        fun createRoute(role: UserRole) = "login/${role.firestoreValue}"
    }
    data object Dashboard : Screen("dashboard")
    data object EmployeeList : Screen("employees")
    data object EmployeeSection : Screen("staff/{mode}") {
        fun createRoute(mode: String) = "staff/$mode"
    }
    data object AddEmployee : Screen("employees/add")
    data object EditEmployee : Screen("employees/edit/{employeeId}") {
        fun createRoute(id: String) = "employees/edit/$id"
    }
    data object EmployeeDetail : Screen("employees/detail/{employeeId}") {
        fun createRoute(id: String) = "employees/detail/$id"
    }
    data object TaskList : Screen("tasks")
    data object AddTask : Screen("tasks/add")
    data object EditTask : Screen("tasks/edit/{taskId}") {
        fun createRoute(id: String) = "tasks/edit/$id"
    }
    data object Performance : Screen("performance/{employeeId}") {
        fun createRoute(id: String) = "performance/$id"
    }
    data object AddEvaluation : Screen("performance/{employeeId}/add") {
        fun createRoute(id: String) = "performance/$id/add"
    }
    data object Stats : Screen("stats")
    data object Reports : Screen("reports")
    data object Attendance : Screen("attendance")
    data object Notifications : Screen("notifications")
    data object Profile : Screen("profile")
}

private data class TopLevelDestination(
    val label: String,
    val shortLabel: String,
    val route: String,
    val icon: ImageVector
)

@Composable
fun AppNavigation(
    navController: NavHostController = rememberNavController(),
    pendingRoute: String? = null,
    onPendingRouteConsumed: () -> Unit = {}
) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val isLoggedIn by authViewModel.isLoggedIn.collectAsState()
    val currentUser by authViewModel.currentUser.collectAsState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val topLevelDestinations = rememberTopLevelDestinations(currentUser)
    val bottomBarRoutes = setOf(
        Screen.Dashboard.route,
        Screen.EmployeeList.route,
        Screen.EmployeeSection.route,
        Screen.Stats.route,
        Screen.Reports.route,
        Screen.Profile.route
    )
    val showBottomBar = currentUser != null && currentDestination?.route in bottomBarRoutes

    LaunchedEffect(isLoggedIn, currentUser, pendingRoute) {
        val targetRoute = pendingRoute ?: return@LaunchedEffect
        if (!isLoggedIn || currentUser == null) return@LaunchedEffect

        navController.navigate(targetRoute) {
            launchSingleTop = true
        }
        onPendingRouteConsumed()
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    tonalElevation = 2.dp,
                    shadowElevation = 0.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    NavigationBar(
                        tonalElevation = 0.dp,
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.height(76.dp),
                        windowInsets = NavigationBarDefaults.windowInsets
                    ) {
                        topLevelDestinations.forEach { destination ->
                            val selected = currentDestination?.hierarchy?.any { it.route == destination.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(destination.icon, contentDescription = destination.label) },
                                label = {
                                    Text(
                                        text = destination.shortLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                alwaysShowLabel = false,
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            modifier = Modifier.padding(innerPadding),
            navController = navController,
            startDestination = Screen.Splash.route
        ) {
            composable(Screen.Splash.route) {
                SplashScreen(
                    isLoggedIn = isLoggedIn,
                    onNavigate = { destination ->
                        val resolvedDestination = if (isLoggedIn) defaultRouteFor() else destination
                        navController.navigate(resolvedDestination) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.RoleSelect.route) {
                RoleSelectScreen(
                    onRoleSelected = { navController.navigate(Screen.Login.createRoute(it)) }
                )
            }
            composable(
                route = Screen.Login.route,
                arguments = listOf(navArgument("role") { type = NavType.StringType })
            ) { entry ->
                val role = UserRole.fromValue(entry.arguments?.getString("role").orEmpty())
                LoginScreen(
                    selectedRole = role,
                    onLoginSuccess = {
                        navController.navigate(defaultRouteFor()) {
                            popUpTo(Screen.RoleSelect.route) { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    currentUser = currentUser,
                    onNavigate = navController::navigate
                )
            }
            composable(Screen.EmployeeList.route) {
                EmployeeListScreen(
                    onOpenStaffSection = { navController.navigate(Screen.EmployeeSection.createRoute("all")) },
                    onOpenEmployeeSection = { navController.navigate(Screen.EmployeeSection.createRoute("employee")) },
                    onBack = null
                )
            }
            composable(
                route = Screen.EmployeeSection.route,
                arguments = listOf(navArgument("mode") { type = NavType.StringType })
            ) { entry ->
                EmployeeSectionScreen(
                    mode = entry.arguments?.getString("mode").orEmpty(),
                    onNavigateToDetail = { navController.navigate(Screen.EmployeeDetail.createRoute(it)) },
                    onNavigateToEdit = { navController.navigate(Screen.EditEmployee.createRoute(it)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.AddEmployee.route) {
                EmployeeFormScreen(null, onSuccess = { navController.popBackStack() }, onBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.EditEmployee.route,
                arguments = listOf(navArgument("employeeId") { type = NavType.StringType })
            ) { entry ->
                EmployeeFormScreen(entry.arguments?.getString("employeeId"), onSuccess = { navController.popBackStack() }, onBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.EmployeeDetail.route,
                arguments = listOf(navArgument("employeeId") { type = NavType.StringType })
            ) { entry ->
                val employeeId = entry.arguments?.getString("employeeId").orEmpty()
                EmployeeDetailScreen(
                    employeeId = employeeId,
                    onNavigateToEdit = { navController.navigate(Screen.EditEmployee.createRoute(it)) },
                    onNavigateToPerformance = { navController.navigate(Screen.Performance.createRoute(it)) },
                    onNavigateToTasks = { navController.navigate(Screen.TaskList.route) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.TaskList.route) {
                TaskListScreen(
                    onNavigateToAdd = { navController.navigate(Screen.AddTask.route) },
                    onNavigateToEdit = { navController.navigate(Screen.EditTask.createRoute(it)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.AddTask.route) {
                TaskFormScreen(null, onSuccess = { navController.popBackStack() }, onBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.EditTask.route,
                arguments = listOf(navArgument("taskId") { type = NavType.StringType })
            ) { entry ->
                TaskFormScreen(entry.arguments?.getString("taskId"), onSuccess = { navController.popBackStack() }, onBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.Performance.route,
                arguments = listOf(navArgument("employeeId") { type = NavType.StringType })
            ) { entry ->
                val employeeId = entry.arguments?.getString("employeeId").orEmpty()
                PerformanceScreen(
                    employeeId = employeeId,
                    onNavigateToAdd = { navController.navigate(Screen.AddEvaluation.createRoute(it)) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(
                route = Screen.AddEvaluation.route,
                arguments = listOf(navArgument("employeeId") { type = NavType.StringType })
            ) { entry ->
                EvaluationFormScreen(
                    employeeId = entry.arguments?.getString("employeeId").orEmpty(),
                    onSuccess = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Stats.route) {
                AnalyticsScreen(onBack = null)
            }
            composable(Screen.Reports.route) {
                ReportsScreen(onBack = { navController.popBackStack() })
            }
            composable(Screen.Attendance.route) {
                AttendanceScreen(onBack = { navController.popBackStack() })
            }
            composable(Screen.Notifications.route) {
                NotificationScreen(
                    currentUser = currentUser,
                    onOpenTasks = { navController.navigate(Screen.TaskList.route) },
                    onOpenReports = { navController.navigate(Screen.Reports.route) },
                    onOpenStats = { navController.navigate(Screen.Stats.route) },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Profile.route) {
                ProfileScreen(
                    currentUser = currentUser,
                    onLogout = {
                        navController.navigate(Screen.RoleSelect.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun rememberTopLevelDestinations(currentUser: Employee?): List<TopLevelDestination> {
    val role = currentUser?.accessRole
    return when {
        role == UserRole.EMPLOYEE -> listOf(
            TopLevelDestination("Home", "Home", Screen.Dashboard.route, Icons.Default.Home),
            TopLevelDestination("Profile", "Profile", Screen.Profile.route, Icons.Default.Person)
        )
        role == null -> emptyList()
        else -> listOf(
            TopLevelDestination("Home", "Home", Screen.Dashboard.route, Icons.Default.Home),
            TopLevelDestination("Staff", "Staff", Screen.EmployeeList.route, Icons.Default.Groups),
            TopLevelDestination("Stats", "Stats", Screen.Stats.route, Icons.Default.BarChart),
            TopLevelDestination("Profile", "Profile", Screen.Profile.route, Icons.Default.Person)
        )
    }
}

private fun defaultRouteFor(): String {
    return Screen.Dashboard.route
}
