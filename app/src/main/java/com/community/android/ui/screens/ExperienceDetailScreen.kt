package com.community.android.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.community.android.data.Booking
import com.community.android.data.CommunityRepository
import com.community.android.data.Experience
import com.community.android.data.RazorpayPaymentBridge
import com.community.android.data.Review
import com.community.android.ui.components.CategoryBadge
import com.community.android.ui.components.ConfettiBurstOverlay
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.GlassPhotoPill
import com.community.android.ui.components.GlassSurface
import com.community.android.ui.components.GradientActionButton
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.components.ShimmerBox
import com.community.android.ui.components.UserInitialAvatar
import com.community.android.ui.components.formatInr
import com.community.android.ui.components.formatTripCountdown
import com.community.android.ui.components.toReadableMessage
import com.community.android.ui.theme.AccentOrange
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExperienceDetailScreen(
    experienceId: String,
    repository: CommunityRepository,
    isAuthenticated: Boolean,
    onBack: () -> Unit,
    onOpenHost: (String) -> Unit,
    onOpenChat: (experienceId: String, peerId: String, peerName: String, experienceTitle: String) -> Unit,
    onRequireAuth: () -> Unit,
    onOpenBookings: () -> Unit
) {
    var experience by remember { mutableStateOf<Experience?>(null) }
    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var isFollowing by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val feedback = LocalUiFeedback.current

    val currentUserId = repository.currentUser()?.id

    fun reloadDetail() {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                coroutineScope {
                    val expDeferred = async { repository.fetchExperienceById(experienceId) }
                    val revDeferred = async { repository.fetchReviews(experienceId) }
                    val loadedExp = expDeferred.await()
                    val loadedReviews = revDeferred.await()
                    experience = loadedExp
                    reviews = loadedReviews
                    if (isAuthenticated && loadedExp?.hostId != null && loadedExp.hostId != currentUserId) {
                        isFollowing = repository.isFollowingHost(loadedExp.hostId)
                    }
                }
            } catch (e: Exception) {
                errorMessage = e.toReadableMessage("Failed to load experience.")
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(experienceId, isAuthenticated) { reloadDetail() }

    Scaffold { padding ->
        if (isLoading) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ShimmerBox(modifier = Modifier.fillMaxWidth().height(240.dp), shape = RoundedCornerShape(22.dp))
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.75f).height(26.dp))
                ShimmerBox(modifier = Modifier.fillMaxWidth().height(160.dp), shape = RoundedCornerShape(20.dp))
            }
            return@Scaffold
        }

        val exp = experience
        if (exp == null) {
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp)) {
                OutlinedButton(onClick = onBack) { Text("Back") }
                Spacer(Modifier.height(12.dp))
                ErrorBanner(errorMessage ?: "Experience not found.")
            }
            return@Scaffold
        }

        val isOwnHost = currentUserId != null && currentUserId == exp.hostId
        val avgRating = if (reviews.isNotEmpty()) reviews.map { it.rating }.average() else exp.rating
        val totalReviews = if (reviews.isNotEmpty()) reviews.size else exp.reviewsCount

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
        ) {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
                AsyncImage(
                    model = exp.imageUrl,
                    contentDescription = exp.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x66000000), Color.Transparent, Color(0xBB0E120F))
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(14.dp)
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(0x990E120F))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                        .clickable {
                            feedback?.click()
                            onBack()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                GlassPhotoPill(modifier = Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                    Text(
                        text = exp.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }

                GlassPhotoPill(modifier = Modifier.align(Alignment.BottomEnd).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f (%d)", avgRating, totalReviews),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(text = exp.title, style = MaterialTheme.typography.headlineMedium)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.LocationOn,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = exp.location,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Clean Host Row (open editorial layout without redundant card chrome)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = exp.hostId != null) {
                            feedback?.click()
                            exp.hostId?.let(onOpenHost)
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        UserInitialAvatar(name = exp.hostName, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Hosted by", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(exp.hostName, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    if (!isOwnHost && exp.hostId != null) {
                        OutlinedButton(
                            onClick = {
                                feedback?.click()
                                if (!isAuthenticated) {
                                    onRequireAuth()
                                    return@OutlinedButton
                                }
                                val previous = isFollowing
                                isFollowing = !previous
                                scope.launch {
                                    try {
                                        isFollowing = repository.toggleFollowHost(exp.hostId)
                                    } catch (e: Exception) {
                                        isFollowing = previous
                                        errorMessage = e.toReadableMessage("Failed to update follow.")
                                    }
                                }
                            }
                        ) {
                            Text(if (isFollowing) "Following" else "Follow")
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                if (!isOwnHost && exp.hostId != null) {
                    OutlinedButton(
                        onClick = {
                            if (!isAuthenticated) {
                                onRequireAuth()
                            } else {
                                onOpenChat(exp.id, exp.hostId, exp.hostName, exp.title)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Message Host (${exp.hostName})")
                    }
                }

                if (!exp.description.isNullOrBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("About this experience", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = exp.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                errorMessage?.let { ErrorBanner(it) }

                BookingSection(
                    experience = exp,
                    isAuthenticated = isAuthenticated,
                    isOwnHost = isOwnHost,
                    repository = repository,
                    onRequireAuth = onRequireAuth,
                    onOpenBookings = onOpenBookings
                )

                ReviewsSection(
                    experienceId = exp.id,
                    reviews = reviews,
                    currentUserId = currentUserId,
                    isAuthenticated = isAuthenticated,
                    isOwnHost = isOwnHost,
                    repository = repository,
                    onRequireAuth = onRequireAuth,
                    onReviewSubmitted = { reloadDetail() }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookingSection(
    experience: Experience,
    isAuthenticated: Boolean,
    isOwnHost: Boolean,
    repository: CommunityRepository,
    onRequireAuth: () -> Unit,
    onOpenBookings: () -> Unit
) {
    val tomorrow = remember { LocalDate.now().plusDays(1) }
    var selectedDate by remember { mutableStateOf(tomorrow) }
    var showDatePicker by remember { mutableStateOf(false) }
    var guestCount by remember { mutableIntStateOf(2) }
    var remainingSpots by remember { mutableStateOf<Int?>(null) }
    var isCheckingSpots by remember { mutableStateOf(false) }
    var isBooking by remember { mutableStateOf(false) }
    var awaitingPayment by remember { mutableStateOf(false) }
    var bookingError by remember { mutableStateOf<String?>(null) }
    var confirmedBooking by remember { mutableStateOf<Booking?>(null) }
    val scope = rememberCoroutineScope()
    val feedback = LocalUiFeedback.current
    val activity = LocalContext.current as? Activity

    suspend fun refreshSpots() {
        isCheckingSpots = true
        try {
            val spots = repository.fetchRemainingSpots(experience.id, selectedDate.toString())
            remainingSpots = spots
            if (spots in 1 until guestCount) {
                guestCount = spots
            }
        } catch (_: Exception) {
            // Keep UI usable if capacity RPC migration hasn't been executed yet
            remainingSpots = null
        } finally {
            isCheckingSpots = false
        }
    }

    LaunchedEffect(experience.id) {
        RazorpayPaymentBridge.outcomes.collect { outcome ->
            if (!awaitingPayment) return@collect
            awaitingPayment = false
            when (outcome) {
                is RazorpayPaymentBridge.PaymentOutcome.Success -> {
                    try {
                        confirmedBooking = repository.createBooking(
                            experienceId = experience.id,
                            bookingDate = selectedDate.toString(),
                            guestCount = guestCount,
                            paymentId = outcome.paymentId,
                            paymentStatus = "paid"
                        )
                        feedback?.success()
                        refreshSpots()
                    } catch (e: Exception) {
                        bookingError = e.toReadableMessage("Payment succeeded (${outcome.paymentId}), but booking failed.")
                        refreshSpots()
                    } finally {
                        isBooking = false
                    }
                }
                is RazorpayPaymentBridge.PaymentOutcome.Failure -> {
                    bookingError = outcome.message
                    isBooking = false
                }
            }
        }
    }

    LaunchedEffect(experience.id, selectedDate) {
        refreshSpots()
    }

    val maxAllowedGuests = minOf(20, remainingSpots ?: experience.maxGuests)
    val isSoldOut = remainingSpots != null && remainingSpots == 0

    val basePrice = experience.pricePerPerson * guestCount
    val platformFee = (basePrice * 0.10).roundToInt().toDouble()
    val totalPrice = basePrice + platformFee

    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${formatInr(experience.pricePerPerson)} / person",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Includes 10% platform fee",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isOwnHost) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "You are hosting this experience.",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            } else {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CalendarToday, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Date: $selectedDate")
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        isSoldOut -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        remainingSpots != null && remainingSpots!! <= 4 -> AccentOrange.copy(alpha = 0.16f)
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val goingCount = remainingSpots?.let { (experience.maxGuests - it).coerceAtLeast(0) } ?: 0
                    val statusText = when {
                        isCheckingSpots -> "Checking spots for $selectedDate..."
                        remainingSpots == null -> "Up to ${experience.maxGuests} guests per day"
                        remainingSpots == 0 -> "Sold out for $selectedDate ($goingCount going)"
                        remainingSpots!! <= 4 -> "$goingCount going — only $remainingSpots spots left!"
                        else -> "$goingCount going, $remainingSpots of ${experience.maxGuests} spots open"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = when {
                            isSoldOut -> MaterialTheme.colorScheme.error
                            remainingSpots != null && remainingSpots!! <= 4 -> AccentOrange
                            else -> MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Guests (1–${maxOf(1, maxAllowedGuests)})", style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            if (guestCount > 1) {
                                feedback?.click()
                                guestCount--
                            }
                        }) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease guests")
                        }
                        Text(
                            text = guestCount.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        IconButton(onClick = {
                            if (guestCount < maxAllowedGuests) {
                                feedback?.click()
                                guestCount++
                            }
                        }) {
                            Icon(Icons.Default.Add, contentDescription = "Increase guests")
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                PriceRow("Base (${formatInr(experience.pricePerPerson)} × $guestCount)", formatInr(basePrice))
                PriceRow("Platform Fee (10%)", formatInr(platformFee))
                PriceRow("Total", formatInr(totalPrice), bold = true)

                bookingError?.let { ErrorBanner(it) }

                val razorpayReady = remember { RazorpayPaymentBridge.isConfigured() }

                GradientActionButton(
                    text = when {
                        isBooking && razorpayReady -> "Processing payment..."
                        isBooking -> "Locking your spot..."
                        !isAuthenticated -> if (razorpayReady) "Sign in to pay & book" else "Sign in to claim spot"
                        isSoldOut -> "Sold out for this date"
                        razorpayReady -> "Pay ${formatInr(totalPrice)} & Claim Spot"
                        else -> "Claim Spot (Demo Pay)"
                    },
                    enabled = !isBooking && !isSoldOut,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (!isAuthenticated) {
                            onRequireAuth()
                            return@GradientActionButton
                        }
                        if (razorpayReady && activity == null) {
                            bookingError = "Unable to open checkout screen from this context."
                            return@GradientActionButton
                        }
                        bookingError = null
                        isBooking = true
                        scope.launch {
                            try {
                                val spots = runCatching {
                                    repository.fetchRemainingSpots(experience.id, selectedDate.toString())
                                }.getOrNull()
                                if (spots != null && guestCount > spots) {
                                    bookingError = if (spots == 0) {
                                        "Sold out for $selectedDate."
                                    } else {
                                        "Only $spots spot(s) remaining for $selectedDate."
                                    }
                                    isBooking = false
                                    refreshSpots()
                                    return@launch
                                }
                                if (razorpayReady && activity != null) {
                                    awaitingPayment = true
                                    RazorpayPaymentBridge.startCheckout(
                                        activity = activity,
                                        experienceTitle = experience.title,
                                        amountInr = totalPrice,
                                        userEmail = repository.currentUser()?.email
                                    )
                                } else {
                                    // Direct booking fallback until RAZORPAY_KEY_ID is added to local.properties
                                    confirmedBooking = repository.createBooking(
                                        experienceId = experience.id,
                                        bookingDate = selectedDate.toString(),
                                        guestCount = guestCount
                                    )
                                    feedback?.success()
                                    refreshSpots()
                                    isBooking = false
                                }
                            } catch (e: Exception) {
                                awaitingPayment = false
                                isBooking = false
                                bookingError = e.toReadableMessage("Could not complete booking.")
                            }
                        }
                    }
                )
                if (!razorpayReady) {
                    Text(
                        text = "Razorpay Test Checkout ready — add RAZORPAY_KEY_ID later to enable live test gateway.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val minMillis = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= minMillis
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    confirmedBooking?.let { booking ->
        Box(modifier = Modifier.fillMaxSize()) {
            ConfettiBurstOverlay(visible = true)
            AlertDialog(
                onDismissRequest = { confirmedBooking = null },
                title = { Text("You're going!") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(experience.title, style = MaterialTheme.typography.titleMedium)
                        Text("${booking.bookingDate} (${formatTripCountdown(booking.bookingDate)})")
                        Text("${booking.guestCount} ${if (booking.guestCount == 1) "guest" else "guests"} · Total ${formatInr(booking.totalPrice)}")
                        if (booking.paymentId.isNotBlank()) {
                            Text(
                                text = "Razorpay Test ID: ${booking.paymentId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (booking.checkinCode.isNotBlank()) {
                            Text(
                                text = "Check-in code: ${booking.checkinCode}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                confirmButton = {
                    GradientActionButton(
                        text = "View ticket pass",
                        onClick = {
                            confirmedBooking = null
                            onOpenBookings()
                        }
                    )
                },
                dismissButton = {
                    TextButton(onClick = { confirmedBooking = null }) { Text("Done") }
                }
            )
        }
    }
}

@Composable
private fun PriceRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ReviewsSection(
    experienceId: String,
    reviews: List<Review>,
    currentUserId: String?,
    isAuthenticated: Boolean,
    isOwnHost: Boolean,
    repository: CommunityRepository,
    onRequireAuth: () -> Unit,
    onReviewSubmitted: () -> Unit
) {
    val existingReview = remember(reviews, currentUserId) {
        reviews.firstOrNull { it.userId == currentUserId }
    }
    var rating by remember(existingReview) { mutableIntStateOf(existingReview?.rating ?: 5) }
    var comment by remember(existingReview) { mutableStateOf(existingReview?.comment ?: "") }
    var isSubmitting by remember { mutableStateOf(false) }
    var reviewError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val feedback = LocalUiFeedback.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Traveler Reviews (${reviews.size})", style = MaterialTheme.typography.titleLarge)

        when {
            !isAuthenticated -> {
                OutlinedButton(onClick = onRequireAuth, modifier = Modifier.fillMaxWidth()) {
                    Text("Sign In to Write a Review")
                }
            }
            isOwnHost -> {
                Text(
                    text = "Hosts cannot review their own experiences.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (existingReview == null) "Leave a Review" else "Update Your Review",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Row {
                            for (star in 1..5) {
                                IconButton(onClick = {
                                    feedback?.click()
                                    rating = star
                                }) {
                                    Icon(
                                        imageVector = if (star <= rating) Icons.Default.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "$star stars",
                                        tint = Color(0xFFFBBF24)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = comment,
                            onValueChange = { comment = it },
                            label = { Text("Share your experience (min 5 chars)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                        reviewError?.let { ErrorBanner(it) }
                        Button(
                            onClick = {
                                if (comment.trim().length < 5) {
                                    reviewError = "Write at least 5 characters."
                                    return@Button
                                }
                                reviewError = null
                                isSubmitting = true
                                scope.launch {
                                    try {
                                        repository.submitReview(experienceId, rating, comment)
                                        feedback?.success()
                                        onReviewSubmitted()
                                    } catch (e: Exception) {
                                        reviewError = e.toReadableMessage("Failed to submit review.")
                                    } finally {
                                        isSubmitting = false
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (existingReview == null) "Post review" else "Save review")
                        }
                    }
                }
            }
        }

        reviews.forEach { review ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            UserInitialAvatar(name = review.userName, size = 32.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(review.userName, style = MaterialTheme.typography.titleMedium)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("${review.rating}/5", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(
                        text = review.comment,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
