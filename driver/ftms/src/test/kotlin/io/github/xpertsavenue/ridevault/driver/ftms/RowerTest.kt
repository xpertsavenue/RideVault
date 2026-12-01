package io.github.xpertsavenue.ridevault.driver.ftms

import io.github.xpertsavenue.ridevault.device.RowerData
import io.github.xpertsavenue.ridevault.device.ScanInfo
import io.github.xpertsavenue.ridevault.model.haversineKm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RowerTest {
    private fun bytes(vararg v: Int) = ByteArray(v.size) { v[it].toByte() }

    @Test
    fun `decodes stroke rate, count, distance, pace and power`() {
        // Flags 0x002C: Strecke (Bit 2), Pace (Bit 3), Leistung (Bit 5); Bit 0 = 0 -> Schlagzahl und Schlagzähler
        val d = RowerProtocol.decode(bytes(0x2C, 0x00, 56, 0x0A, 0x00, 0xE8, 0x03, 0x00, 0x78, 0x00, 0xC8, 0x00))!!
        assertEquals(28.0, d.strokeRate)
        assertEquals(10, d.strokeCount)
        assertEquals(1000, d.distanceM)
        assertEquals(120, d.paceSec)
        assertEquals(200, d.power)
    }

    @Test
    fun `bit 0 set means no stroke fields`() {
        // Flags 0x0201: nur Herzfrequenz (Bit 9)
        val d = RowerProtocol.decode(bytes(0x01, 0x02, 142))!!
        assertNull(d.strokeRate)
        assertNull(d.strokeCount)
        assertEquals(142, d.heartRate)
    }

    @Test
    fun `decodes energy, heart rate and elapsed time in order`() {
        // Flags 0x0B01: Energie (Bit 8), Herzfrequenz (Bit 9), Zeit (Bit 11), Bit 0 = keine Schlagwerte
        val d = RowerProtocol.decode(bytes(0x01, 0x0B, 0x2A, 0x00, 0x00, 0x00, 0x05, 0x90, 0x2C, 0x01))!!
        assertEquals(42, d.energyKcal)
        assertEquals(144, d.heartRate)
        assertEquals(300, d.elapsedSec)
    }

    @Test
    fun `invalid markers are dropped and short data does not crash`() {
        val d = RowerProtocol.decode(bytes(0x08, 0x00, 20, 0x00, 0x00, 0xFF, 0xFF))
        assertNotNull(d)
        assertNull(d.paceSec)
        assertNull(RowerProtocol.decode(bytes(0x01)))
        assertNull(RowerProtocol.decode(bytes(0x2C, 0x00, 56)))
    }

    @Test
    fun `identifies only the supported rower`() {
        val driver = RowerDriver()
        assertNotNull(driver.identify(ScanInfo("(FTMS) RW-3863", "25:05:10:62:7F:6D")))
        assertNull(driver.identify(ScanInfo("(FTMS) RW-1234", "AA")))
        assertNull(driver.identify(ScanInfo(null, "AA")))
    }

    @Test
    fun `goals have plausible lengths and wrap back`() {
        val km = RowingGoals.all.associate { it.id to it.lengthKm }
        assertTrue(km.getValue("bodensee_cross") in 10.0..15.0, "$km")
        assertTrue(km.getValue("mueritz") in 20.0..28.0, "$km")
        assertTrue(km.getValue("channel") in 35.0..45.0, "$km")
        assertTrue(km.getValue("baltic") in 90.0..110.0, "$km")
        assertTrue(km.getValue("atlantic") in 4500.0..5000.0, "$km")
        assertEquals(km.values.sorted(), km.values.toList(), "vom kürzesten zum längsten")
        val g = RowingGoals.byId("channel")
        val (lat0, lon0) = g.positionAt(0.0)
        assertEquals(51.127, lat0, 0.01)
        assertEquals(1.313, lon0, 0.01)
        val (latEnd, lonEnd) = g.positionAt(g.lengthKm)
        assertEquals(50.967, latEnd, 0.01)
        assertEquals(1.855, lonEnd, 0.01)
        val (latBack, _) = g.positionAt(2 * g.lengthKm)
        assertEquals(51.127, latBack, 0.01)
        assertEquals("bodensee_cross", RowingGoals.byId("gibt-es-nicht").id)
    }

    @Test
    fun `workout becomes a ride along the sea route`() {
        val w = RowingWorkout("ftms:AA", RowingGoals.byId("atlantic"), 0.0)
        for (i in 0 until 60) {
            w.add(RowerData(strokeRate = 24.0, distanceM = i * 4, paceSec = 120, power = 150, heartRate = 130, elapsedSec = i, energyKcal = i / 6), 1_000_000L + i * 1000L)
        }
        // Zwei Werte in derselben Sekunde zählen einmal
        w.add(RowerData(distanceM = 999), 1_000_000L + 59_500L)
        val ride = assertNotNull(w.toRide())
        assertEquals(60, ride.track.size)
        assertEquals(60, ride.samples.size)
        assertEquals(236 / 1000.0, ride.summary.distanceKm!!, 1e-9)
        assertEquals(15.0, ride.summary.maxSpeedKmh!!, 1e-9)
        assertEquals(150, ride.summary.avgPowerW)
        assertEquals(24, ride.summary.avgCadenceRpm)
        // Die Spur ist so lang wie die gerudert Strecke
        val len = ride.track.zipWithNext().sumOf { (p, q) -> haversineKm(p, q) }
        assertEquals(0.236, len, 0.02)
    }

    @Test
    fun `a new workout counts from the device counters at its start`() {
        // Das Gerät steht nach dem Training bei 1000 m / 90 kcal und sendet diese Werte weiter
        val base = RowerData(distanceM = 1000, elapsedSec = 300, energyKcal = 90)
        val w = RowingWorkout("ftms:AA", base = base)
        for (i in 0 until 30) w.add(RowerData(distanceM = 1000, elapsedSec = 300, energyKcal = 90, paceSec = 0), i * 1000L)
        assertEquals(0.0, w.distanceM)
        assertTrue(!w.worthSaving, "Im Stand gibt es nichts zu speichern")
        // Es wird weitergerudert: nur die neuen Meter zählen
        for (i in 0 until 30) w.add(RowerData(distanceM = 1000 + i * 2, elapsedSec = 300 + i, energyKcal = 90 + i / 3, paceSec = 150), (30 + i) * 1000L)
        assertEquals(58.0, w.distanceM)
        assertEquals(30L, w.elapsedSec)
        assertEquals(9, w.energyKcal)
        assertTrue(w.worthSaving)
    }

    @Test
    fun `a fresh connection counts from the first value it receives`() {
        // Das Gerät hat vom letzten Training noch 800 m / 70 kcal gespeichert; die Fahrzeit der App beginnt bei null, die Strecke auch
        val w = RowingWorkout("ftms:AA")
        for (i in 0 until 10) w.add(RowerData(distanceM = 800 + i * 2, energyKcal = 70 + i / 3, paceSec = 150), i * 1000L)
        assertEquals(18.0, w.distanceM)
        assertEquals(3, w.energyKcal)
        assertEquals(9L, w.elapsedSec)
    }

    @Test
    fun `device counter reset starts the distance at zero`() {
        val w = RowingWorkout("ftms:AA", base = RowerData(distanceM = 1000, energyKcal = 90))
        w.add(RowerData(distanceM = 0, energyKcal = 0), 0L)
        w.add(RowerData(distanceM = 30, energyKcal = 4), 12_000L)
        assertEquals(30.0, w.distanceM)
        assertEquals(4, w.energyKcal)
    }

    @Test
    fun `moving time ignores the device clock and pauses`() {
        // Das Gerät zählt seine Zeit von 60 s herunter (Betriebsart mit Vorgabe); es zählt nur die Zeit mit Pace
        val w = RowingWorkout("ftms:AA")
        for (i in 0 until 20) w.add(RowerData(distanceM = i * 4, elapsedSec = 60 - i, paceSec = 180), i * 1000L)
        // 40 s Pause im Stand, dann ein Messwert
        for (i in 20 until 60) w.add(RowerData(distanceM = 76, elapsedSec = 40, paceSec = null), i * 1000L)
        for (i in 60 until 70) w.add(RowerData(distanceM = 76 + (i - 60) * 4, elapsedSec = 40 - (i - 60), paceSec = 180), i * 1000L)
        assertEquals(19L + 10L, w.elapsedSec)
        val ride = assertNotNull(w.toRide())
        assertEquals(29, ride.summary.durationSeconds)
        // 112 m in 29 s = 13,9 km/h
        assertEquals(112.0 / 29 * 3.6, ride.summary.avgSpeedKmh!!, 0.01)
    }

    @Test
    fun `tiny workouts yield no ride`() {
        val w = RowingWorkout("ftms:AA")
        w.add(RowerData(distanceM = 2), 0L)
        w.add(RowerData(distanceM = 3), 1000L)
        assertNull(w.toRide())
    }
}
