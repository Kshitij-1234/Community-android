package com.community.android.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface OfflineTicketDao {
    @Query("SELECT * FROM offline_tickets WHERE userId = :userId ORDER BY bookingDate ASC")
    suspend fun getTicketsForUser(userId: String): List<OfflineTicketEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tickets: List<OfflineTicketEntity>)

    @Query("DELETE FROM offline_tickets WHERE userId = :userId")
    suspend fun deleteForUser(userId: String)
}
