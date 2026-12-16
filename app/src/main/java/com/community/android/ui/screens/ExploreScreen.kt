package com.community.android.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.community.android.R
import com.community.android.data.CommunityRepository
import com.community.android.data.Experience
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.ExperienceShimmerCard
import com.community.android.ui.components.FeedPostCard
import com.community.android.ui.components.GlassPhotoPill
import com.community.android.ui.components.GradientActionButton
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.components.UserInitialAvatar
import com.community.android.ui.components.formatInr
import com.community.android.ui.components.toReadableMessage
import com.community.android.ui.theme.SunriseCoral
import com.community.android.ui.theme.SunsetGradient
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
    var activeStoryExperience by remember { mutableStateOf<Experience?>(null) }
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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_logo),
                        contentDescription = "Community logo",
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Community",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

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
            val storyRing = SunsetGradient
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
                                    .background(SunsetGradient)
                                    .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_plus),
                                    contentDescription = "Add hosting",
                                    tint = Color.White,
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
                                activeStoryExperience = exp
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

    activeStoryExperience?.let { storyExp ->
        HostStoryHighlightDialog(
            experience = storyExp,
            onDismiss = { activeStoryExperience = null },
            onClaimSpot = {
                activeStoryExperience = null
                onOpenExperience(storyExp.id)
            },
            onViewHost = {
                activeStoryExperience = null
                storyExp.hostId?.let(onOpenHostProfile)
            }
        )
    }
}

@Composable
private fun HostStoryHighlightDialog(
    experience: Experience,
    onDismiss: () -> Unit,
    onClaimSpot: () -> Unit,
    onViewHost: () -> Unit
) {
    val progress = remember(experience.id) { Animatable(0f) }
    LaunchedEffect(experience.id) {
        progress.snapTo(0f)
        progress.animateTo(1f, animationSpec = tween(durationMillis = 5500, easing = LinearEasing))
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF0B0D0C))) {
            AsyncImage(
                model = experience.imageUrl,
                contentDescription = experience.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0x99000000), Color.Transparent, Color(0xDD0B0D0C))
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LinearProgressIndicator(
                        progress = { progress.value },
                        color = SunriseCoral,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onViewHost)
                        ) {
                            UserInitialAvatar(name = experience.hostName, size = 40.dp)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = experience.hostName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = experience.location,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassPhotoPill {
                        Text(
                            text = "${experience.category} · ${formatInr(experience.pricePerPerson)} / person",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                    Text(
                        text = experience.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color.White
                    )
                    if (!experience.description.isNullOrBlank()) {
                        Text(
                            text = experience.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onViewHost,
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Host profile", color = Color.White)
                        }
                        GradientActionButton(
                            text = "Claim your spot",
                            onClick = onClaimSpot,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                }
            }
        }
    }
}
