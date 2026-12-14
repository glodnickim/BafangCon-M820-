package com.test.bafangcon

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Aa55ReceiverTest {
    @Test
    fun incompleteFrameIsDiscardedOnReconnect() {
        val frames = mutableListOf<ByteArray>()
        val receiver = Aa55Receiver<Any> { frames.add(it) }
        val oldSession = Any()
        val newSession = Any()
        val oldFrame = frame(40)
        val newFrame = frame(77)

        receiver.session = oldSession
        receiver.receive(oldSession, oldFrame.copyOf(8))
        assertTrue(frames.isEmpty())
        receiver.session = null
        receiver.session = newSession
        receiver.receive(newSession, newFrame)

        assertEquals(1, frames.size)
        assertArrayEquals(newFrame, frames.single())
    }

    @Test
    fun notificationsFromOldSessionAreIgnored() {
        val frames = mutableListOf<ByteArray>()
        val receiver = Aa55Receiver<Any> { frames.add(it) }
        val oldSession = Any()
        val newSession = Any()
        val oldFrame = frame(40)
        val newFrame = frame(77)

        receiver.session = oldSession
        receiver.session = null
        receiver.session = newSession
        receiver.receive(newSession, newFrame.copyOf(8))
        receiver.receive(oldSession, oldFrame)
        receiver.receive(newSession, newFrame.copyOfRange(8, newFrame.size))

        assertEquals(1, frames.size)
        assertArrayEquals(newFrame, frames.single())
    }

    @Test
    fun assemblesSplitAndCombinedNotificationsInOrder() {
        val frames = mutableListOf<ByteArray>()
        val receiver = Aa55Receiver<Any> { frames.add(it) }
        val session = Any()
        val first = frame(40)
        val second = frame(77)
        receiver.session = session

        receiver.receive(session, first.copyOf(1))
        assertTrue(frames.isEmpty())
        receiver.receive(session, first.copyOfRange(1, first.size) + second)

        assertEquals(2, frames.size)
        assertArrayEquals(first, frames[0])
        assertArrayEquals(second, frames[1])
    }

    private fun frame(soc: Int): ByteArray {
        // BleRepository.parseCompleteFrame defines the response header and inverted sum.
        // RealtimeInfo reads state of charge at payload index 7.
        val payload = ByteArray(RealtimeInfo.MIN_PAYLOAD_SIZE).apply { this[7] = soc.toByte() }
        val body = byteArrayOf(payload.size.toByte(), 0x10, 0, 0x06, 0) + payload
        val checksum = body.sumOf { it.toInt() and 0xff }.inv() and 0xffff
        return byteArrayOf(0x55, 0xaa.toByte()) + body +
            byteArrayOf(checksum.toByte(), (checksum shr 8).toByte())
    }
}
