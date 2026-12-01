package io.github.xpertsavenue.ridevault.driver.ftms

import io.github.xpertsavenue.ridevault.device.RowerData
import io.github.xpertsavenue.ridevault.model.GpsPoint
import io.github.xpertsavenue.ridevault.model.Ride
import io.github.xpertsavenue.ridevault.model.RideSummary
import io.github.xpertsavenue.ridevault.model.Sample
import java.time.LocalDateTime

/**
 * Sammelt die Messwerte eines Rudertrainings (höchstens einer pro Sekunde) und macht daraus eine Fahrt.
 * Weil Rudern kein GPS hat, läuft die Spur über die Linie des [goal]; sie beginnt bei [startOffsetKm] auf dieser Strecke.
 */
class RowingWorkout(
    private val deviceKey: String,
    private val goal: RowingGoal = RowingGoals.default,
    private val startOffsetKm: Double = 0.0,
    private val start: LocalDateTime = LocalDateTime.now(),
    /**
     * Zählerstände des Geräts zu Beginn dieses Trainings. Das Gerät zählt Strecke und Energie weiter, auch wenn man
     * zwischendurch speichert; ein neues Training rechnet deshalb ab diesen Werten. Null = ab dem ersten Wert, den dieses Training
     * empfängt. Das gilt auch nach einem neuen Verbinden: Die Fahrzeit beginnt dann bei null, die Strecke muss es auch.
     */
    base: RowerData? = null,
) {
    // null = beim ersten Wert festlegen
    private var baseDist: Int? = base?.let { it.distanceM ?: 0 }
    private var baseEnergy: Int? = base?.let { it.energyKcal ?: 0 }

    private class Point(val second: Long, val data: RowerData, val distanceM: Double, val speedKmh: Double?)

    private val points = ArrayList<Point>()
    private var firstMs = 0L
    private var integratedM = 0.0

    /** Zuletzt gemeldete Strecke in Metern (0 vor dem ersten Wert). */
    val distanceM: Double get() = points.lastOrNull()?.distanceM ?: 0.0

    /**
     * Fahrzeit: Sekunden, in denen gerudert wurde (das Gerät meldet dann eine Zeit pro 500 m). Die Zeit des Geräts taugt dafür nicht:
     * Je nach Betriebsart zählt sie hoch oder von einem Vorgabewert herunter. Pausen zählen nicht mit.
     */
    var elapsedSec: Long = 0
        private set
    val sampleCount: Int get() = points.size
    /** Verbrauchte Energie in diesem Training. */
    val energyKcal: Int get() = points.lastOrNull()?.data?.energyKcal ?: 0

    /** true, sobald genug gerudert wurde, um das Training zu speichern (mindestens zwei Messpunkte und 10 m). */
    val worthSaving: Boolean get() = points.size >= 2 && distanceM >= 10.0 && elapsedSec >= 5

    fun add(raw: RowerData, timeMs: Long) {
        // Setzt das Gerät seine Zähler zurück (neuer Wert kleiner als der Ausgangswert), zählt das Training ab null
        var bd = baseDist ?: (raw.distanceM ?: 0)
        var be = baseEnergy ?: (raw.energyKcal ?: 0)
        if ((raw.distanceM ?: bd) < bd) bd = 0
        if ((raw.energyKcal ?: be) < be) be = 0
        baseDist = bd
        baseEnergy = be
        val data = raw.copy(
            distanceM = raw.distanceM?.minus(bd), energyKcal = raw.energyKcal?.minus(be),
            // Zeit pro 500 m von 0 heißt: steht
            paceSec = raw.paceSec?.takeIf { it > 0 },
        )
        if (points.isEmpty()) firstMs = timeMs
        val second = (timeMs - firstMs) / 1000
        val last = points.lastOrNull()
        if (last != null && second == last.second) return
        val speed = data.paceSec?.let { 1800.0 / it }
        // Lücken (z. B. Funkabriss) zählen höchstens fünf Sekunden
        if (last != null && speed != null) elapsedSec += (second - last.second).coerceAtMost(5)
        // Meldet das Gerät keine Strecke, wird sie aus der Geschwindigkeit berechnet
        integratedM += (speed ?: 0.0) / 3.6 * (if (last == null) 0L else second - last.second)
        val dist = data.distanceM?.toDouble() ?: integratedM
        points += Point(second, data, dist, speed)
    }

    /** Die Fahrt zum Training; null, wenn praktisch nichts gerudert wurde (unter 10 m oder weniger als zwei Messpunkte). */
    fun toRide(): Ride? {
        if (!worthSaving) return null
        val duration = elapsedSec.toInt()
        val distKm = distanceM / 1000.0
        val track = points.map { p ->
            val (lat, lon) = goal.positionAt(startOffsetKm + p.distanceM / 1000.0)
            GpsPoint(start.plusSeconds(p.second), lat, lon)
        }
        val samples = points.map { p ->
            Sample(
                speedKmh = p.speedKmh, distanceKm = p.distanceM / 1000.0, heartRate = p.data.heartRate,
                cadenceRpm = p.data.strokeRate?.let { Math.round(it).toInt() }, powerW = p.data.power,
            )
        }
        val speeds = points.mapNotNull { it.speedKmh }
        val hr = points.mapNotNull { it.data.heartRate }
        val cadence = points.mapNotNull { it.data.strokeRate }.filter { it > 0 }
        val power = points.mapNotNull { it.data.power }.filter { it >= 0 }
        return Ride(
            deviceKey = deviceKey, startTime = start,
            summary = RideSummary(
                durationSeconds = duration, distanceKm = distKm,
                avgSpeedKmh = if (duration > 0) distKm / (duration / 3600.0) else null,
                maxSpeedKmh = speeds.maxOrNull(),
                avgHeartRate = hr.takeIf { it.isNotEmpty() }?.average()?.toInt(), maxHeartRate = hr.maxOrNull(),
                avgCadenceRpm = cadence.takeIf { it.isNotEmpty() }?.average()?.let { Math.round(it).toInt() },
                maxCadenceRpm = cadence.maxOrNull()?.let { Math.round(it).toInt() },
                calories = points.mapNotNull { it.data.energyKcal }.lastOrNull(),
                avgPowerW = power.takeIf { it.isNotEmpty() }?.average()?.toInt(), maxPowerW = power.maxOrNull(),
            ),
            track = track, samples = samples,
        )
    }
}
