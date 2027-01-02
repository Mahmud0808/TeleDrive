package com.drdisagree.teledrive.core.files

object TransportStream {

    private const val SYNC_BYTE: Byte = 0x47
    private const val PACKETS_TO_MATCH = 5
    private val PACKET_SIZES = intArrayOf(188, 192, 204)

    fun isPresentIn(head: ByteArray): Boolean =
        PACKET_SIZES.any { packetSize -> hasPackets(head, packetSize) }

    private fun hasPackets(head: ByteArray, packetSize: Int): Boolean {
        val lastStart = head.size - packetSize * (PACKETS_TO_MATCH - 1)

        return (0 until lastStart).any { start ->
            (0 until PACKETS_TO_MATCH).all { packet -> head[start + packet * packetSize] == SYNC_BYTE }
        }
    }
}
