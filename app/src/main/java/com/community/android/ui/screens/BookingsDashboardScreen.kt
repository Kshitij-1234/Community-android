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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.community.android.data.Booking
import com.community.android.data.BookingWithExperience
import com.community.android.data.ChatThreadSummary
import com.community.android.data.CommunityRepository
import com.community.android.data.Experience
import com.community.android.data.FollowedHostSummary
import com.community.android.data.local.CommunityDatabase
import com.community.android.ui.components.CategoryBadge
import com.community.android.ui.components.ConfettiBurstOverlay
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.ExperienceCard
import com.community.android.ui.components.GlassSurface
import com.community.android.ui.components.GradientActionButton
import com.community.android.ui.components.LocalUiFeedback
import com.community.android.ui.components.UserInitialAvatar
import com.community.android.ui.components.buildTicketQrPayload
import com.community.android.ui.components.formatInr
import com.community.android.ui.components.formatTripCountdown
import com.community.android.ui.components.generateQrBitmap
import com.community.android.ui.components.parseTicketQrPayload
import com.community.android.ui.components.toReadableMessage
import com.community.android.ui.theme.AccentOrange
import com.community.android.ui.theme.PlayMateGreenGradient
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingsDashboardScreen(
    repository: CommunityRepository,
    isAuthenticated: Boolean,
    onRequireAuth: () -> Unit,
    onBack: () -> Unit,
    onOpenExperience: (String) -> Unit,
    onOpenHost: (String) -> Unit,
    onOpenChat: (experienceId: String, peerId: String, peerName: String, experienceTitle: String) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bookings & tickets") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { scaffoldPadding ->
        Box(modifier = modifier.fillMaxSize().padding(scaffoldPadding)) {
            BookingsDashboardBody(
                repository = repository,
                isAuthenticated = isAuthenticated,
                onRequireAuth = onRequireAuth,
                onOpenExperience = onOpenExperience,
                onOpenHost = onOpenHost,
                onOpenChat = onOpenChat
            )
        }
    }
}

