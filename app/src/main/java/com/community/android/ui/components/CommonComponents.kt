package com.community.android.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.community.android.R
import com.community.android.data.EXPERIENCE_CATEGORIES
import com.community.android.data.Experience
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

private val inrFormatter = NumberFormat.getIntegerInstance(
    Locale.Builder().setLanguage("en").setRegion("IN").build()
)

/** Formats a numeric price in Indian Rupees matching the website's en-IN format. */
fun formatInr(amount: Double): String = "₹${inrFormatter.format(amount.roundToLong())}"

/** Maps experience categories to custom Lucide-matched SVG Vector Drawables. */
@DrawableRes
fun categoryIconRes(category: String): Int = when (category.trim().lowercase()) {
    "trekking" -> R.drawable.ic_mountain
    "camping" -> R.drawable.ic_tent
    "food" -> R.drawable.ic_utensils
    "photography" -> R.drawable.ic_camera
    "workshops" -> R.drawable.ic_palette
    "cycling" -> R.drawable.ic_bike
    "nature" -> R.drawable.ic_trees
    else -> R.drawable.ic_sparkles
}

/** Strips raw HTTP URL/header dumps from supabase-kt exceptions into clean user messages. */
fun Throwable.toReadableMessage(fallback: String = "Something went wrong."): String {
    val raw = message ?: return fallback
    val clean = raw.substringBefore("\nURL:").trim()
    return when {
        clean.contains("email_address_invalid", ignoreCase = true) ->
            "Enter a valid email address (short numeric test emails are rejected)."
        clean.contains("invalid_credentials", ignoreCase = true) ->
            "Incorrect email or password."
        clean.contains("user_already_exists", ignoreCase = true) ->
            "This email already has an account. Sign in instead."
        clean.contains("email_not_confirmed", ignoreCase = true) ->
            "Verify your email link before signing in."
        clean.contains("rate_limit", ignoreCase = true) ->
            "Too many emails requested. Wait a minute or disable Confirm email in Supabase."
        clean.isNotBlank() -> clean
        else -> fallback
    }
}

/** Frosted glassmorphic container reserved for high-focus cards, passes, and overlays. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    alpha: Float = 0.80f,
    content: @Composable BoxScope.() -> Unit
) {
    val surface = MaterialTheme.colorScheme.surface
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.48f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    )
    val fillBrush = Brush.linearGradient(
        colors = listOf(
            surface.copy(alpha = alpha),
            surface.copy(alpha = (alpha - 0.14f).coerceAtLeast(0.48f))
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(1.dp, rimBrush, shape),
        content = content
    )
}

/** High-contrast dark frosted glass pill designed to sit cleanly over photographs. */
@Composable
fun GlassPhotoPill(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xA60E120F))
            .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        content = content
    )
}

/** Animated luminous shimmer skeleton matching the website's loading waves. */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp)
) {
    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift by transition.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerShift"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val brush = Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 300f, 180f)
    )
    Box(modifier = modifier.clip(shape).background(brush))
}

@Composable
fun ExperienceShimmerCard(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ShimmerBox(
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            shape = RoundedCornerShape(20.dp)
        )
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.50f).height(14.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.85f).height(22.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth(0.35f).height(14.dp))
    }
}

@Composable
fun UserInitialAvatar(
    name: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

@Composable
fun CategoryBadge(category: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(categoryIconRes(category)),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = category,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun CategoryChipRow(
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalUiFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        EXPERIENCE_CATEGORIES.forEach { category ->
            val selected = category.equals(selectedCategory, ignoreCase = true)
            FilterChip(
                selected = selected,
                onClick = {
                    feedback?.click()
                    onSelectCategory(category)
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(categoryIconRes(category)),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(category) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    }
}

/** Editorial card with distinct hierarchy: featured lead uses taller hero glass framing. */
@Composable
fun ExperienceCard(
    experience: Experience,
    onClick: () -> Unit,
    featured: Boolean = false,
    modifier: Modifier = Modifier
) {
    val feedback = LocalUiFeedback.current
    val photoRatio = if (featured) 16f / 10f else 16f / 9f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable {
                feedback?.click()
                onClick()
            }
            .padding(bottom = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(photoRatio)
                .clip(RoundedCornerShape(20.dp))
        ) {
            AsyncImage(
                model = experience.imageUrl,
                contentDescription = experience.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0xAA0E120F))
                        )
                    )
            )

            GlassPhotoPill(modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(categoryIconRes(experience.category)),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = experience.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }

            GlassPhotoPill(modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)) {
                Text(
                    text = "${formatInr(experience.pricePerPerson)} / person",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }

            if (featured) {
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = experience.location,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!featured) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = experience.location,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
            } else {
                Text(
                    text = "Hosted by ${experience.hostName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = String.format(Locale.US, "%.1f (%d)", experience.rating, experience.reviewsCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = experience.title,
            style = if (featured) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        if (!featured) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Hosted by ${experience.hostName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

/** Instagram-style edge-to-edge feed post for Home: Host header + full-bleed photo + actions + caption. */
@Composable
fun FeedPostCard(
    experience: Experience,
    isFollowingHost: Boolean,
    isOwnHost: Boolean,
    onOpenDetail: () -> Unit,
    onOpenHost: (String) -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalUiFeedback.current
    val ringBrush = Brush.linearGradient(
        colors = listOf(Color(0xFF34D399), Color(0xFF234C36), Color(0xFFF59E0B))
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // Post header: avatar + host name + location + Follow button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = experience.hostId != null) {
                        feedback?.click()
                        experience.hostId?.let(onOpenHost)
                    }
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(2.dp, ringBrush, CircleShape)
                        .padding(3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    UserInitialAvatar(name = experience.hostName, size = 34.dp)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = experience.hostName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = experience.location,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!isOwnHost && experience.hostId != null) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isFollowingHost) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .border(
                            width = 1.dp,
                            color = if (isFollowingHost) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            feedback?.click()
                            onToggleFollow(experience.hostId)
                        }
                ) {
                    Text(
                        text = if (isFollowingHost) "Following" else "Follow",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isFollowingHost) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // Full-bleed edge-to-edge media (4:3 mobile feed proportion)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clickable {
                    feedback?.click()
                    onOpenDetail()
                }
        ) {
            AsyncImage(
                model = experience.imageUrl,
                contentDescription = experience.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            GlassPhotoPill(modifier = Modifier.align(Alignment.TopStart).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(categoryIconRes(experience.category)),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = experience.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
            GlassPhotoPill(modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)) {
                Text(
                    text = "${formatInr(experience.pricePerPerson)} / person",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        // Instagram-style action icon row under photo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            feedback?.click()
                            onOpenDetail()
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_ticket),
                        contentDescription = "Book",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Reserve",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (!isOwnHost && experience.hostId != null) {
                    Icon(
                        painter = painterResource(R.drawable.ic_nav_chat),
                        contentDescription = "Message host",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable {
                                feedback?.click()
                                onOpenChat()
                            }
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f (%d)", experience.rating, experience.reviewsCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Text(
                text = "Max ${experience.maxGuests} guests",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Caption block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    feedback?.click()
                    onOpenDetail()
                }
                .padding(horizontal = 14.dp)
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = experience.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!experience.description.isNullOrBlank()) {
                Text(
                    text = experience.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
}
