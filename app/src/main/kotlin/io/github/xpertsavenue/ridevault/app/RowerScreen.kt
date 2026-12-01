package io.github.xpertsavenue.ridevault.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.xpertsavenue.ridevault.device.RowerData
import io.github.xpertsavenue.ridevault.driver.ftms.RowingGoal
import io.github.xpertsavenue.ridevault.driver.ftms.RowingGoals
import java.util.Locale

/** Stand des Rudergeräte-Bildschirms: letzte Messwerte und der Zwischenstand des laufenden Trainings. */
data class RowerUiState(
    val data: RowerData? = null,
    val failed: Boolean = false,
    val waiting: Boolean = true,
    val distanceM: Double = 0.0,
    val elapsedSec: Long = 0,
    /** Das Training ist lang genug, um gespeichert zu werden. */
    val canSave: Boolean = false,
    val goalId: String = RowingGoals.default.id,
    /** Kilometer auf dem Ziel aus gespeicherten Trainings (ohne das laufende). */
    val goalSavedKm: Double = 0.0,
    /** Energie dieses Trainings (das Gerät zählt über das Training hinaus weiter). */
    val energyKcal: Int? = null,
)

private val goalNames = mapOf(
    "bodensee_cross" to R.string.rower_goal_bodensee_cross,
    "mueritz" to R.string.rower_goal_mueritz,
    "channel" to R.string.rower_goal_channel,
    "baltic" to R.string.rower_goal_baltic,
    "atlantic" to R.string.rower_goal_atlantic,
)

@Composable
private fun goalLabel(g: RowingGoal) = stringResource(goalNames.getValue(g.id)) + ": " + g.places

private fun km(v: Double) = String.format(Locale.getDefault(), if (v < 100) "%.1f" else "%.0f", v)

private fun pace(sec: Int?) = sec?.let { String.format(Locale.getDefault(), "%d:%02d", it / 60, it % 60) }
private fun hms(sec: Long) = String.format(Locale.getDefault(), "%d:%02d:%02d", sec / 3600, sec / 60 % 60, sec % 60)

