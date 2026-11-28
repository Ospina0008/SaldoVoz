package com.voicefinance.app

import android.app.Application
import com.voicefinance.app.data.local.AppDatabase
import com.voicefinance.app.data.remote.GeminiFinanceExtractor

class VoiceFinanceApplication : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val geminiExtractor: GeminiFinanceExtractor by lazy {
        GeminiFinanceExtractor()
    }
}
