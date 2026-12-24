package com.example.system

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import kotlin.math.roundToInt

data class ObdDeviceOption(
    val name: String,
    val address: String
)

data class ObdTelemetry(
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val deviceName: String = "",
    val statusText: String = "OBD Bağlı Değil",
    val batteryVoltage: Float? = null,
    val rpm: Int? = null,
    val speedKmh: Int? = null,
    val coolantTempC: Int? = null,
    val engineLoadPct: Int? = null,
    val throttlePct: Int? = null,
    val intakeTempC: Int? = null,
    val fuelLevelPct: Int? = null,
    val estimatedGear: String = "--"
)

/**
 * Real ELM327 Bluetooth SPP (RFCOMM) OBD-II reader.
 * Polls live battery voltage (ATRV), RPM (010C), speed (010D), coolant temp (0105),
 * engine load (0104), throttle (0111), intake air temp (010F), and fuel level (012F).
 * Never emits simulated/fake readings when disconnected.
 */
class ObdBluetoothManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val sppUuid: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? get() = bluetoothManager?.adapter

    private val _telemetry = MutableStateFlow(ObdTelemetry())
    val telemetry: StateFlow<ObdTelemetry> = _telemetry.asStateFlow()

    private var socket: BluetoothSocket? = null
    private var pollJob: Job? = null

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBluetoothEnabled(): Boolean = runCatching { adapter?.isEnabled == true }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun listPairedDevices(): List<ObdDeviceOption> {
        if (!hasBluetoothPermission() || !isBluetoothEnabled()) return emptyList()
        return runCatching {
            adapter?.bondedDevices.orEmpty().map { dev: BluetoothDevice ->
                ObdDeviceOption(
                    name = dev.name?.trim()?.takeIf { it.isNotEmpty() } ?: "Bluetooth Cihazı",
                    address = dev.address.orEmpty()
                )
            }.sortedWith(
                compareByDescending<ObdDeviceOption> {
                    val n = it.name.lowercase()
                    n.contains("obd") || n.contains("elm") || n.contains("vgate") || n.contains("konnwei") || n.contains("car")
                }.thenBy { it.name.lowercase() }
            )
        }.getOrDefault(emptyList())
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String, displayName: String) {
        if (address.isBlank()) return
        if (!hasBluetoothPermission()) {
            _telemetry.value = ObdTelemetry(statusText = "Bluetooth izni gerekli")
            return
        }
        if (!isBluetoothEnabled()) {
            _telemetry.value = ObdTelemetry(statusText = "Bluetooth kapalı")
            return
        }

        disconnect()
        _telemetry.value = ObdTelemetry(
            isConnecting = true,
            deviceName = displayName,
            statusText = "$displayName bağlanıyor..."
        )

        pollJob = scope.launch(Dispatchers.IO) {
            var localSocket: BluetoothSocket? = null
            try {
                val device = adapter?.getRemoteDevice(address)
                    ?: throw IllegalStateException("Cihaz bulunamadı")
                runCatching { adapter?.cancelDiscovery() }
                localSocket = device.createRfcommSocketToServiceRecord(sppUuid)
                localSocket.connect()
                socket = localSocket

                val input = localSocket.inputStream
                val output = localSocket.outputStream

                // ELM327 basic init
                sendCommand(input, output, "ATZ", 600L)
                sendCommand(input, output, "ATE0", 200L)
                sendCommand(input, output, "ATL0", 200L)
                sendCommand(input, output, "ATS0", 200L)
                sendCommand(input, output, "ATH0", 200L)
                sendCommand(input, output, "ATSP0", 250L)

                _telemetry.value = ObdTelemetry(
                    isConnected = true,
                    isConnecting = false,
                    deviceName = displayName,
                    statusText = "OBD Bağlı ($displayName)"
                )

                var cycle = 0
                while (isActive && localSocket.isConnected) {
                    val rpmResp = sendCommand(input, output, "010C", 180L)
                    val speedResp = sendCommand(input, output, "010D", 160L)
                    val rpm = parseRpm(rpmResp)
                    val speed = parseSingleBytePid(speedResp, "410D")
                    val gear = estimateGear(rpm, speed)

                    var current = _telemetry.value.copy(
                        isConnected = true,
                        isConnecting = false,
                        deviceName = displayName,
                        statusText = "OBD Canlı • $displayName",
                        rpm = rpm ?: _telemetry.value.rpm,
                        speedKmh = speed ?: _telemetry.value.speedKmh,
                        estimatedGear = gear
                    )

                    if (cycle % 4 == 0) {
                        val voltResp = sendCommand(input, output, "ATRV", 180L)
                        val volt = parseVoltage(voltResp)
                        if (volt != null) current = current.copy(batteryVoltage = volt)

                        val coolantResp = sendCommand(input, output, "0105", 180L)
                        val coolant = parseSingleBytePid(coolantResp, "4105")?.minus(40)
                        if (coolant != null) current = current.copy(coolantTempC = coolant)
                    }

                    if (cycle % 6 == 0) {
                        val loadResp = sendCommand(input, output, "0104", 180L)
                        val load = parseSingleBytePid(loadResp, "4104")?.let { (it * 100f / 255f).roundToInt() }
                        if (load != null) current = current.copy(engineLoadPct = load)

                        val throttleResp = sendCommand(input, output, "0111", 180L)
                        val throttle = parseSingleBytePid(throttleResp, "4111")?.let { (it * 100f / 255f).roundToInt() }
                        if (throttle != null) current = current.copy(throttlePct = throttle)
                    }

                    if (cycle % 10 == 0) {
                        val intakeResp = sendCommand(input, output, "010F", 180L)
                        val intake = parseSingleBytePid(intakeResp, "410F")?.minus(40)
                        if (intake != null) current = current.copy(intakeTempC = intake)

                        val fuelResp = sendCommand(input, output, "012F", 180L)
                        val fuel = parseSingleBytePid(fuelResp, "412F")?.let { (it * 100f / 255f).roundToInt() }
                        if (fuel != null) current = current.copy(fuelLevelPct = fuel)
                    }

                    _telemetry.value = current
                    cycle++
                    delay(180L)
                }
            } catch (e: Exception) {
                runCatching { localSocket?.close() }
                socket = null
                _telemetry.value = ObdTelemetry(
                    isConnected = false,
                    isConnecting = false,
                    deviceName = displayName,
                    statusText = "OBD bağlantı kesildi"
                )
            }
        }
    }

    fun disconnect() {
        pollJob?.cancel()
        pollJob = null
        runCatching { socket?.close() }
        socket = null
        _telemetry.value = ObdTelemetry(statusText = "OBD Bağlı Değil")
    }

    private suspend fun sendCommand(
        input: InputStream,
        output: OutputStream,
        cmd: String,
        waitMs: Long
    ): String = withContext(Dispatchers.IO) {
        while (input.available() > 0) {
            input.skip(input.available().toLong())
        }
        output.write("$cmd\r".toByteArray(Charsets.US_ASCII))
        output.flush()
        val deadline = System.currentTimeMillis() + waitMs + 450L
        val sb = StringBuilder()
        val buf = ByteArray(128)
        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val read = input.read(buf)
                if (read > 0) {
                    val chunk = String(buf, 0, read, Charsets.US_ASCII)
                    sb.append(chunk)
                    if (chunk.contains('>')) break
                }
            } else {
                delay(20L)
            }
        }
        sb.toString().replace("\r", "").replace("\n", "").replace(">", "").replace(" ", "").trim()
    }

    private fun parseRpm(resp: String): Int? {
        val idx = resp.indexOf("410C", ignoreCase = true)
        if (idx < 0 || idx + 8 > resp.length) return null
        val a = resp.substring(idx + 4, idx + 6).toIntOrNull(16) ?: return null
        val b = resp.substring(idx + 6, idx + 8).toIntOrNull(16) ?: return null
        return ((a * 256) + b) / 4
    }

    private fun parseSingleBytePid(resp: String, header: String): Int? {
        val idx = resp.indexOf(header, ignoreCase = true)
        if (idx < 0 || idx + header.length + 2 > resp.length) return null
        return resp.substring(idx + header.length, idx + header.length + 2).toIntOrNull(16)
    }

    private fun parseVoltage(resp: String): Float? {
        val cleaned = resp.uppercase().replace("V", "").trim()
        val match = Regex("""\d{1,2}(\.\d{1,2})?""").find(cleaned) ?: return null
        return match.value.toFloatOrNull()?.takeIf { it in 5f..28f }
    }

    private fun estimateGear(rpm: Int?, speedKmh: Int?): String {
        if (rpm == null || speedKmh == null) return "--"
        if (speedKmh <= 2) return "N"
        val ratio = rpm.toFloat() / speedKmh.toFloat()
        return when {
            ratio > 95f -> "1"
            ratio > 62f -> "2"
            ratio > 43f -> "3"
            ratio > 32f -> "4"
            ratio > 25f -> "5"
            else -> "6"
        }
    }
}
