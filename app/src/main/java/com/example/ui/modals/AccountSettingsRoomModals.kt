package com.example.ui.modals

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CoinTransactionEntity
import com.example.data.local.OpenRoomInfo
import com.example.engine.SpriteAtlasManager
import com.example.model.*
import com.example.multiplayer.BluetoothUiState
import com.example.multiplayer.BtConnectionState
import com.example.ui.theme.*
import kotlin.math.roundToInt


@Composable
fun RoomModal(
    initialTab: String,
    selectedMap: String,
    openRooms: List<OpenRoomInfo>,
    roomsLoading: Boolean,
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
    onRefreshRooms: () -> Unit,
    onStartFriendMatch: (Int, String, Boolean) -> Unit,
    onClose: () -> Unit
) {
    val isBluetoothMode = initialTab == "bluetooth"
    var tab by remember(initialTab) { mutableStateOf(if (isBluetoothMode) "bluetooth" else if (initialTab == "join") "join" else "create") }
    var allyBots by remember { mutableIntStateOf(2) }
    var onlineFriendsOnly by remember { mutableStateOf(true) }
    var codeInput by remember { mutableStateOf("") }
    val generatedCode = remember { (1..6).map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }.joinToString("") }

    ModalFrame(
        title = if (isBluetoothMode) "Local Play" else "Online Play",
        icon = if (isBluetoothMode) Icons.Rounded.Bluetooth else Icons.Rounded.Public,
        onClose = onClose
    ) {
        if (!isBluetoothMode) {
            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ArcadeButton(
                    onClick = { tab = "create" },
                    topColor = if (tab == "create") EmeraldTop else CardBg,
                    bottomColor = if (tab == "create") EmeraldBottom else CardBg,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = if (tab == "create") EmeraldDarkText else WarmWhite, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Squad", fontFamily = FredokaFontFamily, fontSize = 14.sp, color = if (tab == "create") EmeraldDarkText else WarmWhite, maxLines = 1)
                }
                ArcadeButton(
                    onClick = { tab = "join"; onRefreshRooms() },
                    topColor = if (tab == "join") ArcadeOrangeTop else CardBg,
                    bottomColor = if (tab == "join") ArcadeOrangeBottom else CardBg,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = WarmWhite, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Lobby", fontFamily = FredokaFontFamily, fontSize = 14.sp, color = WarmWhite, maxLines = 1)
                }
            }
        }

        when (tab) {
            "bluetooth" -> {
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
                                Text("This device/emulator has no Bluetooth radio — use Squad Bots or Online.", fontSize = 12.sp, color = RoseDanger)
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
                                        modifier = Modifier.weight(1f)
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
                                        onClick = { onSetCoopAllies(false) },
                                        topColor = if (!btState.coopAllies) ArcadeOrangeTop else WellBg,
                                        bottomColor = if (!btState.coopAllies) ArcadeOrangeBottom else WellBg,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("PvP Duel", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = WarmWhite, maxLines = 1)
                                    }
                                }

                                // Friends Only Toggle for Local Play (no random bots)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(WellBg)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("bt_friends_only_row"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Group, contentDescription = null, tint = EmeraldTop, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = if (btState.friendsOnly) "Friends Only (No Bots)" else "Friends + Bots",
                                            fontFamily = PoetsenOneFontFamily,
                                            fontSize = 12.5.sp,
                                            color = WarmWhite,
                                            maxLines = 1
                                        )
                                    }
                                    Switch(
                                        checked = btState.friendsOnly,
                                        onCheckedChange = onSetFriendsOnly,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = EmeraldDarkText,
                                            checkedTrackColor = EmeraldTop
                                        ),
                                        modifier = Modifier.testTag("bt_friends_only_switch")
                                    )
                                }

                                if (btState.connectionState == BtConnectionState.CONNECTED) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        ArcadeButton(
                                            onClick = onStartBtMatch,
                                            topColor = EmeraldTop,
                                            bottomColor = EmeraldBottom,
                                            modifier = Modifier.weight(1.4f)
                                        ) {
                                            Text("Start BT Match", fontFamily = FredokaFontFamily, fontSize = 14.sp, color = EmeraldDarkText, maxLines = 1)
                                        }
                                        ArcadeButton(
                                            onClick = onDisconnectBt,
                                            topColor = RosePanelBg,
                                            bottomColor = RosePanelBg,
                                            modifier = Modifier.weight(1f)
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

            "create" -> {
                CartoonCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Room Code: $generatedCode", fontFamily = JetBrainsMonoFamily, fontSize = 17.sp, fontWeight = FontWeight.Black, color = GoldPrimary)
                        Text("Select Allied Squadmates:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1, 2, 3, 4).forEach { count ->
                                ArcadeButton(
                                    onClick = { allyBots = count },
                                    topColor = if (allyBots == count) ArcadeOrangeTop else WellBg,
                                    bottomColor = if (allyBots == count) ArcadeOrangeBottom else WellBg,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("$count", fontFamily = JetBrainsMonoFamily, fontSize = 15.sp, color = WarmWhite)
                                }
                            }
                        }
                        // Friends Only Toggle for Online Play (no random enemy bots)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(WellBg)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("online_friends_only_row"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldTop, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (onlineFriendsOnly) "Friends Only (No Random Bots)" else "Friends + Arena Bots",
                                    fontFamily = PoetsenOneFontFamily,
                                    fontSize = 12.5.sp,
                                    color = WarmWhite,
                                    maxLines = 1
                                )
                            }
                            Switch(
                                checked = onlineFriendsOnly,
                                onCheckedChange = { onlineFriendsOnly = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = EmeraldDarkText,
                                    checkedTrackColor = EmeraldTop
                                ),
                                modifier = Modifier.testTag("online_friends_only_switch")
                            )
                        }
                        ArcadeButton(
                            onClick = { onStartFriendMatch(allyBots, generatedCode, onlineFriendsOnly) },
                            topColor = EmeraldTop,
                            bottomColor = EmeraldBottom,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (onlineFriendsOnly) "Launch Friends Only ($allyBots Allies)" else "Launch Squad Arena ($allyBots Allies)",
                                fontFamily = FredokaFontFamily,
                                fontSize = 14.5.sp,
                                color = EmeraldDarkText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CartoonCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Enter Invite Code", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MutedSlate)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CartoonWell(modifier = Modifier.weight(1f).height(48.dp)) {
                                    BasicTextField(
                                        value = codeInput,
                                        onValueChange = { codeInput = it.uppercase().take(12) },
                                        singleLine = true,
                                        cursorBrush = SolidColor(GoldPrimary),
                                        textStyle = TextStyle(color = WarmWhite, fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Black, fontSize = 15.sp),
                                        modifier = Modifier.fillMaxWidth().align(Alignment.CenterStart).padding(horizontal = 12.dp)
                                    )
                                }
                                ArcadeButton(
                                    onClick = { onStartFriendMatch(1, codeInput.ifBlank { generatedCode }, onlineFriendsOnly) },
                                    topColor = SkyTop,
                                    bottomColor = SkyBottom
                                ) {
                                    Text("Join", fontFamily = FredokaFontFamily, fontSize = 15.sp, color = WarmWhite)
                                }
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Live Server Rooms", fontFamily = FredokaFontFamily, fontSize = 15.sp, color = WarmWhite)
                        ArcadeButton(onClick = onRefreshRooms, topColor = CardBgHover, bottomColor = CardBg) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = SkyTop, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Refresh", fontSize = 13.sp, color = WarmWhite)
                        }
                    }

                    if (roomsLoading) {
                        Text("Scanning Colyseus matchmaking...", fontSize = 13.sp, color = MutedSlate)
                    } else if (openRooms.isEmpty()) {
                        CartoonWell(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No open server lobbies found right now — try Bluetooth Duo or Squad Bots!",
                                fontSize = 13.sp,
                                color = MutedSlate,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(openRooms, key = { it.roomId }) { room ->
                                CartoonCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text("${room.roomCode} · ${room.mapId}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = WarmWhite)
                                            Text("${room.clients}/${room.maxClients} Players", fontSize = 12.sp, color = MutedSlate)
                                        }
                                        ArcadeButton(onClick = { onStartFriendMatch(1, room.roomCode, onlineFriendsOnly) }) {
                                            Text("Battle", fontFamily = FredokaFontFamily, fontSize = 13.sp, color = WarmWhite)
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
}
