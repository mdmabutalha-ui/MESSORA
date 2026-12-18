package com.talha.messmanager

import android.app.Application
import com.talha.messmanager.data.AppDatabase
import com.talha.messmanager.data.MessRepository

class MessApplication : Application() {
    val database by lazy { AppDatabase.get(this) }
    val repository by lazy { MessRepository(database) }
}
