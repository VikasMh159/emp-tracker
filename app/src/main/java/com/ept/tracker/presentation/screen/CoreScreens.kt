package com.ept.tracker.presentation.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.hilt.navigation.compose.hiltViewModel
import com.ept.tracker.R
import com.ept.tracker.domain.model.Employee
import com.ept.tracker.domain.model.UserRole
import com.ept.tracker.presentation.navigation.Screen
import com.ept.tracker.presentation.state.DashboardPerformer
import com.ept.tracker.presentation.state.UiState
import com.ept.tracker.presentation.ui.components.DepartmentBadge
import com.ept.tracker.presentation.ui.components.ErrorBanner
import com.ept.tracker.presentation.ui.components.EptTextField
import com.ept.tracker.presentation.ui.components.EmployeeAvatar
import com.ept.tracker.presentation.ui.components.ListItemCard
import com.ept.tracker.presentation.ui.components.LoadingOverlay
import com.ept.tracker.presentation.ui.components.EptTopBar
import com.ept.tracker.presentation.ui.components.ScreenHeaderCard
import com.ept.tracker.presentation.ui.components.SectionHeader
import com.ept.tracker.presentation.ui.components.StatCard
import com.ept.tracker.presentation.viewmodel.AuthViewModel
import com.ept.tracker.presentation.viewmodel.DashboardViewModel
import com.ept.tracker.presentation.viewmodel.NotificationViewModel
import kotlinx.coroutines.delay

