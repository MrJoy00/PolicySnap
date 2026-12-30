package com.policysnap.app

import android.app.Application
import com.policysnap.app.data.local.AppDatabase
import com.policysnap.app.data.prefs.SettingsRepository
import com.policysnap.app.data.remote.SheetsSyncClient
import com.policysnap.app.data.repository.PolicyRepository
import com.policysnap.app.ocr.MlKitTextExtractor

class PolicySnapApp : Application() {
    val database by lazy { AppDatabase.getInstance(this) }
    val settingsRepository by lazy { SettingsRepository(this) }
    val sheetsSyncClient by lazy { SheetsSyncClient() }
    val repository by lazy {
        PolicyRepository(
            context = this,
            dao = database.policyDao(),
            settingsRepository = settingsRepository,
            sheetsClient = sheetsSyncClient
        )
    }
    val textExtractor by lazy { MlKitTextExtractor(this) }
}
