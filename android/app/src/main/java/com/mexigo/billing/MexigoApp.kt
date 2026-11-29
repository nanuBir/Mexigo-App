package com.mexigo.billing

import android.app.Application
import com.mexigo.billing.core.data.local.MexigoDatabase

class MexigoApp : Application() {
    val database by lazy { MexigoDatabase.getDatabase(this) }

    override fun onCreate() {
        super.onCreate()
    }
}
