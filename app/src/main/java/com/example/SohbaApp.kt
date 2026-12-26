package com.example

import android.app.Application
import com.example.data.local.SohbaDatabase
import com.example.data.local.UserPreferences
import com.example.data.repository.SohbaRepository
import com.example.notifications.ReminderNotifier
import com.example.util.AudioHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SohbaApp : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database by lazy { SohbaDatabase.getInstance(this) }
    val preferences by lazy { UserPreferences(this) }
    val repository by lazy { SohbaRepository(database.dao(), preferences) }
    val audioHelper by lazy { AudioHelper(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderNotifier.ensureChannels(this)
        applicationScope.launch {
            repository.ensureSeeded()
        }
    }
}
