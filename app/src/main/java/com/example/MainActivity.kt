package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.AccountsAndSettingsSheet
import com.example.ui.screens.InstanceDetailScreen
import com.example.ui.screens.InstancesScreen
import com.example.ui.screens.LaunchConsoleScreen
import com.example.ui.screens.ModsScreen
import com.example.ui.screens.PlayScreen
import com.example.ui.screens.ServersScreen
import com.example.ui.theme.VoxelLaunchTheme
import com.example.viewmodel.LauncherViewModel
import kotlinx.coroutines.launch

object Routes {
    const val PLAY = "play"
    const val INSTANCES = "instances"
    const val MODS = "mods"
    const val SERVERS = "servers"
    const val CONSOLE = "console"
    const val INSTANCE_DETAIL = "instance_detail/{instanceId}"

    fun instanceDetail(instanceId: Long) = "instance_detail/$instanceId"
}

private data class TopNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topNavItems = listOf(
    TopNavItem(Routes.PLAY, R.string.nav_play, Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle, "nav_play"),
    TopNavItem(Routes.INSTANCES, R.string.nav_instances, Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy, "nav_instances"),
    TopNavItem(Routes.MODS, R.string.nav_mods, Icons.Rounded.Extension, Icons.Outlined.Extension, "nav_mods"),
    TopNavItem(Routes.SERVERS, R.string.nav_servers, Icons.Rounded.Dns, Icons.Outlined.Dns, "nav_servers")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: LauncherViewModel = viewModel()
            val preferences by viewModel.preferences.collectAsStateWithLifecycle()

            VoxelLaunchTheme(darkTheme = preferences.darkTheme) {
                VoxelLaunchApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun VoxelLaunchApp(viewModel: LauncherViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val instances by viewModel.instances.collectAsStateWithLifecycle()
    val activeInstance by viewModel.activeInstance.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val activeAccount by viewModel.activeAccount.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val cachedVersions by viewModel.cachedVersions.collectAsStateWithLifecycle()
    val allInstalledMods by viewModel.allInstalledMods.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val hardwareInfo by viewModel.hardwareInfo.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showAccountsAndSettings by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val isTopLevelRoute = currentRoute in topNavItems.map { it.route }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail && isTopLevelRoute) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        topNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && isTopLevelRoute) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        topNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = { Text(stringResource(item.labelRes)) },
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.PLAY,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.PLAY) {
                        PlayScreen(
                            activeInstance = activeInstance,
                            allInstances = instances,
                            activeAccount = activeAccount,
                            installedMods = allInstalledMods,
                            hardwareInfo = hardwareInfo,
                            uiState = uiState,
                            onSelectInstance = { viewModel.selectActiveInstance(it) },
                            onLaunchClick = {
                                viewModel.prepareLaunchSequence(
                                    onNavigateToConsole = { navController.navigate(Routes.CONSOLE) }
                                )
                            },
                            onOpenConsole = {
                                activeInstance?.let { viewModel.refreshDiagnosticsForInstance(it) }
                                navController.navigate(Routes.CONSOLE)
                            },
                            onOpenInstanceDetail = { id ->
                                navController.navigate(Routes.instanceDetail(id))
                            },
                            onOpenAccountsAndSettings = { showAccountsAndSettings = true },
                            onRefreshManifest = { viewModel.refreshMojangManifest() },
                            onApplyT220Preset = { viewModel.applySamsungT220Preset(it) }
                        )
                    }

                    composable(Routes.INSTANCES) {
                        InstancesScreen(
                            instances = instances,
                            activeInstanceId = activeInstance?.id,
                            installedMods = allInstalledMods,
                            cachedVersions = cachedVersions,
                            showSnapshots = preferences.showSnapshots,
                            hardwareInfo = hardwareInfo,
                            uiState = uiState,
                            onSelectInstance = { viewModel.selectActiveInstance(it) },
                            onOpenInstanceDetail = { id ->
                                navController.navigate(Routes.instanceDetail(id))
                            },
                            onCreateInstance = { name, ver, loader, ram, renderer ->
                                viewModel.createInstance(name, ver, loader, ram, renderer)
                            },
                            onDuplicateInstance = { viewModel.duplicateInstance(it) },
                            onDeleteInstance = { viewModel.deleteInstance(it) },
                            onToggleSnapshots = { viewModel.setShowSnapshots(it) },
                            onRefreshManifest = { viewModel.refreshMojangManifest() }
                        )
                    }

                    composable(Routes.MODS) {
                        ModsScreen(
                            uiState = uiState,
                            activeInstance = activeInstance,
                            allInstances = instances,
                            installedMods = allInstalledMods,
                            onQueryChange = { viewModel.updateModQuery(it) },
                            onSearch = { viewModel.searchModrinth() },
                            onSelectProjectType = { viewModel.selectModProjectType(it) },
                            onSelectLoaderFilter = { viewModel.selectModLoaderFilter(it) },
                            onToggleActiveVersionFilter = { viewModel.toggleFilterByActiveVersion() },
                            onOpenInstallSheet = { viewModel.openModVersionPicker(it) },
                            onDismissInstallSheet = { viewModel.dismissModVersionPicker() },
                            onInstallVersion = { hit, version, targetId ->
                                viewModel.installModVersion(hit, version, targetId)
                            }
                        )
                    }

                    composable(Routes.SERVERS) {
                        ServersScreen(
                            servers = servers,
                            pingingServerIds = uiState.pingingServerIds,
                            onPingServer = { viewModel.pingServer(it) },
                            onPingAll = { viewModel.pingAllServers() },
                            onAddServer = { name, host, port -> viewModel.addServer(name, host, port) },
                            onDeleteServer = { viewModel.deleteServer(it) }
                        )
                    }

                    composable(Routes.CONSOLE) {
                        LaunchConsoleScreen(
                            activeInstance = activeInstance,
                            uiState = uiState,
                            hardwareInfo = hardwareInfo,
                            onBack = { navController.popBackStack() },
                            onRunPreflight = { viewModel.prepareLaunchSequence() },
                            onCopiedCommand = {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Copied JVM command to clipboard")
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.INSTANCE_DETAIL,
                        arguments = listOf(navArgument("instanceId") { type = NavType.LongType })
                    ) { entry ->
                        val instanceId = entry.arguments?.getLong("instanceId") ?: return@composable
                        val instance = instances.firstOrNull { it.id == instanceId }
                        if (instance != null) {
                            val instanceMods = allInstalledMods.filter { it.instanceId == instanceId }
                            InstanceDetailScreen(
                                instance = instance,
                                instanceMods = instanceMods,
                                hardwareInfo = hardwareInfo,
                                isVerifying = uiState.verifyingInstanceId == instance.id,
                                onBack = { navController.popBackStack() },
                                onSave = { viewModel.updateInstance(it) },
                                onVerifyManifest = { viewModel.verifyInstanceManifest(it) },
                                onApplyT220Preset = { viewModel.applySamsungT220Preset(it) },
                                onLaunchInstance = {
                                    viewModel.selectActiveInstance(instance.id)
                                    viewModel.prepareLaunchSequence(
                                        onNavigateToConsole = { navController.navigate(Routes.CONSOLE) }
                                    )
                                },
                                onToggleMod = { viewModel.toggleModEnabled(it) },
                                onUninstallMod = { viewModel.uninstallMod(it) },
                                onBrowseMods = {
                                    viewModel.selectActiveInstance(instance.id)
                                    navigateTopLevel(Routes.MODS)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAccountsAndSettings) {
        AccountsAndSettingsSheet(
            accounts = accounts,
            activeAccountId = activeAccount?.id,
            preferences = preferences,
            hardwareInfo = hardwareInfo,
            onSelectAccount = { viewModel.selectActiveAccount(it) },
            onCreateOfflineAccount = { viewModel.createOfflineAccount(it) },
            onDeleteAccount = { viewModel.deleteAccount(it) },
            onToggleDarkTheme = { viewModel.setDarkTheme(it) },
            onToggleShowSnapshots = { viewModel.setShowSnapshots(it) },
            onChangeDefaultRam = { viewModel.setDefaultRamMb(it) },
            onDismiss = { showAccountsAndSettings = false }
        )
    }
}
