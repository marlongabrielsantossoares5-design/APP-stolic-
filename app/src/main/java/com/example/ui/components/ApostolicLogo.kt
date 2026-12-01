package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldLiturgical
import com.example.ui.theme.PureWhite
import com.example.ui.theme.WineRed
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Logo animado "APP'stolic":
 * O apóstrofe (') desaparece e alterna de lugar com um "O" desenhado como
 * uma Coroa de Espinhos giratória contínua.
 */
@Composable
fun ApostolicAnimatedLogo(
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 22.sp,
    textColor: Color = PureWhite,
    crownSize: Dp = 24.dp,
) {
    val transition = rememberInfiniteTransition(label = "apostolic_logo_transition")

    // Alterna suavemente entre 0f (apóstrofe visível) e 1f (Coroa de Espinhos 'O' visível)
    val swapPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "apostrophe_crown_swap",
    )

    // Rotação contínua da Coroa de Espinhos
    val crownRotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "crown_spin",
    )

    // Curva com leve pausa nos extremos para leitura nítida de ambos os estados
    val crownAlpha = ((swapPhase - 0.25f) / 0.5f).coerceIn(0f, 1f)
    val apostropheAlpha = (1f - ((swapPhase - 0.2f) / 0.45f)).coerceIn(0f, 1f)

    Row(
        modifier = modifier.semantics {
            contentDescription = "APP'stolic logo com coroa de espinhos giratória"
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "APP",
            color = textColor,
            fontFamily = CinzelFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
        )

        Box(
            modifier = Modifier.size(width = crownSize * 1.15f, height = crownSize * 1.15f),
            contentAlignment = Alignment.Center,
        ) {
            // Apóstrofe dourado deslizando e alternando com a Coroa
            Text(
                text = "'",
                color = GoldBright,
                fontFamily = CinzelFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSize * 1.18f,
                modifier = Modifier
                    .offset(x = (8f * (1f - apostropheAlpha)).dp, y = (-6f * (1f - apostropheAlpha) - 2f).dp)
                    .scale(0.45f + 0.55f * apostropheAlpha)
                    .alpha(apostropheAlpha),
            )

            // Letra "O" em formato de Coroa de Espinhos girando
            CrownOfThornsCanvas(
                rotationDegrees = crownRotation,
                modifier = Modifier
                    .size(crownSize)
                    .offset(x = (-6f * (1f - crownAlpha)).dp, y = (4f * (1f - crownAlpha)).dp)
                    .scale(0.4f + 0.65f * crownAlpha)
                    .alpha(crownAlpha),
            )
        }

        Text(
            text = "stolic",
            color = textColor,
            fontFamily = CinzelFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
        )
    }
}

@Composable
fun CrownOfThornsCanvas(
    rotationDegrees: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension * 0.34f

        rotate(degrees = rotationDegrees, pivot = center) {
            // Aro trançado interno em vermelho vinho (referência sacrificial)
            drawCircle(
                color = WineRed,
                radius = radius * 0.90f,
                center = center,
                style = Stroke(width = size.minDimension * 0.11f, cap = StrokeCap.Round),
            )

            // Aro principal da coroa formando o "O" em amarelo ouro
            drawCircle(
                color = GoldBright,
                radius = radius,
                center = center,
                style = Stroke(width = size.minDimension * 0.12f, cap = StrokeCap.Round),
            )

            // Segundo trançado deslocado
            drawCircle(
                color = GoldLiturgical,
                radius = radius * 1.07f,
                center = Offset(center.x + 0.6f, center.y - 0.6f),
                style = Stroke(width = size.minDimension * 0.055f),
            )

            // Espinhos radiantes ao redor da coroa
            val thornCount = 10
            for (i in 0 until thornCount) {
                val angle = (i * (360f / thornCount)) * (PI.toFloat() / 180f)
                val baseAngleLeft = angle - 0.14f
                val baseAngleRight = angle + 0.14f
                val tipRadius = radius * 1.48f
                val baseRadius = radius * 0.98f

                val path = Path().apply {
                    moveTo(
                        center.x + tipRadius * cos(angle),
                        center.y + tipRadius * sin(angle),
                    )
                    lineTo(
                        center.x + baseRadius * cos(baseAngleLeft),
                        center.y + baseRadius * sin(baseAngleLeft),
                    )
                    lineTo(
                        center.x + baseRadius * cos(baseAngleRight),
                        center.y + baseRadius * sin(baseAngleRight),
                    )
                    close()
                }
                drawPath(
                    path = path,
                    color = if (i % 2 == 0) GoldBright else WineRed,
                )
            }
        }
    }
}
