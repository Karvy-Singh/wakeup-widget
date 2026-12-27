package dev.wakeup

/** Shared wire format: WoL on UDP 9, or SLEEP\0 + six MAC bytes on UDP 40009. */
object Packets {
    fun mac(address: String): ByteArray {
        require(Regex("([0-9a-fA-F]{2}:){5}[0-9a-fA-F]{2}").matches(address)) {
            "Use a MAC address like AA:BB:CC:DD:EE:FF"
        }

        return address.split(":")
            .map { it.toInt(16).toByte() }
            .toByteArray()
    }

    fun validBroadcast(address: String): Boolean {
        val parts = address.split(".")
        val validOctets = parts.size == 4 && parts.all {
            it.matches(Regex("[0-9]{1,3}")) && it.toInt() in 0..255
        }

        if (!validOctets) {
            return false
        }

        return address == "255.255.255.255" || parts.first().toInt() in 1..223
    }

    fun wake(address: String): ByteArray {
        val mac = mac(address)
        val packet = ByteArray(102) { 0xFF.toByte() }

        repeat(16) { i ->
            mac.copyInto(packet, 6 + i * 6)
        }

        return packet
    }

    fun sleep(address: String): ByteArray {
        return "SLEEP\u0000".toByteArray(Charsets.US_ASCII) + mac(address)
    }
}
