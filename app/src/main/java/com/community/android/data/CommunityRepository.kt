package com.community.android.data

import com.community.android.data.local.OfflineTicketDao
import com.community.android.data.local.toBookingWithExperience
import com.community.android.data.local.toOfflineEntity
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

sealed interface SignUpOutcome {
    data object LoggedIn : SignUpOutcome
    data object NeedsVerification : SignUpOutcome
    data object AlreadyExists : SignUpOutcome
}

/** Repository encapsulating Supabase Auth, Postgrest queries, and atomic Postgres RPCs. */
class CommunityRepository(
    private val supabase: SupabaseClient = SupabaseClientProvider.client
) {

    val sessionStatus: StateFlow<SessionStatus> = supabase.auth.sessionStatus

    fun currentUser(): UserInfo? = supabase.auth.currentUserOrNull()

    fun currentUserDisplayName(user: UserInfo? = currentUser()): String {
        val fullName = user?.userMetadata?.get("full_name")?.jsonPrimitive?.content
        return fullName?.takeIf { it.isNotBlank() }
            ?: user?.email?.substringBefore("@")
            ?: "Explorer"
    }

    suspend fun signIn(emailInput: String, passwordInput: String) {
        supabase.auth.signInWith(Email) {
            email = emailInput.trim()
            password = passwordInput
        }
    }

    /** Distinguishes immediate login, email confirmation required, and existing accounts. */
    suspend fun signUp(fullName: String, emailInput: String, passwordInput: String): SignUpOutcome {
        return try {
            val user = supabase.auth.signUpWith(Email) {
                email = emailInput.trim()
                password = passwordInput
                data = buildJsonObject {
                    put("full_name", fullName.trim())
                }
            }
            when {
                supabase.auth.currentSessionOrNull() != null -> SignUpOutcome.LoggedIn
                user?.identities.isNullOrEmpty() -> SignUpOutcome.AlreadyExists
                else -> SignUpOutcome.NeedsVerification
            }
        } catch (e: Exception) {
            if (e.message?.contains("user_already_exists", ignoreCase = true) == true ||
                e.message?.contains("already registered", ignoreCase = true) == true
            ) {
                SignUpOutcome.AlreadyExists
            } else {
                throw e
            }
        }
    }

    suspend fun signOut() {
        supabase.auth.signOut()
    }

    suspend fun fetchExperiences(): List<Experience> {
        return supabase.postgrest
            .from("experiences")
            .select {
                order("created_at", Order.DESCENDING)
            }
            .decodeList()
    }

    suspend fun fetchExperienceById(id: String): Experience? {
        return supabase.postgrest
            .from("experiences")
            .select {
                filter { eq("id", id) }
            }
            .decodeSingleOrNull()
    }

    suspend fun fetchExperiencesByHost(hostId: String): List<Experience> {
        return supabase.postgrest
            .from("experiences")
            .select {
                filter { eq("host_id", hostId) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList()
    }

    suspend fun createExperience(
        title: String,
        category: String,
        location: String,
        hostName: String,
        pricePerPerson: Int,
        imageUrl: String,
        description: String,
        maxGuests: Int = 10
    ): Experience {
        val user = currentUser() ?: error("You must be signed in to host an experience.")
        val insert = NewExperienceInsert(
            title = title.trim(),
            category = category.trim(),
            location = location.trim(),
            hostName = hostName.trim(),
            pricePerPerson = pricePerPerson,
            imageUrl = imageUrl.trim(),
            description = description.trim(),
            maxGuests = maxGuests,
            hostId = user.id
        )
        return supabase.postgrest
            .from("experiences")
            .insert(insert) { select() }
            .decodeSingle()
    }

    suspend fun fetchReviews(experienceId: String): List<Review> {
        return supabase.postgrest
            .from("reviews")
            .select {
                filter { eq("experience_id", experienceId) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList()
    }

    suspend fun submitReview(experienceId: String, rating: Int, comment: String) {
        val userName = currentUserDisplayName()
        supabase.postgrest.rpc(
            function = "submit_review_atomic",
            parameters = buildJsonObject {
                put("p_experience_id", experienceId)
                put("p_rating", rating)
                put("p_comment", comment.trim())
                put("p_user_name", userName)
            }
        )
    }

    suspend fun fetchRemainingSpots(experienceId: String, bookingDate: String): Int {
        return supabase.postgrest.rpc(
            function = "get_remaining_spots",
            parameters = buildJsonObject {
                put("p_experience_id", experienceId)
                put("p_booking_date", bookingDate)
            }
        ).decodeAs()
    }

    suspend fun createBooking(
        experienceId: String,
        bookingDate: String,
        guestCount: Int,
        paymentId: String? = null,
        paymentStatus: String = "paid"
    ): Booking {
        val params = buildJsonObject {
            put("p_experience_id", experienceId)
            put("p_booking_date", bookingDate)
            put("p_guest_count", guestCount)
            if (!paymentId.isNullOrBlank()) {
                put("p_payment_id", paymentId)
                put("p_payment_status", paymentStatus)
            }
        }
        return supabase.postgrest.rpc(
            function = "create_booking_atomic",
            parameters = params
        ).decodeAs()
    }

    suspend fun cancelBooking(bookingId: String) {
        supabase.postgrest.rpc(
            function = "cancel_booking_atomic",
            parameters = buildJsonObject {
                put("p_booking_id", bookingId)
            }
        )
    }

    suspend fun checkInBooking(
        experienceId: String,
        checkinCode: String,
        bookingId: String? = null
    ): Booking {
        return supabase.postgrest.rpc(
            function = "check_in_booking_atomic",
            parameters = buildJsonObject {
                put("p_experience_id", experienceId)
                put("p_checkin_code", checkinCode.trim())
                if (!bookingId.isNullOrBlank()) {
                    put("p_booking_id", bookingId)
                }
            }
        ).decodeAs()
    }

    suspend fun fetchMyBookings(): List<BookingWithExperience> {
        val user = currentUser() ?: return emptyList()
        return try {
            supabase.postgrest
                .from("bookings")
                .select(
                    Columns.raw(
                        "id, experience_id, user_id, booking_date, guest_count, total_price, status, checkin_code, checked_in_at, payment_id, payment_status, payment_provider, created_at, " +
                            "experience:experiences(id, title, location, image_url, price_per_person, host_name, host_id)"
                    )
                ) {
                    filter { eq("user_id", user.id) }
                    order("booking_date", Order.ASCENDING)
                }
                .decodeList()
        } catch (_: Exception) {
            // Backwards-compatible fallback before 20261220_razorpay_payments.sql is executed
            supabase.postgrest
                .from("bookings")
                .select(
                    Columns.raw(
                        "id, experience_id, user_id, booking_date, guest_count, total_price, status, checkin_code, checked_in_at, created_at, " +
                            "experience:experiences(id, title, location, image_url, price_per_person, host_name, host_id)"
                    )
                ) {
                    filter { eq("user_id", user.id) }
                    order("booking_date", Order.ASCENDING)
                }
                .decodeList()
        }
    }

    /** Caches latest bookings in Room SQLite and returns them even when offline. */
    suspend fun syncAndLoadBookings(dao: OfflineTicketDao): Pair<List<BookingWithExperience>, Boolean> {
        val user = currentUser() ?: return emptyList<BookingWithExperience>() to false
        return try {
            val remote = fetchMyBookings()
            val now = System.currentTimeMillis()
            dao.deleteForUser(user.id)
            if (remote.isNotEmpty()) {
                dao.upsertAll(remote.map { it.toOfflineEntity(now) })
            }
            remote to false
        } catch (e: Exception) {
            val cached = dao.getTicketsForUser(user.id).map { it.toBookingWithExperience() }
            if (cached.isNotEmpty()) cached to true else throw e
        }
    }

    suspend fun isFollowingHost(hostId: String): Boolean {
        val user = currentUser() ?: return false
        val row = supabase.postgrest
            .from("host_follows")
            .select {
                filter {
                    eq("follower_id", user.id)
                    eq("host_id", hostId)
                }
            }
            .decodeSingleOrNull<HostFollowRow>()
        return row != null
    }

    suspend fun fetchHostFollowerCount(hostId: String): Long {
        val result = supabase.postgrest
            .from("host_follows")
            .select {
                count(Count.EXACT)
                filter { eq("host_id", hostId) }
            }
        return result.countOrNull() ?: 0L
    }

    suspend fun toggleFollowHost(hostId: String): Boolean {
        return supabase.postgrest.rpc(
            function = "toggle_follow_host",
            parameters = buildJsonObject {
                put("p_host_id", hostId)
            }
        ).decodeAs()
    }

    suspend fun fetchFollowedHosts(): List<FollowedHostSummary> {
        val user = currentUser() ?: return emptyList()
        val follows = supabase.postgrest
            .from("host_follows")
            .select {
                filter { eq("follower_id", user.id) }
                order("created_at", Order.DESCENDING)
            }
            .decodeList<HostFollowRow>()

        val hostIds = follows.map { it.hostId }
        if (hostIds.isEmpty()) return emptyList()

        val hostExperiences = supabase.postgrest
            .from("experiences")
            .select {
                filter { isIn("host_id", hostIds) }
            }
            .decodeList<Experience>()

        val grouped = hostExperiences.groupBy { it.hostId }
        return hostIds.map { hid ->
            val list = grouped[hid].orEmpty()
            FollowedHostSummary(
                id = hid,
                name = list.firstOrNull()?.hostName ?: "Community Host",
                experienceCount = list.size,
                category = list.firstOrNull()?.category ?: "Local Guides"
            )
        }
    }

    suspend fun fetchChatMessages(experienceId: String, peerId: String): List<ChatMessage> {
        val uid = currentUser()?.id ?: return emptyList()
        val all = supabase.postgrest
            .from("messages")
            .select {
                filter { eq("experience_id", experienceId) }
                order("created_at", Order.ASCENDING)
            }
            .decodeList<ChatMessage>()
        return all.filter {
            (it.senderId == uid && it.receiverId == peerId) ||
                (it.senderId == peerId && it.receiverId == uid)
        }
    }

    suspend fun sendChatMessage(experienceId: String, receiverId: String, content: String): ChatMessage {
        val user = currentUser() ?: error("You must be signed in to send messages.")
        val trimmed = content.trim()
        require(trimmed.isNotEmpty()) { "Message cannot be empty." }
        return supabase.postgrest
            .from("messages")
            .insert(
                NewMessageInsert(
                    experienceId = experienceId,
                    senderId = user.id,
                    receiverId = receiverId,
                    senderName = currentUserDisplayName(user),
                    content = trimmed
                )
            ) { select() }
            .decodeSingle()
    }

    /** Subscribes to live WebSocket INSERT events for a specific conversation thread. */
    suspend fun subscribeToChatThread(
        experienceId: String,
        peerId: String,
        scope: CoroutineScope,
        onNewMessage: (ChatMessage) -> Unit
    ): RealtimeChannel {
        val uid = currentUser()?.id.orEmpty()
        val channel = supabase.channel("chat-${experienceId.take(8)}-${peerId.take(8)}-${System.currentTimeMillis()}")
        channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "messages"
        }.onEach { action ->
            val msg = action.decodeRecord<ChatMessage>()
            val belongsToThread = msg.experienceId == experienceId &&
                ((msg.senderId == uid && msg.receiverId == peerId) ||
                    (msg.senderId == peerId && msg.receiverId == uid))
            if (belongsToThread) {
                onNewMessage(msg)
            }
        }.launchIn(scope)
        channel.subscribe()
        return channel
    }

    suspend fun unsubscribeChatChannel(channel: RealtimeChannel?) {
        channel?.unsubscribe()
    }

    suspend fun fetchChatThreads(): List<ChatThreadSummary> {
        val uid = currentUser()?.id ?: return emptyList()
        val messages = supabase.postgrest
            .from("messages")
            .select {
                order("created_at", Order.DESCENDING)
            }
            .decodeList<ChatMessage>()

        if (messages.isEmpty()) return emptyList()

        val expIds = messages.map { it.experienceId }.distinct()
        val experiencesMap = supabase.postgrest
            .from("experiences")
            .select {
                filter { isIn("id", expIds) }
            }
            .decodeList<Experience>()
            .associateBy { it.id }

        val seenKeys = mutableSetOf<Pair<String, String>>()
        val threads = mutableListOf<ChatThreadSummary>()

        for (msg in messages) {
            val peerId = if (msg.senderId == uid) msg.receiverId else msg.senderId
            val key = msg.experienceId to peerId
            if (!seenKeys.add(key)) continue

            val exp = experiencesMap[msg.experienceId]
            val peerMsgName = messages.firstOrNull {
                it.experienceId == msg.experienceId && it.senderId == peerId
            }?.senderName
            val peerName = when {
                peerMsgName != null -> peerMsgName
                exp?.hostId == peerId -> exp.hostName
                else -> "Traveler"
            }

            threads.add(
                ChatThreadSummary(
                    experienceId = msg.experienceId,
                    experienceTitle = exp?.title ?: "Experience",
                    peerId = peerId,
                    peerName = peerName,
                    lastMessage = msg.content,
                    lastCreatedAt = msg.createdAt
                )
            )
        }
        return threads
    }
}
