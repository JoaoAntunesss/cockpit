package com.diariobordo

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Ajuda (pedido enviado de dentro da app) e sinal de que a app está aberta, para o painel da AW. */
object Ajuda {
    private const val API = "https://europe-west1-aw-sites-e31c3.cloudfunctions.net/"
    private val fundo = CoroutineScope(Dispatchers.IO)
    private var sinal: Job? = null

    private val aparelho: String get() = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(40)

    /** Sem Firebase ou sem conta não há sinal: devolve null. */
    private suspend fun token(): String? =
        try { FirebaseAuth.getInstance().currentUser?.getIdToken(false)?.await()?.token } catch (e: Exception) { null }

    private suspend fun dizer(sair: Boolean) {
        val tok = token() ?: return
        try {
            val c = (URL(API + "appSinal?app=cockpit&nome=" + URLEncoder.encode(aparelho, "UTF-8") + (if (sair) "&sair=1" else "")).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8_000; readTimeout = 10_000
                setRequestProperty("Authorization", "Bearer $tok")
            }
            try { c.responseCode } finally { c.disconnect() }
        } catch (_: Exception) {}
    }

    /** A app veio para a frente: diz já e repete de 2 em 2 minutos. */
    fun entrou() {
        sinal?.cancel()
        sinal = fundo.launch { while (isActive) { dizer(false); delay(120_000) } }
    }

    fun saiu() {
        sinal?.cancel(); sinal = null
        fundo.launch { dizer(true) }
    }

    private fun id(ctx: Context): String {
        val p = ctx.getSharedPreferences("ajuda", Context.MODE_PRIVATE)
        return p.getString("id", null) ?: java.util.UUID.randomUUID().toString().replace("-", "").take(16).also { p.edit().putString("id", it).apply() }
    }

    /** Null se correu bem; senão, o que dizer à pessoa. */
    suspend fun enviar(ctx: Context, texto: String, contacto: String): String? = withContext(Dispatchers.IO) {
        val falhou = t("Não deu para enviar. Confirma a internet e tenta outra vez.", "Could not send. Check your connection and try again.")
        try {
            val corpo = JSONObject().put("texto", texto).put("contacto", contacto).put("dev", id(ctx)).put(
                "diag", JSONObject().put("app", "Cockpit ${BuildConfig.VERSION_NAME}").put("aparelho", aparelho).put("android", Build.VERSION.RELEASE)
            )
            val tok = token()
            val c = (URL(API + "playerSuporte?app=cockpit").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"; doOutput = true; connectTimeout = 10_000; readTimeout = 20_000
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                if (tok != null) setRequestProperty("Authorization", "Bearer $tok")
            }
            try {
                c.outputStream.use { it.write(corpo.toString().toByteArray()) }
                if (c.responseCode == 200) null
                else runCatching { JSONObject(c.errorStream.bufferedReader().readText()).optString("erro") }.getOrNull()?.takeIf { it.isNotBlank() } ?: falhou
            } finally { c.disconnect() }
        } catch (e: Exception) { falhou }
    }
}

@Composable
fun AjudaDialogo(email: String?, onFechar: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var texto by rememberSaveable { mutableStateOf("") }
    var contacto by rememberSaveable { mutableStateOf(email.orEmpty()) }
    var aEnviar by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var feito by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!aEnviar) onFechar() },
        title = { Text(if (feito) t("Recebido, obrigado", "Got it, thank you") else t("Ajuda e sugestões", "Help and feedback")) },
        text = {
            if (feito) Text(t("Vamos ver e respondemos-te pelo contacto que deixaste.", "We will look into it and reply to the contact you left."))
            else Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    texto, { texto = it.take(3000); erro = null }, Modifier.fillMaxWidth(), minLines = 4, maxLines = 8,
                    label = { Text(t("O que aconteceu ou o que falta?", "What happened or what is missing?")) },
                )
                OutlinedTextField(
                    contacto, { contacto = it.take(120) }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(t("Email ou telemóvel para te respondermos", "Email or phone so we can reply")) },
                )
                Text(
                    erro ?: t("Vai junto a versão da app e o modelo do telemóvel. Nada do teu carro.", "The app version and phone model go with it. Nothing about your car."),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (erro != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            if (feito) TextButton(onClick = onFechar) { Text(t("Fechar", "Close")) }
            else TextButton(enabled = !aEnviar && texto.trim().length >= 5, onClick = {
                aEnviar = true
                scope.launch { erro = Ajuda.enviar(ctx, texto.trim(), contacto.trim()); aEnviar = false; feito = erro == null }
            }) { Text(if (aEnviar) t("A enviar…", "Sending…") else t("Enviar", "Send")) }
        },
        dismissButton = { if (!feito) TextButton(enabled = !aEnviar, onClick = onFechar) { Text(t("Cancelar", "Cancel")) } },
    )
}
