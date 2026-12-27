package com.diariobordo

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

class Actions(
    val fuel: (Fueling) -> Unit,
    val serv: (Service) -> Unit,
    val exp: (Expense) -> Unit,
    val remDone: (Reminder) -> Unit,
    val remEdit: (Reminder) -> Unit,
    val remNew: () -> Unit,
    val goTab: (Tab) -> Unit,
    val nearby: () -> Unit,
    val nearbyEv: () -> Unit,
    val doc: (Doc?) -> Unit,
    val confirmKm: (Int) -> Unit,
    val fixKm: () -> Unit,
    val tires: () -> Unit,
    val create: (String) -> Unit = {},
    val del: (Any) -> Unit = {},
    val editCar: () -> Unit = {},
)

private val Gap = Arrangement.spacedBy(16.dp)

@Composable
private fun cardColors() = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)

@Composable
private fun cardBorder() = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

@Composable
private fun SectionTitle(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 10.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        if (action != null) TextButton(onClick = onAction) { Text(action) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
)

/** Título de uma página, igual em todos os separadores. */
@Composable
internal fun ScreenTitle(title: String, sub: String) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(sub, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Linha que abre outra coisa: ícone, nome, o que lá está e uma seta. */
@Composable
internal fun LinkRow(icon: ImageVector, title: String, sub: String, open: Boolean? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 68.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        IconBadge(icon)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            if (open == null) Icons.Filled.ChevronRight else if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun IconBadge(icon: ImageVector) {
    Box(
        Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
}

@Composable
private fun Row3(icon: ImageVector, title: String, sub: String, value: String, tag: String? = null, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { IconBadge(icon) },
        headlineContent = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End) {
                Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                if (tag != null) Text(tag, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}

@Composable
private fun Empty(icon: ImageVector, text: String, action: String? = null, onAction: () -> Unit = {}) {
    Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier.size(84.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(60.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) { Icon(icon, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary) }
            }
            Text(text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            if (action != null) FilledTonalButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun DocRows(docs: List<Doc>, a: Actions) {
    Column {
        docs.forEach { dc ->
            val i = docInfo(dc)
            val c = levelColor(i.level)
            ListItem(
                modifier = Modifier.clickable { a.doc(dc) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                leadingContent = { IconBadge(docIcon(dc.type)) },
                headlineContent = { Text(dc.type + if (dc.title.isNotBlank()) " · ${dc.title}" else "", maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold) },
                supportingContent = { Text(t("Até ", "Until ") + docDate(dc.expiry) + if (dc.image.isNotBlank()) t(" · com imagem", " · with image") else "", maxLines = 1) },
                trailingContent = {
                    Column(horizontalAlignment = Alignment.End) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(9.dp).clip(CircleShape).background(c))
                            Spacer(Modifier.width(6.dp))
                            Text(i.text, color = c, fontWeight = FontWeight.Bold, fontFamily = Barlow, fontSize = 13.sp)
                        }
                    }
                },
            )
        }
    }
}

// ---------- Início ----------

/** O mês num só bloco: quanto já foi, o orçamento (se houver) e a previsão até ao fim. */
@Composable
private fun MonthBlock(spent: Double, budget: Double) {
    val today = LocalDate.now()
    val forecast = if (today.dayOfMonth >= 5 && spent > 0) spent / today.dayOfMonth * today.lengthOfMonth() else null
    if (budget <= 0 && forecast == null) return
    val over = budget > 0 && spent > budget
    val color = if (over) Color(0xFFFF6B6B) else if (budget > 0 && spent >= budget * 0.8) Color(0xFFF5B73B) else MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (budget > 0) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Orçamento do mês", "Monthly budget"), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Text(t("${eur(spent)} de ${eur(budget)}", "${eur(spent)} of ${eur(budget)}"), style = MaterialTheme.typography.titleMedium)
            }
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))) {
                Box(Modifier.fillMaxWidth((spent / budget).coerceIn(0.0, 1.0).toFloat()).fillMaxHeight().clip(CircleShape).background(color))
            }
        }
        if (over) Text(t("Ultrapassaste o orçamento em ${eur(spent - budget)}.", "You are ${eur(spent - budget)} over budget."), color = color, style = MaterialTheme.typography.bodyMedium)
        else forecast?.let {
            Text(
                t("A este ritmo acabas o mês com ${eur(it)}", "At this pace you will end the month at ${eur(it)}") +
                    if (budget > 0) (if (it > budget) t(", acima do orçamento.", ", over budget.") else t(", dentro do orçamento.", ", within budget.")) else ".",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Anéis de estado, como os indicadores de serviço de um carro moderno. */
@Composable
private fun ServiceRings(rems: List<Reminder>, curKm: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick).padding(vertical = 18.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        rems.forEach { r ->
            val i = remInfo(r, curKm)
            val c = levelColor(i.level)
            val target = i.progress.coerceIn(0.0, 1.0).toFloat()
            val frac = remember { androidx.compose.animation.core.Animatable(0f) }
            LaunchedEffect(target) { frac.animateTo(target, androidx.compose.animation.core.tween(900)) }
            Column(Modifier.weight(1f).padding(horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(66.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val st = 7.dp.toPx()
                        val dia = size.minDimension - st * 1.8f
                        val tl = Offset((size.width - dia) / 2f, (size.height - dia) / 2f)
                        drawArc(Color.White.copy(alpha = 0.08f), 135f, 270f, false, tl, Size(dia, dia), style = Stroke(st, cap = StrokeCap.Round))
                        if (frac.value > 0.001f) {
                            drawArc(c.copy(alpha = 0.25f), 135f, 270f * frac.value, false, tl, Size(dia, dia), style = Stroke(st * 1.8f, cap = StrokeCap.Round))
                            drawArc(c, 135f, 270f * frac.value, false, tl, Size(dia, dia), style = Stroke(st, cap = StrokeCap.Round))
                        }
                    }
                    Text("${Math.round(target * 100)}%", fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = Barlow, color = c)
                }
                Text(r.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(i.text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** O que importa agora: o prazo ou aviso mais urgente, em grande. */
@Composable
private fun FocusCard(d: CarData, curKm: Int, a: Actions) {
    class Focus(val title: String, val big: String, val level: Level, val score: Double, val open: () -> Unit)
    fun score(level: Level, p: Double) = when (level) { Level.LATE -> 3.0 + p; Level.SOON -> 2.0 + p; Level.OK -> p }
    val all = buildList {
        d.docs.forEach { dc ->
            val i = docInfo(dc)
            val closeness = (1.0 - (i.days.coerceIn(0, 365) / 365.0)).coerceIn(0.0, 1.0)
            val big = when {
                i.days < 0 -> t("Expirou há ${-i.days} d", "Expired ${-i.days} d ago")
                i.days == 0 -> t("Expira hoje", "Expires today")
                else -> t("Faltam ${i.days} ${if (i.days == 1) "dia" else "dias"}", "${i.days} ${if (i.days == 1) "day" else "days"} left")
            }
            add(Focus(dc.type + if (dc.title.isNotBlank()) " · ${dc.title}" else "", big, i.level, score(i.level, closeness)) { a.doc(dc) })
        }
        d.reminders.forEach { r ->
            val ri = remInfo(r, curKm)
            add(Focus(r.name, ri.text, ri.level, score(ri.level, ri.progress.coerceIn(0.0, 1.0))) { a.goTab(Tab.MAINT) })
        }
    }
    val f = all.maxByOrNull { it.score } ?: return
    val c = levelColor(f.level)
    val shape = RoundedCornerShape(16.dp)
    val base = MaterialTheme.colorScheme.surfaceContainer
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (f.level == Level.OK) base else c.copy(alpha = 0.16f).compositeOver(base))
            .clickable(onClick = f.open).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                when (f.level) {
                    Level.OK -> t("Tudo em dia · a seguir", "All good · next up")
                    Level.SOON -> t("Precisa de atenção", "Needs attention")
                    Level.LATE -> t("Em atraso", "Overdue")
                },
                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = c,
            )
            Text(f.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(f.big, style = MaterialTheme.typography.headlineSmall, color = c, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Filled.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun HomeScreen(d: CarData, a: Actions, pad: PaddingValues) {
    val st = remember(d.fuelings) { fuelStats(d.liquid()) }
    val monthKey = LocalDate.now().let { it.year * 100 + it.monthValue }
    fun key(day: Long) = LocalDate.ofEpochDay(day).let { it.year * 100 + it.monthValue }
    val monthSpend = d.fuelings.filter { key(it.date) == monthKey }.sumOf { it.total } +
        d.services.filter { key(it.date) == monthKey }.sumOf { it.parts + it.labor } +
        d.expenses.filter { key(it.date) == monthKey }.sumOf { it.amount }
    val kmCtx = LocalContext.current
    val kmEst = if (KmPrefs.on(kmCtx)) estimateKm(d, KmPrefs.day(kmCtx, d.vehicle.id)) else null
    val curKm = kmEst?.km ?: d.vehicle.km
    val rems = d.reminders.sortedByDescending { remInfo(it, curKm).progress }.take(4)

    class Recent(val date: Long, val icon: ImageVector, val title: String, val sub: String, val value: Double, val open: () -> Unit)
    val recents = (
        d.fuelings.map { f -> Recent(f.date, Icons.Filled.LocalGasStation, tr("Abastecimento"), "${dateLabel(f.date)} · ${fmt(f.liters)} ${unitOf(f, d.vehicle.fuelType)}", f.total) { a.fuel(f) } } +
        d.services.map { s -> Recent(s.date, Icons.Filled.Build, s.title, "${dateLabel(s.date)} · ${s.category}", s.parts + s.labor) { a.serv(s) } } +
        d.expenses.map { e -> Recent(e.date, Icons.Filled.Receipt, e.type, "${dateLabel(e.date)} · " + tr("Despesa"), e.amount) { a.exp(e) } }
    ).sortedByDescending { it.date }.take(5)

    LazyColumn(
        contentPadding = PaddingValues(16.dp, pad.calculateTopPadding() + 4.dp, 16.dp, pad.calculateBottomPadding() + 96.dp),
        verticalArrangement = Gap,
    ) {
        item { Appear(0) { Hero(d.vehicle, st.avg, monthSpend, costPerKm(d), a.fixKm, a.editCar) } }
        item { Appear(1) { FocusCard(d, curKm, a) } }
        item { MonthBlock(monthSpend, d.vehicle.monthlyBudget) }
        item { StartCard(d, a) }
        kmEst?.let { e ->
            item { KmCard(e.km, d.vehicle.km, onYes = { a.confirmKm(e.km) }, onFix = a.fixKm) }
        }
        st.trendPct?.let { pct ->
            item {
                val up = pct > 5
                val down = pct < -5
                Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(if (up) Icons.Filled.Warning else Icons.Filled.CheckCircle, null)
                        Text(
                            when {
                                up -> t((if (pct >= 15) "Consumo anormal. " else "Consumo a subir. ") + "Nos últimos 3 abastecimentos gastaste ${fmt(pct, 0)}% mais (${fmt(st.prior ?: 0.0)} → ${fmt(st.recent ?: 0.0)} ${consUnit(d.vehicle.fuelType)} km). Vale a pena ver filtros, pneus e injetores.", (if (pct >= 15) "Unusual consumption. " else "Consumption is rising. ") + "Over the last 3 refuels you used ${fmt(pct, 0)}% more (${fmt(st.prior ?: 0.0)} → ${fmt(st.recent ?: 0.0)} ${consUnit(d.vehicle.fuelType)} km). Worth checking filters, tyres and injectors.")
                                down -> t("Consumo a descer. Menos ${fmt(-pct, 0)}% nos últimos 3 abastecimentos (${fmt(st.prior ?: 0.0)} → ${fmt(st.recent ?: 0.0)} ${consUnit(d.vehicle.fuelType)} km).", "Consumption is falling. ${fmt(-pct, 0)}% less over the last 3 refuels (${fmt(st.prior ?: 0.0)} → ${fmt(st.recent ?: 0.0)} ${consUnit(d.vehicle.fuelType)} km).")
                                else -> t("Consumo estável. Os últimos 3 abastecimentos ficaram perto de ${fmt(st.recent ?: 0.0)} L/100 km.", "Consumption is stable. The last 3 refuels were around ${fmt(st.recent ?: 0.0)} ${consUnit(d.vehicle.fuelType)} km.")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
        val dueDocs = d.docs.filter { docInfo(it).level != Level.OK }.take(3)
        if (dueDocs.isNotEmpty()) {
            item { SectionTitle(tr("Prazos a atenção"), tr("Ver todos")) { a.goTab(Tab.MAINT) } }
            item {
                Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) { DocRows(dueDocs, a) }
            }
        }
        item { SectionTitle(t("Estado do carro", "Car status"), tr("Ver todos")) { a.goTab(Tab.MAINT) } }
        item {
            if (rems.isEmpty()) Empty(Icons.Filled.Build, tr("Ainda não tens avisos. Cria um, por exemplo para o óleo."), tr("Criar aviso")) { a.remNew() }
            else Appear(2) { ServiceRings(rems, curKm) { a.goTab(Tab.MAINT) } }
        }
        item { SectionTitle(tr("Últimos registos")) }
        item {
            if (recents.isEmpty()) Empty(Icons.Filled.LocalGasStation, tr("Sem registos ainda. Toca no + para o primeiro abastecimento ou intervenção."))
            else Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column { recents.forEach { r -> Row3(r.icon, r.title, r.sub, eur(r.value), onClick = r.open) } }
            }
        }
    }
}

/** Custo por km dos últimos 3 meses (null enquanto não há quilómetros que cheguem). */
private fun costPerKm(d: CarData): Double? {
    val total3 = monthly(d, 3).sumOf { it.total }
    val span = kmSpan(d, 3)
    return if (span >= 50 && total3 > 0) total3 / span else null
}

@Composable
private fun Hero(v: Vehicle, avg: Double?, monthSpend: Double, perKm: Double?, onKm: () -> Unit = {}, onPlate: () -> Unit = {}) {
    val shownSpend by androidx.compose.animation.core.animateFloatAsState(monthSpend.toFloat(), androidx.compose.animation.core.tween(700), label = "spend")
    val kmAnim = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(v.km) { kmAnim.animateTo(v.km.toFloat(), androidx.compose.animation.core.tween(1100, easing = AppEase)) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                listOf(v.model, v.fuelType, v.engine, if (v.year > 0) v.year.toString() else "").filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Plate(v.plate, onPlate)
        }
        Spacer(Modifier.height(12.dp))
        Dial(avg, consUnit(v.fuelType) + " km", Modifier.widthIn(max = 360.dp).fillMaxWidth(0.94f).aspectRatio(1f))
        if (avg == null) Text(
            t("Regista o 1.º abastecimento (podes dizer quantos km fizeste com o depósito anterior) para ver já a média.", "Log your first refuel (you can enter the km driven on the previous tank) to see the average right away."),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HeroStat(t("Quilómetros", "Kilometres"), fint(kmAnim.value.toInt()), Modifier.weight(1f), edit = true, onClick = onKm)
            HeroStat(t("Gasto este mês", "This month"), eur(shownSpend.toDouble()), Modifier.weight(1f))
            HeroStat(t("Por km, 3 meses", "Per km, 3 months"), perKm?.let { fmt(it, 2) + " €" } ?: "—", Modifier.weight(1f))
        }
    }
}

private val NeedleColor = Color(0xFFFF5A36)

/** Mostrador: aro de metal (imagem 3D) com os traços, os números e o ponteiro desenhados por cima, na cor da marca. */
@Composable
private fun Dial(value: Double?, unit: String, modifier: Modifier = Modifier) {
    val step = listOf(1, 2, 3, 4, 5, 6, 8, 10, 15, 20, 30, 50).firstOrNull { it * 6 >= (value ?: 8.0) * 1.4 } ?: 100
    val max = step * 6
    val frac = ((value ?: 0.0) / max).coerceIn(0.0, 1.0).toFloat()
    val anim = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(frac) { anim.animateTo(frac, androidx.compose.animation.core.tween(1300, easing = AppEase)) }
    val accent = Brand.of(LocalBrandKey.current).seedDark
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val desc = if (value != null) t("Consumo médio: ${fmt(value)} $unit", "Average consumption: ${fmt(value)} $unit") else t("Consumo médio: ainda sem dados", "Average consumption: no data yet")
    Box(modifier.semantics(mergeDescendants = true) { contentDescription = desc }, contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.mostrador), null, Modifier.fillMaxSize())
        Canvas(Modifier.fillMaxSize()) {
            val w = size.minDimension
            val c = Offset(size.width / 2f, size.height / 2f)
            fun at(deg: Float, r: Float): Offset {
                val a = Math.toRadians(deg.toDouble())
                return Offset(c.x + Math.cos(a).toFloat() * r * w, c.y + Math.sin(a).toFloat() * r * w)
            }
            for (i in 0..60) {
                val f = i / 60f
                if (value == null || f > anim.value + 0.001f) continue
                val big = i % 10 == 0
                val deg = 135f + 270f * f
                val p0 = at(deg, if (big) 0.334f else 0.355f)
                val p1 = at(deg, 0.385f)
                drawLine(accent.copy(alpha = 0.28f), p0, p1, strokeWidth = w * if (big) 0.020f else 0.012f, cap = StrokeCap.Round)
                drawLine(accent, p0, p1, strokeWidth = w * if (big) 0.0085f else 0.0045f, cap = StrokeCap.Round)
            }
            for (i in 0..6) {
                val lay = measurer.measure((i * step).toString(), TextStyle(fontFamily = Barlow, fontWeight = FontWeight.SemiBold, fontSize = (w * 0.052f).toSp(), color = Color(0xFFCFD8E6)))
                val p = at(135f + 45f * i, 0.285f)
                drawText(lay, topLeft = Offset(p.x - lay.size.width / 2f, p.y - lay.size.height / 2f))
            }
            if (value != null) {
                val deg = 135f + 270f * anim.value
                drawLine(NeedleColor.copy(alpha = 0.30f), at(deg, 0.315f), at(deg, 0.395f), strokeWidth = w * 0.030f, cap = StrokeCap.Round)
                drawLine(NeedleColor, at(deg, 0.315f), at(deg, 0.395f), strokeWidth = w * 0.013f, cap = StrokeCap.Round)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value?.let { fmt(it) } ?: "—", style = MaterialTheme.typography.displayLarge.copy(fontSize = 60.sp, lineHeight = 60.sp), color = Color.White)
            Text(unit, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier, edit: Boolean = false, onClick: (() -> Unit)? = null) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp))
            .then(if (onClick != null) Modifier.clickable(onClickLabel = t("Alterar", "Change"), onClick = onClick) else Modifier)
            .heightIn(min = 60.dp).padding(vertical = 8.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            if (edit) Icon(Icons.Filled.Edit, null, Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1, softWrap = false)
    }
}

/** Matrícula portuguesa: faixa azul com P e campo branco. */
@Composable
private fun Plate(text: String, onClick: () -> Unit = {}) {
    Row(
        Modifier.clip(RoundedCornerShape(6.dp)).background(Color.White).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.background(Color(0xFF003399)).padding(horizontal = 5.dp, vertical = 5.dp)) {
            Text("P", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            text.ifBlank { t("Adicionar matrícula", "Add plate") }, color = if (text.isBlank()) Color(0xFF6B7280) else Color(0xFF111111), fontFamily = Barlow,
            fontWeight = FontWeight.Bold, fontSize = if (text.isBlank()) 12.sp else 14.sp, modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun levelColor(l: Level): Color {
    // no tema claro, os mesmos sinais em tons mais escuros, para se lerem sobre branco
    val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    return when (l) {
        Level.OK -> if (light) Color(0xFF14792F) else Color(0xFF2FD05A)
        Level.SOON -> if (light) Color(0xFF8F5600) else Color(0xFFFAB219)
        Level.LATE -> if (light) Color(0xFFC2272D) else Color(0xFFFF5C5C)
    }
}

@Composable
private fun ReminderBlock(r: Reminder, carKm: Int, a: Actions?, est: Double? = null) {
    val i = remInfo(r, carKm)
    val c = levelColor(i.level)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            // luz de painel
            Box(Modifier.size(10.dp).clip(CircleShape).background(c))
            Spacer(Modifier.width(6.dp))
            Text(
                when (i.level) { Level.OK -> t("Em dia", "On time"); Level.SOON -> t("Em breve", "Soon"); Level.LATE -> t("Atrasado", "Overdue") },
                color = c, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge,
            )
        }
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))) {
            Box(Modifier.fillMaxWidth(i.progress.coerceIn(0.0, 1.0).toFloat()).fillMaxHeight().clip(CircleShape).background(c))
        }
        Text(
            i.text + if (est != null) t(", custo estimado ~${eur(est)}", ", estimated cost ~${eur(est)}") else "",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (a != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = { a.remDone(r) }, modifier = Modifier.heightIn(min = 44.dp)) { Text(tr("Feito agora")) }
            TextButton(onClick = { a.remEdit(r) }, modifier = Modifier.heightIn(min = 44.dp)) { Text(tr("Editar")) }
        }
    }
}

// ---------- Combustível ----------

@Composable
fun FuelScreen(d: CarData, a: Actions, pad: PaddingValues, prices: PricesState, onRefresh: () -> Unit) {
    val st = remember(d.fuelings) { fuelStats(d.liquid()) }
    val chart = st.measured.takeLast(14)
    var q by rememberSaveable { mutableStateOf("") }
    LazyColumn(
        contentPadding = PaddingValues(16.dp, pad.calculateTopPadding() + 4.dp, 16.dp, pad.calculateBottomPadding() + 96.dp),
        verticalArrangement = Gap,
    ) {
        item {
            ScreenTitle(t("Abastecer", "Fuel"), if (isEv(d.vehicle.fuelType)) "${d.vehicle.name} · " + t("bateria de ${d.vehicle.tankL} kWh", "${d.vehicle.tankL} kWh battery") else "${d.vehicle.name} · " + t("depósito de ${d.vehicle.tankL} L", "${d.vehicle.tankL} L tank"))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!isEv(d.vehicle.fuelType)) PriceCard(d.vehicle.fuelType, prices, onRefresh, a.nearby)
                if (isEv(d.vehicle.fuelType) || isPhev(d.vehicle.fuelType)) ChargerCard(a.nearbyEv)
            }
        }
        if (d.fuelings.isEmpty()) {
            item { TripCard(d, st.avg, st.pricePerL, prices) }
            item { Empty(Icons.Filled.LocalGasStation, tr("Ainda sem abastecimentos. Regista o primeiro e o consumo aparece depois de uns 200 km."), tr("Registar abastecimento")) { a.create("fuel") } }
            return@LazyColumn
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeroStat(tr("Consumo médio"), st.avg?.let { fmt(it) + " " + consUnit(d.vehicle.fuelType) } ?: t("sem dados", "no data"), Modifier.weight(1.45f))
                    HeroStat(tr("Preço médio"), st.pricePerL?.let { fmt(it, 3) + " €" } ?: t("sem dados", "no data"), Modifier.weight(1f))
                    HeroStat(tr("Último"), dateLabel(d.fuelings.first().date), Modifier.weight(1f))
                }
                val tp = st.trendPct
                if (tp != null) {
                    val worse = tp > 3
                    val better = tp < -3
                    Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val c = if (worse) levelColor(Level.LATE) else if (better) levelColor(Level.OK) else MaterialTheme.colorScheme.onSurfaceVariant
                        Icon(if (worse) Icons.Filled.ArrowUpward else if (better) Icons.Filled.ArrowDownward else Icons.Filled.Check, null, Modifier.size(18.dp), tint = c)
                        Text(
                            when {
                                worse -> t("Estás a gastar ${fmt(tp, 0)}% mais do que antes.", "You are using ${fmt(tp, 0)}% more than before.")
                                better -> t("Estás a gastar ${fmt(-tp, 0)}% menos do que antes.", "You are using ${fmt(-tp, 0)}% less than before.")
                                else -> t("O consumo mantém-se estável.", "Consumption is steady.")
                            },
                            color = c, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
        if (isPhev(d.vehicle.fuelType)) item {
            val el = d.fuelings.filter { it.electric }
            Text(
                t("Eletricidade: ${fmt(el.sumOf { it.liters })} kWh em ${el.size} cargas · ${eur(el.sumOf { it.total })}", "Electricity: ${fmt(el.sumOf { it.liters })} kWh over ${el.size} charges · ${eur(el.sumOf { it.total })}"),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item { SectionTitle(tr("Consumo ao longo do tempo")) }
        item {
            Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    if (chart.size >= 2 && st.avg != null) {
                        Text((if (isEv(d.vehicle.fuelType)) t("kWh/100 km por carga · últimas ${chart.size}", "kWh/100 km per charge · last ${chart.size}") else t("L/100 km por abastecimento · últimos ${chart.size}", "L/100 km per refuel · last ${chart.size}")), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        ConsumptionChart(chart.map { it.cons!! }, st.avg)
                    } else Text(tr("Com dois ou três abastecimentos e uns 200 km já aparece o gráfico do consumo."))
                }
            }
        }
        item { TripCard(d, st.avg, st.pricePerL, prices) }
        item { SectionTitle(tr("Histórico")) }
        if (d.fuelings.size >= 5) item { SearchBar(q, { q = it }) }
        item {
            Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    val byId = st.rows.associateBy { it.f.id }
                    val all = (st.rows.map { it.f } + d.fuelings.filter { it.electric }).sortedWith(compareBy({ it.date }, { it.km })).reversed()
                        .filter { matchesQuery(q, it.station, dateLabel(it.date), docDate(it.date), it.km.toString(), fmt(it.total), fmt(it.liters)) }
                    if (all.isEmpty() && q.isNotBlank()) Text(t("Nada encontrado.", "Nothing found."), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    all.forEach { e ->
                        val r = byId[e.id]
                        val uq = unitOf(e, d.vehicle.fuelType)
                        val high = r?.cons != null && st.avg != null && r.cons > st.avg * 1.08
                        key(e.id) { SwipeDelete({ a.del(e) }) { Row3(
                            if (e.electric) Icons.Filled.EvStation else Icons.Filled.LocalGasStation,
                            "${fmt(e.liters)} $uq · ${fmt(e.total / e.liters, 3)} €/$uq",
                            "${dateLabel(e.date)} · ${fint(e.km)} km" + if (e.station.isNotBlank()) " · ${e.station}" else "",
                            eur(e.total),
                            tag = when {
                                e.electric -> t("carga", "charge")
                                r?.cons != null -> (if (high) t("alto, ", "high, ") else "") + fmt(r.cons) + " " + consUnit(d.vehicle.fuelType)
                                e.full -> tr("referência")
                                else -> "parcial"
                            },
                        ) { a.fuel(e) } } }
                    }
                }
            }
        }
    }
}

fun ledColor(): Color = if (UiPrefs.led == 0) Color.Unspecified else Color(UiPrefs.led)

fun fuelBadge(f: FuelPrice): Pair<String, Color> {
    val k = (f.slug + " " + f.name).lowercase()
    val plus = if (listOf("plus", "especial", "special", "premium", "simples+").any { k.contains(it) }) "+" else ""
    return when {
        k.contains("diesel") || k.contains("gasóleo") || k.contains("gasoleo") -> (if (k.contains("bio") || k.contains("b15")) "B15" else "D$plus") to (if (k.contains("bio") || k.contains("b15")) Color(0xFF14B8A6) else Color(0xFFF5B400))
        k.contains("98") -> "98$plus" to Color(0xFF1E88E5)
        k.contains("95") -> "95$plus" to Color(0xFF2EAD4B)
        k.contains("gpl") -> "GPL" to Color(0xFF8E5BD6)
        else -> f.name.take(2).uppercase() to Color(0xFF7D8590)
    }
}

/** Fora da lista: gasóleo colorido e de aquecimento não são para carros. */
fun isRoadFuel(f: FuelPrice): Boolean {
    val k = (f.slug + " " + f.name).lowercase()
    return listOf("aquecimento", "colorido", "heating", "colou", "dyed").none { k.contains(it) }
}

fun fuelLabel(f: FuelPrice): String {
    val k = (f.slug + " " + f.name).lowercase()
    return if (k.contains("biodiesel") || k.contains("b15")) t("Gasóleo B15 (biodiesel)", "Diesel B15 (biodiesel)") else f.name
}

fun fuelOrder(f: FuelPrice): Int {
    val k = (f.slug + " " + f.name).lowercase()
    val base = when {
        k.contains("gpl") -> 40
        k.contains("diesel") || k.contains("gasóleo") || k.contains("gasoleo") -> 10
        k.contains("95") -> 20
        k.contains("98") -> 30
        else -> 50
    }
    return base + if (k.contains("plus") || k.contains("especial") || k.contains("special")) 1 else if (k.contains("bio") || k.contains("b15")) 2 else 0
}

/** Elétricos: em vez do totem de preços, atalho para os postos de carregamento. */
@Composable
private fun ChargerCard(onNearby: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF050506)),
        border = BorderStroke(2.dp, Color(0xFF2A2D33)), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.EvStation, null, tint = MaterialTheme.colorScheme.primary)
                Text(tr("Postos de carregamento"), color = Color.White, fontWeight = FontWeight.Bold)
            }
            Text(
                t("Vê no mapa os carregadores perto de ti, com a potência e as fichas. Dados do OpenStreetMap.", "See chargers near you on the map, with power and plug types. Data from OpenStreetMap."),
                style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f),
            )
            Button(onClick = onNearby, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text(tr("Ver carregadores perto de mim")) }
        }
    }
}

