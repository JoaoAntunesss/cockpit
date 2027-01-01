package com.diariobordo

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Abertura: o mesmo filme do mostrador que abre a página do Cockpit no site.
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

private val FUNDO = Color(0xFF03060D)
private const val FICA = 3300L // o ponteiro já parou; o resto do filme é quase imóvel

@Composable
fun AberturaPainel(fim: () -> Unit) {
    val acaba by rememberUpdatedState(fim)
    val some = remember { Animatable(1f) }
    var anda by remember { mutableStateOf(false) }
    var sai by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        // se o filme não arrancar em segundo e meio, a app não fica à espera
        withTimeoutOrNull(1500) { while (!anda && !sai) delay(16) }
        if (anda) withTimeoutOrNull(FICA) { while (!sai) delay(16) }
        some.animateTo(0f, tween(if (sai) 200 else 500))
        acaba()
    }
    Box(
        Modifier.fillMaxSize().graphicsLayer { alpha = some.value }.background(FUNDO)
            .clickable(remember { MutableInteractionSource() }, null) { sai = true }
            .clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { c -> Filme(c, comecou = { anda = true }, falhou = { sai = true }) },
            onRelease = { it.larga() },
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().aspectRatio(748f / 720f).drawWithContent {
                drawContent()
                // as margens do filme desfazem-se no fundo, como no site
                drawRect(Brush.verticalGradient(0f to FUNDO, 0.14f to FUNDO.copy(alpha = 0f), 0.86f to FUNDO.copy(alpha = 0f), 1f to FUNDO))
            },
        )
    }
}

private class Filme(c: Context, private val comecou: () -> Unit, private val falhou: () -> Unit) : TextureView(c), TextureView.SurfaceTextureListener {
    private var mp: MediaPlayer? = null
    private var s: Surface? = null

    init { isOpaque = false; surfaceTextureListener = this }

    override fun onSurfaceTextureAvailable(t: SurfaceTexture, w: Int, h: Int) {
        try {
            val sup = Surface(t); s = sup
            mp = MediaPlayer().apply {
                resources.openRawResourceFd(R.raw.abertura).use { setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                setSurface(sup); setVolume(0f, 0f)
                setOnPreparedListener { it.start() }
                setOnInfoListener { _, o, _ -> if (o == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) comecou(); false }
                setOnErrorListener { _, _, _ -> falhou(); true }
                prepareAsync()
            }
        } catch (_: Exception) { falhou() }
    }

    override fun onSurfaceTextureSizeChanged(t: SurfaceTexture, w: Int, h: Int) {}
    override fun onSurfaceTextureUpdated(t: SurfaceTexture) {}
    override fun onSurfaceTextureDestroyed(t: SurfaceTexture): Boolean { larga(); return true }

    fun larga() { mp?.release(); mp = null; s?.release(); s = null }
}
