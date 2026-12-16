package com.community.android.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.community.android.R
import com.community.android.data.CommunityRepository
import com.community.android.data.Experience
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.ExperienceShimmerCard
import com.community.android.ui.components.FeedPostCard
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.components.UserInitialAvatar
import com.community.android.ui.components.toReadableMessage
import kotlinx.coroutines.launch

/** Instagram-inspired Home Feed: top action bar, Host Stories rail, and full-width feed posts. */
@Composable
fun ExploreScreen(
    repository: CommunityRepository,
    isAuthenticated: Boolean,
    onOpenExperience: (String) -> Unit,
    onOpenHostProfile: (String) -> Unit,
    onOpenHostTab: () -> Unit,
    onOpenBookings: () -> Unit,
    onOpenChat: (experienceId: String, peerId: String, peerName: String, experienceTitle: String) -> Unit,
    onRequireAuth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalUiFeedback.current
    val currentUserId = repository.currentUser()?.id
    var allExperiences by remember { mutableStateOf<List<Experience>>(emptyList()) }
    var followedHostIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun loadFeed() {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                allExperiences = repository.fetchExperiences()
                if (isAuthenticated) {
                    followedHostIds = runCatching {
                        repository.fetchFollowedHosts().map { it.id }.toSet()
                    }.getOrDefault(emptySet())
                } else {
                    followedHostIds = emptySet()
                }
            } catch (e: Exception) {
                errorMessage = e.toReadableMessage("Failed to load feed.")
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(isAuthenticated) { loadFeed() }

    val hostStories = remember(allExperiences) {
        allExperiences
            .filter { !it.hostId.isNullOrBlank() }
            .distinctBy { it.hostId }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 104.dp)
    ) {
        // Instagram-style Top App Bar: + Host | Community | Ticket Pass
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    feedback?.click()
                    onOpenHostTab()
                }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = "Host experience",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = "Community",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                IconButton(onClick = {
                    feedback?.click()
                    onOpenBookings()
                }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_ticket),
                        contentDescription = "My bookings and tickets",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // Stories-style Host Highlights Rail
        item {
            val storyRing = Brush.linearGradient(
                colors = listOf(Color(0xFF34D399), Color(0xFF234C36), Color(0xFFF59E0B))
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable {
                                feedback?.click()
                                onOpenHostTab()
                            }
                    ) {
                        Box(modifier = Modifier.size(66.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                UserInitialAvatar(
                                    name = repository.currentUserDisplayName(),
                                    size = 64.dp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_plus),
                                    contentDescription = "Add hosting",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = "Host yours",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                items(hostStories, key = { it.hostId ?: it.id }) { exp ->
                    val hostId = exp.hostId ?: return@items
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(72.dp)
                            .clickable {
                                feedback?.click()
                                onOpenHostProfile(hostId)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, storyRing, CircleShape)
                                .padding(4.dp)
                        ) {
                            AsyncImage(
                                model = exp.imageUrl,
                                contentDescription = exp.hostName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = exp.hostName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
        }

        if (errorMessage != null) {
            item {
                Box(Modifier.padding(16.dp)) { ErrorBanner(errorMessage!!) }
            }
        }

        if (isLoading) {
            items(2) {
                Box(Modifier.padding(16.dp)) { ExperienceShimmerCard() }
            }
        } else {
            items(allExperiences, key = { it.id }) { exp ->
                val isOwn = currentUserId != null && currentUserId == exp.hostId
                val isFollowing = exp.hostId != null && followedHostIds.contains(exp.hostId)
                FeedPostCard(
                    experience = exp,
                    isFollowingHost = isFollowing,
                    isOwnHost = isOwn,
                    onOpenDetail = { onOpenExperience(exp.id) },
                    onOpenHost = { hid -> onOpenHostProfile(hid) },
                    onToggleFollow = { hid ->
                        if (!isAuthenticated) {
                            onRequireAuth()
                            return@FeedPostCard
                        }
                        val wasFollowing = followedHostIds.contains(hid)
                        followedHostIds = if (wasFollowing) followedHostIds - hid else followedHostIds + hid
                        scope.launch {
                            try {
                                val nowFollowing = repository.toggleFollowHost(hid)
                                followedHostIds = if (nowFollowing) followedHostIds + hid else followedHostIds - hid
                            } catch (_: Exception) {
                                followedHostIds = if (wasFollowing) followedHostIds + hid else followedHostIds - hid
                            }
                        }
                    },
                    onOpenChat = {
                        if (!isAuthenticated) {
                            onRequireAuth()
                        } else if (exp.hostId != null) {
                            onOpenChat(exp.id, exp.hostId, exp.hostName, exp.title)
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            }
        }
    }
}
