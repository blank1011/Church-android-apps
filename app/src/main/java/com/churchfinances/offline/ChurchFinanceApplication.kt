package com.churchfinances.offline

import android.app.Application
import androidx.room.Room
import com.churchfinances.offline.data.local.AppDatabase
import com.churchfinances.offline.data.repository.OfflineFinanceRepository

class ChurchFinanceApplication : Application() {
    val appContainer: AppContainer by lazy {
        AppContainer(this)
    }
}

class AppContainer(application: Application) {
    private val database: AppDatabase = Room.databaseBuilder(
        application,
        AppDatabase::class.java,
        "church_finances.db"
    ).fallbackToDestructiveMigration().build()

    val repository: OfflineFinanceRepository = OfflineFinanceRepository(database)
}