/** Totem de posto: fundo preto, dígitos LED (a cor é escolhida nas Definições), último dígito mais pequeno. */
@Composable
private fun PriceCard(fuelType: String, ps: PricesState, onRefresh: () -> Unit, onNearby: () -> Unit) {
    val ctx = LocalContext.current
    val mine = (UiPrefs.fav.takeIf { f -> ps.map[f]?.let { isRoadFuel(it) } == true } ?: FuelPrices.slugFor(fuelType)) ?: ""
    val led = ledColor().let { if (it == Color.Unspecified) MaterialTheme.colorScheme.primary else it }
    val all = ps.map.values.filter { isRoadFuel(it) }.sortedBy { fuelOrder(it) }.take(6)
    var open by rememberSaveable { mutableStateOf(false) }
    val rows = if (open || all.none { it.slug == mine }) all else all.filter { it.slug == mine }
    val frame = Color(0xFF2A2D33)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color(0xFF050506))
            .border(2.dp, frame, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("Preços médios em Portugal"), color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (ps.loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = led)
            else IconButton(onClick = onRefresh) { Icon(Icons.Filled.Refresh, tr("Atualizar preços"), tint = Color.White.copy(alpha = 0.7f)) }
        }
        if (rows.isEmpty() && ps.loading) ShimmerRows(3, Modifier.padding(vertical = 6.dp), Color.White)
        else if (rows.isEmpty()) {
            Text(
                if (ps.error) tr("Não foi possível obter os preços. Tenta outra vez quando tiveres rede.") else tr("A obter preços…"),
                color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall,
            )
        }
        rows.forEach { f ->
            val (letter, tint) = fuelBadge(f)
            val isMine = f.slug == mine
            val txt = fmt(f.avg, 3)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                    .clickable(onClickLabel = t("Escolher", "Choose")) { UiPrefs.setFav(ctx, f.slug) }
                    .background(if (isMine) Color.White.copy(alpha = 0.07f) else Color.Transparent)
                    .border(1.dp, if (isMine && open) led.copy(alpha = 0.7f) else frame, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.width(52.dp).clip(RoundedCornerShape(8.dp)).background(tint).padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(letter, color = onColor(tint), fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1)
                }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(fuelLabel(f), color = Color.White, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${fmt(f.min, 3)} a ${fmt(f.max, 3)}", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall, maxLines = 1,
                    )
                }
                Row(verticalAlignment = Alignment.Top) {
                    LedNumber(txt.dropLast(1), led, 30.dp)
                    Spacer(Modifier.width(3.dp))
                    LedNumber(txt.takeLast(1), led, 17.dp)
                }
            }
        }
        if (open && rows.isNotEmpty()) Text(tr("Toca num combustível para o escolher"), color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall)
        rows.firstOrNull()?.let {
            Text(
                t("Euros por litro, atualizado a ${it.date}", "Euros per litre, updated ${it.date}") + if (ps.error) tr(" (sem rede, valor guardado)") else "",
                color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodySmall,
            )
        }
        Button(onClick = onNearby, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(50.dp)) {
            Icon(Icons.Filled.Place, null); Spacer(Modifier.width(8.dp)); Text(tr("Postos perto de mim"))
        }
        if (all.size > 1 && all.any { it.slug == mine }) TextButton(
            onClick = { open = !open }, modifier = Modifier.fillMaxWidth().height(48.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = 0.85f)),
        ) {
            Text(if (open) t("Mostrar só o meu combustível", "Show only my fuel") else t("Ver ou trocar de combustível", "See or change fuel"))
            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
        }
    }
}

