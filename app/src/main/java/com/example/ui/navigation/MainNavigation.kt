package com.example.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.ControlCenterScreen
import com.example.ui.screens.MaxHomeScreen
import com.example.ui.screens.RoutinesScreen
import com.example.ui.screens.SmartReplyScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BossGold
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardBorder
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.MaxViewModel

enum class NavDestination(
    val title: String,
    val icon: ImageVector
) {
    ASSISTANT("Max AI", Icons.Default.Mic),
    CONTROLS("Controls", Icons.Default.Tune),
    ROUTINES("Routines", Icons.Default.AutoAwesome),
    SMART_REPLY("Reply Desk", Icons.Default.Forum),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
fun MainNavigation(
    viewModel: MaxViewModel,
    modifier: Modifier = Modifier
) {
    var currentDestination by rememberSaveable { mutableStateOf(NavDestination.ASSISTANT) }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SurfaceDark,
                tonalElevation = 8.dp
            ) {
                NavDestination.values().forEach { destination ->
                    val isSelected = currentDestination == destination
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentDestination = destination },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.title
                            )
                        },
                        label = {
                            Text(
                                text = destination.title,
                                fontSize = 11.sp
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = NeonCyan,
                            unselectedIconColor = TextSecondary,
                            unselectedTextColor = TextSecondary,
                            indicatorColor = NeonCyan
                        )
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        when (currentDestination) {
            NavDestination.ASSISTANT -> MaxHomeScreen(
                viewModel = viewModel,
                onNavigateToControlCenter = { currentDestination = NavDestination.CONTROLS },
                modifier = Modifier.padding(innerPadding)
            )
            NavDestination.CONTROLS -> ControlCenterScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
            NavDestination.ROUTINES -> RoutinesScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
            NavDestination.SMART_REPLY -> SmartReplyScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
            NavDestination.SETTINGS -> SettingsScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
