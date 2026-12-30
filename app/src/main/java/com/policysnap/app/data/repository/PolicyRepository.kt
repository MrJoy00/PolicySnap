package com.policysnap.app.data.repository

import android.content.Context
import android.net.Uri
import com.policysnap.app.data.local.PolicyDao
import com.policysnap.app.data.local.PolicyRecord
import com.policysnap.app.data.local.SyncStatus
import com.policysnap.app.data.prefs.AppSettings
import com.policysnap.app.data.prefs.SettingsRepository
import com.policysnap.app.data.remote.SheetsSyncClient
import com.policysnap.app.data.remote.SyncResult
import com.policysnap.app.domain.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class SaveOutcome(
    val record: PolicyRecord,
    val syncResult: SyncResult?
)

data class BatchSyncOutcome(
    val syncedCount: Int,
    val failedCount: Int,
    val lastError: String?
)

class PolicyRepository(
    private val context: Context,
    private val dao: PolicyDao,
    val settingsRepository: SettingsRepository,
    private val sheetsClient: SheetsSyncClient
) {
    val recordsFlow: Flow<List<PolicyRecord>> = dao.observeAll()
    val settingsFlow: Flow<AppSettings> = settingsRepository.settingsFlow

    suspend fun findDuplicatePolicy(policyNumber: String, excludeId: Long = 0L): PolicyRecord? {
        if (policyNumber.isBlank()) return null
        val match = dao.findByPolicyNumber(policyNumber) ?: return null
        return if (match.id == excludeId) null else match
    }

    suspend fun copyImageToInternalStorage(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "receipts").apply { mkdirs() }
            val dest = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return@runCatching null
            dest.absolutePath
        }.getOrNull()
    }

    suspend fun saveAndMaybeSync(record: PolicyRecord): SaveOutcome {
        val settings = settingsRepository.getSettings()
        val insertedId = if (record.id == 0L) {
            dao.insert(record.copy(syncStatus = SyncStatus.PENDING, syncError = null))
        } else {
            dao.update(record)
            record.id
        }
        val saved = record.copy(id = insertedId)

        if (!settings.isSheetConfigured || !settings.autoSyncOnSave) {
            return SaveOutcome(saved, null)
        }

        val result = syncRecord(saved, settings)
        val refreshed = dao.getById(saved.id) ?: saved
        return SaveOutcome(refreshed, result)
    }

    suspend fun syncRecord(record: PolicyRecord, settingsOverride: AppSettings? = null): SyncResult {
        val settings = settingsOverride ?: settingsRepository.getSettings()
        if (!settings.isSheetConfigured) {
            val error = "Google Sheets URL not configured yet."
            dao.update(record.copy(syncStatus = SyncStatus.PENDING, syncError = error))
            return SyncResult.Error(error)
        }

        return when (val res = sheetsClient.uploadRecord(settings.sheetsWebhookUrl, settings.sheetTabName, record)) {
            is SyncResult.Success -> {
                val now = System.currentTimeMillis()
                dao.update(
                    record.copy(
                        syncStatus = SyncStatus.SYNCED,
                        syncError = null,
                        syncedAt = now
                    )
                )
                settingsRepository.updateLastSyncedAt(now)
                res
            }
            is SyncResult.Error -> {
                dao.update(
                    record.copy(
                        syncStatus = SyncStatus.FAILED,
                        syncError = res.message
                    )
                )
                res
            }
        }
    }

    suspend fun syncAllPending(): BatchSyncOutcome {
        val settings = settingsRepository.getSettings()
        if (!settings.isSheetConfigured) {
            return BatchSyncOutcome(0, 0, "Link your Google Sheet first in the Sheets tab.")
        }
        val unsynced = dao.getUnsynced()
        var synced = 0
        var failed = 0
        var lastError: String? = null
        for (record in unsynced) {
            when (val res = syncRecord(record, settings)) {
                is SyncResult.Success -> synced++
                is SyncResult.Error -> {
                    failed++
                    lastError = res.message
                }
            }
        }
        return BatchSyncOutcome(synced, failed, lastError)
    }

    suspend fun updateRecord(record: PolicyRecord) {
        dao.update(record)
    }

    suspend fun deleteRecord(record: PolicyRecord) {
        dao.delete(record)
        withContext(Dispatchers.IO) {
            record.imagePath?.let { path ->
                runCatching { File(path).delete() }
            }
        }
    }

    suspend fun testSheetsConnection(url: String, tabName: String): SyncResult {
        return sheetsClient.testConnection(url, tabName)
    }

    suspend fun saveSheetsConfig(url: String, tabName: String, autoSync: Boolean) {
        settingsRepository.saveSheetsConfig(url, tabName, autoSync)
    }

    suspend fun exportCsvFile(records: List<PolicyRecord>): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "policysnap_export_${System.currentTimeMillis()}.csv")
        val sb = StringBuilder()
        sb.appendLine("Timestamp,Customer Name,Policy Number,Premium Amount (INR),Due / Receipt Date,Insurer / Plan,Phone Number,Status,Sync Status,Notes")
        records.forEach { r ->
            val cols = listOf(
                Formatters.formatDateTime(r.createdAt),
                r.customerName,
                r.policyNumber,
                r.premiumAmount.toString(),
                r.dueDate,
                r.insurerOrPlan,
                r.phoneNumber,
                r.paymentStatus.label,
                r.syncStatus.name,
                r.notes
            ).joinToString(",") { Formatters.escapeCsv(it) }
            sb.appendLine(cols)
        }
        file.writeText(sb.toString())
        file
    }
}
