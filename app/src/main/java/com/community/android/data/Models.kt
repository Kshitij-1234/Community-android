package com.community.android.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Experience(
    val id: String,
    val title: String,
    val description: String? = null,
    val location: String,
    @SerialName("host_name") val hostName: String,
    val rating: Double = 5.0,
    @SerialName("reviews_count") val reviewsCount: Int = 0,
    @SerialName("price_per_person") val pricePerPerson: Double,
    val category: String,
    @SerialName("image_url") val imageUrl: String,
    @SerialName("max_guests") val maxGuests: Int = 10,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("host_id") val hostId: String? = null
)

@Serializable
data class NewExperienceInsert(
    val title: String,
    val category: String,
    val location: String,
    @SerialName("host_name") val hostName: String,
    @SerialName("price_per_person") val pricePerPerson: Int,
    @SerialName("image_url") val imageUrl: String,
    val description: String,
    @SerialName("max_guests") val maxGuests: Int = 10,
    val rating: Double = 5.0,
    @SerialName("reviews_count") val reviewsCount: Int = 0,
    @SerialName("host_id") val hostId: String
)

@Serializable
data class Review(
    val id: String,
    @SerialName("experience_id") val experienceId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("user_name") val userName: String,
    val rating: Int,
    val comment: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class Booking(
    val id: String,
    @SerialName("experience_id") val experienceId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("booking_date") val bookingDate: String,
    @SerialName("guest_count") val guestCount: Int,
    @SerialName("total_price") val totalPrice: Double,
    val status: String,
    @SerialName("checkin_code") val checkinCode: String = "",
    @SerialName("checked_in_at") val checkedInAt: String? = null,
    @SerialName("payment_id") val paymentId: String = "",
    @SerialName("payment_status") val paymentStatus: String = "paid",
    @SerialName("payment_provider") val paymentProvider: String = "razorpay_test",
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class BookingExperienceSummary(
    val id: String,
    val title: String,
    val location: String,
    @SerialName("image_url") val imageUrl: String,
    @SerialName("price_per_person") val pricePerPerson: Double,
    @SerialName("host_name") val hostName: String,
    @SerialName("host_id") val hostId: String? = null
)

@Serializable
data class BookingWithExperience(
    val id: String,
    @SerialName("experience_id") val experienceId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("booking_date") val bookingDate: String,
    @SerialName("guest_count") val guestCount: Int,
    @SerialName("total_price") val totalPrice: Double,
    val status: String,
    @SerialName("checkin_code") val checkinCode: String = "",
    @SerialName("checked_in_at") val checkedInAt: String? = null,
    @SerialName("payment_id") val paymentId: String = "",
    @SerialName("payment_status") val paymentStatus: String = "paid",
    @SerialName("payment_provider") val paymentProvider: String = "razorpay_test",
    @SerialName("created_at") val createdAt: String? = null,
    val experience: BookingExperienceSummary? = null
)

@Serializable
data class HostFollowRow(
    @SerialName("follower_id") val followerId: String,
    @SerialName("host_id") val hostId: String,
    @SerialName("created_at") val createdAt: String? = null
)

data class FollowedHostSummary(
    val id: String,
    val name: String,
    val experienceCount: Int,
    val category: String
)

@Serializable
data class ChatMessage(
    val id: String,
    @SerialName("experience_id") val experienceId: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("receiver_id") val receiverId: String,
    @SerialName("sender_name") val senderName: String,
    val content: String,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class NewMessageInsert(
    @SerialName("experience_id") val experienceId: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("receiver_id") val receiverId: String,
    @SerialName("sender_name") val senderName: String,
    val content: String
)

data class ChatThreadSummary(
    val experienceId: String,
    val experienceTitle: String,
    val peerId: String,
    val peerName: String,
    val lastMessage: String,
    val lastCreatedAt: String?
)

/** Category filters matching website ExperiencesExplorer. */
val EXPERIENCE_CATEGORIES = listOf(
    "All",
    "Trekking",
    "Camping",
    "Food",
    "Photography",
    "Workshops",
    "Cycling",
    "Nature"
)

/** Preset curated Unsplash image options matching the website's /host form. */
val PRESET_HOST_IMAGES = listOf(
    "Mountain Trek" to "https://images.unsplash.com/photo-1551632811-561732d1e306?auto=format&fit=crop&w=1200&q=80",
    "Forest Camp" to "https://images.unsplash.com/photo-1504280390367-361c6d9f38f4?auto=format&fit=crop&w=1200&q=80",
    "Culinary Trail" to "https://images.unsplash.com/photo-1504674900247-0877df9cc836?auto=format&fit=crop&w=1200&q=80",
    "Pottery Craft" to "https://images.unsplash.com/photo-1565193566173-7a0ee3dbe261?auto=format&fit=crop&w=1200&q=80"
)
