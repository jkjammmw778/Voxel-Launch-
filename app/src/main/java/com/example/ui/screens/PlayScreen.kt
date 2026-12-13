package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AccountEntity
import com.example.data.local.InstalledModEntity
import com.example.data.local.InstanceEntity
import com.example.data.model.DeviceHardwareInfo
import com.example.data.model.GraphicsRenderer
import com.example.ui.components.LoaderBadge
import com.example.ui.components.PlayerSkinAvatar
import com.example.ui.components.SpecPill
import com.example.viewmodel.LauncherUiState

@Composable
fun PlayScreen(
    activeInstance: InstanceEntity?,
    allInstances: List<InstanceEntity>,
    activeAccount: AccountEntity?,
    installedMods: List<InstalledModEntity>,
    hardwareInfo: DeviceHardwareInfo,
    uiState: LauncherUiState,
    onSelectInstance: (Long) -> Unit,
    onLaunchClick: () -> Unit,
    onOpenConsole: () -> Unit,
    onOpenInstanceDetail: (Long) -> Unit,
    onOpenAccountsAndSettings: () -> Unit,
    onRefreshManifest: () -> Unit,
    onApplyT220Preset: (InstanceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeModsCount = activeInstance?.let { inst ->
        installedMods.count { it.instanceId == inst.id && it.enabled }
    } ?: 0

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val isTabletWide = maxWidth >= 640.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header with Player Account Pill & Settings
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Java Edition • Latest ${uiState.latestRelease}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onOpenAccountsAndSettings,
                            modifier = Modifier.testTag("account_chip_button"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (activeAccount != null) {
                                    PlayerSkinAvatar(username = activeAccount.username, size = 28.dp)
                                    Text(
                                        text = activeAccount.username,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = "Manage profiles",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text("Profile", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        IconButton(
                            onClick = onOpenAccountsAndSettings,
                            modifier = Modifier.testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.action_settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Hero Launcher Banner + Hardware Panel (Side-by-side on SM-T220 Landscape, stacked on Portrait)
            item {
                if (isTabletWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        HeroLauncherCard(
                            activeInstance = activeInstance,
                            activeModsCount = activeModsCount,
                            uiState = uiState,
                            onRefreshManifest = onRefreshManifest,
                            onLaunchClick = onLaunchClick,
                            onOpenInstanceDetail = onOpenInstanceDetail,
                            onOpenConsole = onOpenConsole,
                            modifier = Modifier.weight(1.35f)
                        )
                        HardwareReadinessCard(
                            activeInstance = activeInstance,
                            hardwareInfo = hardwareInfo,
                            onApplyT220Preset = onApplyT220Preset,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    HeroLauncherCard(
                        activeInstance = activeInstance,
                        activeModsCount = activeModsCount,
                        uiState = uiState,
                        onRefreshManifest = onRefreshManifest,
                        onLaunchClick = onLaunchClick,
                        onOpenInstanceDetail = onOpenInstanceDetail,
                        onOpenConsole = onOpenConsole,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Quick Instance Switcher Carousel
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Quick Switch Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(allInstances, key = { it.id }) { inst ->
                            val selected = inst.id == activeInstance?.id
                            Surface(
                                onClick = { onSelectInstance(inst.id) },
                                modifier = Modifier.testTag("quick_switch_instance_${inst.id}"),
                                shape = MaterialTheme.shapes.medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .widthIn(min = 165.dp, max = 220.dp)
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = inst.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = inst.minecraftVersion,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        LoaderBadge(loaderSlug = inst.loader)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!isTabletWide) {
                item {
                    HardwareReadinessCard(
                        activeInstance = activeInstance,
                        hardwareInfo = hardwareInfo,
                        onApplyT220Preset = onApplyT220Preset,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroLauncherCard(
    activeInstance: InstanceEntity?,
    activeModsCount: Int,
    uiState: LauncherUiState,
    onRefreshManifest: () -> Unit,
    onLaunchClick: () -> Unit,
    onOpenInstanceDetail: (Long) -> Unit,
    onOpenConsole: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_launcher_hero_1797190705188),
                    contentDescription = "Minecraft Java launcher hero artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.65f),
                                    MaterialTheme.colorScheme.surfaceContainer
                                )
                            )
                        )
                )

                Surface(
                    onClick = onRefreshManifest,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                        .testTag("refresh_manifest_chip"),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh Mojang manifest",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (uiState.isRefreshingVersions) "Syncing…" else "Mojang Live",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (activeInstance != null) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.label_active_instance).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                text = activeInstance.name,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            LoaderBadge(loaderSlug = activeInstance.loader)
                        }
                    }
                }
            }

            if (activeInstance != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecPill(
                            icon = Icons.Rounded.Verified,
                            label = "MC ${activeInstance.minecraftVersion}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        SpecPill(
                            icon = Icons.Rounded.Memory,
                            label = "${activeInstance.allocatedRamMb} MB",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        SpecPill(
                            icon = Icons.Rounded.Extension,
                            label = "$activeModsCount mods",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }

                    AnimatedVisibility(visible = uiState.isLaunching) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            LinearProgressIndicator(
                                progress = { uiState.launchProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = uiState.launchStatusLine,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onLaunchClick,
                            enabled = !uiState.isLaunching,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("launch_play_button"),
                            shape = MaterialTheme.shapes.medium,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.isLaunching) {
                                    stringResource(R.string.action_launching)
                                } else {
                                    "LAUNCH ${activeInstance.minecraftVersion}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = { onOpenInstanceDetail(activeInstance.id) },
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("edit_active_instance_button"),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Configure active instance"
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenConsole,
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("open_console_button"),
                            shape = MaterialTheme.shapes.medium,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Terminal,
                                contentDescription = stringResource(R.string.action_open_console)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HardwareReadinessCard(
    activeInstance: InstanceEntity?,
    hardwareInfo: DeviceHardwareInfo,
    onApplyT220Preset: (InstanceEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val isAlreadyT220Tuned = activeInstance != null &&
        activeInstance.allocatedRamMb <= 1536 &&
        activeInstance.renderer == GraphicsRenderer.GL4ES.name &&
        activeInstance.resolutionWidth <= 1024

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeveloperBoard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hardwareInfo.isSamsungT220) {
                            "Galaxy Tab A7 Lite (SM-T220)"
                        } else {
                            "Runtime & Tablet Tuning"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${hardwareInfo.deviceModel} • Safe Max -Xmx ${hardwareInfo.recommendedMaxRamMb} MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HardwareStatBlock(
                    label = "Device RAM",
                    value = "${hardwareInfo.availableRamMb} / ${hardwareInfo.totalRamMb} MB",
                    modifier = Modifier.weight(1f)
                )
                HardwareStatBlock(
                    label = "Primary ABI",
                    value = hardwareInfo.abiList.firstOrNull() ?: "arm64-v8a",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HardwareStatBlock(
                    label = "Renderer Target",
                    value = activeInstance?.let { GraphicsRenderer.fromName(it.renderer).displayName } ?: "GL4ES",
                    modifier = Modifier.weight(1f)
                )
                HardwareStatBlock(
                    label = "Window Size",
                    value = activeInstance?.let { "${it.resolutionWidth}x${it.resolutionHeight}" } ?: "1024x600",
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeInstance != null) {
                OutlinedButton(
                    onClick = { onApplyT220Preset(activeInstance) },
                    enabled = !isAlreadyT220Tuned,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apply_t220_preset_button"),
                    border = BorderStroke(
                        1.dp,
                        if (isAlreadyT220Tuned) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isAlreadyT220Tuned) {
                            "SM-T220 Profile Tuned (GL4ES • 1024x600)"
                        } else {
                            "Optimize for SM-T220 (1536 MB • GL4ES)"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun HardwareStatBlock(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
