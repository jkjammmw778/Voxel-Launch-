package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CachedVersionEntity
import com.example.data.local.InstalledModEntity
import com.example.data.local.InstanceEntity
import com.example.data.model.DeviceHardwareInfo
import com.example.data.model.GraphicsRenderer
import com.example.data.model.ModLoader
import com.example.ui.components.InstanceSummaryCard
import com.example.viewmodel.LauncherUiState
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstancesScreen(
    instances: List<InstanceEntity>,
    activeInstanceId: Long?,
    installedMods: List<InstalledModEntity>,
    cachedVersions: List<CachedVersionEntity>,
    showSnapshots: Boolean,
    hardwareInfo: DeviceHardwareInfo,
    uiState: LauncherUiState,
    onSelectInstance: (Long) -> Unit,
    onOpenInstanceDetail: (Long) -> Unit,
    onCreateInstance: (String, String, ModLoader, Int, GraphicsRenderer) -> Unit,
    onDuplicateInstance: (InstanceEntity) -> Unit,
    onDeleteInstance: (InstanceEntity) -> Unit,
    onToggleSnapshots: (Boolean) -> Unit,
    onRefreshManifest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateSheet by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTabletWide = maxWidth >= 640.dp

        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isTabletWide) 2 else 1),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Java Instances",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${instances.size} configured profiles • ${cachedVersions.size} Mojang versions indexed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onRefreshManifest,
                        modifier = Modifier.testTag("instances_refresh_manifest_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Sync Mojang version list",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            items(instances, key = { it.id }) { instance ->
                val modsCount = installedMods.count { it.instanceId == instance.id && it.enabled }
                val isActive = instance.id == activeInstanceId
                InstanceSummaryCard(
                    instance = instance,
                    modsCount = modsCount,
                    isActive = isActive,
                    onClick = { onOpenInstanceDetail(instance.id) },
                    modifier = Modifier.testTag("instance_card_${instance.id}"),
                    trailingContent = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onSelectInstance(instance.id) },
                                modifier = Modifier.testTag("activate_instance_${instance.id}")
                            ) {
                                Icon(
                                    imageVector = if (isActive) Icons.Rounded.CheckCircle else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isActive) "Active instance" else "Set active instance",
                                    tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { onDuplicateInstance(instance) },
                                modifier = Modifier.testTag("clone_instance_${instance.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Clone instance",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (instances.size > 1) {
                                IconButton(
                                    onClick = { onDeleteInstance(instance) },
                                    modifier = Modifier.testTag("delete_instance_${instance.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete instance",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                )
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_instance_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_new_instance)
            )
        }
    }

    if (showCreateSheet) {
        CreateInstanceSheet(
            cachedVersions = cachedVersions,
            latestRelease = uiState.latestRelease,
            showSnapshots = showSnapshots,
            hardwareInfo = hardwareInfo,
            onToggleSnapshots = onToggleSnapshots,
            onDismiss = { showCreateSheet = false },
            onCreate = { name, ver, loader, ram, renderer ->
                onCreateInstance(name, ver, loader, ram, renderer)
                showCreateSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateInstanceSheet(
    cachedVersions: List<CachedVersionEntity>,
    latestRelease: String,
    showSnapshots: Boolean,
    hardwareInfo: DeviceHardwareInfo,
    onToggleSnapshots: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onCreate: (String, String, ModLoader, Int, GraphicsRenderer) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("") }
    var versionQuery by remember { mutableStateOf("") }
    var selectedVersion by remember { mutableStateOf(latestRelease.ifBlank { "1.21.4" }) }
    var selectedLoader by remember { mutableStateOf(ModLoader.FABRIC) }
    var selectedRenderer by remember { mutableStateOf(GraphicsRenderer.GL4ES) }
    val maxRamSlider = hardwareInfo.recommendedMaxRamMb.coerceIn(1536, 8192)
    var allocatedRam by remember {
        mutableIntStateOf(
            if (hardwareInfo.isLowMemoryTablet) maxRamSlider.coerceAtMost(1536) else 2048.coerceAtMost(maxRamSlider)
        )
    }

    val filteredVersions = remember(cachedVersions, showSnapshots, versionQuery) {
        val base = cachedVersions.filter { v ->
            showSnapshots || v.type == "release"
        }
        val searched = if (versionQuery.isBlank()) {
            base
        } else {
            base.filter { it.id.contains(versionQuery.trim(), ignoreCase = true) }
        }
        if (searched.isEmpty()) {
            listOf("1.21.4", "1.21.1", "1.20.4", "1.20.1", "1.19.4", "1.16.5", "1.12.2", "1.8.9")
        } else {
            searched.take(40).map { it.id }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Create Java Instance",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Instance Name") },
                placeholder = { Text("e.g. Fabric 1.21.4 SMP") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_instance_name_input")
            )

            // Mod Loader Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Mod Loader",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ModLoader.entries) { loader ->
                        FilterChip(
                            selected = selectedLoader == loader,
                            onClick = { selectedLoader = loader },
                            label = { Text(loader.displayName) },
                            modifier = Modifier.testTag("loader_chip_${loader.slug}")
                        )
                    }
                }
            }

            // Mojang Version Picker
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Minecraft Version ($selectedVersion)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Snapshots",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(
                            checked = showSnapshots,
                            onCheckedChange = onToggleSnapshots,
                            modifier = Modifier.testTag("snapshots_toggle")
                        )
                    }
                }

                OutlinedTextField(
                    value = versionQuery,
                    onValueChange = { versionQuery = it },
                    placeholder = { Text("Filter versions (e.g. 1.20.1)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filteredVersions) { ver ->
                        val isSelected = selectedVersion == ver
                        Surface(
                            onClick = { selectedVersion = ver },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Text(
                                text = ver,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // RAM Allocation Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Memory Allocation (-Xmx)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "$allocatedRam MB",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Slider(
                    value = allocatedRam.toFloat(),
                    onValueChange = { allocatedRam = ((it / 256f).roundToInt() * 256).coerceIn(512, maxRamSlider) },
                    valueRange = 512f..maxRamSlider.toFloat()
                )
            }

            // Renderer Picker
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GraphicsRenderer.entries) { renderer ->
                    FilterChip(
                        selected = selectedRenderer == renderer,
                        onClick = { selectedRenderer = renderer },
                        label = { Text(renderer.displayName) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        val finalName = name.ifBlank { "${selectedLoader.displayName} $selectedVersion" }
                        onCreate(finalName, selectedVersion, selectedLoader, allocatedRam, selectedRenderer)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("confirm_create_instance_button")
                ) {
                    Text("Create Instance")
                }
            }
        }
    }
}
