package com.community.android.ui

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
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
import com.community.android.ui.theme.SunriseCoral
import com.community.android.ui.theme.SunsetGradient
import com.community.android.ui.theme.ThemeMode
import io.github.jan.supabase.auth.status.SessionStatus

private enum class TopLevelDestination(
    val route: String,
    val label: String,
    @DrawableRes val iconRes: Int
) {
    HOME("home", "Home", R.drawable.ic_nav_home),
    CHATS("chats", "Chats", R.drawable.ic_nav_chat),
    SEARCH("search", "Search", R.drawable.ic_nav_search),
    PROFILE("profile", "Profile", R.drawable.ic_nav_profile),
    HOST("host", "Host", R.drawable.ic_nav_host)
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
    val showBottomDock = TopLevelDestination.entries.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = TopLevelDestination.HOME.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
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
                        onRequireAuth = { navController.navigate("auth") }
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

                composable(TopLevelDestination.SEARCH.route) {
                    SearchScreen(
                        repository = repository,
                        onOpenExperience = { id -> navController.navigate("detail/$id") }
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

            if (showBottomDock) {
                FloatingInstagramDock(
                    currentRoute = currentRoute,
                    onSelectDestination = { dest ->
                        feedback?.click()
                        navigateTopLevel(dest.route)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }
}

/** Floating frosted glass 5-icon pill dock with hover and press-hold name tooltips. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FloatingInstagramDock(
    currentRoute: String?,
    onSelectDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val dockFill = Brush.linearGradient(
        colors = listOf(
            Color(0xEE141816),
            Color(0xE00B0D0C)
        )
    )
    val dockRim = Brush.linearGradient(
        colors = listOf(
            SunriseCoral.copy(alpha = 0.40f),
            Color.White.copy(alpha = 0.14f)
        )
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(50))
            .background(dockFill)
            .border(1.dp, dockRim, RoundedCornerShape(50))
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TopLevelDestination.entries.forEach { dest ->
            val selected = currentRoute == dest.route
            val tooltipState = rememberTooltipState()
            val interactionSource = remember { MutableInteractionSource() }

            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = {
                    PlainTooltip {
                        Text(dest.label)
                    }
                },
                state = tooltipState
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) SunsetGradient else Brush.linearGradient(
                                listOf(Color.Transparent, Color.Transparent)
                            )
                        )
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            onSelectDestination(dest)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(dest.iconRes),
                        contentDescription = dest.label,
                        tint = if (selected) Color.White else Color.White.copy(alpha = 0.84f),
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }
    }
}
