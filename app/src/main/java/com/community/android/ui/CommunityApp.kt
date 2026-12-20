package com.community.android.ui

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.community.android.R
import com.community.android.data.CommunityRepository
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.screens.AuthScreen
import com.community.android.ui.screens.BookingsDashboardScreen
import com.community.android.ui.screens.ChatScreen
import com.community.android.ui.screens.ChatsInboxScreen
import com.community.android.ui.screens.CreateExperienceScreen
import com.community.android.ui.screens.ExperienceDetailScreen
import com.community.android.ui.screens.ExploreScreen
import com.community.android.ui.screens.HostProfileScreen
import com.community.android.ui.screens.ProfileScreen
import com.community.android.ui.screens.SearchScreen
import com.community.android.ui.theme.PrimaryGreen
import com.community.android.ui.theme.ThemeMode
import io.github.jan.supabase.auth.status.SessionStatus

private enum class TopLevelDestination(
    val route: String,
    val label: String,
    @DrawableRes val iconRes: Int
) {
    HOME("home", "Home", R.drawable.ic_nav_home),
    EXPLORE("search", "Explore", R.drawable.ic_nav_search),
    CHATS("chats", "Chats", R.drawable.ic_nav_chat),
    HOST("host", "Host", R.drawable.ic_nav_host),
    PROFILE("profile", "Profile", R.drawable.ic_nav_profile)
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
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                PlayMateBottomBar(
                    currentRoute = currentRoute,
                    onSelectDestination = { dest ->
                        feedback?.click()
                        navigateTopLevel(dest.route)
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(TopLevelDestination.HOME.route) {
                ExploreScreen(
                    repository = repository,
                    isAuthenticated = isAuthenticated,
                    onOpenExperience = { id -> navController.navigate("detail/$id") },
                    onOpenHostProfile = { hostId -> navController.navigate("hostProfile/$hostId") },
                    onOpenHostTab = { navigateTopLevel(TopLevelDestination.HOST.route) },
                    onOpenBookings = { navController.navigate("bookings") },
                    onOpenChat = { expId, peerId, peerName, expTitle ->
                        navController.navigate(
                            "chat/$expId/$peerId/${Uri.encode(peerName)}/${Uri.encode(expTitle)}"
                        )
                    },
                    onRequireAuth = { navController.navigate("auth") },
                    onOpenExploreTab = { navigateTopLevel(TopLevelDestination.EXPLORE.route) }
                )
            }

            composable(TopLevelDestination.EXPLORE.route) {
                SearchScreen(
                    repository = repository,
                    onOpenExperience = { id -> navController.navigate("detail/$id") }
                )
            }

            composable(TopLevelDestination.CHATS.route) {
                ChatsInboxScreen(
                    repository = repository,
                    isAuthenticated = isAuthenticated,
                    onRequireAuth = { navController.navigate("auth") },
                    onOpenChat = { expId, peerId, peerName, expTitle ->
                        navController.navigate(
                            "chat/$expId/$peerId/${Uri.encode(peerName)}/${Uri.encode(expTitle)}"
                        )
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
                    onOpenBookings = { navController.navigate("bookings") },
                    onRequireAuth = { navController.navigate("auth") }
                )
            }

            composable("bookings") {
                BookingsDashboardScreen(
                    repository = repository,
                    isAuthenticated = isAuthenticated,
                    onRequireAuth = { navController.navigate("auth") },
                    onBack = { navController.popBackStack() },
                    onOpenExperience = { id -> navController.navigate("detail/$id") },
                    onOpenHost = { hostId -> navController.navigate("hostProfile/$hostId") },
                    onOpenChat = { expId, peerId, peerName, expTitle ->
                        navController.navigate(
                            "chat/$expId/$peerId/${Uri.encode(peerName)}/${Uri.encode(expTitle)}"
                        )
                    }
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
                        navController.navigate(
                            "chat/$experienceId/$peerId/${Uri.encode(peerName)}/${Uri.encode(expTitle)}"
                        )
                    },
                    onRequireAuth = { navController.navigate("auth") },
                    onOpenBookings = { navController.navigate("bookings") }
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
        }
    }
}

/** PlayMate-style standard Material 3 bottom navigation bar with SVG icons & labels. */
@Composable
private fun PlayMateBottomBar(
    currentRoute: String?,
    onSelectDestination: (TopLevelDestination) -> Unit
) {
    Column {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outline
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            TopLevelDestination.entries.forEach { dest ->
                val selected = currentRoute == dest.route
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectDestination(dest) },
                    icon = {
                        Icon(
                            painter = painterResource(dest.iconRes),
                            contentDescription = dest.label,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = {
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PrimaryGreen,
                        selectedTextColor = PrimaryGreen,
                        indicatorColor = PrimaryGreen.copy(alpha = 0.14f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}
