package io.github.xpertsavenue.ridevault.driver.ftms

import io.github.xpertsavenue.ridevault.device.RowerData

/**
 * "Rower Data" (Characteristic 0x2AD1) des Bluetooth-Standarddienstes Fitness Machine Service (0x1826).
 *
 * Aufbau nach der FTMS-Spezifikation: zwei Byte Flags (little endian), danach nur die Felder, deren Bit gesetzt ist, in dieser Reihenfolge.
 * Bit 0 ist umgekehrt: 0 = Schlagzahl und Schlagzähler sind enthalten.
 */
object RowerProtocol {
    const val SERVICE = "00001826"
    const val ROWER_DATA = "00002ad1"

    fun decode(data: ByteArray): RowerData? {
        if (data.size < 2) return null
        val flags = u16(data, 0)
        var pos = 2
        var broken = false

        fun need(n: Int): Boolean {
            if (broken || pos + n > data.size) { broken = true; return false }
            return true
        }
        fun u8(): Int? = if (need(1)) (data[pos].toInt() and 0xFF).also { pos += 1 } else null
        fun u16v(): Int? = if (need(2)) u16(data, pos).also { pos += 2 } else null
        fun s16(): Int? = u16v()?.let { it.toShort().toInt() }
        fun u24(): Int? = if (need(3)) (u16(data, pos) or ((data[pos + 2].toInt() and 0xFF) shl 16)).also { pos += 3 } else null
        fun has(bit: Int) = flags and (1 shl bit) != 0

        var strokeRate: Double? = null
        var strokeCount: Int? = null
        if (!has(0)) {
            strokeRate = u8()?.let { it / 2.0 }
            strokeCount = u16v()
        }
        val avgStrokeRate = if (has(1)) u8()?.let { it / 2.0 } else null
        val distance = if (has(2)) u24() else null
        val pace = if (has(3)) u16v() else null
        val avgPace = if (has(4)) u16v() else null
        val power = if (has(5)) s16() else null
        val avgPower = if (has(6)) s16() else null
        val resistance = if (has(7)) s16() else null
        var energy: Int? = null
        if (has(8)) {
            energy = u16v()
            u16v() // Energie pro Stunde
            u8() // Energie pro Minute
        }
        val heart = if (has(9)) u8() else null
        if (has(10)) u8() // Metabolisches Äquivalent
        val elapsed = if (has(11)) u16v() else null
        // Abgeschnittenes Paket: lieber verwerfen als halbe Werte zeigen
        if (broken) return null
        return RowerData(
            strokeRate = strokeRate, strokeCount = strokeCount?.takeIf { it > 0 }, avgStrokeRate = avgStrokeRate, distanceM = distance,
            // Pace 0 oder 0xFFFF heißt "kein Wert", Herzfrequenz 0 ebenso
            paceSec = pace?.takeIf { it in 1..0xFFFE }, avgPaceSec = avgPace?.takeIf { it in 1..0xFFFE },
            power = power, avgPower = avgPower, resistance = resistance?.takeIf { it > 0 }, energyKcal = energy?.takeIf { it != 0xFFFF },
            heartRate = heart?.takeIf { it in 1..254 }, elapsedSec = elapsed,
        )
    }

    private fun u16(d: ByteArray, i: Int) = (d[i].toInt() and 0xFF) or ((d[i + 1].toInt() and 0xFF) shl 8)
}
