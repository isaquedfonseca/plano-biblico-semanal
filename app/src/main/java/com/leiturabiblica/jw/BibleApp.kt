package com.leiturabiblica.jw

import android.app.Application
import com.leiturabiblica.jw.data.db.AppDatabase
import com.leiturabiblica.jw.data.prefs.UserPreferences
import com.leiturabiblica.jw.data.repository.ReadingRepository
import com.leiturabiblica.jw.notifications.NotificationHelper

class BibleApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val userPreferences: UserPreferences by lazy { UserPreferences(this) }
    val repository: ReadingRepository by lazy {
        ReadingRepository(database.readingDao(), userPreferences)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
    }
}
