package pro.halim.khazna.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

val LocalMotion = compositionLocalOf { true }

fun motionAllowed(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f

private class Band(val path: Path, val color: Color, val width: Float, val alpha: Float)

private val Shapes = listOf(
    Triple(92f, 12f, 9),
    Triple(122f, 24f, 9),
    Triple(160f, 20f, 8),
    Triple(198f, 24f, 7),
    Triple(230f, 14f, 6),
)

private val Petals = listOf(
    listOf(9, 14, 22, 30, 18),
    listOf(5, 10, 15, 25, 40),
    listOf(4, 8, 16, 32, 24),
    listOf(7, 11, 21, 28, 35),
    listOf(6, 12, 18, 36, 24),
    listOf(8, 13, 26, 20, 32),
    listOf(10, 15, 20, 35, 28),
    listOf(5, 16, 24, 18, 36),
)

private fun weave(radius: Float, amp: Float, petals: Int, strands: Int): Path {
    val path = Path()
    val points = max(240, petals * 14)
    val turn = 2 * PI.toFloat()
    for (strand in 0 until strands) {
        val phase = strand * turn / strands
        for (i in 0 until points) {
            val t = i * turn / points
            val r = radius + amp * sin(petals * t + phase) + amp * 0.35f * sin(2 * petals * t - phase)
            val x = r * cos(t)
            val y = r * sin(t)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
    }
    return path
}

private fun bands(seed: String, keep: Float, ink: Color, second: Color): List<Band> {
    val petals = Petals[(seed.hashCode() and 0x7fffffff) % Petals.size]
    return Shapes.mapIndexed { i, (radius, amp, strands) ->
        val gone = radius / 250f > keep
        Band(
            path = weave(radius, amp, petals[i], strands),
            color = if (gone || i % 2 == 1) second else ink,
            width = if (gone) 0.5f else 0.8f,
            alpha = if (gone) 0.5f else 0.95f,
        )
    }
}

@Composable
fun Engraving(
    seed: String,
    keep: Float,
    ink: Color,
    second: Color,
    active: Boolean,
    tilt: State<Offset>,
    distance: () -> Float,
    modifier: Modifier = Modifier,
) {
    val all = remember(seed, keep, ink, second) { bands(seed, keep, ink, second) }
    val spin = remember { mutableFloatStateOf(0f) }
    val motion = LocalMotion.current
    if (motion && active) {
        LaunchedEffect(Unit) {
            var last = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    spin.floatValue += (now - last) / 1_000_000_000f
                    last = now
                }
            }
        }
    }
    Box(modifier.requiredSize(500.dp)) {
        listOf(1f, -0.7f).forEachIndexed { layer, direction ->
            Canvas(
                Modifier
                    .requiredSize(500.dp)
                    .graphicsLayer {
                        val away = distance()
                        rotationZ = spin.floatValue * 2.2f * direction + away * 38f * direction
                        val scale = 1f - 0.22f * away.coerceIn(-1f, 1f).let { if (it < 0) -it else it }
                        scaleX = scale
                        scaleY = scale
                        translationX = tilt.value.x * 13.dp.toPx() * direction
                        translationY = tilt.value.y * 13.dp.toPx() * direction
                        compositingStrategy = CompositingStrategy.Offscreen
                    },
            ) {
                val unit = density
                withTransform({
                    translate(size.width / 2, size.height / 2)
                    scale(unit, unit, Offset.Zero)
                }) {
                    all.forEachIndexed { i, band ->
                        if (i % 2 == layer) {
                            drawPath(band.path, band.color, alpha = band.alpha, style = Stroke(band.width))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun rememberTilt(): State<Offset> {
    val tilt = remember { mutableStateOf(Offset.Zero) }
    if (!LocalMotion.current) return tilt
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val listener = remember {
        object : SensorEventListener {
            private var rest: Offset? = null

            override fun onSensorChanged(event: SensorEvent) {
                val now = Offset(event.values[0], event.values[1]) / SensorManager.GRAVITY_EARTH
                val from = rest ?: now
                rest = from + (now - from) * 0.01f
                val target = now - from
                val aim = Offset(target.x.coerceIn(-0.6f, 0.6f), (-target.y).coerceIn(-0.6f, 0.6f)) / 0.6f
                tilt.value += (aim - tilt.value) * 0.12f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
    }
    LifecycleResumeEffect(manager) {
        val sensor = manager.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensor != null) manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onPauseOrDispose { manager.unregisterListener(listener) }
    }
    return tilt
}
