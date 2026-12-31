package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AshokaNavy
import com.example.ui.theme.IndiaGreen
import com.example.ui.theme.PureWhite
import com.example.ui.theme.Saffron
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp geometric 24-spoke Ashoka Chakra drawn via Compose Canvas.
 * Uses exact 15-degree radial symmetry with tapered spokes and rim dots.
 */
@Composable
fun AshokaChakra(
    modifier: Modifier = Modifier,
    tint: Color = AshokaNavy,
    rotationDegrees: Float = 0f,
    contentDescriptionText: String? = null
) {
    Canvas(
        modifier = if (contentDescriptionText != null) {
            modifier.semantics { contentDescription = contentDescriptionText }
        } else {
            modifier
        }
    ) {
        val diameter = size.minDimension
        val radius = diameter / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        val outerStroke = radius * 0.11f
        val outerRadius = radius - outerStroke / 2f
        val innerRimRadius = outerRadius - outerStroke * 0.55f
        val hubRadius = radius * 0.17f

        rotate(degrees = rotationDegrees, pivot = center) {
            // Outer circular rim
            drawCircle(
                color = tint,
                radius = outerRadius,
                center = center,
                style = Stroke(width = outerStroke)
            )

            // Center hub
            drawCircle(
                color = tint,
                radius = hubRadius,
                center = center
            )

            // 24 spokes + 24 half-circle beads along the inner edge of the rim
            val spokeCount = 24
            for (i in 0 until spokeCount) {
                val angleDeg = i * (360f / spokeCount)
                val angleRad = angleDeg * (PI / 180.0)
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()

                val start = Offset(center.x + hubRadius * 0.9f * cosA, center.y + hubRadius * 0.9f * sinA)
                val midDist = radius * 0.48f
                val midAngleOffset = 2.6 * (PI / 180.0)
                val end = Offset(center.x + innerRimRadius * cosA, center.y + innerRimRadius * sinA)

                val pLeft = Offset(
                    center.x + midDist * cos(angleRad - midAngleOffset).toFloat(),
                    center.y + midDist * sin(angleRad - midAngleOffset).toFloat()
                )
                val pRight = Offset(
                    center.x + midDist * cos(angleRad + midAngleOffset).toFloat(),
                    center.y + midDist * sin(angleRad + midAngleOffset).toFloat()
                )

                val spokePath = Path().apply {
                    moveTo(start.x, start.y)
                    lineTo(pLeft.x, pLeft.y)
                    lineTo(end.x, end.y)
                    lineTo(pRight.x, pRight.y)
                    close()
                }
                drawPath(path = spokePath, color = tint)

                // Small dot midway between spokes on the inner rim
                val dotAngleRad = (angleDeg + 7.5f) * (PI / 180.0)
                val dotCenter = Offset(
                    center.x + (innerRimRadius - outerStroke * 0.2f) * cos(dotAngleRad).toFloat(),
                    center.y + (innerRimRadius - outerStroke * 0.2f) * sin(dotAngleRad).toFloat()
                )
                drawCircle(
                    color = tint,
                    radius = (radius * 0.036f).coerceAtLeast(1f),
                    center = dotCenter
                )
            }

            // Crisp hairline outer rim highlight ring
            drawCircle(
                color = tint.copy(alpha = 0.22f),
                radius = outerRadius + outerStroke * 0.5f,
                center = center,
                style = Stroke(width = 1f, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Clean horizontal Indian Tricolor stripe (Saffron, White, India Green).
 */
@Composable
fun TricolorStripe(
    modifier: Modifier = Modifier,
    height: Dp = 4.dp
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(Saffron)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(PureWhite)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(IndiaGreen)
        )
    }
}
