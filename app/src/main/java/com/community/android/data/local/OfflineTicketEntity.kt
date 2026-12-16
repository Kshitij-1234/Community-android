package com.community.android.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.community.android.data.BookingExperienceSummary
import com.community.android.data.BookingWithExperience

@Entity(tableName = "offline_tickets")
data class OfflineTicketEntity(
    @PrimaryKey val bookingId: String,
    val userId: String,
    val experienceId: String,
    val experienceTitle: String,
    val location: String,
    val imageUrl: String,
    val pricePerPerson: Double,
    val hostName: String,
    val hostId: String?,
    val bookingDate: String,
    val guestCount: Int,
    val totalPrice: Double,
    val status: String,
    val checkinCode: String,
    val syncedAtMillis: Long
)

fun BookingWithExperience.toOfflineEntity(syncedAtMillis: Long): OfflineTicketEntity {
    return OfflineTicketEntity(
        bookingId = id,
        userId = userId,
        experienceId = experienceId,
        experienceTitle = experience?.title ?: "Experience",
        location = experience?.location.orEmpty(),
        imageUrl = experience?.imageUrl.orEmpty(),
        pricePerPerson = experience?.pricePerPerson ?: 0.0,
        hostName = experience?.hostName.orEmpty(),
        hostId = experience?.hostId,
        bookingDate = bookingDate,
        guestCount = guestCount,
        totalPrice = totalPrice,
        status = status,
        checkinCode = checkinCode,
        syncedAtMillis = syncedAtMillis
    )
}

fun OfflineTicketEntity.toBookingWithExperience(): BookingWithExperience {
    return BookingWithExperience(
        id = bookingId,
        experienceId = experienceId,
        userId = userId,
        bookingDate = bookingDate,
        guestCount = guestCount,
        totalPrice = totalPrice,
        status = status,
        checkinCode = checkinCode,
        experience = BookingExperienceSummary(
            id = experienceId,
            title = experienceTitle,
            location = location,
            imageUrl = imageUrl,
            pricePerPerson = pricePerPerson,
            hostName = hostName,
            hostId = hostId
        )
    )
}
