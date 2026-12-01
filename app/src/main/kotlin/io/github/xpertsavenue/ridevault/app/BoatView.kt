package io.github.xpertsavenue.ridevault.app

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

private class Streak(val x: Float, val y: Float, val lengthDp: Float, val far: Boolean)

/**
 * Das Boot von oben, gezeichnet aus Vektoren: Das Wasser zieht links und rechts am Rumpf vorbei, am Bug läuft eine Bugwelle,
 * und die Riemen schwingen im Takt der Schlagzahl. Je schneller [speedKmh], desto schneller strömt das Wasser und desto
 * breiter wird die Bugwelle; im Stand treibt es nur ganz langsam.
 */
@Composable
fun BoatView(speedKmh: Double, strokeRate: Double?, modifier: Modifier = Modifier) {
    val target by rememberUpdatedState(speedKmh.coerceIn(0.0, 25.0).toFloat())
    val rate by rememberUpdatedState((strokeRate ?: 0.0).toFloat())
    // Geglättete Geschwindigkeit: Das Wasser passt sich sanft an
    var smooth by remember { mutableFloatStateOf(0f) }
    // Strecke in dp, die das Wasser am Boot vorbeigezogen ist
    var flow by remember { mutableFloatStateOf(0f) }
    // Phase der Ruderschläge
    var oar by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val dt = ((now - last) / 1e9f).coerceAtMost(0.1f)
                    smooth += (target - smooth) * (1f - exp(-dt * 1.5f))
                    flow += dt * (6f + smooth * 16f)
                    oar += dt * (rate / 60f) * (2 * PI).toFloat()
                }
                last = now
            }
        }
    }
    val streaks = remember {
        val r = Random(7)
        List(40) { Streak(r.nextFloat(), r.nextFloat(), 16f + r.nextFloat() * 34f, r.nextBoolean()) }
    }
    val water = MaterialTheme.colorScheme.primary
    // Rumpf hell mit dunkler Kontur: In der Mitte steht die Geschwindigkeit, die auf beiden Farben lesbar bleiben muss
    val hullLine = MaterialTheme.colorScheme.onSurface
    val hullFill = MaterialTheme.colorScheme.surface
    val skin = MaterialTheme.colorScheme.tertiary

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val d = density
        val cx = w / 2
        drawRect(water.copy(alpha = 0.08f))

        // Wasserlinien links und rechts vom Rumpf, von vorn (oben) nach hinten (unten)
        for (s in streaks) {
            val len = s.lengthDp * d
            val lane = if (s.x < 0.5f) s.x / 0.5f * 0.36f else 0.64f + (s.x - 0.5f) / 0.5f * 0.36f
            val x = lane * w
            val speedFactor = if (s.far) 0.6f else 1f
            val y = ((s.y * (h + len) + flow * d * speedFactor) % (h + len)) - len
            val bend = (x - cx) * 0.05f
            val path = Path().apply {
                moveTo(x, y)
                quadraticTo(x + bend * 0.5f, y + len * 0.5f, x + bend, y + len)
            }
            drawPath(
                path, water.copy(alpha = if (s.far) 0.20f else 0.34f),
                style = Stroke(width = (if (s.far) 1.2f else 2f) * d, cap = StrokeCap.Round),
            )
        }

        val hw = 15f * d
        val bow = h * 0.06f
        val stern = h * 0.94f
        val seat = h * 0.74f
        val dash = PathEffect.dashPathEffect(floatArrayOf(12f * d, 10f * d), -flow * d * 1.4f)
        val strength = (0.18f + smooth / 25f * 0.5f).coerceAtMost(0.7f)

        // Bugwelle: zwei gestrichelte Linien, die nach hinten auseinanderlaufen
        val spread = hw + (12f + smooth * 2.6f) * d
        for (sign in listOf(-1f, 1f)) {
            drawLine(water.copy(alpha = strength), Offset(cx, bow + 2f * d), Offset(cx + sign * spread, seat), 2f * d, StrokeCap.Round, dash)
            drawLine(water.copy(alpha = strength * 0.6f), Offset(cx, bow + 2f * d), Offset(cx + sign * spread * 1.6f, stern), 1.5f * d, StrokeCap.Round, dash)
            // Heckwelle
            drawLine(water.copy(alpha = strength * 0.5f), Offset(cx + sign * hw * 0.6f, stern), Offset(cx + sign * (hw + 26f * d), h), 1.5f * d, StrokeCap.Round, dash)
        }

        // Riemen: schwingen mit der Schlagzahl, im Stand bleiben sie leicht angelegt
        val sweep = if (rate > 0f) sin(oar) * 0.5f else -0.15f
        val oarLen = minOf(w * 0.3f, 130f * d)
        for (sign in listOf(-1f, 1f)) {
            val px = cx + sign * hw
            val ex = px + sign * oarLen * cos(sweep)
            val ey = seat + oarLen * sin(sweep)
            drawLine(hullLine.copy(alpha = 0.6f), Offset(px, seat), Offset(ex, ey), 3f * d, StrokeCap.Round)
            val bx = ex + sign * 16f * d * cos(sweep)
            val by = ey + 16f * d * sin(sweep)
            drawLine(hullLine.copy(alpha = 0.8f), Offset(ex, ey), Offset(bx, by), 8f * d, StrokeCap.Round)
        }

        // Rumpf
        val body = Path().apply {
            moveTo(cx, bow)
            cubicTo(cx + hw, bow + h * 0.22f, cx + hw, stern - h * 0.2f, cx + hw * 0.7f, stern)
            lineTo(cx - hw * 0.7f, stern)
            cubicTo(cx - hw, stern - h * 0.2f, cx - hw, bow + h * 0.22f, cx, bow)
            close()
        }
        drawPath(body, hullFill.copy(alpha = 0.92f))
        drawPath(body, hullLine.copy(alpha = 0.75f), style = Stroke(width = 2f * d))
        drawLine(water.copy(alpha = 0.35f), Offset(cx, bow + 6f * d), Offset(cx, stern - 4f * d), 1.2f * d)
        // Man selbst: Schultern und Kopf auf dem Rollsitz
        drawLine(skin, Offset(cx - 9f * d, seat), Offset(cx + 9f * d, seat), 7f * d, StrokeCap.Round)
        drawCircle(skin, 5.5f * d, Offset(cx, seat + 1f * d))
    }
}
