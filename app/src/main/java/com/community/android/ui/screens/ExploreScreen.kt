package com.community.android.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.community.android.R
import com.community.android.data.CommunityRepository
import com.community.android.data.Experience
import com.community.android.ui.components.CategoryChipRow
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.ExperienceCard
import com.community.android.ui.components.ExperienceShimmerCard
import com.community.android.ui.components.FeaturedExperienceCard
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.components.UserInitialAvatar
import com.community.android.ui.components.toReadableMessage
import com.community.android.ui.theme.AccentOrange
import com.community.android.ui.theme.PrimaryGreen
import kotlinx.coroutines.launch

/** PlayMate-inspired Home dashboard: greeting header, services grid, active bookings banner, featured carousel, and listings. */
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
    onOpenExploreTab: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val feedback = LocalUiFeedback.current
    var allExperiences by remember { mutableStateOf<List<Experience>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf("All") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val currentUser = remember(isAuthenticated) { repository.currentUser() }
    val displayName = remember(isAuthenticated, currentUser) {
        if (isAuthenticated) {
            repository.currentUserDisplayName(currentUser).substringBefore(" ").ifBlank { "Explorer" }
        } else {
            "Explorer"
        }
    }

    fun loadFeed() {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                allExperiences = repository.fetchExperiences()
            } catch (e: Exception) {
                errorMessage = e.toReadableMessage("Failed to load experiences.")
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(isAuthenticated) { loadFeed() }

    val featuredExperiences = remember(allExperiences) {
        allExperiences.sortedByDescending { it.rating }.take(5)
    }

    val filteredExperiences = remember(allExperiences, selectedCategory) {
        if (selectedCategory.equals("All", ignoreCase = true)) {
            allExperiences
        } else {
            allExperiences.filter { it.category.equals(selectedCategory, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // PlayMate Top Greeting Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_logo),
                        contentDescription = "Community logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column {
                        Text(
                            text = "Welcome back, $displayName",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Find your crew & book local spots",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            feedback?.click()
                            loadFeed()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (isAuthenticated) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    feedback?.click()
                                    onOpenBookings()
                                }
                        ) {
                            UserInitialAvatar(name = displayName, size = 40.dp)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryGreen,
                            modifier = Modifier.clickable {
                                feedback?.click()
                                onRequireAuth()
                            }
                        ) {
                            Text(
                                text = "Sign In",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // PlayMate "Our Services" Quick Action Grid
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Our Services",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ServiceQuickTile(
                        title = "Explore",
                        subtitle = "Find events",
                        iconRes = R.drawable.ic_compass,
                        accent = PrimaryGreen,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            feedback?.click()
                            onOpenExploreTab()
                        }
                    )
                    ServiceQuickTile(
                        title = "Bookings",
                        subtitle = "QR passes",
                        iconRes = R.drawable.ic_nav_ticket,
                        accent = AccentOrange,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            feedback?.click()
                            onOpenBookings()
                        }
                    )
                    ServiceQuickTile(
                        title = "Host Spot",
                        subtitle = "List event",
                        iconRes = R.drawable.ic_plus,
                        accent = PrimaryGreen,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            feedback?.click()
                            onOpenHostTab()
                        }
                    )
                }
            }
        }

        // PlayMate "Active Bookings" Banner Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clip(RoundedCornerShape(20.dp))
                    .clickable {
                        feedback?.click()
                        onOpenBookings()
                    },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PrimaryGreen.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_nav_ticket),
                            contentDescription = "Active Bookings",
                            tint = PrimaryGreen,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Active Bookings",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "View your reservations & offline QR passes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = PrimaryGreen
                    )
                }
            }
        }

        errorMessage?.let { msg ->
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ErrorBanner(msg)
                    OutlinedButton(onClick = { loadFeed() }) {
                        Text("Retry")
                    }
                }
            }
        }

        // PlayMate "Featured" Horizontal Carousel + "See All"
        if (!isLoading && featuredExperiences.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Featured Experiences",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "See All",
                            style = MaterialTheme.typography.labelLarge,
                            color = PrimaryGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    feedback?.click()
                                    onOpenExploreTab()
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(featuredExperiences, key = { "featured-${it.id}" }) { exp ->
                            FeaturedExperienceCard(
                                experience = exp,
                                onClick = {
                                    feedback?.click()
                                    onOpenExperience(exp.id)
                                }
                            )
                        }
                    }
                }
            }
        }

        // Category Filter & Section Heading
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Popular Near You",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isLoading) {
                        Text(
                            text = "${filteredExperiences.size} spots",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                CategoryChipRow(
                    selectedCategory = selectedCategory,
                    onSelectCategory = {
                        feedback?.click()
                        selectedCategory = it
                    }
                )
            }
        }

        if (isLoading) {
            items(3) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ExperienceShimmerCard()
                }
            }
        } else if (filteredExperiences.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No experiences in this category",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Switch back to All or host a new local experience for your community.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PrimaryGreen,
                            modifier = Modifier.clickable {
                                feedback?.click()
                                onOpenHostTab()
                            }
                        ) {
                            Text(
                                text = "Host an Experience",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        } else {
            items(filteredExperiences, key = { it.id }) { exp ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    ExperienceCard(
                        experience = exp,
                        featured = exp.rating >= 4.8,
                        onClick = {
                            feedback?.click()
                            onOpenExperience(exp.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceQuickTile(
    title: String,
    subtitle: String,
    iconRes: Int,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
