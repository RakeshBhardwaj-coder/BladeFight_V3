package com.example.multiplayer

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.CustomFaceConfig
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.util.UUID

data class BtDeviceItem(
    val name: String,
    val address: String,
    val bonded: Boolean
)

enum class BtConnectionState {
    IDLE,
    HOSTING,
    SCANNING,
    CONNECTING,
    CONNECTED
}

data class BluetoothUiState(
    val supported: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val hasPermissions: Boolean = false,
    val connectionState: BtConnectionState = BtConnectionState.IDLE,
    val isHost: Boolean = false,
    val coopAllies: Boolean = false,
    val friendsOnly: Boolean = false,
    val connectedPeerName: String? = null,
    val statusMessage: String = "Ready for Bluetooth Local Play",
    val pairedDevices: List<BtDeviceItem> = emptyList(),
    val discoveredDevices: List<BtDeviceItem> = emptyList()
)

sealed class BtGamePacket {
    data class Hello(
        val playerName: String
    ) : BtGamePacket()
    data class StartMatch(
        val mapId: String,
        val coopAllies: Boolean,
        val hostName: String,
        val friendsOnly: Boolean = false
    ) : BtGamePacket()
    data class PlayerState(
        val x: Float,
        val y: Float,
        val vx: Float,
        val vy: Float,
        val aimAngle: Float,
        val swordCount: Int,
        val score: Int,
        val kills: Int,
        val alive: Boolean,
        val boosting: Boolean,
        val dashing: Boolean,
        val parrying: Boolean,
        val skinId: String,
        val name: String,
        val characterId: String = "frost_warden",
        val colorTheme: String = "",
        val deathMessage: String = "Good fight!",
        val customFace: CustomFaceConfig? = null
    ) : BtGamePacket()
}

