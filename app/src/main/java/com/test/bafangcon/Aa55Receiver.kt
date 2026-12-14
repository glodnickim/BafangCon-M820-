package com.test.bafangcon

import java.io.ByteArrayOutputStream

/** Assembles notifications using the AA55 response layout in BleRepository. */
internal class Aa55Receiver<Session : Any>(private val onFrame: (ByteArray) -> Unit) {
    private val pending = ByteArrayOutputStream()
    var session: Session? = null
        @Synchronized get
        @Synchronized set(value) {
            if (field !== value) pending.reset()
            field = value
        }

    @Synchronized
    fun receive(source: Session, bytes: ByteArray) {
        if (source !== session || bytes.isEmpty()) return
        pending.write(bytes)
        val data = pending.toByteArray()
        var offset = 0

        while (data.size - offset >= HEADER_SIZE) {
            if (data[offset] != START_FIRST || data[offset + 1] != START_SECOND) {
                offset++
                continue
            }
            val payloadSize = data[offset + LENGTH_INDEX].toInt() and 0xff
            val end = offset + HEADER_SIZE + payloadSize + TRAILER_SIZE
            if (end > data.size) break
            onFrame(data.copyOfRange(offset, end))
            offset = end
        }

        pending.reset()
        pending.write(data, offset, data.size - offset)
    }

    companion object {
        const val START_FIRST: Byte = 0x55
        const val START_SECOND: Byte = -0x56
        const val LENGTH_INDEX = 2
        const val HEADER_SIZE = 7
        const val TRAILER_SIZE = 2
    }
}
