package com.churchfinances.offline.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.churchfinances.offline.data.local.dao.ChurchProfileDao
import com.churchfinances.offline.data.local.dao.GiverDao
import com.churchfinances.offline.data.local.dao.GivingDao
import com.churchfinances.offline.data.local.dao.ServiceDao
import com.churchfinances.offline.data.local.dao.SettingsDao
import com.churchfinances.offline.data.local.entity.ChurchProfileEntity
import com.churchfinances.offline.data.local.entity.GiverEntity
import com.churchfinances.offline.data.local.entity.GivingEntity
import com.churchfinances.offline.data.local.entity.ServiceEntity
import com.churchfinances.offline.data.local.entity.SettingsEntity

@Database(
    entities = [
        ChurchProfileEntity::class,
        ServiceEntity::class,
        GiverEntity::class,
        GivingEntity::class,
        SettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun churchProfileDao(): ChurchProfileDao
    abstract fun serviceDao(): ServiceDao
    abstract fun giverDao(): GiverDao
    abstract fun givingDao(): GivingDao
    abstract fun settingsDao(): SettingsDao
}
