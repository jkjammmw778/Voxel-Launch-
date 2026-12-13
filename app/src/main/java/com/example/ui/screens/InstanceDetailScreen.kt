package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.InstalledModEntity
import com.example.data.local.InstanceEntity
import com.example.data.model.DeviceHardwareInfo
import com.example.data.model.GraphicsRenderer
import com.example.data.model.ModLoader
import com.example.ui.components.LoaderBadge
import com.example.ui.components.formatByteSize
import kotlin.math.roundToInt

@Composable
fun InstanceDetailScreen(
    instance: InstanceEntity,
    instanceMods: List<InstalledModEntity>,
    hardwareInfo: DeviceHardwareInfo,
    isVerifying: Boolean,
    onBack: () -> Unit,
    onSave: (InstanceEntity) -> Unit,
    onVerifyManifest: (InstanceEntity) -> Unit,
    onApplyT220Preset: (InstanceEntity) -> Unit,
    onLaunchInstance: () -> Unit,
    onToggleMod: (InstalledModEntity) -> Unit,
    onUninstallMod: (InstalledModEntity) -> Unit,
    onBrowseMods: () -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember(instance.id, instance.name) { mutableStateOf(instance.name) }
    var jvmArgs by remember(instance.id, instance.jvmArgs) { mutableStateOf(instance.jvmArgs) }
    var ramMb by remember(instance.id, instance.allocatedRamMb) { mutableIntStateOf(instance.allocatedRamMb) }
    var loader by remember(instance.id, instance.loader) { mutableStateOf(ModLoader.fromSlug(instance.loader)) }
    var renderer by remember(instance.id, instance.renderer) { mutableStateOf(GraphicsRenderer.fromName(instance.renderer)) }
    var resW by remember(instance.id, instance.resolutionWidth) { mutableIntStateOf(instance.resolutionWidth) }
    var resH by remember(instance.id, instance.resolutionHeight) { mutableIntStateOf(instance.resolutionHeight) }

    val maxRam = hardwareInfo.recommendedMaxRamMb.coerceIn(1536, 8192)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("instance_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to instances"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = instance.name,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "MC ${instance.minecraftVersion}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LoaderBadge(loaderSlug = loader.slug)
                        }
                    }
                    Button(
                        onClick = onLaunchInstance,
                        modifier = Modifier.testTag("detail_launch_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.action_launch))
                    }
                }
            }

            // Mojang Manifest Verification Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Mojang Manifest Metadata",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedButton(
                                onClick = { onVerifyManifest(instance) },
                                enabled = !isVerifying,
                                modifier = Modifier.testTag("verify_manifest_button")
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isVerifying) "Fetching…" else stringResource(R.string.action_verify_files))
                            }
                        }

                        if (instance.manifestVerified) {
                            Text(
                                text = "Java ${instance.javaMajorVersion} • ${instance.librariesCount} libraries • Client JAR ${formatByteSize(instance.clientSizeBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (instance.clientSha1.isNotEmpty()) {
                                Text(
                                    text = "SHA-1: ${instance.clientSha1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Text(
                                text = "Tap Verify Manifest to download official Piston Meta version JSON and inspect SHA-1 checksum & Java version.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Runtime Settings Editor Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("JVM & Graphics Settings", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(
                                onClick = { onApplyT220Preset(instance) },
                                modifier = Modifier.testTag("detail_t220_preset_button")
                            ) {
                                Text("SM-T220 Preset", style = MaterialTheme.typography.labelMedium)
                            }
                        }

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Profile Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(stringResource(R.string.label_ram_allocation), style = MaterialTheme.typography.labelLarge)
                                Text("$ramMb MB", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                            }
                            Slider(
                                value = ramMb.toFloat(),
                                onValueChange = { ramMb = ((it / 256f).roundToInt() * 256).coerceIn(512, maxRam) },
                                valueRange = 512f..maxRam.toFloat()
                            )
                        }

                        Text(stringResource(R.string.label_renderer), style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GraphicsRenderer.entries) { r ->
                                FilterChip(
                                    selected = renderer == r,
                                    onClick = { renderer = r },
                                    label = { Text(r.displayName) }
                                )
                            }
                        }

                        Text(stringResource(R.string.label_resolution), style = MaterialTheme.typography.labelLarge)
                        val presets = listOf(854 to 480, 1024 to 600, 1280 to 720, 1340 to 800, 1920 to 1080)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(presets) { (w, h) ->
                                FilterChip(
                                    selected = resW == w && resH == h,
                                    onClick = { resW = w; resH = h },
                                    label = {
                                        val suffix = if (w == 1024 && h == 600) " (T220)" else ""
                                        Text("${w}x${h}$suffix")
                                    }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = jvmArgs,
                            onValueChange = { jvmArgs = it },
                            label = { Text(stringResource(R.string.label_jvm_arguments)) },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onSave(
                                    instance.copy(
                                        name = name.trim().ifEmpty { instance.name },
                                        allocatedRamMb = ramMb,
                                        loader = loader.name,
                                        renderer = renderer.name,
                                        resolutionWidth = resW,
                                        resolutionHeight = resH,
                                        jvmArgs = jvmArgs
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_instance_settings_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save Configuration")
                        }
                    }
                }
            }

            // Staged Mods Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Staged Mods & Packs (${instanceMods.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    OutlinedButton(
                        onClick = onBrowseMods,
                        modifier = Modifier.testTag("detail_browse_mods_button")
                    ) {
                        Text("Add from Modrinth")
                    }
                }
            }

            if (instanceMods.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_mods_anvil_1797190705300),
                                contentDescription = "Empty mods workbench illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                text = stringResource(R.string.empty_mods_title),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = stringResource(R.string.empty_mods_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(instanceMods, key = { it.id }) { mod ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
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
                                    text = mod.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${mod.filename} • ${formatByteSize(mod.fileSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Switch(
                                checked = mod.enabled,
                                onCheckedChange = { onToggleMod(mod) },
                                modifier = Modifier.testTag("toggle_mod_${mod.id}")
                            )
                            IconButton(
                                onClick = { onUninstallMod(mod) },
                                modifier = Modifier.testTag("remove_mod_${mod.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove staged package",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