// ---------- Manutenção ----------

@Composable
fun MaintScreen(d: CarData, a: Actions, pad: PaddingValues) {
    val kmCtx = LocalContext.current
    val kmEst = if (KmPrefs.on(kmCtx)) estimateKm(d, KmPrefs.day(kmCtx, d.vehicle.id)) else null
    val curKm = kmEst?.km ?: d.vehicle.km
    val rems = d.reminders.sortedByDescending { remInfo(it, curKm).progress }
    var q by rememberSaveable { mutableStateOf("") }
    LazyColumn(
        contentPadding = PaddingValues(16.dp, pad.calculateTopPadding() + 4.dp, 16.dp, pad.calculateBottomPadding() + 96.dp),
        verticalArrangement = Gap,
    ) {
        item { ScreenTitle(t("Oficina", "Service"), "${d.vehicle.name} · ${fint(d.vehicle.km)} km") }
        item { SectionTitle(tr("Avisos de manutenção"), tr("Novo aviso")) { a.remNew() } }
        item {
            if (rems.isEmpty()) Empty(Icons.Filled.Build, tr("Sem avisos. Cria um para saberes quando mudar o óleo, os filtros ou a correia."), tr("Criar aviso")) { a.remNew() }
            else Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    rems.forEachIndexed { n, r ->
                        if (n > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        ReminderBlock(r, curKm, a, serviceEstimate(d.services, r.category))
                    }
                }
            }
        }
        item { SectionTitle(tr("Documentos e prazos"), tr("Novo")) { a.doc(null) } }
        item {
            if (d.docs.isEmpty()) Empty(Icons.Filled.Shield, tr("Guarda aqui o seguro, a inspeção e o IUC com a data de validade e um print. A app avisa-te antes de acabar."), tr("Adicionar documento")) { a.doc(null) }
            else Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) { DocRows(d.docs, a) }
        }
        item {
            Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                LinkRow(Icons.Filled.TireRepair, t("Pneus", "Tyres"), t("Km de cada jogo, idade e rotação", "Km of each set, age and rotation"), onClick = a.tires)
                HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                IucCard(d.vehicle) { a.doc(null) }
            }
        }
        item { SectionTitle(tr("Diário de intervenções")) }
        if (d.services.size >= 5) item { SearchBar(q, { q = it }) }
        item {
            if (d.services.isEmpty()) Empty(Icons.Filled.Build, tr("Ainda sem intervenções. Regista a primeira com o botão Intervenção."), tr("Registar intervenção")) { a.create("serv") }
            else Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column {
                    val shown = d.services.filter { matchesQuery(q, it.title, it.category, it.shop, it.notes, dateLabel(it.date), docDate(it.date)) }
                    if (shown.isEmpty()) Text(t("Nada encontrado.", "Nothing found."), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    shown.forEach { s ->
                        key(s.id) { SwipeDelete({ a.del(s) }) { Row3(
                            Icons.Filled.Build, s.title,
                            "${dateLabel(s.date)} · ${fint(s.km)} km · " + if (s.byMe) tr("Feito por mim") else s.shop.ifBlank { tr("Oficina") },
                            eur(s.parts + s.labor), tag = s.category,
                        ) { a.serv(s) } } }
                    }
                }
            }
        }
    }
}

