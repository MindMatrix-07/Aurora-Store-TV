/*
 * Modified for Aurora Store TV on 2026-12-08.
 * SPDX-FileCopyrightText: 2026 Aurora Store TV contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.data.installer.adb
import java.io.DataInputStream
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.KeyPairGenerator
import java.security.Signature
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdbWireTest {
    @Test fun sequentialCommandsIgnoreDelayedClosesWithoutAcknowledgingThemAgain() {
        val key = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val worker = Executors.newSingleThreadExecutor()
        try {
            ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress()).use { server ->
                val peer = worker.submit {
                    server.accept().use { socket ->
                        socket.soTimeout = 10000
                        assertEquals(AdbWire.CNXN, read(socket).type)
                        send(socket, AdbWire.CNXN, 0x01000000, 4096)
                        var previousRemote = 0
                        var previousLocal = 0
                        repeat(3) { index ->
                            val open = read(socket)
                            assertEquals(AdbWire.OPEN, open.type)
                            val remote = index + 80
                            if (index == 1) {
                                send(socket, AdbWire.CLSE, previousRemote, previousLocal)
                            }
                            send(socket, AdbWire.OKAY, remote, open.a)
                            if (index == 2) {
                                send(socket, AdbWire.CLSE, previousRemote, previousLocal)
                            }
                            send(
                                socket,
                                AdbWire.WRTE,
                                remote,
                                open.a,
                                "result-$index".toByteArray()
                            )
                            assertEquals(AdbWire.OKAY, read(socket).type)
                            send(socket, AdbWire.CLSE, remote, open.a)
                            assertEquals(AdbWire.CLSE, read(socket).type)
                            previousRemote = remote
                            previousLocal = open.a
                        }
                    }
                }
                AdbWire().use { wire ->
                    wire.connect("127.0.0.1", server.localPort, key)
                    repeat(3) { index -> assertEquals("result-$index", wire.exec("echo $index")) }
                }
                peer.get(10, TimeUnit.SECONDS)
            }
        } finally {
            worker.shutdownNow()
        }
    }

    private data class Packet(val type: Int, val a: Int, val b: Int, val data: ByteArray)
    private fun read(socket: Socket): Packet {
        val input = DataInputStream(socket.getInputStream())
        val h = ByteArray(24)
        input.readFully(h)
        val fields = ByteBuffer.wrap(h).order(ByteOrder.LITTLE_ENDIAN)
        val type = fields.int
        val a = fields.int
        val b = fields.int
        val size = fields.int
        val checksum = fields.int
        assertEquals(type xor -1, fields.int)
        require(size in 0..65536)
        val bytes = ByteArray(size)
        input.readFully(bytes)
        assertEquals(checksum, bytes.sumOf { it.toInt() and 255 })
        return Packet(type, a, b, bytes)
    }
    private fun send(socket: Socket, type: Int, a: Int, b: Int, data: ByteArray = byteArrayOf()) {
        socket.getOutputStream().apply {
            write(
                ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN).putInt(type).putInt(a)
                    .putInt(b).putInt(data.size).putInt(
                        data.sumOf {
                            it.toInt() and 255
                        }
                    ).putInt(type xor -1).array()
            )
            write(data)
            flush()
        }
    }

    @Test fun signsAuthChallengeAndStreamsBinaryWithoutPtyConversion() {
        val key = KeyPairGenerator.getInstance("RSA").apply { initialize(2048) }.generateKeyPair()
        val bytes = ByteArray(19001) { (it % 256).toByte() }
        val apk = kotlin.io.path.createTempFile("adb-stream", ".apk").toFile().apply {
            writeBytes(bytes)
        }
        val worker = Executors.newSingleThreadExecutor()
        try {
            ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress()).use { server ->
                server.soTimeout = 10000
                val verification = worker.submit {
                    server.accept().use { socket ->
                        socket.soTimeout = 10000
                        assertEquals(AdbWire.CNXN, read(socket).type)
                        val token = ByteArray(20) { it.toByte() }
                        send(socket, AdbWire.AUTH, 1, 0, token)
                        val auth = read(socket)
                        assertEquals(AdbWire.AUTH, auth.type)
                        assertEquals(2, auth.a)
                        val prefix =
                            byteArrayOf(
                                0x30, 0x21, 0x30, 0x09, 0x06, 0x05, 0x2b, 0x0e,
                                0x03, 0x02, 0x1a, 0x05, 0x00, 0x04, 0x14
                            )
                        assertTrue(
                            Signature.getInstance("NONEwithRSA").run {
                                initVerify(key.public)
                                update(prefix + token)
                                verify(auth.data)
                            }
                        )
                        send(socket, AdbWire.CNXN, 0x01000000, 4096, "device::\u0000".toByteArray())
                        val opened = read(socket)
                        assertEquals(AdbWire.OPEN, opened.type)
                        assertTrue(
                            opened.data.toString(
                                Charsets.UTF_8
                            ).startsWith("exec:pm install-write")
                        )
                        send(socket, AdbWire.OKAY, 91, opened.a)
                        val received = java.io.ByteArrayOutputStream()
                        while (received.size() < bytes.size) {
                            val packet = read(socket)
                            assertEquals(AdbWire.WRTE, packet.type)
                            received.write(packet.data)
                            send(socket, AdbWire.OKAY, 91, opened.a)
                        }
                        assertArrayEquals(bytes, received.toByteArray())
                        send(socket, AdbWire.WRTE, 91, opened.a, "Success\n".toByteArray())
                        assertEquals(AdbWire.OKAY, read(socket).type)
                        send(socket, AdbWire.CLSE, 91, opened.a)
                        assertEquals(AdbWire.CLSE, read(socket).type)
                    }
                }
                AdbWire().use { wire ->
                    wire.connect("127.0.0.1", server.localPort, key)
                    assertEquals(
                        "Success",
                        wire.exec("pm install-write -S ${bytes.size} 5 split_0.apk -", apk)
                    )
                }
                verification.get(10, TimeUnit.SECONDS)
            }
        } finally {
            worker.shutdownNow()
            apk.delete()
        }
    }

    @Test fun validatesPacketMagicBeforeAllocatingPayload() {
        val worker = Executors.newSingleThreadExecutor()
        try {
            ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress()).use { server ->
                val peer = worker.submit {
                    server.accept().use { socket ->
                        read(socket)
                        socket.getOutputStream().write(ByteArray(24))
                    }
                }
                val key = KeyPairGenerator.getInstance("RSA").apply {
                    initialize(2048)
                }.generateKeyPair()
                var rejected = false
                try {
                    AdbWire().use { it.connect("127.0.0.1", server.localPort, key) }
                } catch (
                    _: IllegalStateException
                ) {
                    rejected = true
                }
                assertTrue(rejected)
                peer.get(10, TimeUnit.SECONDS)
            }
        } finally {
            worker.shutdownNow()
        }
    }
}
