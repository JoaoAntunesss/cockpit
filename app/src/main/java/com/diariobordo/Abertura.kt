package com.diariobordo

import android.animation.ValueAnimator
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Abertura: como rodar a chave. As luzes do painel acendem, o ponteiro vai ao fundo e volta a zero, e entra a app.
 * Só no arranque a frio, por cima da app (que entretanto já vai carregando). Um toque salta.
 */
object Abertura {
    private const val K = "abertura_on"
    private fun sp(c: Context) = c.getSharedPreferences("diario", 0)
    fun ligada(c: Context) = sp(c).getBoolean(K, true)
    fun guarda(c: Context, v: Boolean) = sp(c).edit().putBoolean(K, v).apply()

    /** Mostra-se agora? Não, se a pessoa a desligou ou se o telemóvel está sem animações. */
    var ativa by mutableStateOf(false)
    fun prepara(c: Context, frio: Boolean, comAtalho: Boolean) { ativa = frio && !comAtalho && ligada(c) && ValueAnimator.areAnimatorsEnabled() }
}

private const val DURA = 1900
private const val MAX = 240
private val SOBE = CubicBezierEasing(0.45f, 0f, 0.2f, 1f)
private val DESCE = CubicBezierEasing(0.5f, 0f, 0.25f, 1f)
private val PONTEIRO = Color(0xFFFF5A3C)
private val MARCA = Color(0xFF7DF3DC)
private val FUNDO = Color(0xFF0B0C0F)

private fun parte(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)

/** Posição do ponteiro (0 a 1) ao longo do tempo (0 a 1). */
private fun ponteiro(t: Float) = if (t < 0.50f) SOBE.transform(parte(t, 0.12f, 0.50f)) else 1f - DESCE.transform(parte(t, 0.54f, 0.84f))

@Composable
fun AberturaPainel(km: Int?, fim: () -> Unit) {
    val t = remember { Animatable(0f) }
    val acaba by rememberUpdatedState(fim)
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(DURA, easing = LinearEasing))
        acaba()
    }
    val tm = rememberTextMeasurer(32)
    Box(
        Modifier.fillMaxSize()
            .graphicsLayer { val s = parte(t.value, 0.88f, 1f); alpha = 1f - s }
            .background(FUNDO)
            .clickable(remember { MutableInteractionSource() }, null) { acaba() }
            .clearAndSetSemantics { },
    ) {
        Canvas(Modifier.fillMaxSize().graphicsLayer { val s = 1f + 0.10f * SOBE.transform(parte(t.value, 0.86f, 1f)); scaleX = s; scaleY = s }) { mostrador(t.value, km, tm) }
    }
}

private fun DrawScope.mostrador(t: Float, km: Int?, tm: TextMeasurer) {
    val r = min(size.width * 0.44f, size.height * 0.34f)
    val c = Offset(size.width / 2, size.height * 0.46f)
    val luz = parte(t, 0f, 0.10f)
    val p = ponteiro(t)
    fun em(f: Float, raio: Float): Offset { val a = Math.toRadians((135f + 270f * f).toDouble()); return Offset(c.x + cos(a).toFloat() * r * raio, c.y + sin(a).toFloat() * r * raio) }

    // caixa do mostrador e aro
    drawCircle(Brush.radialGradient(listOf(Color(0xFF1B2126), Color(0xFF101317), Color(0xFF0A0B0E)), c, r * 1.02f), r * 1.02f, c, alpha = luz)
    drawCircle(Brush.linearGradient(listOf(Color(0xFF8A949C), Color(0xFF23282D), Color(0xFF4C555C)), Offset(c.x - r, c.y - r), Offset(c.x + r, c.y + r)), r * 1.045f, c, alpha = luz, style = Stroke(r * 0.035f))

    // traços: acendem à passagem do ponteiro e ficam acesos
    val passou = if (t < 0.52f) p else 1f
    for (k in 0..MAX / 5) {
        val f = k * 5f / MAX
        val grande = k % 4 == 0
        val medio = k % 2 == 0
        val on = if (f <= passou + 0.001f) 1f else 0.22f
        val cor = (if (f > 0.86f) PONTEIRO else MARCA).copy(alpha = on * luz)
        val a = em(f, if (grande) 0.845f else if (medio) 0.875f else 0.895f)
        val b = em(f, 0.945f)
        if (on == 1f) drawLine(cor.copy(alpha = 0.18f * luz), a, b, r * (if (grande) 0.05f else 0.03f), StrokeCap.Round)
        drawLine(cor, a, b, r * (if (grande) 0.02f else 0.010f), StrokeCap.Butt)
        if (k % 8 == 0) {
            val l = tm.measure((k * 5).toString(), TextStyle(color = lerp(Color(0xFF59646B), Color(0xFFF1F4F5), on), fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = (r * 0.125f).toSp()))
            val q = em(f, 0.70f)
            drawText(l, topLeft = Offset(q.x - l.size.width / 2f, q.y - l.size.height / 2f), alpha = luz)
        }
    }
    val un = tm.measure("km/h", TextStyle(color = Color(0xFF9AA6AD), fontFamily = Barlow, fontWeight = FontWeight.Medium, fontSize = (r * 0.085f).toSp()))
    drawText(un, topLeft = Offset(c.x - un.size.width / 2f, c.y - r * 0.40f), alpha = luz)

    luzes(c, r, t)

    // quilómetros do carro, no visor
    if (km != null) {
        val v = tm.measure("${fint(km)} km", TextStyle(color = Color(0xFFFFB04A), fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = (r * 0.115f).toSp()))
        val larg = v.size.width + r * 0.16f
        val alt = v.size.height + r * 0.04f
        val topo = c.y + r * 0.60f
        drawRoundRect(Color(0xFF060709), Offset(c.x - larg / 2, topo), Size(larg, alt), androidx.compose.ui.geometry.CornerRadius(r * 0.03f), alpha = luz)
        drawText(v, topLeft = Offset(c.x - v.size.width / 2f, topo + r * 0.02f), alpha = luz)
    }

    // ponteiro: rasto só quando vai depressa
    val antes = ponteiro((t - 0.018f).coerceAtLeast(0f))
    for (i in 1..4) drawLine(PONTEIRO.copy(alpha = 0.10f * luz), c, em(p + (antes - p) * i / 4f, 0.86f), r * 0.03f, StrokeCap.Round)
    drawLine(PONTEIRO.copy(alpha = 0.22f * luz), c, em(p, 0.88f), r * 0.06f, StrokeCap.Round)
    val a = Math.toRadians((135f + 270f * p).toDouble())
    val nx = -sin(a).toFloat() * r
    val ny = cos(a).toFloat() * r
    val tras = em(p, -0.16f)
    val ponta = em(p, 0.90f)
    drawPath(Path().apply {
        moveTo(tras.x + nx * 0.022f, tras.y + ny * 0.022f); lineTo(ponta.x + nx * 0.007f, ponta.y + ny * 0.007f)
        lineTo(ponta.x - nx * 0.007f, ponta.y - ny * 0.007f); lineTo(tras.x - nx * 0.022f, tras.y - ny * 0.022f); close()
    }, PONTEIRO, alpha = luz)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF3A4147), Color(0xFF0D0F12)), Offset(c.x - r * 0.03f, c.y - r * 0.04f), r * 0.14f), r * 0.105f, c, alpha = luz)
}