/** Livewerte eines Rudergeräts als Kacheln, dazu Speichern/Verwerfen des Trainings. */
@Composable
fun RowerScreen(ui: RowerUiState, onSave: () -> Unit, onDiscard: () -> Unit, onGoal: (String) -> Unit, onFocus: (Boolean) -> Unit = {}) {
    // Display anlassen, solange der Bildschirm offen ist
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    val d = ui.data
    // Geschwindigkeit aus der Zeit pro 500 m; steht das Gerät, ist sie 0
    val speed = d?.let { it.paceSec?.let { p -> 1800.0 / p } ?: 0.0 }
    val avgSpeed = if (d != null && ui.elapsedSec > 0) ui.distanceM / ui.elapsedSec * 3.6 else null
    val goal = RowingGoals.byId(ui.goalId)
    val doneKm = ui.goalSavedKm + ui.distanceM / 1000.0
    var pickGoal by remember { mutableStateOf(false) }
    // Ruderer in Bewegung: die Zielkarte schrumpft auf den Balken. Erst nach einigen Sekunden Stillstand kommt sie zurück
    // (kurze Pausen zwischen den Zügen sollen sie nicht flackern lassen).
    val moving = d != null && (d.paceSec != null || (d.strokeRate ?: 0.0) > 0.0)
    var active by remember { mutableStateOf(false) }
    LaunchedEffect(moving) {
        if (moving) active = true else { delay(4000); active = false }
    }
    // Beim Rudern blendet sich die Hülle (Titelleiste, Statusleiste) aus, damit nichts ablenkt: kurz nach dem Start, im Stand sofort zurück
    LaunchedEffect(active) {
        if (active) delay(2500)
        onFocus(active)
    }
    DisposableEffect(Unit) { onDispose { onFocus(false) } }
    val barHeight by animateDpAsState(if (active) 18.dp else 8.dp, tween(600), label = "bar")
    val progress by animateFloatAsState((doneKm / goal.lengthKm).toFloat().coerceIn(0f, 1f), tween(600), label = "progress")
    val tiles: List<Triple<Int, String?, String>> = listOf(
        Triple(R.string.rower_f_pace, pace(d?.paceSec), "/500 m"),
        Triple(R.string.rower_f_rate, d?.strokeRate?.let { String.format(Locale.getDefault(), "%.0f", it) }, "spm"),
        Triple(R.string.live_f_distance, if (d != null) ui.distanceM.toInt().toString() else null, "m"),
        Triple(R.string.live_f_time, if (d != null) hms(ui.elapsedSec) else null, ""),
        Triple(R.string.live_f_power, d?.power?.toString(), "W"),
        Triple(R.string.live_f_hr, d?.heartRate?.toString(), "bpm"),
        Triple(R.string.rower_f_avg_pace, pace(d?.avgPaceSec), "/500 m"),
        Triple(R.string.live_f_avg_power, d?.avgPower?.toString(), "W"),
        Triple(R.string.rower_f_strokes, d?.strokeCount?.toString(), ""),
        Triple(R.string.rower_f_energy, if (d?.energyKcal != null) ui.energyKcal?.toString() else null, "kcal"),
        Triple(R.string.rower_f_resistance, d?.resistance?.toString(), ""),
        Triple(R.string.rower_f_avg_rate, d?.avgStrokeRate?.let { String.format(Locale.getDefault(), "%.0f", it) }, "spm"),
    )
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            ui.failed -> Text(stringResource(R.string.live_unsupported), color = MaterialTheme.colorScheme.error)
            d == null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(Modifier.padding(4.dp))
                Text(stringResource(R.string.rower_waiting))
            }
        }
        // Ziel: beim Rudern nur der dicke Balken mit Kilometern, im Stand die ganze Karte (ein- und ausgeblendet)
        val slowIn = fadeIn(tween(700)) + expandVertically(tween(700))
        val slowOut = fadeOut(tween(250)) + shrinkVertically(tween(450))
        Card(Modifier.fillMaxWidth().animateContentSize(tween(600))) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                AnimatedVisibility(visible = !active, enter = slowIn, exit = slowOut) {
                    Column(Modifier.padding(bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.rower_goal), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(goalLabel(goal), style = MaterialTheme.typography.titleMedium)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        Modifier.weight(1f).height(barHeight).clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                    ) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(progress).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary))
                    }
                    if (active) {
                        Text(km(doneKm) + " / " + km(goal.lengthKm) + " km", style = MaterialTheme.typography.titleSmall, maxLines = 1, softWrap = false)
                    }
                }
                AnimatedVisibility(visible = !active, enter = slowIn, exit = slowOut) {
                    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (doneKm >= goal.lengthKm) stringResource(R.string.rower_goal_done)
                            else stringResource(R.string.rower_goal_progress, km(doneKm), km(goal.lengthKm), km(goal.lengthKm - doneKm)),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        TextButton(onClick = { pickGoal = true }, enabled = !ui.canSave) { Text(stringResource(R.string.rower_goal_change)) }
                        if (ui.canSave) Text(stringResource(R.string.rower_goal_locked), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        // Das Boot von oben (Wasser, Bugwelle, Riemen) mit der Geschwindigkeit in der Mitte, ohne Kachel dahinter.
        // Der Lichthof in der Farbe des Hintergrunds hält die Zahlen auf Wasser, Linien und Rumpf lesbar (hell wie dunkel).
        val halo = Shadow(MaterialTheme.colorScheme.surface, Offset.Zero, 14f)
        Card(Modifier.fillMaxWidth().height(240.dp)) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                BoatView(speed ?: 0.0, d?.strokeRate, Modifier.fillMaxSize())
                Text(
                    (speed?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: "–") + " km/h",
                    style = MaterialTheme.typography.displayMedium.copy(shadow = halo), color = MaterialTheme.colorScheme.onSurface, maxLines = 1,
                )
                // Durchschnitt am unteren Rand der Animation
                avgSpeed?.let {
                    Text(
                        "Ø " + String.format(Locale.getDefault(), "%.1f", it) + " km/h",
                        style = MaterialTheme.typography.titleMedium.copy(shadow = halo), color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                    )
                }
            }
        }
        // Kacheln, die das Gerät nicht meldet, bleiben weg (sobald Werte da sind)
        val shown = if (d == null) tiles.take(6) else tiles.filter { it.second != null || it.first in ESSENTIAL }
        shown.chunked(2).forEach { pair ->
            // Beide Kacheln einer Reihe sind gleich hoch und breit, auch wenn eine mehr Platz braucht
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (label, value, unit) ->
                    Card(Modifier.weight(1f).fillMaxHeight()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(value ?: "–", style = MaterialTheme.typography.headlineMedium, maxLines = 1, softWrap = false)
                                if (unit.isNotEmpty()) {
                                    Text(unit, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false, modifier = Modifier.padding(bottom = 4.dp))
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (pickGoal) {
            AlertDialog(
                onDismissRequest = { pickGoal = false },
                title = { Text(stringResource(R.string.rower_goal_title)) },
                text = {
                    Column {
                        RowingGoals.all.forEach { g ->
                            Row(Modifier.fillMaxWidth().clickable { onGoal(g.id); pickGoal = false }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = g.id == ui.goalId, onClick = { onGoal(g.id); pickGoal = false })
                                Column {
                                    Text(goalLabel(g), style = MaterialTheme.typography.bodyLarge)
                                    Text(km(g.lengthKm) + " km", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        Text(stringResource(R.string.rower_goal_hint), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                    }
                },
                confirmButton = { TextButton(onClick = { pickGoal = false }) { Text(stringResource(R.string.cancel)) } },
            )
        }
        if (ui.canSave) {
            Text(stringResource(R.string.rower_save_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rower_save)) }
            OutlinedButton(onClick = onDiscard, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.rower_discard)) }
        }
    }
}

private val ESSENTIAL = setOf(R.string.rower_f_pace, R.string.rower_f_rate, R.string.live_f_distance, R.string.live_f_time)
