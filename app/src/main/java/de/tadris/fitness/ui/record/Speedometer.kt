/*
 * This file is part of FitoTrack (version modifiée).
 * Licence GPLv3 ou ultérieure, voir LICENSE.txt.
 */
package de.tadris.fitness.ui.record

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val Yellow = Color(0xFFFFD23F)
private val Red = Color(0xFFFF5A4F)
private val Track = Color(0xFF262B31)
private val Grey = Color(0xFFB8C0C8)
private const val MAX_SPEED = 60f

/** Cadran analogique avec la vitesse numérique au centre. */
@Composable
fun Speedometer(speed: Double, unit: String, modifier: Modifier = Modifier) {
    val value = speed.toFloat().takeIf { it.isFinite() }?.coerceAtLeast(0f) ?: 0f
    val shown = value.roundToInt().toString()

    Box(
        modifier = modifier
            .background(Color.Black)
            // bloque les gestes vers la carte située dessous
            .pointerInput(Unit) { detectTapGestures { } }
            .pointerInput(Unit) { detectDragGestures { change, _ -> change.consume() } }
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = 8.dp, end = 8.dp, top = 56.dp, bottom = 64.dp)
            .semantics { contentDescription = "$shown $unit" }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val k = size.minDimension / 358f
            val c = center
            fun point(v: Float, r: Float): Offset {
                val a = Math.toRadians(135.0 + v / MAX_SPEED * 270.0)
                return Offset(c.x + (r * k * cos(a)).toFloat(), c.y + (r * k * sin(a)).toFloat())
            }
            fun arc(sweep: Float, color: Color) = drawArc(
                color = color,
                startAngle = 135f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(c.x - 166 * k, c.y - 166 * k),
                size = Size(332 * k, 332 * k),
                style = Stroke(14 * k, cap = StrokeCap.Round),
            )
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                typeface = Typeface.DEFAULT_BOLD
                fontFeatureSettings = "tnum"
            }
            fun text(s: String, at: Offset, sizeUnits: Float, color: Color) {
                paint.textSize = sizeUnits * k
                paint.color = color.toArgb()
                val y = at.y - (paint.ascent() + paint.descent()) / 2
                drawContext.canvas.nativeCanvas.drawText(s, at.x, y, paint)
            }

            val needle = value.coerceAtMost(MAX_SPEED)
            arc(270f, Track)
            if (needle > 0f) arc(needle / MAX_SPEED * 270f, Yellow)

            for (v in 0..MAX_SPEED.toInt() step 5) {
                val major = v % 10 == 0
                drawLine(
                    Color.White,
                    point(v.toFloat(), 154f),
                    point(v.toFloat(), if (major) 142f else 148f),
                    strokeWidth = (if (major) 3 else 2) * k,
                )
                if (major) text(v.toString(), point(v.toFloat(), 124f), 18f, Grey)
            }

            drawLine(Red, point(needle, 108f), point(needle, 170f), 7 * k, StrokeCap.Round)
            text(shown, c, if (shown.length > 2) 112f else 140f, Color.White)
            text(unit, Offset(c.x, c.y + 125 * k), 32f, Yellow)
        }
    }
}
