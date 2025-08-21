package com.automatizaay.fitblue.ble

object BleWatchProtocol {

    private fun be16(v: Int) = byteArrayOf(((v ushr 8) and 0xFF).toByte(), (v and 0xFF).toByte())

    private fun frame(id: Int, sub: Int, payload: ByteArray = byteArrayOf()): ByteArray {
        val pp = payload.size
        val ll = 5 + pp
        return byteArrayOf(0xCD.toByte()) +
                be16(ll) +
                byteArrayOf(id.toByte(), 0x01, sub.toByte()) +
                be16(pp) +
                payload
    }

    /** Find/Vibrar — SUB 0x0B (1=ON, 0=OFF) */
    fun findDevice(on: Boolean): ByteArray =
        frame(0x12, 0x0B, byteArrayOf(if (on) 0x01 else 0x00))

    /** Alias (muitos firmwares tratam igual ao Find) */
    fun setVibrationMode(on: Boolean): ByteArray = findDevice(on)

    /** Backlight ON/OFF — SUB 0x14 (1=ON, 0=OFF)  */
    fun setBacklight(on: Boolean): ByteArray =
        frame(0x12, 0x14, byteArrayOf(if (on) 0x01 else 0x00))

    /** Bateria (workaround comum: dados de teste) — SUB 0x10 */
    fun requestBatteryLevel(): ByteArray =
        frame(0x12, 0x10, byteArrayOf(0x01))

    fun setQuietHours(
        enabled: Boolean,
        startHour: Int, startMinute: Int,
        endHour: Int,   endMinute: Int
    ): ByteArray {
        val start = (startHour.coerceIn(0, 23) * 60) + startMinute.coerceIn(0, 59)
        val end   = (endHour.coerceIn(0, 23) * 60) + endMinute.coerceIn(0, 59)

        fun hi(x: Int) = ((x ushr 8) and 0xFF).toByte()
        fun lo(x: Int) = (x and 0xFF).toByte()

        return byteArrayOf(
            0xCD.toByte(), 0x00,
            0x0A,                // length conforme seu exemplo
            0x12,                // comando
            if (enabled) 0x01 else 0x00, // status
            0x14, 0x00, 0x05, 0x01,      // campos fixos
            hi(start), lo(start),
            hi(end),   lo(end)
        )
    }
}
