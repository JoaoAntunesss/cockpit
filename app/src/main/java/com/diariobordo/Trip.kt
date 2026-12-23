package com.diariobordo

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Quanto custa uma viagem, com o consumo verdadeiro do carro e o preço de hoje. Nada fica guardado. */
@Composable
fun TripCard(d: CarData, avg: Double?, pricePaid: Double?, prices: PricesState) {
    var open by rememberSaveable { mutableStateOf(false) }
    Card(
        onClick = { open = true },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Icon(Icons.Filled.Route, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f)) {
                Text(t("Quanto custa a viagem?", "What does the trip cost?"), fontWeight = FontWeight.Bold)
                Text(
                    t("Combustível e portagens, a dividir por quem vai.", "Fuel and tolls, split between everyone."),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    if (open) TripDialog(d, avg, pricePaid, prices) { open = false }
}

@Composable
private fun TripDialog(d: CarData, avg: Double?, pricePaid: Double?, prices: PricesState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val ft = d.vehicle.fuelType
    val unit = qtyUnit(ft)
    // preço médio de hoje do combustível do carro; sem ele (ou num elétrico), o que se tem pago
    val today = if (isEv(ft)) null else FuelPrices.slugFor(ft)?.let { prices.map[it]?.avg }
    var km by rememberSaveable { mutableStateOf("") }
    var back by rememberSaveable { mutableStateOf(true) }
    var cons by rememberSaveable { mutableStateOf(avg?.let { fmt(it) } ?: "") }
    var price by rememberSaveable { mutableStateOf((today ?: pricePaid)?.let { fmt(it, 3) } ?: "") }
    var tolls by rememberSaveable { mutableStateOf("") }
    var people by rememberSaveable { mutableIntStateOf(1) }
    val r = tripCost(num(km) ?: 0.0, back, num(cons) ?: 0.0, num(price) ?: 0.0, if (tolls.isBlank()) 0.0 else num(tolls) ?: -1.0, people)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(t("Quanto custa a viagem?", "What does the trip cost?")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                NumField(t("Distância, só a ida (km)", "Distance, one way (km)"), km, { km = it }, decimal = true)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(t("Ida e volta", "Round trip"), Modifier.weight(1f))
                    Switch(checked = back, onCheckedChange = { back = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(consUnit(ft), cons, { cons = it }, Modifier.weight(1f), decimal = true)
                    NumField("€/$unit", price, { price = it }, Modifier.weight(1f), decimal = true)
                }
                NumField(t("Portagens no total (€)", "Tolls in total (€)"), tolls, { tolls = it }, decimal = true)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(if (people == 1) t("1 pessoa", "1 person") else t("$people pessoas", "$people people"), Modifier.weight(1f))
                    OutlinedButton(onClick = { people-- }, enabled = people > 1) { Text("−") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = { people++ }, enabled = people < 9) { Text("+") }
                }
                Spacer(Modifier.height(8.dp))
                if (r != null) {
                    Text(eur(r.total), fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    if (people > 1) Text(t("${eur(r.each)} a cada pessoa", "${eur(r.each)} each"), fontWeight = FontWeight.Bold)
                    Text(
                        "${fmt(r.km, 0)} km · ${fmt(r.qty)} $unit · " + t("combustível ${eur(r.fuel)}", "fuel ${eur(r.fuel)}"),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else Text(
                    t("Escreve a distância para ver o custo.", "Write the distance to see the cost."),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isPhev(ft)) Text(
                    t("Conta só com o combustível, sem a eletricidade.", "Fuel only, electricity is not included."),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(enabled = r != null, onClick = {
                val x = r ?: return@TextButton
                val msg = t("Viagem de ${fmt(x.km, 0)} km: ${eur(x.total)}", "${fmt(x.km, 0)} km trip: ${eur(x.total)}") +
                    (if (people > 1) t(", ${eur(x.each)} a cada um dos $people", ", ${eur(x.each)} each for $people people") else "") + "."
                val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, msg) }
                try { ctx.startActivity(Intent.createChooser(send, null)) } catch (_: Exception) {}
            }) { Text(t("Partilhar", "Share")) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(t("Fechar", "Close")) } },
    )
}
