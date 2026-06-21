package com.churchfinances.offline.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.churchfinances.offline.data.repository.OfflineFinanceRepository
import com.churchfinances.offline.ui.screens.DashboardScreen
import com.churchfinances.offline.ui.screens.HistoryScreen
import com.churchfinances.offline.ui.screens.RecordScreen
import com.churchfinances.offline.ui.screens.ReportScreen
import com.churchfinances.offline.ui.screens.SettingsScreen
import com.churchfinances.offline.ui.screens.SetupScreen
import com.churchfinances.offline.ui.viewmodel.AppEntryViewModel
import com.churchfinances.offline.ui.viewmodel.AppEntryViewModelFactory

private data class BottomDestination(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val bottomDestinations = listOf(
    BottomDestination("dashboard", "Home", Icons.Filled.Home),
    BottomDestination("record", "Record", Icons.Filled.Edit),
    BottomDestination("report", "Report", Icons.Filled.PieChart),
    BottomDestination("history", "History", Icons.Filled.History),
    BottomDestination("settings", "Settings", Icons.Filled.Settings)
)

@Composable
fun AppNavGraph(
    repository: OfflineFinanceRepository,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val entryViewModel: AppEntryViewModel = viewModel(factory = AppEntryViewModelFactory(repository))
    val hasProfile by entryViewModel.hasProfile.collectAsState(initial = false)
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val startDestination = if (hasProfile) "dashboard" else "setup"
    val onSetup = currentDestination?.route == "setup"
    val contentPadding = 0.dp

    Box(modifier = modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF060C14))
        ) {
            composable("setup") {
                SetupScreen(
                    repository = repository,
                    paddingValues = PaddingValues(bottom = contentPadding),
                    onDone = {
                        navController.navigate("dashboard") {
                            popUpTo("setup") { inclusive = true }
                        }
                    }
                )
            }
            composable("dashboard") {
                DashboardScreen(
                    repository = repository,
                    paddingValues = PaddingValues(bottom = contentPadding),
                    onRecord = { navController.navigate("record") },
                    onReport = { navController.navigate("report") },
                    onViewRecent = { navController.navigate("history") }
                )
            }
            composable("record") { RecordScreen(repository = repository, paddingValues = PaddingValues(bottom = contentPadding)) }
            composable("history") { HistoryScreen(repository = repository, paddingValues = PaddingValues(bottom = contentPadding)) }
            composable("report") { ReportScreen(repository = repository, paddingValues = PaddingValues(bottom = contentPadding)) }
            composable("settings") {
                SettingsScreen(
                    repository = repository,
                    paddingValues = PaddingValues(bottom = contentPadding)
                )
            }
        }

        if (!onSetup) {
            FloatingBottomNav(
                currentDestination = currentDestination,
                onNavigate = { route ->
                    navController.navigate(route) {
                        launchSingleTop = true
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
private fun FloatingBottomNav(
    currentDestination: NavDestination?,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(68.dp)
            .shadow(16.dp, RoundedCornerShape(34.dp))
            .border(1.dp, Color(0x4019C9E7), RoundedCornerShape(34.dp))
            .clip(RoundedCornerShape(34.dp))
            .background(Color(0xD80D1822))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        bottomDestinations.forEach { destination ->
            val selected = currentDestination
                ?.hierarchy
                ?.any { it.route == destination.route } == true
            val interactionSource = remember { MutableInteractionSource() }

            val itemModifier = if (selected) {
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF1CCCE8))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onNavigate(destination.route) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            } else {
                Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) { onNavigate(destination.route) }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            }

            Row(
                modifier = itemModifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = destination.icon,
                    contentDescription = destination.label,
                    tint = if (selected) Color(0xFF032631) else Color(0xFF9CB2C7),
                    modifier = Modifier.size(20.dp)
                )
                if (selected) {
                    Text(
                        text = destination.label,
                        color = Color(0xFF032631),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}
