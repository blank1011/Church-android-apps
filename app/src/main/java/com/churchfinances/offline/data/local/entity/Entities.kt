package com.churchfinances.offline.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "church_profile")
data class ChurchProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val currency: String,
    val address: String,
    val contact: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "service",
    foreignKeys = [
        ForeignKey(
            entity = ChurchProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["churchProfileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("churchProfileId")]
)
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val churchProfileId: Long,
    val serviceDate: Long,
    val serviceName: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "giver",
    foreignKeys = [
        ForeignKey(
            entity = ChurchProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["churchProfileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("churchProfileId")]
)
data class GiverEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val churchProfileId: Long,
    val name: String,
    val contact: String,
    val isActive: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "giving",
    foreignKeys = [
        ForeignKey(
            entity = ChurchProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["churchProfileId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ServiceEntity::class,
            parentColumns = ["id"],
            childColumns = ["serviceId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = GiverEntity::class,
            parentColumns = ["id"],
            childColumns = ["giverId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("churchProfileId"), Index("serviceId"), Index("giverId")]
)
data class GivingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val churchProfileId: Long,
    val serviceId: Long?,
    val giverId: Long?,
    val amount: Double,
    val category: String,
    val notes: String,
    val givingDate: Long,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "app_settings",
    foreignKeys = [
        ForeignKey(
            entity = ChurchProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["churchProfileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("churchProfileId")]
)
data class SettingsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val churchProfileId: Long,
    val allocationConfigJson: String,
    val hapticsEnabled: Boolean,
    val dateFormat: String,
    val updatedAt: Long
)
