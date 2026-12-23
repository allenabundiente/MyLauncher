package com.example.rigellauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rigellauncher.plugin.CardOverride
import com.example.rigellauncher.theme.LocalRigelGeometry
import com.example.rigellauncher.theme.LocalRigelPalette

@Composable
fun ImageArtifactWidget(
    label: String,
    meta: String,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
    image: ImageBitmap? = null,
    override: CardOverride? = null,
) {
    val palette = LocalRigelPalette.current
    val radius = LocalRigelGeometry.current.cardRadiusDp.dp

    val bg = override?.bg ?: palette.surfacePrimary
    val accent = override?.accent ?: palette.accentAmber
    val text = override?.text ?: palette.textOnLight

    Column(
        modifier = modifier
            .glass(bg, RoundedCornerShape(radius))
            .clickable(onClickLabel = "Pick art image") { onPick() }
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.accentCoral),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    color = text,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 1.sp,
                )
            }
            Text(
                text = meta,
                color = text.copy(alpha = 0.6f),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                letterSpacing = 0.5.sp,
            )
        }

        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(radius * 0.65f))
                .background(palette.surfaceContrast),
            contentAlignment = Alignment.Center,
        ) {
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = "Chosen art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                ArtifactPlaceholder(accent = accent, dot = palette.accentCoral)
                Text(
                    text = "TAP TO PICK ART",
                    color = accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 12.dp),
                )
            }
        }
    }
}

/** Retro scanner rings shown until a real image is picked. */
@Composable
private fun ArtifactPlaceholder(
    accent: androidx.compose.ui.graphics.Color,
    dot: androidx.compose.ui.graphics.Color,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 1.dp.toPx()
        val c = Offset(center.x, center.y - 6.dp.toPx())
        val maxRing = size.minDimension * 0.34f

        drawCircle(color = accent.copy(alpha = 0.45f), radius = maxRing * 0.55f, center = c, style = Stroke(stroke))
        drawCircle(color = accent.copy(alpha = 0.2f), radius = maxRing * 0.85f, center = c, style = Stroke(stroke))
        drawCircle(color = accent.copy(alpha = 0.1f), radius = maxRing, center = c, style = Stroke(stroke))
        drawLine(
            color = accent.copy(alpha = 0.22f),
            start = Offset(c.x - maxRing * 1.5f, c.y),
            end = Offset(c.x + maxRing * 1.5f, c.y),
            strokeWidth = stroke,
        )
        drawLine(
            color = accent.copy(alpha = 0.22f),
            start = Offset(c.x, c.y - maxRing * 1.5f),
            end = Offset(c.x, c.y + maxRing * 1.5f),
            strokeWidth = stroke,
        )
        drawCircle(
            color = dot,
            radius = 3.dp.toPx(),
            center = Offset(c.x + maxRing * 0.55f * 0.707f, c.y - maxRing * 0.55f * 0.707f),
        )
    }
}
