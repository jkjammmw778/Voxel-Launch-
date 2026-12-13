package com.example.data.network

import com.example.data.model.ServerPingResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets

/**
 * Implements Minecraft Java Edition Server List Ping (SLP) protocol (1.7+)
 * over raw TCP socket with VarInt framing.
 */
object MinecraftServerPinger {

    private val colorCodeRegex = Regex("§[0-9a-fA-Fk-oK-OrRxX]")

    suspend fun pingServer(host: String, port: Int = 25565): ServerPingResult =
        withContext(Dispatchers.IO) {
            val trimmedHost = host.trim()
            if (trimmedHost.isEmpty()) {
                return@withContext ServerPingResult(
                    isOnline = false,
                    errorMessage = "Empty host address"
                )
            }
            val validPort = port.coerceIn(1, 65535)
            val socket = Socket()
            try {
                val startConnect = System.currentTimeMillis()
                socket.soTimeout = 4500
                socket.connect(InetSocketAddress(trimmedHost, validPort), 4500)

                val out = DataOutputStream(socket.getOutputStream())
                val input = DataInputStream(socket.getInputStream())

                // 1. Handshake packet (0x00)
                val handshakeBytes = ByteArrayOutputStream()
                val handshakeOut = DataOutputStream(handshakeBytes)
                writeVarInt(handshakeOut, 0x00) // Packet ID
                writeVarInt(handshakeOut, 767) // Protocol 1.21.x
                writeString(handshakeOut, trimmedHost)
                handshakeOut.writeShort(validPort)
                writeVarInt(handshakeOut, 1) // Next state: Status

                writePacket(out, handshakeBytes.toByteArray())

                // 2. Status Request packet (0x00)
                val statusReq = byteArrayOf(0x00)
                writePacket(out, statusReq)
                out.flush()

                // 3. Status Response packet
                val packetLen = readVarInt(input)
                if (packetLen <= 0) {
                    return@withContext ServerPingResult(
                        isOnline = false,
                        errorMessage = "Invalid status packet length"
                    )
                }
                val packetId = readVarInt(input)
                if (packetId != 0x00) {
                    return@withContext ServerPingResult(
                        isOnline = false,
                        errorMessage = "Unexpected packet ID: $packetId"
                    )
                }

                val jsonLen = readVarInt(input)
                if (jsonLen <= 0 || jsonLen > 1024 * 1024) {
                    return@withContext ServerPingResult(
                        isOnline = false,
                        errorMessage = "Invalid status JSON payload"
                    )
                }
                val jsonBytes = ByteArray(jsonLen)
                input.readFully(jsonBytes)
                val jsonString = String(jsonBytes, StandardCharsets.UTF_8)

                var measuredLatency = (System.currentTimeMillis() - startConnect).coerceAtLeast(1L)

                // 4. Optional Ping/Pong packet (0x01) for accurate round-trip latency
                try {
                    val pingStart = System.currentTimeMillis()
                    val pingPayload = ByteArrayOutputStream()
                    val pingOut = DataOutputStream(pingPayload)
                    writeVarInt(pingOut, 0x01)
                    pingOut.writeLong(pingStart)
                    writePacket(out, pingPayload.toByteArray())
                    out.flush()

                    val pongLen = readVarInt(input)
                    if (pongLen > 0) {
                        val pongId = readVarInt(input)
                        if (pongId == 0x01) {
                            input.readLong()
                            measuredLatency = (System.currentTimeMillis() - pingStart).coerceAtLeast(1L)
                        }
                    }
                } catch (_: Exception) {
                    // Some proxies close immediately after status JSON; keep connect+status time.
                }

                parseStatusJson(jsonString, measuredLatency)
            } catch (e: Exception) {
                ServerPingResult(
                    isOnline = false,
                    errorMessage = e.localizedMessage ?: "Connection timed out"
                )
            } finally {
                try {
                    socket.close()
                } catch (_: Exception) {
                }
            }
        }

    private fun parseStatusJson(rawJson: String, latencyMs: Long): ServerPingResult {
        val root = JSONObject(rawJson)
        val versionObj = root.optJSONObject("version")
        val versionName = versionObj?.optString("name", "Unknown") ?: "Unknown"
        val protocol = versionObj?.optInt("protocol", 0) ?: 0

        val playersObj = root.optJSONObject("players")
        val online = playersObj?.optInt("online", 0) ?: 0
        val max = playersObj?.optInt("max", 0) ?: 0

        val descriptionVal = root.opt("description")
        val motdRaw = extractTextFromComponent(descriptionVal).trim()
        val motdClean = motdRaw.replace(colorCodeRegex, "").replace(Regex("\\s+"), " ").trim()

        return ServerPingResult(
            isOnline = true,
            latencyMs = latencyMs,
            motd = motdClean.ifEmpty { "Minecraft Java Server" },
            onlinePlayers = online,
            maxPlayers = max,
            versionName = versionName.replace(colorCodeRegex, "").trim(),
            protocolVersion = protocol
        )
    }

    private fun extractTextFromComponent(component: Any?): String {
        return when (component) {
            is String -> component
            is JSONObject -> {
                val sb = StringBuilder()
                sb.append(component.optString("text", ""))
                val extra = component.optJSONArray("extra")
                if (extra != null) {
                    sb.append(extractTextFromArray(extra))
                }
                sb.toString()
            }
            is JSONArray -> extractTextFromArray(component)
            else -> ""
        }
    }

    private fun extractTextFromArray(array: JSONArray): String {
        val sb = StringBuilder()
        for (i in 0 until array.length()) {
            sb.append(extractTextFromComponent(array.opt(i)))
        }
        return sb.toString()
    }

    private fun writePacket(out: DataOutputStream, data: ByteArray) {
        writeVarInt(out, data.size)
        out.write(data)
    }

    private fun writeString(out: DataOutputStream, text: String) {
        val bytes = text.toByteArray(StandardCharsets.UTF_8)
        writeVarInt(out, bytes.size)
        out.write(bytes)
    }

    private fun writeVarInt(out: DataOutputStream, value: Int) {
        var v = value
        while (true) {
            if ((v and 0x7F.inv()) == 0) {
                out.writeByte(v)
                return
            }
            out.writeByte((v and 0x7F) or 0x80)
            v = v ushr 7
        }
    }

    private fun readVarInt(input: DataInputStream): Int {
        var numRead = 0
        var result = 0
        var read: Int
        do {
            read = input.readUnsignedByte()
            val value = read and 0x7F
            result = result or (value shl (7 * numRead))
            numRead++
            if (numRead > 5) {
                throw IllegalStateException("VarInt is too big")
            }
        } while ((read and 0x80) != 0)
        return result
    }
}
