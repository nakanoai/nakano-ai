package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.example.model.SeasonEdition
import com.example.ui.theme.AutumnLeafAmberDark
import com.example.ui.theme.AutumnLeafAmberLight
import com.example.ui.theme.AutumnLeafCrimsonDark
import com.example.ui.theme.AutumnLeafCrimsonLight
import com.example.ui.theme.ChristmasGoldDark
import com.example.ui.theme.ChristmasGoldLight
import com.example.ui.theme.ChristmasSnowDark
import com.example.ui.theme.ChristmasSnowLight
import com.example.ui.theme.MikuAccent
import com.example.ui.theme.SpringPetalDark
import com.example.ui.theme.SpringPetalLight
import com.example.ui.theme.SummerFireflyDark
import com.example.ui.theme.SummerFireflyLight
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SeasonalParticleSeed(
  val xFraction: Float,
  val yOffsetFraction: Float,
  val speedMultiplier: Float,
  val sizeDp: Float,
  val swayAmplitudeDp: Float,
  val phase: Float,
  val isSecondaryVariant: Boolean,
)

@Composable
fun SeasonalBackdrop(
  season: SeasonEdition,
  isDark: Boolean,
  sisterAccent: Color = MikuAccent,
  modifier: Modifier = Modifier,
) {
  val animatedAura by animateColorAsState(
    targetValue = sisterAccent,
    animationSpec = tween(durationMillis = 450),
    label = "sister_ambient_aura",
  )

  val particles = remember {
    List(22) { index ->
      val ratio = (index + 1) / 23f
      SeasonalParticleSeed(
        xFraction = ((index * 37 + 11) % 94 + 3) / 100f,
        yOffsetFraction = (index * 0.17f) % 1f,
        speedMultiplier = 0.72f + (index % 4) * 0.16f,
        sizeDp = 5f + (index % 4) * 2.2f,
        swayAmplitudeDp = 10f + (index % 5) * 4.5f,
        phase = ratio * (2f * PI.toFloat()),
        isSecondaryVariant = index % 3 == 0,
      )
    }
  }

  val transition = rememberInfiniteTransition(label = "seasonal_backdrop")
  val progress by transition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 18_000, easing = LinearEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "seasonal_phase",
  )

  Canvas(modifier = modifier.fillMaxSize()) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@Canvas

    // Ambient top-right sister aura glow for sleek depth
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          animatedAura.copy(alpha = if (isDark) 0.18f else 0.10f),
          Color.Transparent,
        ),
        center = Offset(w * 0.82f, h * 0.14f),
        radius = maxOf(w, h) * 0.62f,
      ),
      center = Offset(w * 0.82f, h * 0.14f),
      radius = maxOf(w, h) * 0.62f,
    )

    // Subtle secondary lower-left seasonal glow
    val seasonGlow = when (season) {
      SeasonEdition.SPRING -> if (isDark) SpringPetalDark else SpringPetalLight
      SeasonEdition.SUMMER -> if (isDark) SummerFireflyDark else SummerFireflyLight
      SeasonEdition.AUTUMN -> if (isDark) AutumnLeafAmberDark else AutumnLeafAmberLight
      SeasonEdition.CHRISTMAS -> if (isDark) ChristmasSnowDark else ChristmasSnowLight
    }
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          seasonGlow.copy(alpha = if (isDark) 0.10f else 0.08f),
          Color.Transparent,
        ),
        center = Offset(w * 0.15f, h * 0.78f),
        radius = maxOf(w, h) * 0.50f,
      ),
      center = Offset(w * 0.15f, h * 0.78f),
      radius = maxOf(w, h) * 0.50f,
    )

    val baseAlpha = if (isDark) 0.34f else 0.28f

    particles.forEach { p ->
      val travel = (progress * p.speedMultiplier + p.yOffsetFraction) % 1f
      val swayPx = p.swayAmplitudeDp.dp.toPx() * sin(travel * 2f * PI.toFloat() + p.phase)
      val x = ((p.xFraction * w) + swayPx).coerceIn(0f, w)
      val particleRadius = p.sizeDp.dp.toPx()

      when (season) {
        SeasonEdition.SPRING -> {
          val y = travel * (h + particleRadius * 4f) - particleRadius * 2f
          val color = if (isDark) SpringPetalDark else SpringPetalLight
          val angle = (progress * 360f * p.speedMultiplier + p.phase * 57f) % 360f
          rotate(degrees = angle, pivot = Offset(x, y)) {
            drawOval(
              color = color.copy(alpha = baseAlpha),
              topLeft = Offset(x - particleRadius, y - particleRadius * 0.58f),
              size = Size(particleRadius * 2f, particleRadius * 1.16f),
            )
          }
        }
        SeasonEdition.SUMMER -> {
          val y = (1f - travel) * (h + particleRadius * 4f) - particleRadius * 2f
          val pulse = 0.45f + 0.55f * (0.5f + 0.5f * cos(progress * 6f * PI.toFloat() + p.phase))
          val color = if (isDark) SummerFireflyDark else SummerFireflyLight
          drawCircle(
            color = color.copy(alpha = baseAlpha * 0.45f * pulse),
            radius = particleRadius * 1.9f,
            center = Offset(x, y),
          )
          drawCircle(
            color = color.copy(alpha = baseAlpha * 1.1f * pulse),
            radius = particleRadius * 0.65f,
            center = Offset(x, y),
          )
        }
        SeasonEdition.AUTUMN -> {
          val y = travel * (h + particleRadius * 4f) - particleRadius * 2f
          val color = when {
            p.isSecondaryVariant && isDark -> AutumnLeafCrimsonDark
            p.isSecondaryVariant -> AutumnLeafCrimsonLight
            isDark -> AutumnLeafAmberDark
            else -> AutumnLeafAmberLight
          }
          val angle = (progress * 280f * p.speedMultiplier + p.phase * 45f) % 360f
          rotate(degrees = angle, pivot = Offset(x, y)) {
            drawOval(
              color = color.copy(alpha = baseAlpha),
              topLeft = Offset(x - particleRadius * 0.9f, y - particleRadius * 0.52f),
              size = Size(particleRadius * 1.8f, particleRadius * 1.04f),
            )
          }
        }
        SeasonEdition.CHRISTMAS -> {
          val y = travel * (h + particleRadius * 4f) - particleRadius * 2f
          if (p.isSecondaryVariant) {
            val gold = if (isDark) ChristmasGoldDark else ChristmasGoldLight
            val twinkle = 0.5f + 0.5f * sin(progress * 8f * PI.toFloat() + p.phase)
            drawCircle(
              color = gold.copy(alpha = baseAlpha * twinkle),
              radius = particleRadius * 0.55f,
              center = Offset(x, y),
            )
          } else {
            val snow = if (isDark) ChristmasSnowDark else ChristmasSnowLight
            drawCircle(
              color = snow.copy(alpha = baseAlpha * 0.85f),
              radius = particleRadius * 0.65f,
              center = Offset(x, y),
            )
          }
        }
      }
    }
  }
}
