package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AccountEntity
import com.example.data.local.CachedVersionEntity
import com.example.data.local.InstalledModEntity
import com.example.data.local.InstanceEntity
import com.example.data.local.LauncherDatabase
import com.example.data.local.LauncherPreferences
import com.example.data.local.SavedServerEntity
import com.example.data.local.UserPreferencesState
import com.example.data.model.DeviceHardwareInfo
import com.example.data.model.GraphicsRenderer
import com.example.data.model.ModLoader
import com.example.data.model.ModProjectType
import com.example.data.model.ModrinthProjectHit
import com.example.data.model.ModrinthVersion
import com.example.data.model.PreflightCheckItem
import com.example.data.repository.LauncherRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LauncherUiState(
    val latestRelease: String = "1.21.4",
    val latestSnapshot: String = "",
    val isRefreshingVersions: Boolean = false,
    val versionManifestError: String? = null,
    val modSearchQuery: String = "",
    val modProjectType: ModProjectType = ModProjectType.MOD,
    val modLoaderFilter: ModLoader? = null,
    val filterByActiveInstanceVersion: Boolean = false,
    val isSearchingMods: Boolean = false,
    val modSearchResults: List<ModrinthProjectHit> = emptyList(),
    val modSearchError: String? = null,
    val selectedModForInstall: ModrinthProjectHit? = null,
    val selectedModVersions: List<ModrinthVersion> = emptyList(),
    val isLoadingModVersions: Boolean = false,
    val installingVersionId: String? = null,
    val pingingServerIds: Set<Long> = emptySet(),
    val isLaunching: Boolean = false,
    val launchProgress: Float = 0f,
    val launchStatusLine: String = "Ready",
    val launchLogs: List<String> = emptyList(),
    val preflightChecks: List<PreflightCheckItem> = emptyList(),
    val generatedLaunchCommand: String = "",
    val verifyingInstanceId: Long? = null,
    val snackbarMessage: String? = null
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val database = LauncherDatabase.getInstance(application)
    private val repository = LauncherRepository(application, database)
    private val preferencesRepo = LauncherPreferences(application)

    val instances: StateFlow<List<InstanceEntity>> = repository.instances
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<AccountEntity>> = repository.accounts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val servers: StateFlow<List<SavedServerEntity>> = repository.servers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cachedVersions: StateFlow<List<CachedVersionEntity>> = repository.cachedVersions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allInstalledMods: StateFlow<List<InstalledModEntity>> = repository.allInstalledMods
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<UserPreferencesState> = preferencesRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferencesState())

    val activeInstance: StateFlow<InstanceEntity?> = combine(instances, preferences) { list, prefs ->
        list.firstOrNull { it.id == prefs.activeInstanceId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeAccount: StateFlow<AccountEntity?> = combine(accounts, preferences) { list, prefs ->
        list.firstOrNull { it.id == prefs.activeAccountId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _hardwareInfo = MutableStateFlow(repository.getDeviceHardwareInfo())
    val hardwareInfo: StateFlow<DeviceHardwareInfo> = _hardwareInfo.asStateFlow()

    private val _uiState = MutableStateFlow(LauncherUiState())
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val logTimeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)

    init {
        refreshMojangManifest()
        searchModrinth()
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun refreshHardwareInfo() {
        _hardwareInfo.value = repository.getDeviceHardwareInfo()
    }

    fun selectActiveInstance(instanceId: Long) {
        viewModelScope.launch {
            preferencesRepo.setActiveInstanceId(instanceId)
        }
    }

    fun selectActiveAccount(accountId: Long) {
        viewModelScope.launch {
            preferencesRepo.setActiveAccountId(accountId)
            accounts.value.firstOrNull { it.id == accountId }?.let {
                repository.touchAccount(it)
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferencesRepo.setDarkTheme(enabled) }
    }

    fun setShowSnapshots(show: Boolean) {
        viewModelScope.launch { preferencesRepo.setShowSnapshots(show) }
    }

    fun setDefaultRamMb(ramMb: Int) {
        viewModelScope.launch { preferencesRepo.setDefaultRamMb(ramMb) }
    }

    fun refreshMojangManifest() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshingVersions = true, versionManifestError = null) }
            repository.refreshMojangManifest()
                .onSuccess { (release, snapshot) ->
                    _uiState.update {
                        it.copy(
                            isRefreshingVersions = false,
                            latestRelease = release,
                            latestSnapshot = snapshot
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isRefreshingVersions = false,
                            versionManifestError = err.localizedMessage ?: "Failed to fetch Mojang manifest"
                        )
                    }
                }
        }
    }

    fun createInstance(
        name: String,
        mcVersion: String,
        loader: ModLoader,
        ramMb: Int,
        renderer: GraphicsRenderer
    ) {
        viewModelScope.launch {
            val newId = repository.createInstance(name, mcVersion, loader, ramMb, renderer)
            preferencesRepo.setActiveInstanceId(newId)
            _uiState.update { it.copy(snackbarMessage = "Created instance \"$name\"") }
            // Attempt automatic manifest verification in background
            val created = instances.value.firstOrNull { it.id == newId }
            if (created != null) {
                verifyInstanceManifest(created)
            }
        }
    }

    fun updateInstance(instance: InstanceEntity) {
        viewModelScope.launch {
            repository.updateInstance(instance)
            _uiState.update { it.copy(snackbarMessage = "Saved configuration for ${instance.name}") }
        }
    }

    fun applySamsungT220Preset(instance: InstanceEntity) {
        viewModelScope.launch {
            val tuned = repository.applySamsungT220Preset(instance)
            _uiState.update {
                it.copy(snackbarMessage = "Applied SM-T220 preset: ${tuned.allocatedRamMb} MB • GL4ES • 1024x600")
            }
        }
    }

    fun duplicateInstance(instance: InstanceEntity) {
        viewModelScope.launch {
            val id = repository.duplicateInstance(instance)
            preferencesRepo.setActiveInstanceId(id)
            _uiState.update { it.copy(snackbarMessage = "Cloned ${instance.name}") }
        }
    }

    fun deleteInstance(instance: InstanceEntity) {
        viewModelScope.launch {
            repository.deleteInstance(instance.id)
            _uiState.update { it.copy(snackbarMessage = "Deleted ${instance.name}") }
        }
    }

    fun verifyInstanceManifest(instance: InstanceEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(verifyingInstanceId = instance.id) }
            val cachedUrl = cachedVersions.value.firstOrNull { it.id == instance.minecraftVersion }?.url
            repository.verifyInstanceManifest(instance, cachedUrl)
                .onSuccess { details ->
                    val javaVer = details.javaVersion?.majorVersion ?: instance.javaMajorVersion
                    _uiState.update {
                        it.copy(
                            verifyingInstanceId = null,
                            snackbarMessage = "Verified ${details.id}: Java $javaVer • ${details.libraries.size} libraries"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            verifyingInstanceId = null,
                            snackbarMessage = "Manifest check failed: ${err.localizedMessage}"
                        )
                    }
                }
        }
    }

    fun createOfflineAccount(username: String) {
        viewModelScope.launch {
            val id = repository.createOfflineAccount(username)
            preferencesRepo.setActiveAccountId(id)
            _uiState.update { it.copy(snackbarMessage = "Added offline profile \"$username\"") }
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            if (accounts.value.size <= 1) {
                _uiState.update { it.copy(snackbarMessage = "At least one profile must remain") }
                return@launch
            }
            repository.deleteAccount(account.id)
        }
    }

    // Modrinth Browser Actions
    fun updateModQuery(query: String) {
        _uiState.update { it.copy(modSearchQuery = query) }
    }

    fun selectModProjectType(type: ModProjectType) {
        _uiState.update { it.copy(modProjectType = type) }
        searchModrinth()
    }

    fun selectModLoaderFilter(loader: ModLoader?) {
        _uiState.update { it.copy(modLoaderFilter = loader) }
        searchModrinth()
    }

    fun toggleFilterByActiveVersion() {
        _uiState.update { it.copy(filterByActiveInstanceVersion = !it.filterByActiveInstanceVersion) }
        searchModrinth()
    }

    fun searchModrinth() {
        viewModelScope.launch {
            val state = _uiState.value
            val mcVer = if (state.filterByActiveInstanceVersion) {
                activeInstance.value?.minecraftVersion
            } else null

            _uiState.update { it.copy(isSearchingMods = true, modSearchError = null) }
            repository.searchModrinth(
                query = state.modSearchQuery,
                projectType = state.modProjectType,
                loader = state.modLoaderFilter,
                mcVersion = mcVer
            ).onSuccess { hits ->
                _uiState.update { it.copy(isSearchingMods = false, modSearchResults = hits) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSearchingMods = false,
                        modSearchError = err.localizedMessage ?: "Modrinth search failed"
                    )
                }
            }
        }
    }

    fun openModVersionPicker(hit: ModrinthProjectHit) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    selectedModForInstall = hit,
                    selectedModVersions = emptyList(),
                    isLoadingModVersions = true
                )
            }
            val inst = activeInstance.value
            val loader = inst?.let { ModLoader.fromSlug(it.loader) }
            repository.fetchProjectVersions(hit.projectId, loader, inst?.minecraftVersion)
                .onSuccess { versions ->
                    _uiState.update {
                        it.copy(
                            selectedModVersions = versions.take(15),
                            isLoadingModVersions = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingModVersions = false,
                            snackbarMessage = "Could not load versions: ${err.localizedMessage}"
                        )
                    }
                }
        }
    }

    fun dismissModVersionPicker() {
        _uiState.update {
            it.copy(selectedModForInstall = null, selectedModVersions = emptyList())
        }
    }

    fun installModVersion(hit: ModrinthProjectHit, version: ModrinthVersion, targetInstanceId: Long) {
        viewModelScope.launch {
            _uiState.update { it.copy(installingVersionId = version.id) }
            repository.installModVersionToInstance(
                instanceId = targetInstanceId,
                hit = hit,
                version = version,
                projectType = _uiState.value.modProjectType
            ).onSuccess { installed ->
                _uiState.update {
                    it.copy(
                        installingVersionId = null,
                        selectedModForInstall = null,
                        snackbarMessage = "Staged ${installed.filename} (${installed.versionNumber})"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        installingVersionId = null,
                        snackbarMessage = "Install failed: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    fun toggleModEnabled(mod: InstalledModEntity) {
        viewModelScope.launch { repository.toggleModEnabled(mod) }
    }

    fun uninstallMod(mod: InstalledModEntity) {
        viewModelScope.launch {
            repository.uninstallMod(mod)
            _uiState.update { it.copy(snackbarMessage = "Removed ${mod.filename}") }
        }
    }

    // Server Ping Actions
    fun addServer(name: String, host: String, port: Int) {
        viewModelScope.launch {
            repository.addServer(name, host, port)
            _uiState.update { it.copy(snackbarMessage = "Added server $host") }
        }
    }

    fun deleteServer(server: SavedServerEntity) {
        viewModelScope.launch { repository.deleteServer(server.id) }
    }

    fun pingServer(server: SavedServerEntity) {
        viewModelScope.launch {
            _uiState.update { it.copy(pingingServerIds = it.pingingServerIds + server.id) }
            repository.pingAndSaveServer(server)
            _uiState.update { it.copy(pingingServerIds = it.pingingServerIds - server.id) }
        }
    }

    fun pingAllServers() {
        viewModelScope.launch {
            val currentServers = servers.value
            if (currentServers.isEmpty()) return@launch
            _uiState.update {
                it.copy(pingingServerIds = it.pingingServerIds + currentServers.map { s -> s.id })
            }
            currentServers.map { server ->
                async {
                    repository.pingAndSaveServer(server)
                    _uiState.update { it.copy(pingingServerIds = it.pingingServerIds - server.id) }
                }
            }.awaitAll()
        }
    }

    // Launch Pipeline & Pre-Flight Console
    fun prepareLaunchSequence(onNavigateToConsole: (() -> Unit)? = null) {
        val instance = activeInstance.value ?: return
        val account = activeAccount.value
        if (_uiState.value.isLaunching) return

        viewModelScope.launch {
            refreshHardwareInfo()
            val hw = _hardwareInfo.value
            val instanceMods = allInstalledMods.value.filter { it.instanceId == instance.id }
            val logs = mutableListOf<String>()

            fun appendLog(msg: String) {
                val ts = logTimeFormat.format(Date())
                logs += "[$ts] $msg"
                _uiState.update { it.copy(launchLogs = logs.toList(), launchStatusLine = msg) }
            }

            _uiState.update {
                it.copy(
                    isLaunching = true,
                    launchProgress = 0.1f,
                    launchLogs = emptyList(),
                    preflightChecks = emptyList()
                )
            }
            onNavigateToConsole?.invoke()

            appendLog("Initializing VoxelLaunch pre-flight sequence for '${instance.name}' (${instance.minecraftVersion} / ${instance.loader})")
            delay(180)

            _uiState.update { it.copy(launchProgress = 0.3f) }
            appendLog("Resolving Mojang Piston Meta manifest for ${instance.minecraftVersion}...")
            val cachedUrl = cachedVersions.value.firstOrNull { it.id == instance.minecraftVersion }?.url
            val verifyResult = repository.verifyInstanceManifest(instance, cachedUrl)
            var updatedInstance = instance
            verifyResult.onSuccess { details ->
                val javaVer = details.javaVersion?.majorVersion ?: instance.javaMajorVersion
                updatedInstance = instance.copy(
                    javaMajorVersion = javaVer,
                    manifestVerified = true,
                    clientSha1 = details.downloads?.client?.sha1.orEmpty(),
                    clientSizeBytes = details.downloads?.client?.size ?: 0L,
                    librariesCount = details.libraries.size
                )
                appendLog("Verified Mojang JSON: mainClass=${details.mainClass}, javaMajor=$javaVer, libraries=${details.libraries.size}, clientSha1=${updatedInstance.clientSha1.take(12)}…")
            }.onFailure { err ->
                appendLog("WARN: Could not refresh remote Mojang JSON (${err.localizedMessage}); using local profile config.")
            }

            _uiState.update { it.copy(launchProgress = 0.6f) }
            val instDir = repository.getInstanceDirectory(instance.id)
            appendLog("Game directory ready: ${instDir.absolutePath}")
            appendLog("Checking device memory: ${hw.availableRamMb} MB free / ${hw.totalRamMb} MB total (allocated -Xmx${updatedInstance.allocatedRamMb}M)")
            appendLog("Staged packages: ${instanceMods.count { it.enabled }} enabled, ${instanceMods.count { !it.enabled }} disabled")

            _uiState.update { it.copy(launchProgress = 0.85f) }
            val command = repository.buildJvmLaunchCommand(updatedInstance, account, instanceMods.count { it.enabled })
            val checks = repository.runPreflightDiagnostics(updatedInstance, account, hw, instanceMods)
            repository.markInstanceLaunched(updatedInstance)
            appendLog("Assembled JVM + Minecraft Java launch command (${command.length} chars)")
            appendLog("Pre-flight complete. Runtime bundle & launch args ready for external ARM64 JRE bridge.")

            _uiState.update {
                it.copy(
                    isLaunching = false,
                    launchProgress = 1f,
                    launchStatusLine = "Pre-flight ready • ${updatedInstance.minecraftVersion}",
                    preflightChecks = checks,
                    generatedLaunchCommand = command
                )
            }
        }
    }

    fun refreshDiagnosticsForInstance(instance: InstanceEntity) {
        refreshHardwareInfo()
        val hw = _hardwareInfo.value
        val account = activeAccount.value
        val instanceMods = allInstalledMods.value.filter { it.instanceId == instance.id }
        val checks = repository.runPreflightDiagnostics(instance, account, hw, instanceMods)
        val cmd = repository.buildJvmLaunchCommand(instance, account, instanceMods.count { it.enabled })
        _uiState.update {
            it.copy(
                preflightChecks = checks,
                generatedLaunchCommand = cmd
            )
        }
    }
}
