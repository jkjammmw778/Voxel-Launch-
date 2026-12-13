package com.example.data.repository

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import com.example.data.local.AccountEntity
import com.example.data.local.CachedVersionEntity
import com.example.data.local.InstalledModEntity
import com.example.data.local.InstanceEntity
import com.example.data.local.LauncherDatabase
import com.example.data.local.SavedServerEntity
import com.example.data.model.CheckStatus
import com.example.data.model.DeviceHardwareInfo
import com.example.data.model.GraphicsRenderer
import com.example.data.model.ModLoader
import com.example.data.model.ModProjectType
import com.example.data.model.ModrinthProjectHit
import com.example.data.model.ModrinthVersion
import com.example.data.model.PreflightCheckItem
import com.example.data.model.ServerPingResult
import com.example.data.model.VersionDetailsResponse
import com.example.data.network.MinecraftServerPinger
import com.example.data.network.ModrinthApiService
import com.example.data.network.MojangApiService
import com.example.data.network.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.UUID

class LauncherRepository(
    private val context: Context,
    private val database: LauncherDatabase,
    private val mojangApi: MojangApiService = NetworkModule.mojangApi,
    private val modrinthApi: ModrinthApiService = NetworkModule.modrinthApi
) {
    private val instanceDao = database.instanceDao()
    private val accountDao = database.accountDao()
    private val installedModDao = database.installedModDao()
    private val savedServerDao = database.savedServerDao()
    private val cachedVersionDao = database.cachedVersionDao()

    val instances: Flow<List<InstanceEntity>> = instanceDao.observeInstances()
    val accounts: Flow<List<AccountEntity>> = accountDao.observeAccounts()
    val allInstalledMods: Flow<List<InstalledModEntity>> = installedModDao.observeAllMods()
    val servers: Flow<List<SavedServerEntity>> = savedServerDao.observeServers()
    val cachedVersions: Flow<List<CachedVersionEntity>> = cachedVersionDao.observeVersions()

    fun observeModsForInstance(instanceId: Long): Flow<List<InstalledModEntity>> =
        installedModDao.observeModsForInstance(instanceId)

    fun getDeviceHardwareInfo(): DeviceHardwareInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).toInt().coerceAtLeast(1024)
        val availMb = (memInfo.availMem / (1024L * 1024L)).toInt().coerceAtLeast(256)
        val isT220 = Build.MODEL.contains("T220", ignoreCase = true) ||
            Build.DEVICE.contains("gta7lite", ignoreCase = true) ||
            Build.HARDWARE.contains("mt8768", ignoreCase = true)
        val isLowRam = totalMb <= 4200 || isT220
        val recMax = if (totalMb <= 3400) {
            1536
        } else {
            (((totalMb * 0.50).toInt() / 256) * 256).coerceIn(1024, 6144)
        }
        val tunedJvm = if (isLowRam) {
            "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=15 -XX:G1ReservePercent=15 -XX:MaxGCPauseMillis=50 -XX:+UseStringDeduplication"
        } else {
            "-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20"
        }
        return DeviceHardwareInfo(
            totalRamMb = totalMb,
            availableRamMb = availMb,
            recommendedMaxRamMb = recMax,
            abiList = Build.SUPPORTED_ABIS.toList(),
            cpuCores = Runtime.getRuntime().availableProcessors(),
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            isLowMemoryTablet = isLowRam,
            isSamsungT220 = isT220,
            recommendedJvmArgs = tunedJvm
        )
    }

    suspend fun applySamsungT220Preset(instance: InstanceEntity): InstanceEntity = withContext(Dispatchers.IO) {
        val hw = getDeviceHardwareInfo()
        val tuned = instance.copy(
            allocatedRamMb = hw.recommendedMaxRamMb.coerceAtMost(1536),
            renderer = GraphicsRenderer.GL4ES.name,
            resolutionWidth = 1024,
            resolutionHeight = 600,
            jvmArgs = hw.recommendedJvmArgs
        )
        instanceDao.updateInstance(tuned)
        tuned
    }

    fun getInstanceDirectory(instanceId: Long): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val dir = File(base, "instances/instance_$instanceId")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun refreshMojangManifest(): Result<Pair<String, String>> = withContext(Dispatchers.IO) {
        runCatching {
            val manifest = mojangApi.getVersionManifest()
            val entities = manifest.versions.mapIndexed { index, entry ->
                CachedVersionEntity(
                    id = entry.id,
                    type = entry.type,
                    url = entry.url,
                    releaseTime = entry.releaseTime,
                    sha1 = entry.sha1,
                    sortOrder = index
                )
            }
            cachedVersionDao.clearAll()
            cachedVersionDao.insertAll(entities)
            manifest.latest.release to manifest.latest.snapshot
        }
    }

    suspend fun verifyInstanceManifest(
        instance: InstanceEntity,
        cachedVersionUrl: String?
    ): Result<VersionDetailsResponse> = withContext(Dispatchers.IO) {
        runCatching {
            val url = cachedVersionUrl ?: run {
                val manifest = mojangApi.getVersionManifest()
                manifest.versions.firstOrNull { it.id == instance.minecraftVersion }?.url
                    ?: error("Version ${instance.minecraftVersion} not found in Mojang manifest")
            }
            val details = mojangApi.getVersionDetails(url)

            // Write verified version JSON into app-scoped instance versions directory
            val instDir = getInstanceDirectory(instance.id)
            val versionDir = File(instDir, "versions/${details.id}")
            if (!versionDir.exists()) versionDir.mkdirs()
            val manifestFile = File(versionDir, "${details.id}.json")
            val jsonAdapter = NetworkModule.moshi.adapter(VersionDetailsResponse::class.java)
            manifestFile.writeText(jsonAdapter.toJson(details))

            val updated = instance.copy(
                javaMajorVersion = details.javaVersion?.majorVersion ?: instance.javaMajorVersion,
                manifestVerified = true,
                clientSha1 = details.downloads?.client?.sha1.orEmpty(),
                clientSizeBytes = details.downloads?.client?.size ?: 0L,
                librariesCount = details.libraries.size
            )
            instanceDao.updateInstance(updated)
            details
        }
    }

    suspend fun createInstance(
        name: String,
        minecraftVersion: String,
        loader: ModLoader,
        allocatedRamMb: Int,
        renderer: GraphicsRenderer
    ): Long = withContext(Dispatchers.IO) {
        val estimatedJava = when {
            minecraftVersion.startsWith("1.21") || minecraftVersion.startsWith("1.20.5") || minecraftVersion.startsWith("1.20.6") -> 21
            minecraftVersion.startsWith("1.18") || minecraftVersion.startsWith("1.19") || minecraftVersion.startsWith("1.20") -> 17
            minecraftVersion.startsWith("1.17") -> 16
            else -> 8
        }
        val entity = InstanceEntity(
            name = name.trim().ifEmpty { "Minecraft $minecraftVersion" },
            minecraftVersion = minecraftVersion,
            loader = loader.name,
            loaderVersion = if (loader == ModLoader.VANILLA) "" else "Latest",
            allocatedRamMb = allocatedRamMb,
            renderer = renderer.name,
            javaMajorVersion = estimatedJava,
            lastPlayedAt = System.currentTimeMillis()
        )
        val id = instanceDao.insertInstance(entity)
        getInstanceDirectory(id)
        id
    }

    suspend fun updateInstance(instance: InstanceEntity) = withContext(Dispatchers.IO) {
        instanceDao.updateInstance(instance)
    }

    suspend fun duplicateInstance(instance: InstanceEntity): Long = withContext(Dispatchers.IO) {
        val copy = instance.copy(
            id = 0,
            name = "${instance.name} (Copy)",
            createdAt = System.currentTimeMillis(),
            lastPlayedAt = System.currentTimeMillis()
        )
        val id = instanceDao.insertInstance(copy)
        getInstanceDirectory(id)
        id
    }

    suspend fun deleteInstance(instanceId: Long) = withContext(Dispatchers.IO) {
        installedModDao.deleteModsForInstance(instanceId)
        instanceDao.deleteInstanceById(instanceId)
        getInstanceDirectory(instanceId).deleteRecursively()
    }

    suspend fun markInstanceLaunched(instance: InstanceEntity) = withContext(Dispatchers.IO) {
        instanceDao.updateInstance(instance.copy(lastPlayedAt = System.currentTimeMillis()))
    }

    suspend fun createOfflineAccount(username: String): Long = withContext(Dispatchers.IO) {
        val clean = username.trim().take(16).ifEmpty { "Player" }
        val uuid = UUID.nameUUIDFromBytes("OfflinePlayer:$clean".toByteArray()).toString()
        accountDao.insertAccount(
            AccountEntity(
                username = clean,
                uuid = uuid,
                accountType = "OFFLINE",
                lastUsedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun touchAccount(account: AccountEntity) = withContext(Dispatchers.IO) {
        accountDao.updateAccount(account.copy(lastUsedAt = System.currentTimeMillis()))
    }

    suspend fun deleteAccount(accountId: Long) = withContext(Dispatchers.IO) {
        accountDao.deleteAccountById(accountId)
    }

    suspend fun searchModrinth(
        query: String,
        projectType: ModProjectType,
        loader: ModLoader?,
        mcVersion: String?
    ): Result<List<ModrinthProjectHit>> = withContext(Dispatchers.IO) {
        runCatching {
            val facetGroups = mutableListOf<String>()
            facetGroups.add("[\"project_type:${projectType.facetValue}\"]")
            if (projectType == ModProjectType.MOD && loader != null && loader != ModLoader.VANILLA) {
                facetGroups.add("[\"categories:${loader.slug}\"]")
            }
            if (!mcVersion.isNullOrBlank() && projectType == ModProjectType.MOD) {
                facetGroups.add("[\"versions:$mcVersion\"]")
            }
            val facetsJson = "[${facetGroups.joinToString(",")}]"
            modrinthApi.searchProjects(
                query = query.trim(),
                facets = facetsJson,
                index = "downloads",
                limit = 25
            ).hits
        }
    }

    suspend fun fetchProjectVersions(
        projectId: String,
        loader: ModLoader?,
        mcVersion: String?
    ): Result<List<ModrinthVersion>> = withContext(Dispatchers.IO) {
        runCatching {
            val loadersParam = if (loader != null && loader != ModLoader.VANILLA) {
                "[\"${loader.slug}\"]"
            } else null
            val versionsParam = if (!mcVersion.isNullOrBlank()) {
                "[\"$mcVersion\"]"
            } else null
            val filtered = modrinthApi.getProjectVersions(
                projectId = projectId,
                loaders = loadersParam,
                gameVersions = versionsParam
            )
            filtered.ifEmpty {
                modrinthApi.getProjectVersions(projectId = projectId)
            }
        }
    }

    suspend fun installModVersionToInstance(
        instanceId: Long,
        hit: ModrinthProjectHit,
        version: ModrinthVersion,
        projectType: ModProjectType
    ): Result<InstalledModEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val fileInfo = version.files.firstOrNull { it.primary }
                ?: version.files.firstOrNull()
                ?: error("No downloadable file found for ${hit.title}")

            val instDir = getInstanceDirectory(instanceId)
            val targetFolder = File(instDir, projectType.folderName)
            if (!targetFolder.exists()) targetFolder.mkdirs()
            val outFile = File(targetFolder, fileInfo.filename)

            val request = Request.Builder().url(fileInfo.url).build()
            NetworkModule.okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Download failed (HTTP ${response.code})")
                }
                val body = response.body ?: error("Empty response body")
                body.byteStream().use { input ->
                    FileOutputStream(outFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }

            val computedSha1 = computeSha1(outFile)
            val expectedSha1 = fileInfo.hashes["sha1"].orEmpty()
            if (expectedSha1.isNotEmpty() && !expectedSha1.equals(computedSha1, ignoreCase = true)) {
                outFile.delete()
                error("SHA-1 checksum mismatch for ${fileInfo.filename}")
            }

            val entity = InstalledModEntity(
                instanceId = instanceId,
                projectId = hit.projectId,
                title = hit.title,
                projectType = projectType.facetValue,
                versionNumber = version.versionNumber,
                filename = fileInfo.filename,
                filePath = outFile.absolutePath,
                fileSizeBytes = outFile.length(),
                sha1 = computedSha1,
                iconUrl = hit.iconUrl,
                enabled = true
            )
            val insertedId = installedModDao.insertMod(entity)
            entity.copy(id = insertedId)
        }
    }

    suspend fun toggleModEnabled(mod: InstalledModEntity) = withContext(Dispatchers.IO) {
        val currentFile = File(mod.filePath)
        val nextEnabled = !mod.enabled
        val newPath = if (currentFile.exists()) {
            val targetFile = if (nextEnabled && currentFile.name.endsWith(".disabled")) {
                File(currentFile.parentFile, currentFile.name.removeSuffix(".disabled"))
            } else if (!nextEnabled && !currentFile.name.endsWith(".disabled")) {
                File(currentFile.parentFile, "${currentFile.name}.disabled")
            } else currentFile
            if (targetFile != currentFile) currentFile.renameTo(targetFile)
            targetFile.absolutePath
        } else mod.filePath

        installedModDao.updateMod(mod.copy(enabled = nextEnabled, filePath = newPath))
    }

    suspend fun uninstallMod(mod: InstalledModEntity) = withContext(Dispatchers.IO) {
        File(mod.filePath).delete()
        installedModDao.deleteModById(mod.id)
    }

    suspend fun addServer(name: String, host: String, port: Int): Long = withContext(Dispatchers.IO) {
        savedServerDao.insertServer(
            SavedServerEntity(
                name = name.trim().ifEmpty { host.trim() },
                host = host.trim(),
                port = port.coerceIn(1, 65535)
            )
        )
    }

    suspend fun deleteServer(serverId: Long) = withContext(Dispatchers.IO) {
        savedServerDao.deleteServerById(serverId)
    }

    suspend fun pingAndSaveServer(server: SavedServerEntity): ServerPingResult {
        val result = MinecraftServerPinger.pingServer(server.host, server.port)
        withContext(Dispatchers.IO) {
            savedServerDao.updateServer(
                server.copy(
                    lastOnline = result.isOnline,
                    lastLatencyMs = result.latencyMs,
                    lastMotd = if (result.isOnline) result.motd else (result.errorMessage ?: "Offline"),
                    lastPlayersOnline = result.onlinePlayers,
                    lastPlayersMax = result.maxPlayers,
                    lastVersionName = result.versionName,
                    lastCheckedAt = System.currentTimeMillis()
                )
            )
        }
        return result
    }

    fun buildJvmLaunchCommand(
        instance: InstanceEntity,
        account: AccountEntity?,
        modsCount: Int
    ): String {
        val instDir = getInstanceDirectory(instance.id).absolutePath
        val renderer = GraphicsRenderer.fromName(instance.renderer)
        val username = account?.username ?: "Steve"
        val uuid = account?.uuid ?: UUID.nameUUIDFromBytes("OfflinePlayer:$username".toByteArray()).toString()
        val loader = ModLoader.fromSlug(instance.loader)

        val mainClass = when (loader) {
            ModLoader.FABRIC -> "net.fabricmc.loader.impl.launch.knot.KnotClient"
            ModLoader.QUILT -> "org.quiltmc.loader.impl.launch.knot.KnotClient"
            ModLoader.FORGE, ModLoader.NEOFORGE -> "cpw.mods.bootstraplauncher.BootstrapLauncher"
            ModLoader.VANILLA -> "net.minecraft.client.main.Main"
        }

        return buildString {
            append("java${instance.javaMajorVersion} ")
            append("-Xms${(instance.allocatedRamMb / 2).coerceAtLeast(512)}M ")
            append("-Xmx${instance.allocatedRamMb}M ")
            append(instance.jvmArgs.trim()).append(' ')
            append("-Dorg.lwjgl.opengl.libname=${renderer.glString} ")
            append("-Djava.library.path=\"$instDir/natives\" ")
            append("-Dminecraft.launcher.brand=VoxelLaunch ")
            append("-Dminecraft.launcher.version=1.0 ")
            append("-cp \"$instDir/versions/${instance.minecraftVersion}/${instance.minecraftVersion}.jar:$instDir/libraries/*\" ")
            append(mainClass).append(' ')
            append("--username \"$username\" ")
            append("--version \"${instance.minecraftVersion}\" ")
            append("--gameDir \"$instDir\" ")
            append("--assetsDir \"$instDir/assets\" ")
            append("--uuid \"$uuid\" ")
            append("--accessToken \"0\" ")
            append("--userType \"${if (account?.accountType == "MICROSOFT") "msa" else "legacy"}\" ")
            append("--width ${instance.resolutionWidth} ")
            append("--height ${instance.resolutionHeight} ")
            append("--quickPlayPath \"$instDir/quickPlay\" ")
            append("# stagedMods=$modsCount")
        }
    }

    fun runPreflightDiagnostics(
        instance: InstanceEntity,
        account: AccountEntity?,
        hardware: DeviceHardwareInfo,
        mods: List<InstalledModEntity>
    ): List<PreflightCheckItem> {
        val checks = mutableListOf<PreflightCheckItem>()
        val instDir = getInstanceDirectory(instance.id)
        val manifestFile = File(instDir, "versions/${instance.minecraftVersion}/${instance.minecraftVersion}.json")

        checks += PreflightCheckItem(
            title = "Mojang Version Manifest",
            detail = if (instance.manifestVerified && manifestFile.exists()) {
                "Verified ${instance.minecraftVersion} (${instance.librariesCount} libraries, Java ${instance.javaMajorVersion})"
            } else {
                "Metadata not yet cached locally — tap Verify Manifest or Launch to fetch live JSON"
            },
            status = if (instance.manifestVerified && manifestFile.exists()) CheckStatus.PASSED else CheckStatus.WARNING
        )

        val ramOk = instance.allocatedRamMb <= hardware.recommendedMaxRamMb
        checks += PreflightCheckItem(
            title = "Memory Allocation Budget",
            detail = "${instance.allocatedRamMb} MB allocated (${hardware.availableRamMb} MB currently free / ${hardware.totalRamMb} MB total)",
            status = if (ramOk) CheckStatus.PASSED else CheckStatus.WARNING
        )

        val enabledMods = mods.count { it.enabled }
        val loader = ModLoader.fromSlug(instance.loader)
        checks += PreflightCheckItem(
            title = "Mod Loader & Staged Content",
            detail = if (loader == ModLoader.VANILLA) {
                "Vanilla profile (${enabledMods} resource/shader packs staged)"
            } else {
                "${loader.displayName} target with $enabledMods enabled staged package(s)"
            },
            status = CheckStatus.PASSED
        )

        checks += PreflightCheckItem(
            title = "Player Identity",
            detail = account?.let { "${it.username} (${it.accountType}, ${it.uuid.take(8)}…)" }
                ?: "No profile selected",
            status = if (account != null) CheckStatus.PASSED else CheckStatus.FAILED
        )

        val hasArm64 = hardware.abiList.any { it.contains("arm64", ignoreCase = true) || it.contains("x86_64", ignoreCase = true) }
        checks += PreflightCheckItem(
            title = "Device Architecture & Native JRE Bridge",
            detail = "ABI ${hardware.abiList.firstOrNull() ?: "unknown"} • Android enforces Play System Integrity (no runtime DCL); launch bundle & JVM script prepared for external bridge",
            status = if (hasArm64) CheckStatus.WARNING else CheckStatus.WARNING
        )

        return checks
    }

    private fun computeSha1(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            var bytesRead = input.read(buffer)
            while (bytesRead != -1) {
                digest.update(buffer, 0, bytesRead)
                bytesRead = input.read(buffer)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
