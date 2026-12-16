package com.community.android.ui

import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.community.android.data.CommunityRepository
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.screens.AuthScreen
import com.community.android.ui.screens.BookingsDashboardScreen
import com.community.android.ui.screens.ChatScreen
import com.community.android.ui.screens.CreateExperienceScreen
import com.community.android.ui.screens.ExperienceDetailScreen
import com.community.android.ui.screens.ExploreScreen
import com.community.android.ui.screens.HostProfileScreen
import com.community.android.ui.screens.ProfileScreen
import com.community.android.ui.theme.ThemeMode
import io.github.jan.supabase.auth.status.SessionStatus

private enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    EXPLORE("explore", "Explore", Icons.Default.Explore),
    BOOKINGS("bookings", "Bookings", Icons.Default.CalendarMonth),
    HOST("host", "Host", Icons.Default.AddCircleOutline),
    PROFILE("profile", "Profile", Icons.Default.Person)
}

@Composable
fun CommunityApp(
    repository: CommunityRepository,
    themeMode: ThemeMode,
    sfxEnabled: Boolean,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onToggleSfx: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    val feedback = LocalUiFeedback.current
    val sessionStatus by repository.sessionStatus.collectAsState()
    val isAuthenticated = sessionStatus is SessionStatus.Authenticated

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = TopLevelDestination.entries.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    modifier = Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    )
                ) {
                    TopLevelDestination.entries.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = {
                                feedback?.click()
                                navigateTopLevel(dest.route)
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.EXPLORE.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopLevelDestination.EXPLORE.route) {
                ExploreScreen(
                    repository = repository,
                    onOpenExperience = { id -> navController.navigate("detail/$id") }
                )
            }

            composable(TopLevelDestination.BOOKINGS.route) {
                BookingsDashboardScreen(
                    repository = repository,
                    isAuthenticated = isAuthenticated,
                    onRequireAuth = { navController.navigate("auth") },
                    onOpenExperience = { id -> navController.navigate("detail/$id") },
                    onOpenHost = { hostId -> navController.navigate("hostProfile/$hostId") },
                    onOpenChat = { expId, peerId, peerName, expTitle ->
                        val encodedName = Uri.encode(peerName)
                        val encodedTitle = Uri.encode(expTitle)
                        navController.navigate("chat/$expId/$peerId/$encodedName/$encodedTitle")
                    }
                )
            }

            composable(TopLevelDestination.HOST.route) {
                CreateExperienceScreen(
                    repository = repository,
                    isAuthenticated = isAuthenticated,
                    onRequireAuth = { navController.navigate("auth") },
                    onCreated = { createdId ->
                        navController.navigate("detail/$createdId")
                    }
                )
            }

            composable(TopLevelDestination.PROFILE.route) {
                ProfileScreen(
                    repository = repository,
                    isAuthenticated = isAuthenticated,
                    themeMode = themeMode,
                    sfxEnabled = sfxEnabled,
                    onChangeThemeMode = onChangeThemeMode,
                    onToggleSfx = onToggleSfx,
                    onRequireAuth = { navController.navigate("auth") }
                )
            }

            composable("auth") {
                AuthScreen(
                    repository = repository,
                    isAuthenticated = isAuthenticated,
                    onAuthenticated = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "detail/{experienceId}",
                arguments = listOf(navArgument("experienceId") { type = NavType.StringType })
            ) { entry ->
                val expId = entry.arguments?.getString("experienceId").orEmpty()
                ExperienceDetailScreen(
                    experienceId = expId,
                    repository = repository,
                    isAuthenticated = isAuthenticated,
                    onBack = { navController.popBackStack() },
                    onOpenHost = { hostId -> navController.navigate("hostProfile/$hostId") },
                    onOpenChat = { experienceId, peerId, peerName, expTitle ->
                        val encodedName = Uri.encode(peerName)
                        val encodedTitle = Uri.encode(expTitle)
                        navController.navigate("chat/$experienceId/$peerId/$encodedName/$encodedTitle")
                    },
                    onRequireAuth = { navController.navigate("auth") },
                    onOpenBookings = { navigateTopLevel(TopLevelDestination.BOOKINGS.route) }
                )
            }

            composable(
                route = "chat/{experienceId}/{peerId}/{peerName}/{experienceTitle}",
                arguments = listOf(
                    navArgument("experienceId") { type = NavType.StringType },
                    navArgument("peerId") { type = NavType.StringType },
                    navArgument("peerName") { type = NavType.StringType },
                    navArgument("experienceTitle") { type = NavType.StringType }
                )
            ) { entry ->
                val expId = entry.arguments?.getString("experienceId").orEmpty()
                val peerId = entry.arguments?.getString("peerId").orEmpty()
                val peerName = Uri.decode(entry.arguments?.getString("peerName").orEmpty())
                val expTitle = Uri.decode(entry.arguments?.getString("experienceTitle").orEmpty())
                ChatScreen(
                    experienceId = expId,
                    experienceTitle = expTitle,
                    peerId = peerId,
                    peerName = peerName,
                    repository = repository,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "hostProfile/{hostId}",
                arguments = listOf(navArgument("hostId") { type = NavType.StringType })
            ) { entry ->
                val hostId = entry.arguments?.getString("hostId").orEmpty()
                HostProfileScreen(
                    hostId = hostId,
                    repository = repository,
                    isAuthenticated = isAuthenticated,
                    onBack = { navController.popBackStack() },
                    onOpenExperience = { id -> navController.navigate("detail/$id") },
                    onRequireAuth = { navController.navigate("auth") }
                )
            }
        }
    }
}
