package io.github.xpertsavenue.ridevault.driver.ftms

import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Ein Rudertraining hat kein GPS. Als Ziel dient deshalb eine gedachte Strecke über offenes Wasser: Die gerudertenen Kilometer
 * laufen auf dem Großkreis zwischen zwei Orten, und die Spur des gespeicherten Trainings liegt auf dieser Linie.
 */
class RowingGoal(
    val id: String,
    /** Orte, z. B. "Dover → Calais". Die Bezeichnung des Gewässers kommt aus den Texten der App. */
    val places: String,
    fromLat: Double, fromLon: Double, toLat: Double, toLon: Double,
) {
    private val a = vec(fromLat, fromLon)
    private val b = vec(toLat, toLon)
    private val angle = acos((a[0] * b[0] + a[1] * b[1] + a[2] * b[2]).coerceIn(-1.0, 1.0))

    /** Länge der Strecke in Kilometern (Luftlinie). */
    val lengthKm: Double = angle * EARTH_KM

    /** Position nach [km] Kilometern; hinter dem Ziel geht es zurück zum Start (hin und her). */
    fun positionAt(km: Double): Pair<Double, Double> {
        val cycle = 2 * lengthKm
        val m = ((km % cycle) + cycle) % cycle
        val d = if (m <= lengthKm) m else cycle - m
        val t = d / lengthKm
        val s = sin(angle)
        val ka = sin((1 - t) * angle) / s
        val kb = sin(t * angle) / s
        val x = ka * a[0] + kb * b[0]
        val y = ka * a[1] + kb * b[1]
        val z = ka * a[2] + kb * b[2]
        return Math.toDegrees(atan2(z, sqrt(x * x + y * y))) to Math.toDegrees(atan2(y, x))
    }

    private companion object {
        const val EARTH_KM = 6371.0
        fun vec(lat: Double, lon: Double): DoubleArray {
            val la = Math.toRadians(lat)
            val lo = Math.toRadians(lon)
            return doubleArrayOf(cos(la) * cos(lo), cos(la) * sin(lo), sin(la))
        }
    }
}

/** Die wählbaren Ziele, vom kürzesten zum längsten. Alle Linien verlaufen über Wasser. */
object RowingGoals {
    val all: List<RowingGoal> = listOf(
        RowingGoal("bodensee_cross", "Friedrichshafen → Romanshorn", 47.650, 9.470, 47.565, 9.380),
        RowingGoal("mueritz", "Waren → Rechlin", 53.519, 12.683, 53.310, 12.740),
        RowingGoal("channel", "Dover → Calais", 51.127, 1.313, 50.967, 1.855),
        RowingGoal("baltic", "Sassnitz → Trelleborg", 54.511, 13.642, 55.370, 13.157),
        RowingGoal("atlantic", "La Gomera → Antigua", 28.09, -17.11, 17.01, -61.77),
    )

    val default: RowingGoal get() = all.first()

    fun byId(id: String?): RowingGoal = all.firstOrNull { it.id == id } ?: default
}