// ---------- Gastos ----------

@Composable
private fun OwnershipCard(d: CarData) {
    val v = d.vehicle
    val spent = d.fuelings.sumOf { it.total } + d.services.sumOf { it.parts + it.labor } + d.expenses.sumOf { it.amount }
    val dep = if (v.currentValue > 0) (v.purchasePrice - v.currentValue).coerceAtLeast(0.0) else null
    val totalCost = spent + (dep ?: 0.0)
    val kmDone = if (v.purchaseKm > 0) v.km - v.purchaseKm else 0
    Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(t("Custo real do carro", "True cost of ownership"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            fun row(k: String, vv: String) = k to vv
            listOf(
                row(t("Gasto registado (tudo)", "Logged spending (all time)"), eur(spent)),
                row(t("Depreciação", "Depreciation"), dep?.let { eur(it) } ?: t("indica o valor atual no carro", "enter the current value on the car")),
                row(t("Custo total", "Total cost"), eur(totalCost)),
                row(t("Custo por km desde a compra", "Cost per km since purchase"), if (kmDone >= 500) fmt(totalCost / kmDone, 3) + " €" else "—"),
            ).forEach { (k, vv) ->
                Row(Modifier.fillMaxWidth()) {
                    Text(k, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(vv, fontWeight = FontWeight.SemiBold)
                }
            }
            Text(t("O preço de compra, os km e o valor atual editam-se em Carro e aspeto.", "Purchase price, km and current value are edited under Car and look."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun CostsScreen(d: CarData, pad: PaddingValues, openYear: () -> Unit, delExp: (Expense) -> Unit, openExp: (Expense) -> Unit) {
    var period by rememberSaveable { mutableIntStateOf(6) }
    var q by rememberSaveable { mutableStateOf("") }
    val months = remember(d, period) { monthly(d, period) }
    val fuel = months.sumOf { it.fuel }
    val mech = months.sumOf { it.mech }
    val fixed = months.sumOf { it.fixed }
    val total = fuel + mech + fixed
    val span = remember(d, period) { kmSpan(d, period) }
    val colors = chartColors()

    LazyColumn(
        contentPadding = PaddingValues(16.dp, pad.calculateTopPadding() + 4.dp, 16.dp, pad.calculateBottomPadding() + 96.dp),
        verticalArrangement = Gap,
    ) {
        item { ScreenTitle(tr("Gastos"), d.vehicle.name) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 6, 12).forEach { p ->
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text(t("$p meses", "$p months"), maxLines = 1, softWrap = false) }, colors = chipColors(), modifier = Modifier.heightIn(min = 40.dp))
                }
            }
        }
        if (total <= 0) {
            item { Empty(Icons.Filled.BarChart, tr("Sem gastos neste período. Regista abastecimentos, intervenções e despesas para veres o resumo.")) }
        } else {
            item {
                Column {
                    Text(eur(total), style = MaterialTheme.typography.displayMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(t("nos últimos $period meses, ${eur(total / period)} por mês", "in the last $period months, ${eur(total / period)} a month"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth().padding(vertical = 14.dp).height(12.dp).clip(CircleShape), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        listOf(fuel to colors.fuel, mech to colors.mech, fixed to colors.fixed).forEach { (v, c) -> if (v > 0) Box(Modifier.weight(v.toFloat()).fillMaxHeight().background(c)) }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LegendRow(colors.fuel, tr("Combustível"), fuel, total)
                        LegendRow(colors.mech, t("Mecânica", "Mechanical"), mech, total)
                        LegendRow(colors.fixed, t("Seguro, IUC e outras", "Insurance, tax and other"), fixed, total)
                    }
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HeroStat(tr("Custo por km"), if (span >= 50) fmt(total / span, 2) + " €" else t("sem dados", "no data"), Modifier.weight(1f))
                        HeroStat(tr("Percorridos"), if (span > 0) fint(span) + " km" else t("sem dados", "no data"), Modifier.weight(1f))
                    }
                }
            }
            item { SectionTitle(tr("Por mês")) }
            item {
                Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) { CostBars(months, colors) }
                }
            }
        }
        if (d.vehicle.purchasePrice > 0) item { OwnershipCard(d) }
        item {
            Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                LinkRow(Icons.Filled.CalendarMonth, t("Resumo do ano", "Year in review"), t("Km, gastos e consumo, para guardar ou partilhar", "Km, spending and consumption, to keep or share"), onClick = openYear)
            }
        }
        item { SectionTitle(tr("Despesas fixas")) }
        if (d.expenses.size >= 5) item { SearchBar(q, { q = it }) }
        item {
            if (d.expenses.isEmpty()) Empty(Icons.Filled.Receipt, tr("Sem despesas registadas."))
            else Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column { d.expenses.filter { matchesQuery(q, it.type, dateLabel(it.date), docDate(it.date), fmt(it.amount)) }.let { if (q.isBlank()) it.take(8) else it }.forEach { e -> key(e.id) { SwipeDelete({ delExp(e) }) { Row3(Icons.Filled.Receipt, e.type, dateLabel(e.date), eur(e.amount)) { openExp(e) } } } } }
            }
        }
    }
}

