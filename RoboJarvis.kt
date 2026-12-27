package com.rian.jarvis

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun RoboJarvis(status: String, modifier: Modifier = Modifier) {
    val verde = Color(0xFF00E676)
    val anim = rememberInfiniteTransition(label = "jarvis")
    val t by anim.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "tempo"
    )
    // Quanto maior, mais as ondas se agitam
    val forca by animateFloatAsState(
        when (status) { "Ouvindo" -> 1f; "Falando" -> 0.8f; "Pensando" -> 0.4f; else -> 0.15f },
        label = "forca"
    )

    Canvas(modifier) {
        val fase = t * 2f * PI.toFloat()
        val u = size.height / 10f
        val cx = size.width / 2f
        val cy = size.height / 2f + sin(fase) * u * 0.3f
        val traco = Stroke(width = u * 0.15f)

        // Linhas verdes em movimento
        for (n in 1..3) {
            val onda = Path()
            for (i in 0..80) {
                val x = size.width * i / 80f
                val envelope = sin(PI.toFloat() * i / 80f)
                val y = size.height / 2f +
                    sin(i * 0.12f * n + fase * n) * envelope * u * 4f * forca / n
                if (i == 0) onda.moveTo(x, y) else onda.lineTo(x, y)
            }
            drawPath(onda, verde.copy(alpha = 0.7f / n), style = traco)
        }

        // Antena
        drawLine(verde, Offset(cx, cy - u * 2.5f), Offset(cx, cy - u * 3.8f), u * 0.15f)
        drawCircle(verde.copy(alpha = 0.5f + 0.5f * sin(fase * 2)), u * 0.35f, Offset(cx, cy - u * 3.8f))

        // Cabeça
        val canto = Offset(cx - u * 3f, cy - u * 2.5f)
        val tamanho = Size(u * 6f, u * 5f)
        val raio = CornerRadius(u * 1.2f)
        drawRoundRect(Color.Black, canto, tamanho, raio)
        drawRoundRect(verde, canto, tamanho, raio, style = traco)

        // Olhos, que piscam a cada ciclo
        val abertura = if (t > 0.94f) 0.15f else 1f
        val olhar = if (status == "Pensando") sin(fase) * u * 0.5f else 0f
        for (lado in listOf(-1f, 1f)) {
            drawOval(
                verde,
                Offset(cx + lado * u * 1.3f - u * 0.55f + olhar, cy - u * 0.6f - u * 0.55f * abertura),
                Size(u * 1.1f, u * 1.1f * abertura)
            )
        }

        // Boca, que mexe quando fala
        val boca = if (status == "Falando") u * (0.3f + 0.6f * kotlin.math.abs(sin(fase * 5))) else u * 0.2f
        drawRoundRect(
            verde, Offset(cx - u * 1.2f, cy + u * 1.2f - boca / 2),
            Size(u * 2.4f, boca), CornerRadius(u * 0.1f)
        )
    }
}