/** Luzes de aviso: acendem ao rodar a chave e apagam-se uma a uma (óleo, bateria, motor, travão). */
private fun DrawScope.luzes(c: Offset, r: Float, t: Float) {
    val amb = Color(0xFFFFB02E)
    val verm = Color(0xFFFF4B3E)
    val e = r * 0.075f
    val s = Stroke(r * 0.013f, cap = StrokeCap.Round)
    for (i in 0..3) {
        val on = parte(t, 0.02f, 0.06f) * (1f - parte(t, 0.46f + i * 0.07f, 0.48f + i * 0.07f))
        if (on <= 0f) continue
        val o = Offset(c.x + (i - 1.5f) * r * 0.22f, c.y + r * 0.31f)
        val cor = (if (i == 2) amb else verm).copy(alpha = on)
        fun l(x0: Float, y0: Float, x1: Float, y1: Float) = drawLine(cor, Offset(o.x + x0 * e, o.y + y0 * e), Offset(o.x + x1 * e, o.y + y1 * e), s.width, StrokeCap.Round)
        when (i) {
            0 -> { l(-0.9f, -0.1f, -0.3f, 0.5f); l(-0.3f, 0.5f, 0.5f, 0.5f); l(0.5f, 0.5f, 1f, -0.3f); l(1f, -0.3f, 0.4f, -0.1f); l(0.4f, -0.1f, -0.9f, -0.1f); l(-0.1f, -0.1f, -0.1f, -0.5f); l(-0.4f, -0.5f, 0.2f, -0.5f); drawCircle(cor, e * 0.10f, Offset(o.x + e * 1.05f, o.y + e * 0.3f)) }
            1 -> { drawRect(cor, Offset(o.x - e * 0.9f, o.y - e * 0.4f), Size(e * 1.8f, e), style = s); l(-0.6f, -0.65f, -0.3f, -0.65f); l(0.3f, -0.65f, 0.6f, -0.65f); l(-0.65f, 0.1f, -0.25f, 0.1f); l(0.25f, 0.1f, 0.65f, 0.1f); l(0.45f, -0.1f, 0.45f, 0.3f) }
            2 -> { drawRect(cor, Offset(o.x - e * 0.6f, o.y - e * 0.35f), Size(e * 1.2f, e * 0.9f), style = s); l(-0.3f, -0.65f, 0.3f, -0.65f); l(0f, -0.65f, 0f, -0.35f); l(-0.95f, -0.15f, -0.95f, 0.35f); l(-0.95f, 0.1f, -0.6f, 0.1f); l(0.6f, 0.1f, 0.95f, 0.1f); l(0.95f, -0.2f, 0.95f, 0.4f) }
            else -> { drawCircle(cor, e * 0.6f, o, style = s); drawArc(cor, 125f, 110f, false, Offset(o.x - e * 0.95f, o.y - e * 0.95f), Size(e * 1.9f, e * 1.9f), style = s); drawArc(cor, -55f, 110f, false, Offset(o.x - e * 0.95f, o.y - e * 0.95f), Size(e * 1.9f, e * 1.9f), style = s); l(0f, -0.3f, 0f, 0.08f); drawCircle(cor, e * 0.07f, Offset(o.x, o.y + e * 0.3f)) }
        }
    }
}
