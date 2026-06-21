package com.churchfinances.offline.data.repository

import com.churchfinances.offline.data.local.AppDatabase
import com.churchfinances.offline.data.local.entity.ChurchProfileEntity
import com.churchfinances.offline.data.local.entity.GiverEntity
import com.churchfinances.offline.data.local.entity.GivingEntity
import com.churchfinances.offline.data.local.entity.ServiceEntity
import com.churchfinances.offline.data.local.entity.SettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class OfflineFinanceRepository(
    private val database: AppDatabase
) {
    fun observeChurchProfile(): Flow<ChurchProfileEntity?> = database.churchProfileDao().observeProfile()

    suspend fun getChurchProfile(): ChurchProfileEntity? = database.churchProfileDao().getProfile()

    suspend fun createOrUpdateChurchProfile(
        id: Long? = null,
        name: String,
        currency: String,
        address: String,
        contact: String
    ): Long {
        val now = System.currentTimeMillis()
        val currentProfile = getChurchProfile()
        val targetId = id ?: currentProfile?.id
        val existing = currentProfile?.takeIf { targetId != null && it.id == targetId }
        val entity = ChurchProfileEntity(
            id = targetId ?: 0,
            name = name,
            currency = currency,
            address = address,
            contact = contact,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )

        if (existing != null) {
            database.churchProfileDao().update(entity.copy(id = existing.id))
            return existing.id
        }

        return database.churchProfileDao().upsert(entity)
    }

    fun observeServices(churchId: Long): Flow<List<ServiceEntity>> = database.serviceDao().observeByChurch(churchId)

    suspend fun listServices(churchId: Long): List<ServiceEntity> = database.serviceDao().listByChurch(churchId)

    suspend fun addService(churchId: Long, serviceDate: Long, serviceName: String, notes: String): Long {
        val now = System.currentTimeMillis()
        return database.serviceDao().insert(
            ServiceEntity(
                churchProfileId = churchId,
                serviceDate = serviceDate,
                serviceName = serviceName,
                notes = notes,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateService(entity: ServiceEntity) {
        database.serviceDao().update(entity.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteService(entity: ServiceEntity) {
        database.serviceDao().delete(entity)
    }

    suspend fun resolveOrCreateServiceId(churchId: Long, serviceName: String): Long {
        val cleaned = serviceName.trim()
        val existing = listServices(churchId).firstOrNull { it.serviceName.equals(cleaned, ignoreCase = true) }
        if (existing != null) {
            return existing.id
        }

        val now = System.currentTimeMillis()
        return database.serviceDao().insert(
            ServiceEntity(
                churchProfileId = churchId,
                serviceDate = now,
                serviceName = cleaned,
                notes = "",
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun observeGivers(churchId: Long): Flow<List<GiverEntity>> = database.giverDao().observeByChurch(churchId)

    suspend fun listGivers(churchId: Long): List<GiverEntity> = database.giverDao().listByChurch(churchId)

    suspend fun addGiver(churchId: Long, name: String, contact: String) {
        val now = System.currentTimeMillis()
        database.giverDao().insert(
            GiverEntity(
                churchProfileId = churchId,
                name = name,
                contact = contact,
                isActive = true,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateGiver(entity: GiverEntity) {
        database.giverDao().update(entity.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteGiver(entity: GiverEntity) {
        database.giverDao().delete(entity)
    }

    suspend fun resolveOrCreateGiverId(churchId: Long, giverName: String): Long {
        val cleaned = giverName.trim()
        val existing = listGivers(churchId).firstOrNull { it.name.equals(cleaned, ignoreCase = true) }
        if (existing != null) {
            return existing.id
        }

        val now = System.currentTimeMillis()
        return database.giverDao().insert(
            GiverEntity(
                churchProfileId = churchId,
                name = cleaned,
                contact = "",
                isActive = true,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    fun observeGiving(churchId: Long): Flow<List<GivingEntity>> = database.givingDao().observeByChurch(churchId)

    suspend fun listGiving(churchId: Long): List<GivingEntity> = database.givingDao().listByChurch(churchId)

    fun observeTotalGiving(churchId: Long): Flow<Double> = database.givingDao().observeTotalByChurch(churchId)

    suspend fun totalGivingInRange(churchId: Long, fromTs: Long, toTs: Long): Double {
        return database.givingDao().totalInRange(churchId, fromTs, toTs)
    }

    suspend fun addGiving(
        churchId: Long,
        amount: Double,
        category: String,
        notes: String,
        givingDate: Long,
        serviceId: Long?,
        giverId: Long?
    ) {
        val now = System.currentTimeMillis()
        database.givingDao().insert(
            GivingEntity(
                churchProfileId = churchId,
                serviceId = serviceId,
                giverId = giverId,
                amount = amount,
                category = category,
                notes = notes,
                givingDate = givingDate,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun updateGiving(entity: GivingEntity) {
        database.givingDao().update(entity.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteGiving(entity: GivingEntity) {
        database.givingDao().delete(entity)
    }

    fun observeSettings(churchId: Long): Flow<SettingsEntity?> = database.settingsDao().observeByChurch(churchId)

    suspend fun getSettings(churchId: Long): SettingsEntity? = database.settingsDao().getByChurch(churchId)

    suspend fun upsertSettings(churchId: Long, allocationJson: String, hapticsEnabled: Boolean, dateFormat: String) {
        val existing = database.settingsDao().getByChurch(churchId)
        database.settingsDao().upsert(
            SettingsEntity(
                id = existing?.id ?: 0,
                churchProfileId = churchId,
                allocationConfigJson = allocationJson,
                hapticsEnabled = hapticsEnabled,
                dateFormat = dateFormat,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearAllData() {
        database.clearAllTables()
    }

    suspend fun exportPayload(): BackupPayload {
        val profile = getChurchProfile()
        val churchId = profile?.id ?: -1L
        val settings = if (churchId > 0) getSettings(churchId) else null
        val givers = if (churchId > 0) listGivers(churchId) else emptyList()
        val services = if (churchId > 0) listServices(churchId) else emptyList()
        val giving = if (churchId > 0) listGiving(churchId) else emptyList()
        return BackupPayload(profile, settings, givers, services, giving)
    }

    suspend fun importPayload(payload: BackupPayload) {
        clearAllData()
        val profile = payload.profile ?: return
        val newChurchId = database.churchProfileDao().upsert(profile.copy(id = 0))

        payload.settings?.let {
            database.settingsDao().upsert(
                it.copy(
                    id = 0,
                    churchProfileId = newChurchId,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

        val giverIdMap = mutableMapOf<Long, Long>()
        payload.givers.forEach { old ->
            val newId = database.giverDao().insert(old.copy(id = 0, churchProfileId = newChurchId))
            giverIdMap[old.id] = newId
        }

        val serviceIdMap = mutableMapOf<Long, Long>()
        payload.services.forEach { old ->
            val newId = database.serviceDao().insert(old.copy(id = 0, churchProfileId = newChurchId))
            serviceIdMap[old.id] = newId
        }

        payload.giving.forEach { old ->
            database.givingDao().insert(
                old.copy(
                    id = 0,
                    churchProfileId = newChurchId,
                    giverId = old.giverId?.let { giverIdMap[it] },
                    serviceId = old.serviceId?.let { serviceIdMap[it] }
                )
            )
        }
    }

    suspend fun integrityReport(): IntegrityReport {
        val profile = getChurchProfile() ?: return IntegrityReport(
            invalidAmountCount = 0,
            orphanGiverLinks = 0,
            orphanServiceLinks = 0,
            totalGivingRows = 0
        )

        val givers = listGivers(profile.id).map { it.id }.toSet()
        val services = listServices(profile.id).map { it.id }.toSet()
        val giving = listGiving(profile.id)

        val invalidAmount = giving.count { it.amount <= 0.0 }
        val orphanGiver = giving.count { it.giverId != null && !givers.contains(it.giverId) }
        val orphanService = giving.count { it.serviceId != null && !services.contains(it.serviceId) }

        return IntegrityReport(
            invalidAmountCount = invalidAmount,
            orphanGiverLinks = orphanGiver,
            orphanServiceLinks = orphanService,
            totalGivingRows = giving.size
        )
    }
}

data class BackupPayload(
    val profile: ChurchProfileEntity?,
    val settings: SettingsEntity?,
    val givers: List<GiverEntity>,
    val services: List<ServiceEntity>,
    val giving: List<GivingEntity>
)

data class IntegrityReport(
    val invalidAmountCount: Int,
    val orphanGiverLinks: Int,
    val orphanServiceLinks: Int,
    val totalGivingRows: Int
)
