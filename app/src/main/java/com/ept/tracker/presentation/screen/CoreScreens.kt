package com.ept.tracker.presentation.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.animation.core.animateFloatAsState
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
import com.ept.tracker.presentation.ui.components.ErrorBanner
import com.ept.tracker.presentation.ui.components.EptTextField
import com.ept.tracker.presentation.ui.components.EmployeeAvatar
import com.ept.tracker.presentation.ui.components.ListItemCard
import com.ept.tracker.presentation.ui.components.LoadingOverlay
import com.ept.tracker.presentation.ui.components.ScreenHeaderCard
import com.ept.tracker.presentation.ui.components.SectionHeader
import com.ept.tracker.presentation.ui.components.StatCard
import com.ept.tracker.presentation.viewmodel.AuthViewModel
import com.ept.tracker.presentation.viewmodel.DashboardViewModel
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
                Text(
                    text = "Role-based access for admins, managers, and employees.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                subtitle = "Choose the role you want to use for this login session.",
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
                        Text(
                            text = when {
                                role == UserRole.ADMIN -> "Full access across users, tasks, reports, and system views."
                                role.isManagerLike -> "Manage team users, assign tasks to your team, and view team reports."
                                else -> "View your assigned tasks and update progress."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                        Text(
                            text = "Role must match the Firestore user profile before access is granted.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            Text(
                                text = "Selected role: ${selectedRole.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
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
    val primaryCardLabel = if (user?.accessRole == UserRole.EMPLOYEE) "Performance" else "Teams"
    var isRinging by remember { mutableStateOf(false) }
    val bellRotation by animateFloatAsState(targetValue = if (isRinging) 18f else 0f, label = "bell_rotation")
    val userRole = user?.accessRole?.displayName ?: "Workspace"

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
                        subtitle = "Signed in as $userRole",
                        eyebrow = userRole,
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                            ) {
                                IconButton(
                                    onClick = {
                                        isRinging = true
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
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Teams",
                            value = uiState.teamCount.toString(),
                            icon = Icons.Default.Groups,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Done",
                            value = uiState.doneCount.toString(),
                            icon = Icons.Default.Assessment,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardActionCard(
                            item = DashboardItem(
                                title = primaryCardLabel,
                                subtitle = if (user?.accessRole == UserRole.EMPLOYEE) {
                                    "View your score."
                                } else {
                                    "View team structure."
                                },
                                icon = Icons.Default.Groups,
                                accent = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(164.dp),
                            onClick = {
                                val employeeId = user?.id
                                if (user?.accessRole == UserRole.EMPLOYEE && !employeeId.isNullOrBlank()) onNavigate(Screen.Performance.createRoute(employeeId))
                                else onNavigate(Screen.EmployeeSection.createRoute("teams"))
                            }
                        )
                        DashboardActionCard(
                            item = DashboardItem(
                                title = "Tasks",
                                subtitle = "Track assigned work.",
                                icon = Icons.Default.TaskAlt,
                                accent = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(164.dp),
                            onClick = { onNavigate(Screen.TaskList.route) }
                        )
                    }
                }

                item { SectionHeader("Tasks summary") }
                item {
                    ListItemCard(modifier = Modifier.fillMaxWidth().height(260.dp)) {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Task Intelligence", style = MaterialTheme.typography.headlineSmall)
                                        Text("Completion Rate ${(uiState.completionRate * 100f).toInt()}%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                                LinearProgressIndicator(
                                    progress = { uiState.completionRate.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(16.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surface
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Pending ${uiState.pendingCount}", style = MaterialTheme.typography.titleSmall)
                                    Text("Active ${uiState.activeCount}", style = MaterialTheme.typography.titleSmall)
                                    Text("Done ${uiState.doneCount}", style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }

                if (uiState.topPerformers.isEmpty()) {
                    item {
                        ListItemCard {
                            Text("No performer data available yet.", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                } else {
                    item {
                        ListItemCard {
                            Text("Performance", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Swipe sideways to see more. First three cards are visible first.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                uiState.topPerformers.forEachIndexed { index, performer ->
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
                    SectionHeader("Team overview")
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardActionCard(
                            item = DashboardItem(
                                title = "Attendance",
                                subtitle = "Open attendance tools.",
                                icon = Icons.Default.HowToReg,
                                accent = MaterialTheme.colorScheme.tertiary
                            ),
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(Screen.Attendance.route) }
                        )
                        DashboardActionCard(
                            item = DashboardItem(
                                title = "Reports",
                                subtitle = "Open reports and exports.",
                                icon = Icons.Default.NoteAlt,
                                accent = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(Screen.Reports.route) }
                        )
                    }
                }

                uiState.error?.let { message ->
                    item { ErrorBanner(message = message) }
                }
            }
        }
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
                title = currentUser?.name ?: "Profile",
                subtitle = currentUser?.email.orEmpty(),
                eyebrow = "Account"
            )

            ListItemCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EmployeeAvatar(
                        name = currentUser?.name ?: "Profile",
                        imageUrl = currentUser?.profileImageUrl ?: currentUser?.avatar,
                        size = 72.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(currentUser?.name ?: "Profile", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            viewModel.roleLabel(currentUser?.accessRole),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            currentUser?.department?.displayName ?: "No department assigned",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    label = "Employee ID",
                    value = currentUser?.employeeId.orEmpty().ifBlank { "-" },
                    icon = Icons.Default.Person,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    label = "Manager ID",
                    value = currentUser?.managerId ?: "-",
                    icon = Icons.Default.Groups,
                    modifier = Modifier.weight(1f)
                )
            }

            ListItemCard {
                Text("Account Details", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Email: ${currentUser?.email.orEmpty()}",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "Contact: ${currentUser?.contact.orEmpty().ifBlank { "-" }}",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "Access Role: ${viewModel.roleLabel(currentUser?.accessRole)}",
                    style = MaterialTheme.typography.bodyLarge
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
                onClick = {
                    viewModel.logout()
                    onLogout()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Logout")
            }
        }
    }
}

private data class DashboardItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun DashboardLeaderboardRow(
    rank: Int,
    performer: DashboardPerformer,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(112.dp)
            .height(170.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, SolidColor(if (rank <= 3) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.outlineVariant))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            ) {
                Text(
                    text = "#$rank",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleSmall
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(performer.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    performer.role.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = String.format("%.1f", performer.rating),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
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
