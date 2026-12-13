package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class ModLoader(val displayName: String, val slug: String) {
    VANILLA("Vanilla", "vanilla"),
    FABRIC("Fabric", "fabric"),
    FORGE("Forge", "forge"),
    NEOFORGE("NeoForge", "neoforge"),
    QUILT("Quilt", "quilt");

    companion object {
        fun fromSlug(slug: String): ModLoader =
            entries.firstOrNull { it.slug.equals(slug, ignoreCase = true) } ?: VANILLA
    }
}

enum class GraphicsRenderer(val displayName: String, val glString: String) {
    GL4ES("GL4ES (OpenGL 2.1)", "libgl4es_114.so"),
    ANGLE("ANGLE (Vulkan/GLES)", "libGLESv2_angle.so"),
    ZINK("Zink (Mesa Vulkan)", "libOSMesa.so");

    companion object {
        fun fromName(name: String): GraphicsRenderer =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: GL4ES
    }
}

enum class ModProjectType(val label: String, val facetValue: String, val folderName: String) {
    MOD("Mods", "mod", "mods"),
    MODPACK("Modpacks", "modpack", "modpacks"),
    RESOURCEPACK("Resource Packs", "resourcepack", "resourcepacks"),
    SHADER("Shaders", "shader", "shaderpacks")
}

// Mojang Piston Meta API v2
@JsonClass(generateAdapter = true)
data class VersionManifestResponse(
    val latest: LatestVersions,
    val versions: List<VersionEntry>
)

@JsonClass(generateAdapter = true)
data class LatestVersions(
    val release: String,
    val snapshot: String
)

@JsonClass(generateAdapter = true)
data class VersionEntry(
    val id: String,
    val type: String, // "release", "snapshot", "old_beta", "old_alpha"
    val url: String,
    val time: String,
    val releaseTime: String,
    val sha1: String = "",
    val complianceLevel: Int = 0
)

@JsonClass(generateAdapter = true)
data class VersionDetailsResponse(
    val id: String,
    val type: String = "release",
    val mainClass: String = "net.minecraft.client.main.Main",
    val assets: String = "",
    val complianceLevel: Int = 0,
    val javaVersion: JavaVersionInfo? = null,
    val downloads: VersionDownloads? = null,
    val assetIndex: AssetIndexInfo? = null,
    val libraries: List<LibraryEntry> = emptyList(),
    val releaseTime: String = ""
)

@JsonClass(generateAdapter = true)
data class JavaVersionInfo(
    val component: String = "java-runtime-delta",
    val majorVersion: Int = 21
)

@JsonClass(generateAdapter = true)
data class VersionDownloads(
    val client: DownloadArtifact? = null,
    val server: DownloadArtifact? = null
)

@JsonClass(generateAdapter = true)
data class DownloadArtifact(
    val sha1: String = "",
    val size: Long = 0L,
    val url: String = ""
)

@JsonClass(generateAdapter = true)
data class AssetIndexInfo(
    val id: String = "",
    val sha1: String = "",
    val size: Long = 0L,
    val totalSize: Long = 0L,
    val url: String = ""
)

@JsonClass(generateAdapter = true)
data class LibraryEntry(
    val name: String = ""
)

// Modrinth API v2
@JsonClass(generateAdapter = true)
data class ModrinthSearchResponse(
    val hits: List<ModrinthProjectHit> = emptyList(),
    val offset: Int = 0,
    val limit: Int = 20,
    @Json(name = "total_hits") val totalHits: Int = 0
)

@JsonClass(generateAdapter = true)
data class ModrinthProjectHit(
    @Json(name = "project_id") val projectId: String,
    @Json(name = "project_type") val projectType: String = "mod",
    val slug: String = "",
    val title: String,
    val description: String = "",
    val categories: List<String> = emptyList(),
    val downloads: Long = 0L,
    val follows: Int = 0,
    @Json(name = "icon_url") val iconUrl: String? = null,
    val author: String = "",
    val versions: List<String> = emptyList(),
    @Json(name = "latest_version") val latestVersion: String? = null,
    val license: String? = null
)

@JsonClass(generateAdapter = true)
data class ModrinthVersion(
    val id: String,
    @Json(name = "project_id") val projectId: String,
    val name: String = "",
    @Json(name = "version_number") val versionNumber: String = "",
    @Json(name = "game_versions") val gameVersions: List<String> = emptyList(),
    val loaders: List<String> = emptyList(),
    val files: List<ModrinthFile> = emptyList(),
    @Json(name = "date_published") val datePublished: String = ""
)

@JsonClass(generateAdapter = true)
data class ModrinthFile(
    val url: String,
    val filename: String,
    val primary: Boolean = true,
    val size: Long = 0L,
    val hashes: Map<String, String> = emptyMap()
)

// Server List Ping Result
data class ServerPingResult(
    val isOnline: Boolean,
    val latencyMs: Long = -1L,
    val motd: String = "",
    val onlinePlayers: Int = 0,
    val maxPlayers: Int = 0,
    val versionName: String = "",
    val protocolVersion: Int = 0,
    val errorMessage: String? = null
)

// Hardware & Pre-Flight Diagnostics
data class DeviceHardwareInfo(
    val totalRamMb: Int,
    val availableRamMb: Int,
    val recommendedMaxRamMb: Int,
    val abiList: List<String>,
    val cpuCores: Int,
    val deviceModel: String,
    val androidVersion: String,
    val isLowMemoryTablet: Boolean = false,
    val isSamsungT220: Boolean = false,
    val recommendedJvmArgs: String = "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=15 -XX:G1ReservePercent=15 -XX:MaxGCPauseMillis=50"
)

data class PreflightCheckItem(
    val title: String,
    val detail: String,
    val status: CheckStatus
)

enum class CheckStatus {
    PENDING,
    RUNNING,
    PASSED,
    WARNING,
    FAILED
}
