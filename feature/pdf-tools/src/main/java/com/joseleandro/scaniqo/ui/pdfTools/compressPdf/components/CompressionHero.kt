package com.joseleandro.scaniqo.ui.pdfTools.compressPdf.components

import com.joseleandro.scaniqo.core.resources.R as CoreResourcesR
import com.joseleandro.scaniqo.feature.pdftools.R
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.joseleandro.scaniqo.ui.theme.ScaniqoTheme
import com.joseleandro.scaniqo.ui.pdfTools.common.PdfCompressionSummary

@Composable
internal fun CompressionHero(
    busy: Boolean,
    awaitingSave: Boolean,
    result: PdfCompressionSummary?,
    modifier: Modifier = Modifier,
) {
    val complete = result?.documentId != null
    val saved = if (result != null && result.originalBytes > 0) {
        ((1.0 - result.resultBytes.toDouble() / result.originalBytes) * 100).toInt().coerceIn(0, 100)
    } else 0
    Column(
        modifier.semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
            CompressionIllustration(busy, Modifier.size(216.dp, 152.dp))
            if (complete) Surface(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp),
                shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(CoreResourcesR.drawable.ic_check_24), null, Modifier.size(16.dp))
                    Text(stringResource(R.string.compression_hero_complete), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Text(
            text = if (complete) {
                if (saved == 0) stringResource(R.string.compression_saved_small)
                else stringResource(R.string.compression_saved, saved)
            } else stringResource(when {
                busy -> R.string.compression_hero_busy
                awaitingSave -> R.string.utility_output_ready_to_save
                result != null -> R.string.compression_no_gain
                else -> R.string.compression_hero_ready
            }),
            style = if (complete) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        if (awaitingSave) {
            Text(stringResource(R.string.utility_output_finish_in_sheet), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        } else if (result != null && !complete) {
            Text(stringResource(R.string.compression_no_gain_detail), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun CompressionIllustration(busy: Boolean, modifier: Modifier = Modifier) {
    val compression = if (busy) {
        val transition = rememberInfiniteTransition(label = "PDF compression")
        val amount by transition.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "Pages contracting",
        )
        amount
    } else 0.35f
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        val unit = size.width / 216f
        val cx = size.width / 2
        val cy = size.height / 2
        drawCircle(colors.primaryContainer.copy(alpha = 0.45f), radius = 70 * unit, center = Offset(cx, cy))
        val gap = (13 - compression * 9) * unit
        val width = (78 - compression * 7) * unit
        val height = (94 - compression * 8) * unit
        for (index in 2 downTo 0) {
            val left = cx - width / 2 + index * 5 * unit
            val top = cy - height / 2 + (index - 1) * gap
            drawRoundRect(
                color = if (index == 0) colors.surfaceContainerLowest else colors.primaryContainer,
                topLeft = Offset(left, top), size = Size(width, height),
                cornerRadius = CornerRadius(10 * unit),
            )
            drawRoundRect(
                color = colors.primary.copy(alpha = if (index == 0) 0.6f else 0.25f),
                topLeft = Offset(left, top), size = Size(width, height),
                cornerRadius = CornerRadius(10 * unit), style = Stroke(1.5f * unit),
            )
            if (index == 0) {
                drawRoundRect(colors.primary, Offset(left + 14 * unit, top + 19 * unit),
                    Size(25 * unit, 5 * unit), CornerRadius(2.5f * unit))
                repeat(4) { line ->
                    drawLine(colors.outlineVariant, Offset(left + 14 * unit, top + (36 + line * 10) * unit),
                        Offset(left + (if (line == 3) 42 else 62) * unit, top + (36 + line * 10) * unit),
                        strokeWidth = 2.5f * unit, cap = StrokeCap.Round)
                }
            }
        }
        val arrowGap = (70 - compression * 12) * unit
        for (side in listOf(-1, 1)) {
            val tip = cx + side * arrowGap
            val end = tip + side * 16 * unit
            drawLine(colors.primary, Offset(end, cy), Offset(tip, cy), 3 * unit, StrokeCap.Round)
            drawLine(colors.primary, Offset(tip + side * 6 * unit, cy - 6 * unit),
                Offset(tip, cy), 3 * unit, StrokeCap.Round)
            drawLine(colors.primary, Offset(tip + side * 6 * unit, cy + 6 * unit),
                Offset(tip, cy), 3 * unit, StrokeCap.Round)
        }
    }
}


@Preview(name = "Compressão — apresentação", widthDp = 390, locale = "pt-rBR")
@Composable
private fun CompressionHeroPreview() {
    ScaniqoTheme {
        CompressionHero(
            busy = false,
            awaitingSave = false,
            result = null,
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        )
    }
}

@Preview(name = "Compressão — resultado", widthDp = 390, locale = "pt-rBR")
@Composable
private fun CompressionResultHeroPreview() {
    ScaniqoTheme {
        CompressionHero(
            busy = false,
            awaitingSave = false,
            result = PdfCompressionSummary(1_250_000, 680_000, 2),
            modifier = Modifier.fillMaxWidth().padding(20.dp),
        )
    }
}
