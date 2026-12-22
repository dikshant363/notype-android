package so.notype.android.feature.dictation.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import so.notype.android.core.audio.WaveformAmplitude

/**
 * Lightweight Compose waveform driven by [WaveformAmplitude]. Draws flat muted bars
 * when silent and avoids expensive recomposition or continuous background timers.
 */
@Composable
fun WaveformIndicator(
    level: Float,
    isRecording: Boolean,
    elapsedMs: Long,
    modifier: Modifier = Modifier,
    barCount: Int = 20,
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val idleColor = MaterialTheme.colorScheme.outline
    val pulseTime = if (isRecording) elapsedMs / 1_000.0 else null

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .semantics {
                contentDescription = if (isRecording) {
                    "Audio input level indicator, recording active"
                } else {
                    "Audio input level indicator, idle"
                }
            },
    ) {
        val spacing = size.width / (barCount * 2f)
        val barWidth = spacing.coerceAtLeast(3.dp.toPx())
        val totalBarsWidth = barCount * barWidth + (barCount - 1) * spacing
        val startX = ((size.width - totalBarsWidth) / 2f).coerceAtLeast(0f)
        val centerY = size.height / 2f
        val minBarHeight = 4.dp.toPx()
        val maxBarHeight = size.height * 0.9f
        val color = if (isRecording) activeColor else idleColor

        for (i in 0 until barCount) {
            val amp = if (isRecording) {
                WaveformAmplitude.barAmplitude(
                    rawLevel = level,
                    multiplier = 1.4f,
                    index = i,
                    pulseTimeSeconds = pulseTime,
                )
            } else {
                0f
            }
            val height = (minBarHeight + (maxBarHeight - minBarHeight) * amp).coerceIn(minBarHeight, maxBarHeight)
            val x = startX + i * (barWidth + spacing)
            drawRoundRect(
                color = color,
                topLeft = Offset(x = x, y = centerY - height / 2f),
                size = Size(width = barWidth, height = height),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
