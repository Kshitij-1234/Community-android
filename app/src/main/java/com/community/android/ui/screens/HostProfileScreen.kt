package com.community.android.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.community.android.data.CommunityRepository
import com.community.android.data.Experience
import com.community.android.ui.components.CategoryBadge
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.ExperienceCard
import com.community.android.ui.components.UserInitialAvatar
import com.community.android.ui.components.toReadableMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostProfileScreen(
    hostId: String,
    repository: CommunityRepository,
    isAuthenticated: Boolean,
    onBack: () -> Unit,
    onOpenExperience: (String) -> Unit,
    onRequireAuth: () -> Unit
) {
    var experiences by remember { mutableStateOf<List<Experience>>(emptyList()) }
    var followerCount by remember { mutableLongStateOf(0L) }
    var isFollowing by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val isOwnProfile = repository.currentUser()?.id == hostId

    LaunchedEffect(hostId, isAuthenticated) {
        isLoading = true
        errorMessage = null
        try {
            coroutineScope {
                val expDeferred = async { repository.fetchExperiencesByHost(hostId) }
                val countDeferred = async { repository.fetchHostFollowerCount(hostId) }
                val followingDeferred = async {
                    if (isAuthenticated && !isOwnProfile) repository.isFollowingHost(hostId) else false
                }
                experiences = expDeferred.await()
                followerCount = countDeferred.await()
                isFollowing = followingDeferred.await()
            }
        } catch (e: Exception) {
            errorMessage = e.toReadableMessage("Failed to load host profile.")
        } finally {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(experiences.firstOrNull()?.hostName ?: "Host Profile") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val hostName = experiences.firstOrNull()?.hostName ?: "Community Host"
        val avgRating = if (experiences.isNotEmpty()) experiences.map { it.rating }.average() else 0.0
        val totalReviews = experiences.sumOf { it.reviewsCount }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UserInitialAvatar(name = hostName, size = 56.dp)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(hostName, style = MaterialTheme.typography.titleLarge)
                                        if (isOwnProfile) {
                                            Spacer(Modifier.width(8.dp))
                                            CategoryBadge("You")
                                        }
                                    }
                                    Text(
                                        text = "$followerCount Followers",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${experiences.size} Experiences", style = MaterialTheme.typography.labelMedium)
                            Text(
                                text = String.format(Locale.US, "★ %.1f (%d reviews)", avgRating, totalReviews),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        if (!isOwnProfile) {
                            val toggleAction: () -> Unit = {
                                if (!isAuthenticated) {
                                    onRequireAuth()
                                } else {
                                    val prevFollow = isFollowing
                                    val prevCount = followerCount
                                    isFollowing = !prevFollow
                                    followerCount = (prevCount + if (!prevFollow) 1 else -1).coerceAtLeast(0)
                                    scope.launch {
                                        try {
                                            isFollowing = repository.toggleFollowHost(hostId)
                                            followerCount = repository.fetchHostFollowerCount(hostId)
                                        } catch (e: Exception) {
                                            isFollowing = prevFollow
                                            followerCount = prevCount
                                            errorMessage = e.toReadableMessage("Failed to update follow.")
                                        }
                                    }
                                }
                            }
                            if (isFollowing) {
                                OutlinedButton(onClick = toggleAction, modifier = Modifier.fillMaxWidth()) {
                                    Text("Following")
                                }
                            } else {
                                Button(onClick = toggleAction, modifier = Modifier.fillMaxWidth()) {
                                    Text("Follow Host")
                                }
                            }
                        }
                    }
                }
            }

            errorMessage?.let {
                item { ErrorBanner(it) }
            }

            item {
                Text("Hosted Experiences", style = MaterialTheme.typography.titleLarge)
            }

            items(experiences, key = { it.id }) { exp ->
                ExperienceCard(
                    experience = exp,
                    onClick = { onOpenExperience(exp.id) }
                )
            }
        }
    }
}
