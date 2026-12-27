package com.diariobordo

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "pt-rPT-w392dp-h850dp-normal-long-notround-any-420dpi-keyshidden-nonav")
class CapturasTest {
    @get:Rule val r = createEmptyComposeRule()

    private fun dados(ctx: Context, marca: String, cheio: Boolean) = runBlocking {
        ctx.getSharedPreferences("diario", 0).edit().putBoolean("onboarded", true).putBoolean("tips_off", cheio).commit()
        runCatching { AppDb::class.java.getDeclaredField("inst").apply { isAccessible = true }.set(null, null) }
        val dao = AppDb.get(ctx).dao()
        val hoje = LocalDate.now().toEpochDay()
        val v = dao.saveVehicle(Vehicle(name = "O meu carro", brand = marca, model = "320d", year = 2019, engine = "2.0 190cv", fuelType = "Gasóleo", tankL = 59, plate = "00-AW-26", km = 100915, purchasePrice = 24000.0, purchaseKm = 80000, currentValue = 19000.0, monthlyBudget = 180.0))
        if (!cheio) return@runBlocking
        var km = 100915
        for (i in 0 until 9) { dao.saveFueling(Fueling(vehicleId = v, date = hoje - i * 19L - 1, km = km, liters = 47.0 + i % 3, total = 86.5 + i, full = true, station = "Galp")); km -= 810 - i * 6 }
        dao.saveService(Service(vehicleId = v, date = hoje - 60, km = 98000, title = "Pastilhas da frente", category = "Travões", byMe = false, shop = "Oficina do Rui", parts = 96.0, labor = 45.0, notes = ""))
        dao.saveExpense(Expense(vehicleId = v, date = hoje - 40, type = "Seguro", amount = 212.4))
        dao.saveReminder(Reminder(vehicleId = v, name = "Óleo e filtro", category = "Óleo", everyKm = 15000, everyMonths = 12, lastKm = 84200, lastDate = hoje - 400))
        dao.saveReminder(Reminder(vehicleId = v, name = "Correia de distribuição", category = "Correia", everyKm = 120000, everyMonths = 0, lastKm = 60000, lastDate = hoje - 900))
        dao.saveDoc(Doc(vehicleId = v, type = "Seguro", title = "A minha seguradora", number = "", expiry = hoje + 21, cost = 0.0, notes = "", image = "", warnDays = 30))
        dao.saveCard(FuelCard(brand = "galp", name = "Cartão Galp", number = "2780012345678", format = "EAN_13", notes = ""))
    }
    private fun passa(ms: Long = 2500) { repeat(12) { Thread.sleep(60); r.mainClock.advanceTimeBy(ms / 12); org.robolectric.shadows.ShadowLooper.idleMainLooper() } }
    private fun foto(n: String) { captureScreenRoboImage("build/capturas/$n.png") }

    private fun percurso(nome: String, marca: String, cheio: Boolean = true, claro: Boolean = false, tudo: Boolean = true) {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        if (claro) ctx.getSharedPreferences("diario", 0).edit().putInt("ui_mode", 2).commit()
        dados(ctx, marca, cheio)
        runCatching { androidx.work.WorkManager.initialize(ctx, androidx.work.Configuration.Builder().build()) }
        r.mainClock.autoAdvance = false
        ActivityScenario.launch(MainActivity::class.java).use {
            passa(4000); foto("$nome-1-inicio")
            r.onAllNodes(isRoot()).onFirst().performTouchInput { swipe(androidx.compose.ui.geometry.Offset(centerX, height * .75f), androidx.compose.ui.geometry.Offset(centerX, height * .15f), 300) }; passa(); foto("$nome-2-inicio-baixo")
            if (tudo) for ((i, s) in listOf("Abastecer", "Oficina", "Gastos", "Parque", "Cartões").withIndex()) {
                r.onAllNodesWithText(s).onLast().performClick(); passa(); foto("$nome-${i + 3}-${s.lowercase().take(4)}")
                if (i < 3) { sobe(); foto("$nome-${i + 3}-${s.lowercase().take(4)}-b"); sobe(); foto("$nome-${i + 3}-${s.lowercase().take(4)}-c") }
            }
        }
    }
    private fun sobe() { r.onAllNodes(isRoot()).onFirst().performTouchInput { swipe(androidx.compose.ui.geometry.Offset(centerX, height * .75f), androidx.compose.ui.geometry.Offset(centerX, height * .15f), 300) }; passa() }
    @Test fun bmw() = percurso("bmw", "bmw")
    @Test fun vazio() = percurso("vazio", "peugeot", cheio = false, tudo = false)
    @Test fun claro() = percurso("claro", "renault", claro = true)
    @Test @Config(qualifiers = "pt-rPT-w360dp-h640dp-normal-long-notround-any-320dpi-keyshidden-nonav", fontScale = 1.3f) fun pequeno() = percurso("pequeno", "seat")
}
