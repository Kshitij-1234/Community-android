package com.community.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [OfflineTicketEntity::class],
    version = 1,
    exportSchema = false
)
abstract class CommunityDatabase : RoomDatabase() {
    abstract fun offlineTicketDao(): OfflineTicketDao

    companion object {
        @Volatile
        private var instance: CommunityDatabase? = null

        fun getInstance(context: Context): CommunityDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CommunityDatabase::class.java,
                    "community_offline.db"
                ).build().also { instance = it }
            }
        }
    }
}
