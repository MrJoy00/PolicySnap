package com.policysnap.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class RecordConverters {
    @TypeConverter
    fun fromSyncStatus(status: SyncStatus): String = status.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = runCatching {
        SyncStatus.valueOf(value)
    }.getOrDefault(SyncStatus.PENDING)

    @TypeConverter
    fun fromPaymentStatus(status: PaymentStatus): String = status.name

    @TypeConverter
    fun toPaymentStatus(value: String): PaymentStatus = runCatching {
        PaymentStatus.valueOf(value)
    }.getOrDefault(PaymentStatus.PAID)
}

@Database(
    entities = [PolicyRecord::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(RecordConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun policyDao(): PolicyDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "policysnap.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