class BluetoothMultiplayerManager(private val context: Context) {
    companion object {
        private val SERVICE_UUID: UUID = UUID.fromString("6b41c2e8-91b7-4e2f-b88f-1c9d4e5a7f01")
        private const val SERVICE_NAME = "BladeFightArena"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = btManager?.adapter

    private val _state = MutableStateFlow(
        BluetoothUiState(
            supported = adapter != null,
            bluetoothEnabled = adapter?.isEnabled == true
        )
    )
    val state: StateFlow<BluetoothUiState> = _state.asStateFlow()

    private val _incomingPackets = MutableSharedFlow<BtGamePacket>(extraBufferCapacity = 64)
    val incomingPackets: SharedFlow<BtGamePacket> = _incomingPackets.asSharedFlow()

    private var serverSocket: BluetoothServerSocket? = null
    private var activeSocket: BluetoothSocket? = null
    private var writer: BufferedWriter? = null
    private var acceptJob: Job? = null
    private var readerJob: Job? = null
    private var discoveryRegistered = false

    private val discoveryReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (!hasPermissions()) return
            when (intent?.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                    if (device != null && !device.address.isNullOrBlank()) {
                        val safeName = try { device.name?.takeIf { it.isNotBlank() } } catch (_: Throwable) { null }
                            ?: "Android (${device.address.takeLast(5)})"
                        val bonded = try { device.bondState == BluetoothDevice.BOND_BONDED } catch (_: Throwable) { false }
                        val item = BtDeviceItem(safeName, device.address, bonded)
                        val cur = _state.value.discoveredDevices
                        if (cur.none { it.address == item.address }) {
                            _state.value = _state.value.copy(discoveredDevices = cur + item)
                        }
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    if (_state.value.connectionState == BtConnectionState.SCANNING) {
                        _state.value = _state.value.copy(
                            connectionState = BtConnectionState.IDLE,
                            statusMessage = if (_state.value.discoveredDevices.isEmpty()) {
                                "No new nearby devices found — try Paired Devices"
                            } else {
                                "Found ${_state.value.discoveredDevices.size} nearby device(s)"
                            }
                        )
                    }
                }
            }
        }
    }

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_ADVERTISE
            )
        } else {
            arrayOf(
                Manifest.permission.BLUETOOTH,
                Manifest.permission.BLUETOOTH_ADMIN,
                Manifest.permission.ACCESS_FINE_LOCATION
            )
        }
    }

    fun hasPermissions(): Boolean {
        return requiredPermissions().all { perm ->
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshStatus() {
        val perms = hasPermissions()
        val enabled = adapter?.isEnabled == true
        val paired = if (perms && enabled && adapter != null) {
            try {
                adapter.bondedDevices.orEmpty().map { dev ->
                    BtDeviceItem(
                        name = dev.name?.ifBlank { null } ?: "Device ${dev.address.takeLast(5)}",
                        address = dev.address,
                        bonded = true
                    )
                }.sortedBy { it.name }
            } catch (_: Throwable) {
                emptyList()
            }
        } else {
            emptyList()
        }
        _state.value = _state.value.copy(
            supported = adapter != null,
            bluetoothEnabled = enabled,
            hasPermissions = perms,
            pairedDevices = paired
        )
    }

    fun setCoopAllies(coop: Boolean) {
        _state.value = _state.value.copy(
            coopAllies = coop
        )
    }

    fun setFriendsOnly(friendsOnly: Boolean) {
        _state.value = _state.value.copy(friendsOnly = friendsOnly)
    }

    fun sendHello(playerName: String) {
        if (_state.value.connectionState != BtConnectionState.CONNECTED) return
        val safeName = playerName.replace("|", "").trim().take(20)
        if (safeName.isNotBlank()) {
            sendLine("HELLO|$safeName")
        }
    }

    @SuppressLint("MissingPermission")
    fun startHosting() {
        refreshStatus()
        val bt = adapter
        if (bt == null || !bt.isEnabled || !hasPermissions()) {
            _state.value = _state.value.copy(statusMessage = "Enable Bluetooth & grant Nearby Devices permission first")
            return
        }
        disconnect(keepStatus = true)
        _state.value = _state.value.copy(
            connectionState = BtConnectionState.HOSTING,
            isHost = true,
            statusMessage = "Hosting Bluetooth Arena... waiting for friend to join"
        )
        acceptJob = scope.launch {
            try {
                val srv = bt.listenUsingRfcommWithServiceRecord(SERVICE_NAME, SERVICE_UUID)
                serverSocket = srv
                val sock = srv.accept()
                try { srv.close() } catch (_: Throwable) {}
                serverSocket = null
                if (sock != null) {
                    val peerName = try { sock.remoteDevice?.name?.ifBlank { null } } catch (_: Throwable) { null } ?: "Bluetooth Warrior"
                    onConnected(sock, peerName, isHost = true)
                }
            } catch (e: Throwable) {
                if (isActive && _state.value.connectionState == BtConnectionState.HOSTING) {
                    _state.value = _state.value.copy(
                        connectionState = BtConnectionState.IDLE,
                        statusMessage = "Bluetooth host stopped (${e.message ?: "cancelled"})"
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startScan() {
        refreshStatus()
        val bt = adapter
        if (bt == null || !bt.isEnabled || !hasPermissions()) {
            _state.value = _state.value.copy(statusMessage = "Enable Bluetooth & grant permissions to scan")
            return
        }
        try {
            if (!discoveryRegistered) {
                val filter = IntentFilter().apply {
                    addAction(BluetoothDevice.ACTION_FOUND)
                    addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(discoveryReceiver, filter, Context.RECEIVER_EXPORTED)
                } else {
                    context.registerReceiver(discoveryReceiver, filter)
                }
                discoveryRegistered = true
            }
            if (bt.isDiscovering) bt.cancelDiscovery()
            _state.value = _state.value.copy(
                connectionState = BtConnectionState.SCANNING,
                discoveredDevices = emptyList(),
                statusMessage = "Scanning nearby Bluetooth hosts..."
            )
            bt.startDiscovery()
        } catch (e: Throwable) {
            _state.value = _state.value.copy(
                connectionState = BtConnectionState.IDLE,
                statusMessage = "Scan error: ${e.message ?: "unavailable"}"
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToDevice(address: String, displayName: String) {
        refreshStatus()
        val bt = adapter
        if (bt == null || !bt.isEnabled || !hasPermissions()) {
            _state.value = _state.value.copy(statusMessage = "Bluetooth unavailable or permission missing")
            return
        }
        disconnect(keepStatus = true)
        _state.value = _state.value.copy(
            connectionState = BtConnectionState.CONNECTING,
            isHost = false,
            statusMessage = "Connecting to $displayName..."
        )
        acceptJob = scope.launch {
            try {
                try {
                    if (bt.isDiscovering) bt.cancelDiscovery()
                } catch (_: Throwable) {}
                val device = bt.getRemoteDevice(address)
                val sock = device.createRfcommSocketToServiceRecord(SERVICE_UUID)
                sock.connect()
                onConnected(sock, displayName, isHost = false)
            } catch (e: Throwable) {
                _state.value = _state.value.copy(
                    connectionState = BtConnectionState.IDLE,
                    statusMessage = "Could not connect to $displayName (make sure Host Room is open)"
                )
            }
        }
    }

    private fun onConnected(socket: BluetoothSocket, peerName: String, isHost: Boolean) {
        activeSocket = socket
        writer = BufferedWriter(OutputStreamWriter(socket.outputStream))
        _state.value = _state.value.copy(
            connectionState = BtConnectionState.CONNECTED,
            isHost = isHost,
            connectedPeerName = peerName,
            statusMessage = "Connected to $peerName!"
        )
        readerJob = scope.launch {
            try {
                val reader = BufferedReader(InputStreamReader(socket.inputStream))
                while (isActive) {
                    val line = reader.readLine() ?: break
                    parsePacket(line)?.let { pkt ->
                        when (pkt) {
                            is BtGamePacket.Hello -> {
                                val clean = pkt.playerName.trim()
                                if (clean.isNotBlank()) {
                                    _state.value = _state.value.copy(
                                        connectedPeerName = clean,
                                        statusMessage = "Connected to $clean!"
                                    )
                                }
                            }
                            is BtGamePacket.StartMatch -> {
                                val cleanHost = pkt.hostName.trim()
                                _state.value = _state.value.copy(
                                    coopAllies = pkt.coopAllies,
                                    friendsOnly = pkt.friendsOnly,
                                    connectedPeerName = cleanHost.ifBlank { _state.value.connectedPeerName }
                                )
                            }
                            is BtGamePacket.PlayerState -> {
                                val cleanPeer = pkt.name.trim()
                                if (cleanPeer.isNotBlank() && _state.value.connectedPeerName != cleanPeer) {
                                    _state.value = _state.value.copy(connectedPeerName = cleanPeer)
                                }
                            }
                        }
                        _incomingPackets.tryEmit(pkt)
                    }
                }
            } catch (_: Throwable) {
            } finally {
                if (_state.value.connectionState == BtConnectionState.CONNECTED) {
                    disconnect()
                }
            }
        }
    }

    fun sendStartMatch(mapId: String, coopAllies: Boolean, hostName: String, friendsOnly: Boolean = false) {
        val safeName = hostName.replace("|", "").take(16)
        sendLine("START|$mapId|${if (coopAllies) 1 else 0}|$safeName|${if (friendsOnly) 1 else 0}")
    }

    fun sendPlayerState(pkt: BtGamePacket.PlayerState) {
        if (_state.value.connectionState != BtConnectionState.CONNECTED) return
        val safeName = pkt.name.replace("|", "").take(20)
        val safeTaunt = pkt.deathMessage.replace("|", "").take(60)
        val cf = pkt.customFace
        val line = buildString {
            append("STATE|")
            append(String.format(java.util.Locale.US, "%.1f|", pkt.x))
            append(String.format(java.util.Locale.US, "%.1f|", pkt.y))
            append(String.format(java.util.Locale.US, "%.1f|", pkt.vx))
            append(String.format(java.util.Locale.US, "%.1f|", pkt.vy))
            append(String.format(java.util.Locale.US, "%.3f|", pkt.aimAngle))
            append("${pkt.swordCount}|")
            append("${pkt.score}|")
            append("${pkt.kills}|")
            append("${if (pkt.alive) 1 else 0}|")
            append("${if (pkt.boosting) 1 else 0}|")
            append("${if (pkt.dashing) 1 else 0}|")
            append("${if (pkt.parrying) 1 else 0}|")
            append("${pkt.skinId.replace("|", "")}|")
            append("$safeName|")
            append("${pkt.characterId.replace("|", "")}|")
            append("${pkt.colorTheme.replace("|", "")}|")
            append("$safeTaunt|")
            if (cf != null && cf.enabled) {
                append("1|${cf.faceIndex}|${cf.eyeIndex}|${cf.mouthIndex}|")
                append(String.format(java.util.Locale.US, "%.2f|%.2f|%.2f|%.2f|", cf.eyeScale, cf.eyeY, cf.mouthScale, cf.mouthY))
                append(cf.faceTint.replace("|", ""))
            } else {
                append("0|0|11|0|1.00|0.00|1.00|0.00|none")
            }
        }
        sendLine(line)
    }

    private fun sendLine(line: String) {
        val w = writer ?: return
        scope.launch {
            try {
                synchronized(w) {
                    w.write(line)
                    w.newLine()
                    w.flush()
                }
            } catch (_: Throwable) {
            }
        }
    }

    private fun parsePacket(line: String): BtGamePacket? {
        return try {
            val parts = line.split("|")
            when (parts.firstOrNull()) {
                "HELLO" -> BtGamePacket.Hello(
                    playerName = parts.getOrNull(1)?.ifBlank { null } ?: "Friend"
                )
                "START" -> BtGamePacket.StartMatch(
                    mapId = parts.getOrNull(1) ?: "deep_moss",
                    coopAllies = (parts.getOrNull(2) == "1"),
                    hostName = parts.getOrNull(3) ?: "Host",
                    friendsOnly = (parts.getOrNull(4) == "1")
                )
                "STATE" -> {
                    val cfEnabled = parts.getOrNull(18) == "1"
                    val parsedFace = if (cfEnabled) {
                        CustomFaceConfig(
                            enabled = true,
                            faceIndex = parts.getOrNull(19)?.toIntOrNull() ?: 0,
                            eyeIndex = parts.getOrNull(20)?.toIntOrNull() ?: 11,
                            mouthIndex = parts.getOrNull(21)?.toIntOrNull() ?: 0,
                            eyeScale = parts.getOrNull(22)?.toFloatOrNull() ?: 1f,
                            eyeY = parts.getOrNull(23)?.toFloatOrNull() ?: 0f,
                            mouthScale = parts.getOrNull(24)?.toFloatOrNull() ?: 1f,
                            mouthY = parts.getOrNull(25)?.toFloatOrNull() ?: 0f,
                            faceTint = parts.getOrNull(26)?.ifBlank { null } ?: "none"
                        )
                    } else null
                    BtGamePacket.PlayerState(
                        x = parts[1].toFloat(),
                        y = parts[2].toFloat(),
                        vx = parts[3].toFloat(),
                        vy = parts[4].toFloat(),
                        aimAngle = parts[5].toFloat(),
                        swordCount = parts[6].toInt(),
                        score = parts[7].toInt(),
                        kills = parts[8].toInt(),
                        alive = parts[9] == "1",
                        boosting = parts[10] == "1",
                        dashing = parts[11] == "1",
                        parrying = parts[12] == "1",
                        skinId = parts.getOrNull(13) ?: "molten_edge",
                        name = parts.getOrNull(14) ?: "Friend",
                        characterId = parts.getOrNull(15)?.ifBlank { null } ?: "frost_warden",
                        colorTheme = parts.getOrNull(16) ?: "",
                        deathMessage = parts.getOrNull(17)?.ifBlank { null } ?: "Good fight!",
                        customFace = parsedFace
                    )
                }
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect(keepStatus: Boolean = false) {
        acceptJob?.cancel()
        readerJob?.cancel()
        try { serverSocket?.close() } catch (_: Throwable) {}
        try { activeSocket?.close() } catch (_: Throwable) {}
        try {
            if (hasPermissions() && adapter?.isDiscovering == true) adapter.cancelDiscovery()
        } catch (_: Throwable) {}
        serverSocket = null
        activeSocket = null
        writer = null
        _state.value = _state.value.copy(
            connectionState = BtConnectionState.IDLE,
            connectedPeerName = null,
            statusMessage = if (keepStatus) _state.value.statusMessage else "Disconnected from Bluetooth session"
        )
    }

    fun release() {
        disconnect()
        if (discoveryRegistered) {
            try { context.unregisterReceiver(discoveryReceiver) } catch (_: Throwable) {}
            discoveryRegistered = false
        }
        scope.cancel()
    }
}
