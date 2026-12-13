package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.data.local.InstalledModEntity
import com.example.data.local.InstanceEntity
import com.example.data.model.ModLoader
import com.example.data.model.ModProjectType
import com.example.data.model.ModrinthProjectHit
import com.example.data.model.ModrinthVersion
import com.example.ui.components.formatByteSize
import com.example.ui.components.formatCompactCount
import com.example.viewmodel.LauncherUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModsScreen(
    uiState: LauncherUiState,
    activeInstance: InstanceEntity?,
    allInstances: List<InstanceEntity>,
    installedMods: List<InstalledModEntity>,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelectProjectType: (ModProjectType) -> Unit,
    onSelectLoaderFilter: (ModLoader?) -> Unit,
    onToggleActiveVersionFilter: () -> Unit,
    onOpenInstallSheet: (ModrinthProjectHit) -> Unit,
    onDismissInstallSheet: () -> Unit,
    onInstallVersion: (ModrinthProjectHit, ModrinthVersion, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeInstanceModIds = remember(installedMods, activeInstance?.id) {
        installedMods.filter { it.instanceId == activeInstance?.id }.map { it.projectId }.toSet()
    }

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
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Modrinth Hub",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                text = activeInstance?.let { "Target: ${it.name} (${it.minecraftVersion})" }
                                    ?: "Browse mods, shaders & resource packs",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = uiState.modSearchQuery,
                        onValueChange = onQueryChange,
                        placeholder = { Text("Search Sodium, Iris, Complementary, JEI…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            IconButton(
                                onClick = onSearch,
                                modifier = Modifier.testTag("modrinth_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Execute search",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("modrinth_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ModProjectType.entries) { type ->
                            FilterChip(
                                selected = uiState.modProjectType == type,
                                onClick = { onSelectProjectType(type) },
                                label = { Text(type.label) },
                                modifier = Modifier.testTag("mod_type_chip_${type.facetValue}")
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (activeInstance != null) {
                            item {
                                FilterChip(
                                    selected = uiState.filterByActiveInstanceVersion,
                                    onClick = onToggleActiveVersionFilter,
                                    label = { Text("MC ${activeInstance.minecraftVersion}") },
                                    modifier = Modifier.testTag("filter_active_mc_version_chip")
                                )
                            }
                        }
                        item {
                            FilterChip(
                                selected = uiState.modLoaderFilter == null,
                                onClick = { onSelectLoaderFilter(null) },
                                label = { Text("All Loaders") }
                            )
                        }
                        items(listOf(ModLoader.FABRIC, ModLoader.FORGE, ModLoader.NEOFORGE, ModLoader.QUILT)) { loader ->
                            FilterChip(
                                selected = uiState.modLoaderFilter == loader,
                                onClick = { onSelectLoaderFilter(loader) },
                                label = { Text(loader.displayName) }
                            )
                        }
                    }
                }
            }

            if (uiState.isSearchingMods) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }

            if (uiState.modSearchError != null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = uiState.modSearchError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onSearch) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            if (!uiState.isSearchingMods && uiState.modSearchResults.isEmpty() && uiState.modSearchError == null) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_mods_anvil_1797190705300),
                                contentDescription = "No Modrinth results illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text("No matching projects", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Try clearing the active version filter or searching a broader keyword.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(uiState.modSearchResults, key = { it.projectId }) { hit ->
                val isStaged = hit.projectId in activeInstanceModIds
                ModrinthProjectCard(
                    hit = hit,
                    isStagedInActive = isStaged,
                    onInstallClick = { onOpenInstallSheet(hit) }
                )
            }
        }
    }

    val selectedMod = uiState.selectedModForInstall
    if (selectedMod != null) {
        ModVersionInstallSheet(
            project = selectedMod,
            versions = uiState.selectedModVersions,
            isLoading = uiState.isLoadingModVersions,
            installingVersionId = uiState.installingVersionId,
            instances = allInstances,
            initialInstanceId = activeInstance?.id ?: allInstances.firstOrNull()?.id ?: 1L,
            onDismiss = onDismissInstallSheet,
            onInstall = { version, instanceId ->
                onInstallVersion(selectedMod, version, instanceId)
            }
        )
    }
}

@Composable
private fun ModrinthProjectCard(
    hit: ModrinthProjectHit,
    isStagedInActive: Boolean,
    onInstallClick: () -> Unit
) {
    Surface(
        onClick = onInstallClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mod_card_${hit.projectId}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (!hit.iconUrl.isNullOrBlank()) {
                    SubcomposeAsyncImage(
                        model = hit.iconUrl,
                        contentDescription = "${hit.title} icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp),
                        error = {
                            Icon(
                                imageVector = Icons.Rounded.Extension,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = hit.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = hit.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "by ${hit.author}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatCompactCount(hit.downloads)} dl",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Button(
                onClick = onInstallClick,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("install_mod_button_${hit.projectId}"),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isStagedInActive) {
                        stringResource(R.string.action_installed)
                    } else {
                        stringResource(R.string.action_install)
                    },
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModVersionInstallSheet(
    project: ModrinthProjectHit,
    versions: List<ModrinthVersion>,
    isLoading: Boolean,
    installingVersionId: String?,
    instances: List<InstanceEntity>,
    initialInstanceId: Long,
    onDismiss: () -> Unit,
    onInstall: (ModrinthVersion, Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var targetInstanceId by remember(initialInstanceId) { mutableLongStateOf(initialInstanceId) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Stage ${project.title}",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Select destination instance:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(instances, key = { it.id }) { inst ->
                    FilterChip(
                        selected = targetInstanceId == inst.id,
                        onClick = { targetInstanceId = inst.id },
                        label = { Text("${inst.name} (${inst.minecraftVersion})") }
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (versions.isEmpty()) {
                Text(
                    text = "No compatible Modrinth release files found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(versions, key = { it.id }) { ver ->
                        val primaryFile = ver.files.firstOrNull { it.primary } ?: ver.files.firstOrNull()
                        val isInstallingThis = installingVersionId == ver.id
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ver.versionNumber.ifBlank { ver.name },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${ver.loaders.joinToString("/")} • MC ${ver.gameVersions.take(3).joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (primaryFile != null) {
                                        Text(
                                            text = "${primaryFile.filename} (${formatByteSize(primaryFile.size)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Button(
                                    onClick = { onInstall(ver, targetInstanceId) },
                                    enabled = installingVersionId == null,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    if (isInstallingThis) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        Text("Stage")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
