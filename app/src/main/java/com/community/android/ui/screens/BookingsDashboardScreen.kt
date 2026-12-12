package com.community.android.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.community.android.data.BookingWithExperience
import com.community.android.data.CommunityRepository
import com.community.android.data.Experience
import com.community.android.data.FollowedHostSummary
import com.community.android.ui.components.CategoryBadge
import com.community.android.ui.components.ErrorBanner
import com.community.android.ui.components.ExperienceCard
import com.community.android.ui.components.UserInitialAvatar
import com.community.android.ui.components.formatInr
import com.community.android.ui.components.toReadableMessage
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Composable
fun BookingsDashboardScreen(
    repository: CommunityRepository,
    isAuthenticated: Boolean,
    onRequireAuth: () -> Unit,
    onOpenExperience: (String) -> Unit,
    onOpenHost: (String) -> Unit,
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
                text = "Sign in to manage your bookings, hosted experiences, and followed hosts.",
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

    var selectedTab by remember { mutableIntStateOf(0) }
    var bookings by remember { mutableStateOf<List<BookingWithExperience>>(emptyList()) }
    var myExperiences by remember { mutableStateOf<List<Experience>>(emptyList()) }
    var followedHosts by remember { mutableStateOf<List<FollowedHostSummary>>(emptyList()) }
    var confirmingCancelId by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refreshDashboard() {
        val uid = repository.currentUser()?.id ?: return
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                coroutineScope {
                    val b = async { repository.fetchMyBookings() }
                    val e = async { repository.fetchExperiencesByHost(uid) }
                    val f = async { repository.fetchFollowedHosts() }
                    bookings = b.await()
                    myExperiences = e.await()
                    followedHosts = f.await()
                }
            } catch (ex: Exception) {
                errorMessage = ex.toReadableMessage("Failed to load dashboard.")
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(isAuthenticated) { refreshDashboard() }

    Column(modifier = modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Bookings (${bookings.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Hosted (${myExperiences.size})") }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Following (${followedHosts.size})") }
            )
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
                                    onOpenExperience = { onOpenExperience(booking.experienceId) },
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
                                ExperienceCard(exp, onClick = { onOpenExperience(exp.id) })
                            }
                        }
                    }

                    else -> {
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
                }
            }
        }
    }
}

@Composable
private fun BookingCard(
    booking: BookingWithExperience,
    isConfirmingCancel: Boolean,
    onOpenExperience: () -> Unit,
    onAskCancel: () -> Unit,
    onDismissCancel: () -> Unit,
    onConfirmCancel: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenExperience),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = booking.experience?.title ?: "Experience",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                CategoryBadge(booking.status.replaceFirstChar { it.uppercase() })
            }

            Text(
                text = "${booking.experience?.location ?: ""} • ${booking.bookingDate} • ${booking.guestCount} guest(s)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Paid: ${formatInr(booking.totalPrice)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (booking.status == "confirmed") {
                    if (isConfirmingCancel) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            TextButton(onClick = onDismissCancel) { Text("Keep") }
                            Button(
                                onClick = onConfirmCancel,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Confirm Cancel")
                            }
                        }
                    } else {
                        OutlinedButton(onClick = onAskCancel) { Text("Cancel") }
                    }
                }
            }
        }
    }
}
