package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AccountEntity
import com.example.data.local.UserPreferencesState
import com.example.data.model.DeviceHardwareInfo
import com.example.ui.components.PlayerSkinAvatar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsAndSettingsSheet(
    accounts: List<AccountEntity>,
    activeAccountId: Long?,
    preferences: UserPreferencesState,
    hardwareInfo: DeviceHardwareInfo,
    onSelectAccount: (Long) -> Unit,
    onCreateOfflineAccount: (String) -> Unit,
    onDeleteAccount: (AccountEntity) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleShowSnapshots: (Boolean) -> Unit,
    onChangeDefaultRam: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newUsername by remember { mutableStateOf("") }
    val maxRam = hardwareInfo.recommendedMaxRamMb.coerceIn(2048, 8192)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Player Profiles & Settings",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            // Create Offline Account Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newUsername,
                        onValueChange = { if (it.length <= 16) newUsername = it },
                        label = { Text("New Offline Username") },
                        placeholder = { Text("Alex") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_account_username_input")
                    )
                    Button(
                        onClick = {
                            onCreateOfflineAccount(newUsername)
                            newUsername = ""
                        },
                        enabled = newUsername.isNotBlank(),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("add_account_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            items(accounts, key = { it.id }) { account ->
                val isSelected = account.id == activeAccountId
                Surface(
                    onClick = { onSelectAccount(account.id) },
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_row_${account.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PlayerSkinAvatar(username = account.username, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = account.username,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${account.accountType} • ${account.uuid}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active profile",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (accounts.size > 1) {
                            IconButton(onClick = { onDeleteAccount(account) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete profile",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Launcher Preferences", style = MaterialTheme.typography.titleMedium)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Obsidian Dark Theme", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Switch between Obsidian dark and Slate light appearance",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.darkTheme,
                        onCheckedChange = onToggleDarkTheme,
                        modifier = Modifier.testTag("theme_switch")
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show Mojang Snapshots", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Include experimental weekly snapshots in version picker",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.showSnapshots,
                        onCheckedChange = onToggleShowSnapshots,
                        modifier = Modifier.testTag("global_snapshots_switch")
                    )
                }
            }

            item {
                Column(modifier = Modifier.padding(bottom = 28.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Default Instance RAM", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "${preferences.defaultRamMb} MB",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Slider(
                        value = preferences.defaultRamMb.toFloat(),
                        onValueChange = {
                            val snapped = ((it / 256f).roundToInt() * 256).coerceIn(512, maxRam)
                            onChangeDefaultRam(snapped)
                        },
                        valueRange = 512f..maxRam.toFloat()
                    )
                }
            }
        }
    }
}
