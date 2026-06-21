package com.churchfinances.offline.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.churchfinances.offline.data.local.entity.ChurchProfileEntity
import com.churchfinances.offline.data.local.entity.GiverEntity
import com.churchfinances.offline.data.local.entity.GivingEntity
import com.churchfinances.offline.data.local.entity.ServiceEntity
import com.churchfinances.offline.data.local.entity.SettingsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChurchProfileDao {
    @Query("SELECT * FROM church_profile ORDER BY id LIMIT 1")
    fun observeProfile(): Flow<ChurchProfileEntity?>

    @Query("SELECT * FROM church_profile ORDER BY id LIMIT 1")
    suspend fun getProfile(): ChurchProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ChurchProfileEntity): Long

    @Update
    suspend fun update(entity: ChurchProfileEntity)
}

@Dao
interface ServiceDao {
    @Query("SELECT * FROM service WHERE churchProfileId = :churchId ORDER BY serviceDate DESC")
    fun observeByChurch(churchId: Long): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM service WHERE churchProfileId = :churchId ORDER BY serviceDate DESC")
    suspend fun listByChurch(churchId: Long): List<ServiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ServiceEntity): Long

    @Update
    suspend fun update(entity: ServiceEntity)

    @Delete
    suspend fun delete(entity: ServiceEntity)
}

@Dao
interface GiverDao {
    @Query("SELECT * FROM giver WHERE churchProfileId = :churchId ORDER BY name ASC")
    fun observeByChurch(churchId: Long): Flow<List<GiverEntity>>

    @Query("SELECT * FROM giver WHERE churchProfileId = :churchId ORDER BY name ASC")
    suspend fun listByChurch(churchId: Long): List<GiverEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: GiverEntity): Long

    @Update
    suspend fun update(entity: GiverEntity)

    @Delete
    suspend fun delete(entity: GiverEntity)
}

@Dao
interface GivingDao {
    @Query("SELECT * FROM giving WHERE churchProfileId = :churchId ORDER BY givingDate DESC, id DESC")
    fun observeByChurch(churchId: Long): Flow<List<GivingEntity>>

    @Query("SELECT * FROM giving WHERE churchProfileId = :churchId ORDER BY givingDate DESC, id DESC")
    suspend fun listByChurch(churchId: Long): List<GivingEntity>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM giving WHERE churchProfileId = :churchId")
    fun observeTotalByChurch(churchId: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM giving WHERE churchProfileId = :churchId AND givingDate >= :fromTs AND givingDate < :toTs")
    suspend fun totalInRange(churchId: Long, fromTs: Long, toTs: Long): Double

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: GivingEntity): Long

    @Update
    suspend fun update(entity: GivingEntity)

    @Delete
    suspend fun delete(entity: GivingEntity)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM app_settings WHERE churchProfileId = :churchId LIMIT 1")
    fun observeByChurch(churchId: Long): Flow<SettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE churchProfileId = :churchId LIMIT 1")
    suspend fun getByChurch(churchId: Long): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SettingsEntity): Long
}