@Composable
private fun LegendRow(color: Color, label: String, value: Double, total: Double) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(12.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(eur(value), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
        Text("${fmt(value / total * 100, 0)}%", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.End, modifier = Modifier.width(44.dp))
    }
}

// ---------- Garagem ----------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarageSheet(
    cars: List<Vehicle>, selected: Long?, onPick: (Vehicle) -> Unit, onAdd: () -> Unit, onClose: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tr("Garagem"), style = MaterialTheme.typography.headlineSmall)
            cars.forEach { c ->
                val b = Brand.of(c.brand)
                val seed = b.seed
                ListItem(
                    modifier = Modifier.clickable { onPick(c) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    leadingContent = {
                        BrandMark(b, 44.dp, seed, onColor(seed))
                    },
                    headlineContent = { Text(c.name) },
                    supportingContent = { Text("${c.fuelType} · ${fint(c.km)} km" + if (c.id == selected) t(" · selecionado", " · selected") else "") },
                )
            }
            Spacer(Modifier.height(8.dp))
            FilledTonalButton(onClick = onAdd, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text(tr("Adicionar carro"))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewSheet(onFuel: () -> Unit, onServ: () -> Unit, onExp: () -> Unit, onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("Novo registo"), style = MaterialTheme.typography.headlineSmall)
            @Composable fun opt(icon: ImageVector, t: String, s: String, f: () -> Unit) {
                Card(onClick = f, colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                    ListItem(
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        leadingContent = { IconBadge(icon) },
                        headlineContent = { Text(t) },
                        supportingContent = { Text(s) },
                    )
                }
            }
            opt(Icons.Filled.LocalGasStation, tr("Abastecimento"), tr("Litros, total pago e quilómetros"), onFuel)
            opt(Icons.Filled.Build, tr("Intervenção"), tr("Óleo, travões, pneus, reparações"), onServ)
            opt(Icons.Filled.Receipt, tr("Despesa"), tr("Seguro, IUC, inspeção, portagens"), onExp)
        }
    }
}

