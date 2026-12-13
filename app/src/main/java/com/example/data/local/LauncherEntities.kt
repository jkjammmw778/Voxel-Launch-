package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "instances")
data class InstanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val minecraftVersion: String,
    val loader: String, // VANILLA, FABRIC, FORGE, NEOFORGE, QUILT
    val loaderVersion: String = "",
    val allocatedRamMb: Int = 2048,
    val jvmArgs: String = "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20",
    val renderer: String = "GL4ES",
    val resolutionWidth: Int = 1280,
    val resolutionHeight: Int = 720,
    val javaMajorVersion: Int = 21,
    val manifestVerified: Boolean = false,
    val clientSha1: String = "",
    val clientSizeBytes: Long = 0L,
    val librariesCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val username: String,
    val uuid: String,
    val accountType: String = "OFFLINE", // OFFLINE or MICROSOFT
    val lastUsedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "installed_mods")
data class InstalledModEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val instanceId: Long,
    val projectId: String,
    val title: String,
    val projectType: String, // mod, shader, resourcepack, modpack
    val versionNumber: String,
    val filename: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val sha1: String,
    val iconUrl: String? = null,
    val enabled: Boolean = true,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_servers")
data class SavedServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val host: String,
    val port: Int = 25565,
    val lastOnline: Boolean? = null,
    val lastLatencyMs: Long = -1L,
    val lastMotd: String = "",
    val lastPlayersOnline: Int = 0,
    val lastPlayersMax: Int = 0,
    val lastVersionName: String = "",
    val lastCheckedAt: Long = 0L
)

@Entity(tableName = "cached_versions")
data class CachedVersionEntity(
    @PrimaryKey val id: String,
    val type: String,
    val url: String,
    val releaseTime: String,
    val sha1: String,
    val sortOrder: Int
)