@Composable
private fun BrandLogo(
    containerSize: androidx.compose.ui.unit.Dp,
    imageSize: androidx.compose.ui.unit.Dp,
    innerPadding: androidx.compose.ui.unit.Dp
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, SolidColor(MaterialTheme.colorScheme.outlineVariant))
    ) {
        Box(
            modifier = Modifier
                .size(containerSize)
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo),
                contentDescription = "App logo",
                modifier = Modifier.size(imageSize),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
fun SplashScreen(
    isLoggedIn: Boolean,
    onNavigate: (String) -> Unit
) {
    LaunchedEffect(isLoggedIn) {
        delay(900)
        onNavigate(if (isLoggedIn) Screen.Dashboard.route else Screen.RoleSelect.route)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            BrandLogo(
                containerSize = 132.dp,
                imageSize = 84.dp,
                innerPadding = 18.dp
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Employee Performance Tracker",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun RoleSelectScreen(
    onRoleSelected: (UserRole) -> Unit
) {
    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenHeaderCard(
                title = "Select role",
                subtitle = "",
                eyebrow = "Authentication"
            )

            listOf(
                UserRole.ADMIN,
                UserRole.MANAGER,
                UserRole.TEAM_LEADER,
                UserRole.HR_MANAGER,
                UserRole.EMPLOYEE
            ).forEach { role ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRoleSelected(role) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, SolidColor(MaterialTheme.colorScheme.outlineVariant))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(role.displayName, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun LoginScreen(
    selectedRole: UserRole,
    onLoginSuccess: (Employee) -> Unit,
    onBack: () -> Unit
) {
    val viewModel: AuthViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(selectedRole) {
        viewModel.onRoleSelected(selectedRole)
    }

    LaunchedEffect(uiState.loginResult) {
        val result = uiState.loginResult
        if (result is UiState.Success) {
            viewModel.clearLoginResult()
            onLoginSuccess(result.data)
        }
    }

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(MaterialTheme.colorScheme.background)
                    .imePadding()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    BrandLogo(
                        containerSize = 96.dp,
                        imageSize = 60.dp,
                        innerPadding = 12.dp
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Login as ${selectedRole.displayName}",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, SolidColor(MaterialTheme.colorScheme.outlineVariant))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 28.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            EptTextField(
                                value = uiState.email,
                                onValueChange = viewModel::onEmailChange,
                                label = "Email address",
                                leadingIcon = Icons.Default.Person,
                                error = uiState.emailError,
                                placeholder = "Enter your email address",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                            )
                            EptTextField(
                                value = uiState.password,
                                onValueChange = viewModel::onPasswordChange,
                                label = "Password",
                                leadingIcon = Icons.Default.Lock,
                                error = uiState.passwordError,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                trailingIcon = {
                                    IconButton(onClick = viewModel::togglePasswordVisibility) {
                                        Icon(
                                            imageVector = if (uiState.isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = if (uiState.isPasswordVisible) "Hide password" else "Show password"
                                        )
                                    }
                                },
                                visualTransformation = if (uiState.isPasswordVisible) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                }
                            )
                            if (uiState.loginResult is UiState.Error) {
                                Text(
                                    text = (uiState.loginResult as UiState.Error).message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Button(
                                onClick = viewModel::login,
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(vertical = 16.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Login")
                            }
                            androidx.compose.material3.TextButton(onClick = onBack) {
                                Text("Change role")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DashboardScreen(
    currentUser: Employee?,
    onNavigate: (String) -> Unit
) {
    val viewModel: DashboardViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val user = uiState.currentUser ?: currentUser
    var isRinging by remember { mutableStateOf(false) }
    val bellRotation by animateFloatAsState(targetValue = if (isRinging) 18f else 0f, label = "bell_rotation")
    val userRole = user?.accessRole?.displayName ?: "Workspace"
    val isStaffUser = user?.accessRole?.isManagerLike == true
    val canViewReports = user?.accessRole?.canViewReports == true

    if (isRinging) {
        LaunchedEffect(Unit) {
            delay(1000)
            isRinging = false
        }
    }

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    ScreenHeaderCard(
                        title = "Hello, ${user?.name?.substringBefore(" ") ?: "there"}",
                        subtitle = userRole,
                        eyebrow = userRole,
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                            ) {
                                IconButton(
                                    onClick = {
                                        isRinging = true
                                        onNavigate(Screen.Notifications.route)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsNone,
                                        contentDescription = "Notifications",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.rotate(bellRotation)
                                    )
                                }
                            }
                        }
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            label = "Tasks",
                            value = uiState.tasksCount.toString(),
                            icon = Icons.Default.TaskAlt,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(Screen.TaskList.route) }
                        )
                        StatCard(
                            label = if (user?.accessRole == UserRole.EMPLOYEE) "Attendance" else "Teams",
                            value = if (user?.accessRole == UserRole.EMPLOYEE) uiState.doneCount.toString() else uiState.teamCount.toString(),
                            icon = Icons.Default.Groups,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (user?.accessRole == UserRole.EMPLOYEE) {
                                    onNavigate(Screen.Attendance.route)
                                } else {
                                    onNavigate(Screen.EmployeeSection.createRoute("teams"))
                                }
                            }
                        )
                    }
                }

                item {
                    DashboardSectionCard(
                        title = "Tasks Overview",
                        subtitle = "",
                        icon = Icons.Default.TaskAlt
                    ) {
                        TaskOverviewSummary(
                            completionRate = uiState.completionRate,
                            completedCount = uiState.doneCount,
                            totalCount = uiState.tasksCount
                        )
                    }
                }

                if (!isStaffUser) {
                    item {
                        DashboardSectionCard(
                            title = "My Work",
                            subtitle = "",
                            icon = Icons.Default.Star
                        ) {
                            Text(
                                "${uiState.doneCount}/${uiState.tasksCount} tasks completed",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                } else if (uiState.topPerformers.isEmpty()) {
                    item {
                        DashboardSectionCard(
                            title = "Top Performance",
                            subtitle = "",
                            icon = Icons.Default.Star
                        ) {
                            Text("No ratings yet.", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                } else {
                    item {
                        DashboardSectionCard(
                            title = "Top Performance",
                            subtitle = "",
                            icon = Icons.Default.Star
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                uiState.topPerformers.take(5).forEachIndexed { index, performer ->
                                    DashboardLeaderboardRow(
                                        rank = index + 1,
                                        performer = performer,
                                        onClick = { onNavigate(Screen.EmployeeDetail.createRoute(performer.employeeId)) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardActionCard(
                            item = DashboardItem(
                                title = "Attendance",
                                subtitle = if (user?.accessRole?.canManageUsers == true) "Manage sheet" else "My register",
                                icon = Icons.Default.HowToReg,
                                accent = MaterialTheme.colorScheme.tertiary
                            ),
                            modifier = Modifier.weight(1f).height(132.dp),
                            onClick = { onNavigate(Screen.Attendance.route) }
                        )
                        DashboardActionCard(
                            item = DashboardItem(
                                title = if (canViewReports) "Reports" else "Profile",
                                subtitle = if (canViewReports) "Exports" else "Profile",
                                icon = Icons.Default.NoteAlt,
                                accent = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f).height(132.dp),
                            onClick = {
                                onNavigate(if (canViewReports) Screen.Reports.route else Screen.Profile.route)
                            }
                        )
                    }
                }

                uiState.error?.let { message ->
                    if (!message.isAccessDeniedMessage()) {
                        item { ErrorBanner(message = message) }
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskOverviewSummary(
    completionRate: Float,
    completedCount: Int,
    totalCount: Int
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$completedCount of $totalCount tasks completed",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = "${(completionRate * 100f).toInt()}%",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LinearProgressIndicator(
            progress = { completionRate.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        )
        Text(
            text = "This rate is calculated from all accessible tasks in one combined overview.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun ProfileScreen(
    currentUser: Employee?,
    onLogout: () -> Unit
) {
    val viewModel: AuthViewModel = hiltViewModel()
    val securityEnabled by viewModel.securityEnabled.collectAsState()
    val alertsEnabled by viewModel.alertsEnabled.collectAsState()
    var showLogoutDialog by remember { mutableStateOf(false) }
    val user = currentUser

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Logout") },
            text = { Text("Are you sure you want to logout?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                        onLogout()
                    }
                ) {
                    Text("Yes", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("No")
                }
            },
            shape = RoundedCornerShape(18.dp)
        )
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            ScreenHeaderCard(
                title = user?.name ?: "Profile",
                subtitle = buildString {
                    append(viewModel.roleLabel(user?.accessRole))
                    user?.email?.takeIf { it.isNotBlank() }?.let {
                        append(" | ")
                        append(it)
                    }
                },
                eyebrow = "Account",
                trailing = {
                    EmployeeAvatar(
                        name = user?.name ?: "Profile",
                        imageUrl = user?.profileImageUrl ?: user?.avatar,
                        size = 64.dp
                    )
                }
            )

            ListItemCard {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                        ) {
                            EmployeeAvatar(
                                name = user?.name ?: "Profile",
                                imageUrl = user?.profileImageUrl ?: user?.avatar,
                                size = 76.dp
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = user?.name ?: "Profile",
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                viewModel.roleLabel(user?.accessRole),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                            user?.department?.let { DepartmentBadge(it) }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (user?.isActive == true) {
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                                } else {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
                                }
                            ) {
                                Text(
                                    if (user?.isActive == true) "Active Account" else "Inactive Account",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (user?.isActive == true) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    }
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfileMetricCard(
                            label = "Employee ID",
                            value = user?.employeeId.orEmpty().ifBlank { "-" },
                            icon = Icons.Default.Badge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )
                        ProfileMetricCard(
                            label = "Joined",
                            value = user?.joiningDate?.toString().orEmpty().ifBlank { "-" },
                            icon = Icons.Default.CalendarMonth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )
                    }
                }
            }

            ListItemCard {
                Text("Contact & Access", style = MaterialTheme.typography.titleLarge)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileInfoRow(
                        icon = Icons.Default.Person,
                        label = "Email",
                        value = user?.email.orEmpty().ifBlank { "-" }
                    )
                    ProfileInfoRow(
                        icon = Icons.Default.Phone,
                        label = "Contact",
                        value = user?.contact.orEmpty().ifBlank { "-" }
                    )
                    ProfileInfoRow(
                        icon = Icons.Default.Groups,
                        label = "Manager / Leader",
                        value = user?.managerId?.takeIf { it.isNotBlank() }
                            ?: user?.leaderId?.takeIf { it.isNotBlank() }
                            ?: "-"
                    )
                    ProfileInfoRow(
                        icon = Icons.Default.CheckCircle,
                        label = "Access Role",
                        value = viewModel.roleLabel(user?.accessRole)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ProfileMetricCard(
                    label = "Department",
                    value = user?.department?.displayName ?: "-",
                    icon = Icons.Default.Groups,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
                ProfileMetricCard(
                    label = "Team Lead",
                    value = if (user?.isTeamLeader == true) "Yes" else "No",
                    icon = Icons.Default.Star,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                )
            }

            SectionHeader("Preferences")

            ListItemCard(onClick = viewModel::toggleSecurity) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("Security")
                    }
                    Text(if (securityEnabled) "Enabled" else "Disabled", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            ListItemCard(onClick = viewModel::toggleAlerts) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Icon(Icons.Default.NotificationsNone, contentDescription = null, modifier = Modifier.padding(12.dp), tint = MaterialTheme.colorScheme.secondary)
                        }
                        Text("Alerts")
                    }
                    Text(if (alertsEnabled) "Enabled" else "Disabled", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Button(
                onClick = { showLogoutDialog = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                Text("Logout")
            }
        }
    }
}

@Composable
private fun ProfileMetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f),
        border = BorderStroke(1.dp, SolidColor(MaterialTheme.colorScheme.outlineVariant))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.padding(10.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.padding(10.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
fun NotificationScreen(
    currentUser: Employee?,
    onOpenTasks: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenStats: () -> Unit,
    onBack: () -> Unit
) {
    val viewModel: NotificationViewModel = hiltViewModel()
    val uiState by viewModel.uiState.collectAsState()
    val canOpenStaffTools = currentUser?.accessRole?.isManagerLike == true

    LoadingOverlay(isLoading = uiState.isLoading) {
        Scaffold(topBar = { EptTopBar(title = "Notifications", onBack = onBack) }) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                item {
                    ScreenHeaderCard(
                        title = "Notifications",
                        subtitle = if (uiState.unreadCount > 0) {
                            "${uiState.unreadCount} unread"
                        } else {
                            "All clear"
                        },
                        eyebrow = "Alerts"
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCard(
                            label = "Unread",
                            value = uiState.unreadCount.toString(),
                            icon = Icons.Default.TaskAlt,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenTasks
                        )
                        StatCard(
                            label = "Total",
                            value = uiState.notifications.size.toString(),
                            icon = Icons.Default.NotificationsNone,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenTasks
                        )
                    }
                }
                if (uiState.notifications.isEmpty() && !uiState.isLoading) {
                    item {
                        ListItemCard {
                            Text("No notifications yet", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Task alerts will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(uiState.notifications, key = { it.id }) { notification ->
                        ListItemCard(
                            onClick = {
                                viewModel.markAsRead(notification.id)
                                if (notification.taskId != null) onOpenTasks()
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        notification.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.SemiBold
                                    )
                                    Text(
                                        notification.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        notification.type.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (!notification.isRead) {
                                    IconButton(onClick = { viewModel.markAsRead(notification.id) }) {
                                        Icon(Icons.Default.MarkEmailRead, contentDescription = "Mark as read")
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardActionCard(
                            item = DashboardItem(
                                title = "Open Tasks",
                                subtitle = "Review queue",
                                icon = Icons.Default.TaskAlt,
                                accent = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f).height(132.dp),
                            onClick = onOpenTasks
                        )
                        DashboardActionCard(
                            item = DashboardItem(
                                title = if (canOpenStaffTools) "Open Reports" else "Open Tasks",
                                subtitle = if (canOpenStaffTools) "Exports" else "Queue",
                                icon = Icons.Default.NoteAlt,
                                accent = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.weight(1f).height(132.dp),
                            onClick = {
                                if (canOpenStaffTools) onOpenReports() else onOpenTasks()
                            }
                        )
                    }
                }
                if (canOpenStaffTools) item {
                    DashboardSectionCard(
                        title = "Analytics Shortcut",
                        subtitle = "",
                        icon = Icons.Default.Analytics
                    ) {
                        Button(
                            onClick = onOpenStats,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Text("Open Stats")
                        }
                    }
                }
                uiState.error?.let { message ->
                    if (!message.isAccessDeniedMessage()) {
                        item { ErrorBanner(message = message) }
                    }
                }
            }
        }
    }
}

private fun String.isAccessDeniedMessage(): Boolean =
    contains("access denied", ignoreCase = true) ||
        contains("permission", ignoreCase = true) ||
        contains("insufficient", ignoreCase = true)

private data class DashboardItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun DashboardSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, SolidColor(MaterialTheme.colorScheme.outlineVariant))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, style = MaterialTheme.typography.titleLarge)
                        if (subtitle.isNotBlank()) {
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) {
                        Text(actionLabel)
                    }
                }
            }
            content()
        }
    }
}


@Composable
private fun DashboardMiniMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, SolidColor(MaterialTheme.colorScheme.outlineVariant))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardLeaderboardRow(
    rank: Int,
    performer: DashboardPerformer,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(190.dp)
            .height(132.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, SolidColor(MaterialTheme.colorScheme.outlineVariant))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = String.format("%.1f", performer.rating),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Text(
                performer.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                performer.department.displayName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                performer.roleName.ifBlank { performer.role.displayName },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardActionCard(
    item: DashboardItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, SolidColor(MaterialTheme.colorScheme.outlineVariant))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = item.accent.copy(alpha = 0.12f),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    modifier = Modifier.padding(10.dp),
                    tint = item.accent
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (item.subtitle.isNotBlank()) {
                    Text(
                        item.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
