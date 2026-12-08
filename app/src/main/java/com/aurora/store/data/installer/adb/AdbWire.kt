/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.installer.adb

import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.math.BigInteger
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyPair
import java.security.Signature
import java.security.interfaces.RSAPublicKey

/** Minimal legacy ADB TCP transport. No shell terminal, port discovery or debugging enablement. */
internal class AdbWire(private val socket: Socket = Socket()) : Closeable {
    companion object {
        fun command(text: String): Int = ByteBuffer.wrap(text.toByteArray(Charsets.US_ASCII))
            .order(ByteOrder.LITTLE_ENDIAN).int
        val CNXN = command("CNXN")
        val AUTH = command("AUTH")
        val OPEN = command("OPEN")
        val OKAY = command("OKAY")
        val WRTE = command("WRTE")
        val CLSE = command("CLSE")
        private val STLS = command("STLS")
        fun publicKey(key: RSAPublicKey): ByteArray {
            fun little(value: BigInteger): ByteArray {
                val bytes = value.toByteArray().reversedArray()
                return bytes.copyOf(256)
            }
            val n = key.modulus
            val word = BigInteger.ONE.shiftLeft(32)
            val out = ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN)
            out.putInt(64)
            out.putInt(n.mod(word).modInverse(word).negate().mod(word).toInt())
            out.put(little(n))
            out.put(little(BigInteger.ONE.shiftLeft(4096).mod(n)))
            out.putInt(key.publicExponent.toInt())
            return android.util.Base64.encode(out.array(), android.util.Base64.NO_WRAP) +
                " AuroraStoreTV\u0000".toByteArray()
        }
    }
    private data class Packet(val command: Int, val arg0: Int, val arg1: Int, val body: ByteArray)
    private var maxPayload = 4096
    private var nextId = 1
    private val completedStreams = linkedSetOf<Pair<Int, Int>>()

    private fun complete(remote: Int, local: Int) {
        completedStreams.add(remote to local)
        if (completedStreams.size > 32) completedStreams.remove(completedStreams.first())
        send(CLSE, local, remote)
    }

    /** adbd can acknowledge a close after the next service has already been opened. */
    private fun receiveForStream(): Packet {
        repeat(32) {
            val packet = receive()
            if (packet.command == CLSE &&
                completedStreams.any { (remote, local) ->
                    packet.arg1 == local && (packet.arg0 == remote || packet.arg0 == 0)
                }
            ) {
                // The completed stream has already been closed. Replying again creates a loop.
                return@repeat
            }
            return packet
        }
        throw IOException("Too many delayed ADB close packets")
    }
    private fun send(type: Int, a: Int, b: Int, data: ByteArray = byteArrayOf()) {
        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(type).putInt(a).putInt(b).putInt(data.size)
            .putInt(data.sumOf { it.toInt() and 255 }).putInt(type xor -1).array()
        socket.getOutputStream().apply {
            write(header)
            write(data)
            flush()
        }
    }
    private fun exact(input: InputStream, size: Int): ByteArray {
        val bytes = ByteArray(size)
        var offset = 0
        while (offset < size) {
            val read = input.read(bytes, offset, size - offset)
            if (read < 0) throw IOException("ADB connection closed")
            offset += read
        }
        return bytes
    }
    private fun receive(): Packet {
        val header = ByteBuffer.wrap(
            exact(socket.getInputStream(), 24)
        ).order(ByteOrder.LITTLE_ENDIAN)
        val type = header.int
        val a = header.int
        val b = header.int
        val length = header.int
        val checksum = header.int
        check(header.int == (type xor -1)) { "Invalid ADB packet" }
        require(length in 0..1_048_576) { "Invalid ADB payload size" }
        val body = exact(socket.getInputStream(), length)
        check(body.sumOf { it.toInt() and 255 } == checksum) { "ADB checksum mismatch" }
        return Packet(type, a, b, body)
    }
    private fun openSocket(host: String, port: Int, timeout: Int) {
        require(host.isNotBlank() && port in 1..65535)
        val address = java.net.InetAddress.getAllByName(host).firstOrNull {
            it.isLoopbackAddress || java.net.NetworkInterface.getByInetAddress(it) != null
        } ?: throw IOException("Use a loopback address or this STB's own network address")
        socket.connect(InetSocketAddress(address, port), timeout)
    }

    /** Identify an existing legacy endpoint without offering a key or requesting authorization. */
    fun probe(host: String, port: Int): Boolean = try {
        openSocket(host, port, 600)
        socket.soTimeout = 800
        send(CNXN, 0x01000000, 4096, "host::features=\u0000".toByteArray())
        val packet = receive()
        packet.command == CNXN ||
            (packet.command == AUTH && packet.arg0 == 1 && packet.body.size == 20)
    } catch (_: IOException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    } catch (_: IllegalStateException) {
        false
    }

    fun connect(host: String, port: Int, key: KeyPair) {
        openSocket(host, port, 8000)
        socket.soTimeout = 30000
        socket.tcpNoDelay = true
        send(CNXN, 0x01000000, 4096, "host::features=\u0000".toByteArray())
        var offeredKey = false
        var signed = false
        repeat(5) {
            val packet = receive()
            when (packet.command) {
                CNXN -> {
                    maxPayload = packet.arg1.coerceIn(1, 4096)
                    return
                }
                AUTH -> {
                    check(packet.arg0 == 1 && packet.body.size == 20) {
                        "Invalid ADB auth challenge"
                    }
                    if (!signed) {
                        val prefix =
                            byteArrayOf(
                                0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e,
                                0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14
                            )
                        val signature = Signature.getInstance("NONEwithRSA")
                        signature.initSign(key.private)
                        signature.update(prefix + packet.body)
                        send(AUTH, 2, 0, signature.sign())
                        signed = true
                    } else {
                        check(!offeredKey) {
                            "ADB authorization rejected. Approve Aurora's key on the STB."
                        }
                        send(AUTH, 3, 0, publicKey(key.public as RSAPublicKey))
                        offeredKey = true
                    }
                }
                STLS -> throw IOException(
                    "This endpoint requires wireless pairing/TLS. Use an authorized legacy ADB TCP endpoint."
                )
                else -> throw IOException("Unexpected ADB handshake")
            }
        }
        throw IOException("ADB authorization not completed")
    }

    /** exec service uses raw stdin, avoiding PTY newline transformations when streaming APK bytes. */
    fun exec(command: String, input: File? = null): String {
        require(!command.contains('\u0000'))
        val local = nextId++
        send(OPEN, local, 0, ("exec:" + command + "\u0000").toByteArray())
        val opened = receiveForStream()
        check(opened.command == OKAY && opened.arg1 == local) { "ADB exec service unavailable" }
        val remote = opened.arg0
        val output = java.io.ByteArrayOutputStream()
        fun readPacket(): Boolean {
            val p = receiveForStream()
            check(p.arg0 == remote && p.arg1 == local) { "Unexpected ADB stream" }
            when (p.command) {
                WRTE -> {
                    check(output.size() + p.body.size <= 65536) { "ADB command output too large" }
                    output.write(p.body)
                    send(OKAY, local, remote)
                }
                CLSE -> {
                    complete(remote, local)
                    return false
                }
                OKAY -> return true
                else -> throw IOException("Unexpected ADB response")
            }
            return true
        }
        if (input != null) {
            input.inputStream().use { file ->
                val buffer = ByteArray(maxPayload)
                while (true) {
                    val count = file.read(buffer)
                    if (count < 0) break
                    send(WRTE, local, remote, buffer.copyOf(count))
                    // Each stdin frame must be acknowledged. Early pm failure can write an error first.
                    while (true) {
                        val p = receiveForStream()
                        check(p.arg0 == remote && p.arg1 == local)
                        when (p.command) {
                            OKAY -> break
                            WRTE -> {
                                check(output.size() + p.body.size <= 65536)
                                output.write(p.body)
                                send(OKAY, local, remote)
                            }
                            CLSE -> {
                                complete(remote, local)
                                throw IOException(
                                    output.toString("UTF-8").ifBlank {
                                        "Install stream closed before all APK bytes were accepted"
                                    }
                                )
                            }
                            else -> throw IOException("Unexpected stdin response")
                        }
                    }
                }
            }
        }
        while (readPacket()) { /* Drain until daemon closes exec. */ }
        return output.toString("UTF-8").trim()
    }
    override fun close() {
        socket.close()
    }
}
