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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
            "Please enter a valid email address (test addresses like 1234@gmail.com are rejected)."
        clean.contains("invalid_credentials", ignoreCase = true) ->
            "Incorrect email or password."
        clean.contains("user_already_exists", ignoreCase = true) ->
            "An account with this email already exists. Try Sign In instead."
        clean.contains("email_not_confirmed", ignoreCase = true) ->
            "Please verify your email link before signing in."
        clean.contains("rate_limit", ignoreCase = true) ->
            "Email rate limit exceeded. Wait a minute or turn Confirm email OFF in Supabase."
        clean.isNotBlank() -> clean
        else -> fallback
    }
}

/** Frosted glassmorphic container with translucent tint, diagonal sheen, and luminous rim. */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    alpha: Float = 0.78f,
    content: @Composable BoxScope.() -> Unit
) {
    val surface = MaterialTheme.colorScheme.surface
    val highlight = Color.White.copy(alpha = 0.24f)
    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        )
    )
    val fillBrush = Brush.linearGradient(
        colors = listOf(
            surface.copy(alpha = alpha),
            surface.copy(alpha = (alpha - 0.14f).coerceAtLeast(0.45f))
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .background(
                Brush.verticalGradient(
                    colors = listOf(highlight.copy(alpha = 0.08f), Color.Transparent)
                )
            )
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
    GlassSurface(modifier = modifier.fillMaxWidth()) {
        Column {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(190.dp), shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.55f).height(14.dp))
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.85f).height(20.dp))
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.45f).height(14.dp))
            }
        }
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

@Composable
fun ExperienceCard(
    experience: Experience,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val feedback = LocalUiFeedback.current
    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                feedback?.click()
                onClick()
            },
        shape = RoundedCornerShape(22.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(195.dp)) {
                AsyncImage(
                    model = experience.imageUrl,
                    contentDescription = experience.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(195.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0x99000000))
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
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f (%d)", experience.rating, experience.reviewsCount),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = experience.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hosted by ${experience.hostName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Up to ${experience.maxGuests} guests",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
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
