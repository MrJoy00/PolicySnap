package com.policysnap.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SyncStatus {
    SYNCED,
    PENDING,
    FAILED
}

enum class PaymentStatus(val label: String) {
    PAID("Paid"),
    DUE("Due"),
    PENDING("Pending")
}

@Entity(tableName = "policy_records")
data class PolicyRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val customerName: String,
    val policyNumber: String,
    val premiumAmount: Double,
    val dueDate: String = "",
    val insurerOrPlan: String = "",
    val phoneNumber: String = "",
    val paymentStatus: PaymentStatus = PaymentStatus.PAID,
    val notes: String = "",
    val imagePath: String? = null,
    val rawExtractedText: String = "",
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val syncError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val syncedAt: Long? = null
)
