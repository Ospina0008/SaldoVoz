package com.voicefinance.app

import android.app.Application
import com.voicefinance.app.data.local.AppDatabase

class VoiceFinanceApplication : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }
}
