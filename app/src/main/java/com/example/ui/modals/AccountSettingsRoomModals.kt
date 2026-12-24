package com.example.ui.modals

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.multiplayer.BluetoothUiState
import com.example.multiplayer.BtConnectionState
import com.example.ui.theme.*


@Composable
fun RoomModal(
    btState: BluetoothUiState,
    onRequestBtPermissions: () -> Unit,
    onRequestEnableBt: () -> Unit,
    onMakeDiscoverable: () -> Unit,
    onSetCoopAllies: (Boolean) -> Unit,
    onSetFriendsOnly: (Boolean) -> Unit,
    onHostBluetooth: () -> Unit,
    onScanBluetooth: () -> Unit,
    onConnectBtDevice: (String, String) -> Unit,
    onDisconnectBt: () -> Unit,
    onStartBtMatch: () -> Unit,
    onClose: () -> Unit
) {
    ModalFrame(
        title = "Local Play",
        icon = Icons.Rounded.Bluetooth,
        onClose = onClose
    ) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CartoonCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = if (btState.connectionState == BtConnectionState.CONNECTED) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
                                        contentDescription = null,
                                        tint = if (btState.connectionState == BtConnectionState.CONNECTED) EmeraldTop else SkyTop
                                    )
                                    Text("Local Bluetooth Multiplayer", fontFamily = FredokaFontFamily, fontSize = 15.sp, color = WarmWhite)
                                }
                                Text(
                                    text = btState.connectionState.name,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (btState.connectionState == BtConnectionState.CONNECTED) EmeraldTop else GoldPrimary
                                )
                            }

                            Text(btState.statusMessage, fontSize = 12.sp, color = MutedSlate)

                            if (!btState.supported) {
                                Text("This device/emulator has no Bluetooth radio — use Solo Play.", fontSize = 12.sp, color = RoseDanger)
                            } else if (!btState.hasPermissions) {
                                ArcadeButton(
                                    onClick = onRequestBtPermissions,
                                    topColor = SkyTop,
                                    bottomColor = SkyBottom,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Grant Bluetooth Permission", fontFamily = FredokaFontFamily, fontSize = 14.sp, color = WarmWhite)
                                }
                            } else if (!btState.bluetoothEnabled) {
                                ArcadeButton(
                                    onClick = onRequestEnableBt,
                                    topColor = SkyTop,
                                    bottomColor = SkyBottom,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Turn On Bluetooth", fontFamily = FredokaFontFamily, fontSize = 14.sp, color = WarmWhite)
                                }
                            } else {
                                // Co-op Ally vs PvP Duel Mode Selector
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ArcadeButton(
                                        onClick = { onSetCoopAllies(true) },
                                        topColor = if (btState.coopAllies) EmeraldTop else WellBg,
                                        bottomColor = if (btState.coopAllies) EmeraldBottom else WellBg,
                                        modifier = Modifier.weight(1f).testTag("bt_mode_coop")
                                    ) {
                                        Text(
                                            "Co-op Allies",
                                            fontFamily = FredokaFontFamily,
                                            fontSize = 13.sp,
                                            color = if (btState.coopAllies) EmeraldDarkText else WarmWhite,
                                            maxLines = 1
                                        )
                                    }
                                    ArcadeButton(
                                        onClick = {
                                            onSetCoopAllies(false)
                                            onSetFriendsOnly(true)
                                        },
                                        topColor = if (!btState.coopAllies) ArcadeOrangeTop else WellBg,
                                        bottomColor = if (!btState.coopAllies) ArcadeOrangeBottom else WellBg,
                                        modifier = Modifier.weight(1f).testTag("bt_mode_pvp")
                                    ) {
                                        Text("PvP Duel", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = WarmWhite, maxLines = 1)
                                    }
                                }

                                // Bots Toggle: With Bots or Friends Only (No Bots)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ArcadeButton(
                                        onClick = { onSetFriendsOnly(false) },
                                        topColor = if (!btState.friendsOnly) SkyTop else WellBg,
                                        bottomColor = if (!btState.friendsOnly) SkyBottom else WellBg,
                                        modifier = Modifier.weight(1f).testTag("bt_bots_on")
                                    ) {
                                        Text("With Bots", fontFamily = FredokaFontFamily, fontSize = 12.5.sp, color = WarmWhite, maxLines = 1)
                                    }
                                    ArcadeButton(
                                        onClick = { onSetFriendsOnly(true) },
                                        topColor = if (btState.friendsOnly) VioletAccent else WellBg,
                                        bottomColor = if (btState.friendsOnly) VioletAccent else WellBg,
                                        modifier = Modifier.weight(1f).testTag("bt_bots_off")
                                    ) {
                                        Text("No Bots", fontFamily = FredokaFontFamily, fontSize = 12.5.sp, color = WarmWhite, maxLines = 1)
                                    }
                                }

                                Text(
                                    text = when {
                                        btState.coopAllies && !btState.friendsOnly -> "Co-op Allies · With Bots: Team up with your friend against bots."
                                        btState.coopAllies -> "Co-op Allies · No Bots: Practice together with no bots."
                                        btState.friendsOnly -> "PvP Duel · No Bots: Fight only your connected friend (zero bots)."
                                        else -> "PvP Duel · With Bots: Battle your friend plus arena bots."
                                    },
                                    fontSize = 11.5.sp,
                                    color = MutedSlate
                                )

                                if (btState.connectionState == BtConnectionState.CONNECTED) {
                                    Surface(
                                        color = EmeraldTop.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.5.dp, EmeraldTop.copy(alpha = 0.75f)),
                                        modifier = Modifier.fillMaxWidth().testTag("bt_connected_peer_card")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.BluetoothConnected,
                                                contentDescription = "Connected friend",
                                                tint = EmeraldTop,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Connected: ${btState.connectedPeerName ?: "Friend"}",
                                                    fontFamily = FredokaFontFamily,
                                                    fontSize = 13.5.sp,
                                                    color = WarmWhite,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${if (btState.coopAllies) "Co-op Allies" else "PvP Duel"} · ${if (btState.friendsOnly) "No Bots" else "With Bots"}",
                                                    fontSize = 11.sp,
                                                    color = EmeraldTop,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        ArcadeButton(
                                            onClick = onStartBtMatch,
                                            topColor = EmeraldTop,
                                            bottomColor = EmeraldBottom,
                                            modifier = Modifier.weight(1.4f).testTag("bt_start_match_button")
                                        ) {
                                            Text("Start BT Match", fontFamily = FredokaFontFamily, fontSize = 14.sp, color = EmeraldDarkText, maxLines = 1)
                                        }
                                        ArcadeButton(
                                            onClick = onDisconnectBt,
                                            topColor = RosePanelBg,
                                            bottomColor = RosePanelBg,
                                            modifier = Modifier.weight(1f).testTag("bt_disconnect_button")
                                        ) {
                                            Text("Disconnect", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = RoseDanger, maxLines = 1)
                                        }
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        ArcadeButton(
                                            onClick = onHostBluetooth,
                                            topColor = EmeraldTop,
                                            bottomColor = EmeraldBottom,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Host Arena", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = EmeraldDarkText, maxLines = 1)
                                        }
                                        ArcadeButton(
                                            onClick = onMakeDiscoverable,
                                            topColor = CardBgHover,
                                            bottomColor = CardBg,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Visible", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = WarmWhite, maxLines = 1)
                                        }
                                        ArcadeButton(
                                            onClick = onScanBluetooth,
                                            topColor = SkyTop,
                                            bottomColor = SkyBottom,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Scan", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = WarmWhite, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val combinedDevices = remember(btState.discoveredDevices, btState.pairedDevices) {
                        val seen = HashSet<String>()
                        (btState.discoveredDevices + btState.pairedDevices).filter { seen.add(it.address) }
                    }
                    if (btState.hasPermissions && btState.bluetoothEnabled) {
                        Text(
                            text = if (combinedDevices.isEmpty()) "NEARBY & PAIRED DEVICES (NONE YET)" else "NEARBY & PAIRED DEVICES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = SubtleSlate
                        )
                        combinedDevices.forEach { dev ->
                            CartoonCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                        Text(dev.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WarmWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (dev.bonded) "Paired · ${dev.address}" else "Nearby · ${dev.address}", fontSize = 11.sp, color = MutedSlate)
                                    }
                                    ArcadeButton(
                                        onClick = { onConnectBtDevice(dev.address, dev.name) },
                                        topColor = SkyTop,
                                        bottomColor = SkyBottom
                                    ) {
                                        Text("Connect", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = WarmWhite)
                                    }
                                }
                            }
                        }
                    }
                }
    }
}