// ---------- Postos perto de mim ----------

private fun openMaps(ctx: Context, s: Station) {
    val label = Uri.encode((s.brand + " " + s.locality).trim())
    val uri = Uri.parse("geo:${s.lat},${s.lng}?q=${s.lat},${s.lng}($label)")
    try { ctx.startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (e: Exception) { }
}

@Composable
private fun NearMsg(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(text, textAlign = TextAlign.Center)
        if (action != null) Button(onClick = onAction) { Text(action) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbySheet(car: Vehicle, evMode: Boolean, st: NearbyState, nationalAvg: Double?, onSearch: () -> Unit, onMap: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    var navTo by remember { mutableStateOf<Station?>(null) }
    var denied by remember { mutableStateOf(false) }
    var radius by rememberSaveable { mutableIntStateOf(10) }
    var byPrice by rememberSaveable { mutableStateOf(true) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) { denied = false; onSearch() } else denied = true
    }
    fun ask() {
        if (Loc.hasPermission(ctx)) { denied = false; onSearch() }
        else launcher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
    }
    LaunchedEffect(Unit) { ask() }

    navTo?.let { n -> NavDialog(n.lat, n.lng, "${n.name}, ${n.locality}") { navTo = null } }
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            val ev = evMode
            Text(if (ev) tr("Postos de carregamento") else tr("Postos perto de ti"), style = MaterialTheme.typography.headlineSmall)
            Text(if (ev) t("Elétrico · dados do OpenStreetMap", "Electric · OpenStreetMap data") else "${car.fuelType} · " + t("preços da DGEG", "DGEG prices"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            when {
                denied -> NearMsg(tr("Sem acesso à localização. Permite-o para ver os postos mais próximos."), tr("Permitir")) { ask() }
                st.unsupported -> NearMsg(tr("Não há preços por posto para este tipo de combustível."))
                st.locError -> NearMsg(tr("Não consegui obter a tua localização. Liga a localização do telemóvel e tenta outra vez."), tr("Tentar outra vez")) { ask() }
                st.error -> NearMsg(
                    (if (evMode) t("Não foi possível obter os carregadores. Verifica a ligação e tenta outra vez.", "Could not load the chargers. Check your connection and try again.") else tr("Não foi possível obter os preços. Verifica a ligação e tenta outra vez.")) +
                        (if (st.detail.isNotBlank()) "\n(${st.detail})" else ""),
                    tr("Tentar outra vez"),
                ) { ask() }
                !st.done -> ShimmerRows(5, Modifier.padding(16.dp))
                else -> {
                    val inRange = st.stations.filter { it.distKm <= radius }
                    if (ev) {
                        var fastOnly by rememberSaveable { mutableStateOf(false) }
                        val list = inRange.filter { !fastOnly || it.kw >= 50 }.take(30)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                            listOf(5, 10, 20).forEach { r -> FilterChip(selected = radius == r, onClick = { radius = r }, label = { Text("$r km") }) }
                            Spacer(Modifier.width(4.dp))
                            FilterChip(selected = fastOnly, onClick = { fastOnly = !fastOnly }, label = { Text(t("Rápidos (≥ 50 kW)", "Fast (≥ 50 kW)")) })
                        }
                        FilledTonalButton(onClick = onMap, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Icon(Icons.Filled.Map, null); Spacer(Modifier.width(8.dp)); Text(tr("Ver no mapa"))
                        }
                        Spacer(Modifier.height(8.dp))
                        if (list.isEmpty()) NearMsg(t("Sem carregadores neste raio. Aumenta o raio.", "No chargers in this radius. Increase it."))
                        else Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                            list.forEach { s ->
                                ListItem(
                                    modifier = Modifier.clickable { navTo = s },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    leadingContent = {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(48.dp)) {
                                            Text(fmt(s.distKm), fontWeight = FontWeight.Bold); Text("km", style = MaterialTheme.typography.labelSmall)
                                        }
                                    },
                                    headlineContent = { Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    supportingContent = { Text(listOf(s.info, s.locality).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { t("sem detalhes", "no details") }, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                        Text(tr("Toca num posto para abrir no mapa."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        return@Column
                    }
                    val shown = (if (byPrice) inRange.sortedWith(compareBy({ it.price }, { it.distKm })) else inRange.sortedBy { it.distKm }).take(15)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                        listOf(5, 10, 20).forEach { r -> FilterChip(selected = radius == r, onClick = { radius = r }, label = { Text("$r km") }) }
                        Spacer(Modifier.width(4.dp))
                        FilterChip(selected = byPrice, onClick = { byPrice = true }, label = { Text(tr("Mais barato")) })
                        FilterChip(selected = !byPrice, onClick = { byPrice = false }, label = { Text(tr("Mais perto")) })
                    }
                    Spacer(Modifier.height(8.dp))
                    if (shown.isEmpty()) {
                        NearMsg(t("Sem postos num raio de $radius km. Aumenta o raio.", "No stations within $radius km. Increase the radius."))
                    } else {
                        val cheapest = inRange.minBy { it.price }
                        val dearest = inRange.maxBy { it.price }
                        Text(
                            t("O mais barato está a ${fmt(cheapest.distKm)} km, a ${fmt(cheapest.price, 3)} €/L. ", "The cheapest is ${fmt(cheapest.distKm)} km away, at ${fmt(cheapest.price, 3)} €/L. ") +
                                t("Entre o mais barato e o mais caro num raio de $radius km, a diferença num depósito de ${car.tankL} L é de ${eur((dearest.price - cheapest.price) * car.tankL)}.", "Between the cheapest and the most expensive within $radius km, the difference on a ${car.tankL} L tank is ${eur((dearest.price - cheapest.price) * car.tankL)}."),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        FilledTonalButton(onClick = onMap, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                            Icon(Icons.Filled.Map, null); Spacer(Modifier.width(8.dp)); Text(tr("Ver no mapa"))
                        }
                        Spacer(Modifier.height(8.dp))
                        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                            shown.forEach { s ->
                                val day = if (s.updated.length >= 10) s.updated.substring(8, 10) + "/" + s.updated.substring(5, 7) else ""
                                val vs = nationalAvg?.let { s.price - it }
                                ListItem(
                                    modifier = Modifier.clickable { navTo = s },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    leadingContent = {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(48.dp)) {
                                            Text(fmt(s.distKm), fontWeight = FontWeight.Bold)
                                            Text("km", style = MaterialTheme.typography.labelSmall)
                                        }
                                    },
                                    headlineContent = { Text(s.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    supportingContent = {
                                        Text(
                                            listOf(s.brand, s.locality, if (day.isNotEmpty()) t("preço de $day", "price from $day") else "").filter { it.isNotBlank() }.joinToString(" · "),
                                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    trailingContent = {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(fmt(s.price, 3) + " €/L", fontWeight = FontWeight.SemiBold)
                                            if (vs != null) Text(
                                                (if (vs <= 0) "−" else "+") + fmt(kotlin.math.abs(vs), 3) + tr(" vs média"),
                                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                        Text(tr("Toca num posto para abrir no mapa."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}


/** Primeiros passos: lista curta que se vai riscando sozinha e que se pode fechar. */
@Composable
private fun StartCard(d: CarData, a: Actions) {
    val ctx = LocalContext.current
    val sp = remember { ctx.getSharedPreferences("diario", 0) }
    var hidden by remember { mutableStateOf(sp.getBoolean("tips_off", false)) }
    val steps = listOf(
        Triple(t("Regista o primeiro abastecimento", "Log your first refuel"), d.fuelings.isNotEmpty()) { a.create("fuel") },
        Triple(t("Cria um aviso de manutenção (óleo, correia...)", "Create a maintenance reminder (oil, belt...)"), d.reminders.isNotEmpty()) { a.remNew() },
        Triple(t("Guarda o seguro ou a inspeção com a data", "Save insurance or inspection with its date"), d.docs.isNotEmpty()) { a.doc(null) },
        Triple(t("Define o IUC no separador Manutenção", "Set up your road tax in the Maintenance tab"), IucPrefs.month(ctx, d.vehicle.id) in 1..12) { a.goTab(Tab.MAINT) },
    )
    val done = steps.count { it.second }
    if (hidden || done == steps.size) return
    Card(colors = cardColors(), border = cardBorder(), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t("Primeiros passos ($done/${steps.size})", "Getting started ($done/${steps.size})"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                TextButton(onClick = { hidden = true; sp.edit().putBoolean("tips_off", true).apply() }) { Text(t("Fechar", "Close")) }
            }
            LinearProgressIndicator(progress = { done / steps.size.toFloat() }, modifier = Modifier.fillMaxWidth())
            steps.forEach { (label, ok, go) ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(enabled = !ok, onClick = go).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (ok) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked, null, tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = if (ok) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (ok) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
                }
            }
        }
    }
}