@Composable
private fun BookingsDashboardBody(
    repository: CommunityRepository,
    isAuthenticated: Boolean,
    onRequireAuth: () -> Unit,
    onOpenExperience: (String) -> Unit,
    onOpenHost: (String) -> Unit,
    onOpenChat: (experienceId: String, peerId: String, peerName: String, experienceTitle: String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isAuthenticated) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Your Dashboard", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Sign in to manage your bookings, offline QR tickets, hosted experiences, and followed hosts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onRequireAuth,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Sign In")
            }
        }
        return
    }

    val context = LocalContext.current
    val feedback = LocalUiFeedback.current
    val ticketDao = remember(context) { CommunityDatabase.getInstance(context).offlineTicketDao() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var bookings by remember { mutableStateOf<List<BookingWithExperience>>(emptyList()) }
    var myExperiences by remember { mutableStateOf<List<Experience>>(emptyList()) }
    var followedHosts by remember { mutableStateOf<List<FollowedHostSummary>>(emptyList()) }
    var chatThreads by remember { mutableStateOf<List<ChatThreadSummary>>(emptyList()) }
    var isOfflineMode by remember { mutableStateOf(false) }
    var confirmingCancelId by remember { mutableStateOf<String?>(null) }
    var activeTicketPass by remember { mutableStateOf<BookingWithExperience?>(null) }
    var checkInTargetExperience by remember { mutableStateOf<Experience?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refreshDashboard() {
        val uid = repository.currentUser()?.id ?: return
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                val (loadedBookings, offline) = repository.syncAndLoadBookings(ticketDao)
                bookings = loadedBookings
                isOfflineMode = offline

                if (!offline) {
                    coroutineScope {
                        val e = async { repository.fetchExperiencesByHost(uid) }
                        val f = async { repository.fetchFollowedHosts() }
                        val c = async { runCatching { repository.fetchChatThreads() }.getOrDefault(emptyList()) }
                        myExperiences = e.await()
                        followedHosts = f.await()
                        chatThreads = c.await()
                    }
                }
            } catch (ex: Exception) {
                errorMessage = ex.toReadableMessage("Failed to load dashboard.")
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(isAuthenticated) { refreshDashboard() }

    val tabItems = listOf(
        "Bookings" to bookings.size,
        "Hosted" to myExperiences.size,
        "Follows" to followedHosts.size,
        "Inbox" to chatThreads.size
    )

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            tabItems.forEachIndexed { index, (label, count) ->
                val selected = selectedTab == index
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable {
                            feedback?.click()
                            selectedTab = index
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = count.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (isOfflineMode) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Offline mode: saved tickets ready without signal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        errorMessage?.let {
            Box(Modifier.padding(16.dp)) { ErrorBanner(it) }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        if (bookings.isEmpty()) {
                            item {
                                Text(
                                    text = "No reservations yet. Explore local experiences to book your first one.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(bookings, key = { it.id }) { booking ->
                                BookingCard(
                                    booking = booking,
                                    isConfirmingCancel = confirmingCancelId == booking.id,
                                    isOfflineMode = isOfflineMode,
                                    onOpenExperience = { onOpenExperience(booking.experienceId) },
                                    onOpenTicketPass = { activeTicketPass = booking },
                                    onAskCancel = { confirmingCancelId = booking.id },
                                    onDismissCancel = { confirmingCancelId = null },
                                    onConfirmCancel = {
                                        scope.launch {
                                            try {
                                                repository.cancelBooking(booking.id)
                                                confirmingCancelId = null
                                                refreshDashboard()
                                            } catch (e: Exception) {
                                                errorMessage = e.toReadableMessage("Failed to cancel booking.")
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    1 -> {
                        if (myExperiences.isEmpty()) {
                            item {
                                Text(
                                    text = "You haven't published any experiences yet. Use the Host tab to create one.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(myExperiences, key = { it.id }) { exp ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ExperienceCard(exp, onClick = { onOpenExperience(exp.id) })
                                    Button(
                                        onClick = { checkInTargetExperience = exp },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Check In Guest (QR / Code)")
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        if (followedHosts.isEmpty()) {
                            item {
                                Text(
                                    text = "You aren't following any hosts yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(followedHosts, key = { it.id }) { host ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                        .clickable { onOpenHost(host.id) },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserInitialAvatar(name = host.name)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(host.name, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "${host.experienceCount} experiences • ${host.category}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (chatThreads.isEmpty()) {
                            item {
                                Text(
                                    text = "No messages yet. Open any experience and tap Message Host to start chatting.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(chatThreads, key = { "${it.experienceId}:${it.peerId}" }) { thread ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                        .clickable {
                                            onOpenChat(
                                                thread.experienceId,
                                                thread.peerId,
                                                thread.peerName,
                                                thread.experienceTitle
                                            )
                                        },
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        UserInitialAvatar(name = thread.peerName)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(thread.peerName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = thread.experienceTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = thread.lastMessage,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeTicketPass?.let { booking ->
        TicketPassDialog(
            booking = booking,
            onDismiss = { activeTicketPass = null }
        )
    }

    checkInTargetExperience?.let { exp ->
        HostCheckInDialog(
            experience = exp,
            repository = repository,
            onDismiss = { checkInTargetExperience = null }
        )
    }
}

@Composable
private fun BookingCard(
    booking: BookingWithExperience,
    isConfirmingCancel: Boolean,
    isOfflineMode: Boolean,
    onOpenExperience: () -> Unit,
    onOpenTicketPass: () -> Unit,
    onAskCancel: () -> Unit,
    onDismissCancel: () -> Unit,
    onConfirmCancel: () -> Unit
) {
    val canShowTicket = booking.status == "confirmed" || booking.status == "checked_in"
    val statusLabel = if (booking.status == "checked_in") "Checked in" else booking.status.replaceFirstChar { it.uppercase() }
    val feedback = LocalUiFeedback.current

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                feedback?.click()
                onOpenExperience()
            },
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val thumbUrl = booking.experience?.imageUrl.orEmpty()
                if (thumbUrl.isNotBlank()) {
                    AsyncImage(
                        model = thumbUrl,
                        contentDescription = booking.experience?.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(58.dp).clip(RoundedCornerShape(12.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = booking.experience?.title ?: "Experience",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    CategoryBadge(statusLabel)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${booking.bookingDate} (${formatTripCountdown(booking.bookingDate)})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AccentOrange,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${booking.guestCount} ${if (booking.guestCount == 1) "guest" else "guests"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = formatInr(booking.totalPrice),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (booking.paymentId.isNotBlank()) {
                        Text(
                            text = "Paid · ${booking.paymentId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (canShowTicket && booking.checkinCode.isNotBlank()) {
                    GradientActionButton(
                        text = "Ticket pass",
                        onClick = onOpenTicketPass,
                        leadingContent = {
                            Icon(Icons.Default.QrCode2, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    )
                }
            }

            if (booking.status == "confirmed" && !isOfflineMode) {
                if (isConfirmingCancel) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismissCancel) { Text("Keep") }
                        Spacer(Modifier.width(6.dp))
                        Button(
                            onClick = onConfirmCancel,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text("Confirm Cancel")
                        }
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = onAskCancel) { Text("Cancel Booking") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TicketPassDialog(
    booking: BookingWithExperience,
    onDismiss: () -> Unit
) {
    val payload = remember(booking.id, booking.checkinCode) {
        buildTicketQrPayload(booking.id, booking.checkinCode)
    }
    val qrBitmap = remember(payload) { generateQrBitmap(payload, sizePx = 512) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("VIP entry pass") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PlayMateGreenGradient)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text(
                            text = booking.experience?.title ?: "Experience",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "${booking.bookingDate} · ${formatTripCountdown(booking.bookingDate)} · ${booking.guestCount} ${if (booking.guestCount == 1) "guest" else "guests"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .padding(12.dp)
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Booking QR Ticket",
                        modifier = Modifier.size(200.dp)
                    )
                }

                Text(
                    text = "Check-in code",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = booking.checkinCode,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    letterSpacing = 6.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                if (booking.status == "checked_in") {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Checked in",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Show this QR or 6-digit code to your host on arrival (works offline).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
private fun HostCheckInDialog(
    experience: Experience,
    repository: CommunityRepository,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val feedback = LocalUiFeedback.current
    val scope = rememberCoroutineScope()
    var manualCode by remember { mutableStateOf("") }
    var isVerifying by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var checkedInBooking by remember { mutableStateOf<Booking?>(null) }

    fun verifyTicket(code: String, bookingId: String? = null) {
        val cleaned = code.trim()
        if (cleaned.length != 6 || !cleaned.all { it.isDigit() }) {
            errorMessage = "Enter a valid 6-digit check-in code."
            return
        }
        errorMessage = null
        checkedInBooking = null
        isVerifying = true
        scope.launch {
            try {
                checkedInBooking = repository.checkInBooking(
                    experienceId = experience.id,
                    checkinCode = cleaned,
                    bookingId = bookingId
                )
                feedback?.success()
                manualCode = ""
            } catch (e: Exception) {
                errorMessage = e.toReadableMessage("Check-in failed.")
            } finally {
                isVerifying = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ConfettiBurstOverlay(visible = checkedInBooking != null)
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("Host Check-In") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = experience.title,
                        style = MaterialTheme.typography.titleMedium
                    )

                    GradientActionButton(
                        text = "Scan guest QR",
                        enabled = !isVerifying,
                        modifier = Modifier.fillMaxWidth(),
                        leadingContent = {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        },
                        onClick = {
                            errorMessage = null
                            val options = GmsBarcodeScannerOptions.Builder()
                                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                                .enableAutoZoom()
                                .build()
                            GmsBarcodeScanning.getClient(context, options)
                                .startScan()
                                .addOnSuccessListener { barcode ->
                                    val raw = barcode.rawValue.orEmpty()
                                    val parsed = parseTicketQrPayload(raw)
                                    if (parsed == null) {
                                        errorMessage = "Unrecognized QR ticket."
                                    } else {
                                        verifyTicket(parsed.checkinCode, parsed.bookingId)
                                    }
                                }
                                .addOnFailureListener { e ->
                                    errorMessage = e.message ?: "Camera scan failed. Enter the 6-digit code below."
                                }
                        }
                    )

                    OutlinedTextField(
                        value = manualCode,
                        onValueChange = { input ->
                            manualCode = input.filter { it.isDigit() }.take(6)
                        },
                        label = { Text("Or enter 6-digit check-in code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedButton(
                        onClick = { verifyTicket(manualCode) },
                        enabled = !isVerifying && manualCode.length == 6,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isVerifying) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Verify 6-digit code")
                        }
                    }

                    errorMessage?.let { ErrorBanner(it) }

                    checkedInBooking?.let { booking ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Checked in!",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${booking.guestCount} ${if (booking.guestCount == 1) "guest" else "guests"} on ${booking.bookingDate} (Code ${booking.checkinCode})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        )
    }
}
