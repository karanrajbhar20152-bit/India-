package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CurrencyType
import com.example.model.Denomination
import com.example.ui.theme.Coin10InnerColor
import com.example.ui.theme.Coin10OuterColor
import com.example.ui.theme.Coin1Color
import com.example.ui.theme.Coin20InnerColor
import com.example.ui.theme.Coin20OuterColor
import com.example.ui.theme.Coin2Color
import com.example.ui.theme.Coin5Color
import com.example.ui.theme.Note100Color
import com.example.ui.theme.Note10Color
import com.example.ui.theme.Note200Color
import com.example.ui.theme.Note20Color
import com.example.ui.theme.Note500Color
import com.example.ui.theme.Note50Color
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SpaceGrotesk

fun denominationAccentColor(denomination: Denomination): Color = when (denomination) {
    Denomination.COIN_1 -> Coin1Color
    Denomination.COIN_2 -> Coin2Color
    Denomination.COIN_5 -> Coin5Color
    Denomination.COIN_10 -> Coin10OuterColor
    Denomination.COIN_20 -> Coin20OuterColor
    Denomination.NOTE_10 -> Note10Color
    Denomination.NOTE_20 -> Note20Color
    Denomination.NOTE_50 -> Note50Color
    Denomination.NOTE_100 -> Note100Color
    Denomination.NOTE_200 -> Note200Color
    Denomination.NOTE_500 -> Note500Color
}

/**
 * Authentic mini visual badge representing each Indian coin or banknote.
 */
@Composable
fun DenominationBadge(
    denomination: Denomination,
    modifier: Modifier = Modifier
) {
    if (denomination.type == CurrencyType.COIN) {
        CoinBadge(denomination = denomination, modifier = modifier)
    } else {
        NoteBadge(denomination = denomination, modifier = modifier)
    }
}

@Composable
private fun CoinBadge(
    denomination: Denomination,
    modifier: Modifier = Modifier
) {
    val isBiMetallic = denomination == Denomination.COIN_10 || denomination == Denomination.COIN_20
    val outerColor = when (denomination) {
        Denomination.COIN_1 -> Coin1Color
        Denomination.COIN_2 -> Coin2Color
        Denomination.COIN_5 -> Coin5Color
        Denomination.COIN_10 -> Coin10OuterColor
        Denomination.COIN_20 -> Coin20OuterColor
        else -> Coin1Color
    }
    val innerColor = when (denomination) {
        Denomination.COIN_10 -> Coin10InnerColor
        Denomination.COIN_20 -> Coin20InnerColor
        else -> outerColor
    }

    Box(
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(52.dp)) {
            val r = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            if (isBiMetallic) {
                // Outer brass/gold ring
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(outerColor, outerColor.copy(alpha = 0.78f)),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    radius = r,
                    center = center
                )
                // Inner steel core
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(innerColor.copy(alpha = 0.95f), innerColor.copy(alpha = 0.75f)),
                        center = Offset(center.x - r * 0.2f, center.y - r * 0.2f),
                        radius = r * 0.9f
                    ),
                    radius = r * 0.68f,
                    center = center
                )
                // Subtle coin ridge
                drawCircle(
                    color = PureWhite.copy(alpha = 0.45f),
                    radius = r - 1.5f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
            } else {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(outerColor.copy(alpha = 0.92f), outerColor.copy(alpha = 0.72f)),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    radius = r,
                    center = center
                )
                drawCircle(
                    color = PureWhite.copy(alpha = 0.35f),
                    radius = r * 0.80f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )
            }
        }
        Text(
            text = denomination.label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = if (denomination.value >= 10) 14.sp else 16.sp,
                color = if (isBiMetallic) Color(0xFF1A2233) else PureWhite
            )
        )
    }
}

@Composable
private fun NoteBadge(
    denomination: Denomination,
    modifier: Modifier = Modifier
) {
    val baseColor = denominationAccentColor(denomination)
    val darkShade = Color(
        red = (baseColor.red * 0.76f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.76f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.76f).coerceIn(0f, 1f),
        alpha = 1f
    )

    Box(
        modifier = modifier
            .width(64.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(baseColor, darkShade)
                )
            )
            .border(
                width = 1.dp,
                color = PureWhite.copy(alpha = 0.35f),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        // Subtle security thread stripe
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 6.dp)
                .width(1.5.dp)
                .height(30.dp)
                .background(PureWhite.copy(alpha = 0.28f))
        )
        Text(
            text = denomination.label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = if (denomination.value >= 100) 14.sp else 15.sp,
                color = PureWhite,
                letterSpacing = (-0.2).sp
            )
        )
    }
}
