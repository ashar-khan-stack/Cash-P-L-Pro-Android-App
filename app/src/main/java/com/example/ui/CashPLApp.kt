package com.example.ui

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.SpaceDashboard
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.draw.scale
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.compare.CompareScreen
import com.example.ui.screens.dashboard.DashboardScreen
import com.example.ui.screens.expense.ExpenseEntryScreen
import com.example.ui.screens.income.IncomeEntryScreen
import com.example.ui.screens.notifications.NotificationScreen
import com.example.ui.viewmodel.NotificationViewModel
import com.example.ui.screens.reports.ReportsScreen
import com.example.ui.screens.settings.BackupSettingsScreen
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.BackupViewModel
import com.example.ui.viewmodel.CashPLViewModel
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.rounded.CompareArrows

object Routes {
    const val AUTH = "auth"
    const val DASHBOARD = "dashboard"
    const val INCOME = "income"
    const val EXPENSE = "expense"
    const val REPORTS = "reports"
    const val COMPARE = "compare"
    const val SETTINGS = "settings"
    const val NOTIFICATIONS = "notifications"
}

data class NavItem(
    val constRoute: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
fun NavItemIcon(route: String, tint: Color, isSelected: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )

    Box(
        modifier = Modifier
            .size(24.dp)
            .scale(scale),
        contentAlignment = Alignment.Center
    ) {
        when (route) {
            Routes.DASHBOARD -> {
                Icon(
                    imageVector = Icons.Rounded.SpaceDashboard,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Routes.INCOME -> {
                Box(modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomStart)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = null,
                        tint = if (isSelected) Color(0xFF10B981) else tint,
                        modifier = Modifier
                            .size(11.dp)
                            .align(Alignment.TopEnd)
                    )
                }
            }
            Routes.EXPENSE -> {
                Box(modifier = Modifier.size(24.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomStart)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        tint = if (isSelected) Color(0xFFEF4444) else tint,
                        modifier = Modifier
                            .size(11.dp)
                            .align(Alignment.TopEnd)
                    )
                }
            }
            Routes.REPORTS -> {
                Icon(
                    imageVector = Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Routes.COMPARE -> {
                Icon(
                    imageVector = Icons.Rounded.CompareArrows,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Routes.SETTINGS -> {
                Icon(
                    imageVector = Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun CashPLApp(
    cashViewModel: CashPLViewModel,
    authViewModel: AuthViewModel,
    notificationViewModel: NotificationViewModel,
    backupViewModel: BackupViewModel,
    initialRoute: String? = null,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val authState by authViewModel.uiState.collectAsState()

    LaunchedEffect(authState.isAuthenticated) {
        if (!authState.isAuthenticated) {
            navController.navigate(Routes.AUTH) {
                popUpTo(0) { inclusive = true }
            }
        } else {
            val currentRoute = navController.currentDestination?.route ?: ""
            if (currentRoute == Routes.AUTH) {
                navController.navigate(Routes.DASHBOARD) {
                    popUpTo(Routes.AUTH) { inclusive = true }
                }
            }
        }
    }

    LaunchedEffect(initialRoute, authState.isAuthenticated) {
        if (initialRoute != null && authState.isAuthenticated) {
            navController.navigate(initialRoute) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val navItems = listOf(
        NavItem(Routes.DASHBOARD, "Dashboard", Icons.Default.Dashboard),
        NavItem(Routes.INCOME, "Income", Icons.Default.Payments),
        NavItem(Routes.EXPENSE, "Expenses", Icons.Default.ReceiptLong),
        NavItem(Routes.REPORTS, "Reports", Icons.Default.Assessment),
        NavItem(Routes.COMPARE, "Compare", Icons.Default.CompareArrows),
        NavItem(Routes.SETTINGS, "Settings", Icons.Default.Settings)
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: if (authState.isAuthenticated) Routes.DASHBOARD else Routes.AUTH

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp >= 600

    Scaffold(
        bottomBar = {
            if (!isWideScreen && currentRoute != Routes.AUTH) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Transparent)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 4.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .testTag("bottom_navigation_bar"),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        shadowElevation = 8.dp,
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            navItems.forEach { item ->
                                val selected = currentRoute == item.constRoute
                                val activeBgColor by animateColorAsState(
                                    targetValue = if (selected) Color(0xFFE8F5EE) else Color.Transparent,
                                    animationSpec = tween(durationMillis = 200)
                                )
                                val activeContentColor by animateColorAsState(
                                    targetValue = if (selected) Color(0xFF0F523B) else Color(0xFF64748B),
                                    animationSpec = tween(durationMillis = 200)
                                )

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            navController.navigate(item.constRoute) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(activeBgColor)
                                                .padding(horizontal = 16.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            NavItemIcon(
                                                route = item.constRoute,
                                                tint = activeContentColor,
                                                isSelected = selected
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = item.label,
                                            color = activeContentColor,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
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
            if (isWideScreen && currentRoute != Routes.AUTH) {
                NavigationRail(
                    modifier = Modifier.testTag("side_navigation_rail")
                ) {
                    navItems.forEach { item ->
                        NavigationRailItem(
                            selected = currentRoute == item.constRoute,
                            onClick = {
                                navController.navigate(item.constRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { 
                                NavItemIcon(
                                    route = item.constRoute, 
                                    tint = if (currentRoute == item.constRoute) Color(0xFF0F523B) else Color(0xFF64748B), 
                                    isSelected = currentRoute == item.constRoute
                                ) 
                            },
                            label = { 
                                Text(
                                    text = item.label,
                                    fontSize = 10.sp,
                                    fontWeight = if (currentRoute == item.constRoute) FontWeight.Bold else FontWeight.Medium
                                ) 
                            }
                        )
                    }
                }
            }

            NavHost(
                navController = navController,
                startDestination = if (authState.isAuthenticated) Routes.DASHBOARD else Routes.AUTH,
                modifier = Modifier.weight(1f)
            ) {
                    composable(Routes.DASHBOARD) {
                        val unreadNotifs by notificationViewModel.unreadCount.collectAsState()
                        DashboardScreen(
                            viewModel = cashViewModel,
                            authViewModel = authViewModel,
                            onNavigateToIncome = { navController.navigate(Routes.INCOME) },
                            onNavigateToExpense = { navController.navigate(Routes.EXPENSE) },
                            onNavigateToReports = { navController.navigate(Routes.REPORTS) },
                            onNavigateToNotifications = { navController.navigate(Routes.NOTIFICATIONS) },
                            unreadNotificationCount = unreadNotifs
                        )
                    }

                    composable(Routes.INCOME) {
                        IncomeEntryScreen(
                            viewModel = cashViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.EXPENSE) {
                        ExpenseEntryScreen(
                            viewModel = cashViewModel,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.REPORTS) {
                        ReportsScreen(
                            viewModel = cashViewModel
                        )
                    }

                    composable(Routes.COMPARE) {
                        CompareScreen(
                            viewModel = cashViewModel
                        )
                    }

                    composable(Routes.SETTINGS) {
                        BackupSettingsScreen(
                            backupViewModel = backupViewModel,
                            cashViewModel = cashViewModel,
                            isBiometricsEnabled = authViewModel.isBiometricsEnabled(),
                            onToggleBiometrics = { authViewModel.setBiometricsEnabled(it) },
                            onLogout = { authViewModel.logout() },
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }

                        composable(Routes.NOTIFICATIONS) {
                        NotificationScreen(
                            viewModel = notificationViewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToRoute = { route -> navController.navigate(route) }
                        )
                    }

                composable(Routes.AUTH) {
                        AuthScreen(
                            authViewModel = authViewModel,
                            onAuthSuccess = {
                                navController.navigate(Routes.DASHBOARD) {
                                    popUpTo(Routes.AUTH) { inclusive = true }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
