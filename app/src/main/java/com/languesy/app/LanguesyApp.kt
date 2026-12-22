package com.languesy.app

import android.app.Application
import com.languesy.app.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LanguesyApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            AppDatabase.getInstance(this@LanguesyApp).ensureSeeded(this@LanguesyApp)
        }
    }
}
