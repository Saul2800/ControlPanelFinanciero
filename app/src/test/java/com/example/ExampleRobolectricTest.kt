package com.example

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.model.CategoriaEntity
import com.example.data.model.CompromisoMesEntity
import com.example.data.model.CuentaEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.belongsToOwner
import com.example.data.model.DestinoEntity
import com.example.data.model.DuenoEntity
import com.example.data.model.DuenoResumen
import com.example.data.model.GastoFijoEntity
import com.example.data.model.MovimientoEntity
import com.example.data.model.PeriodoContableEntity
import com.example.data.model.PresupuestoResumen
import com.example.data.model.Saldo4D
import com.example.data.model.SyncConfigEntity
import com.example.data.model.isHabilitadaPara
import com.example.data.model.isVisiblePara
import com.example.data.preferences.OwnerAccountPrefsStore
import com.example.data.repository.AccountImpactDetail
import com.example.data.repository.AuraRepository
import com.example.data.repository.DeleteResolutionMode
import com.example.data.repository.MovementImpactPreview
import com.example.ui.components.AURA_ICON_CATALOG
import com.example.ui.components.CategoriesManagerSheet
import com.example.ui.components.EditMovementSheet
import com.example.ui.components.HeroAmountField
import com.example.ui.components.InlineNewCategoryOverlay
import com.example.ui.components.MoveOrReassignSheet
import com.example.ui.components.MovementDetailDialog
import com.example.ui.components.MovementImpactDoubleConfirmDialog
import com.example.ui.components.NewBudgetDialog
import com.example.ui.components.NewCategoryDialog
import com.example.ui.components.NewFixedExpenseSheet
import com.example.ui.components.ReconcileSheet
import com.example.ui.components.RegisterExpenseSheet
import com.example.ui.components.RegisterIncomeSheet
import com.example.ui.components.VisibleAccountsSheet
import com.example.ui.components.dateStrToUtcMillis
import com.example.ui.components.formatAuraDateLabel
import com.example.ui.components.getAuraIcon
import com.example.ui.components.getSelectableMonths
import com.example.ui.components.isMesCerrado
import com.example.ui.components.sanitizeDecimalAmountValue
import com.example.ui.components.utcMillisToDateStr
import com.example.ui.screens.AccountDetailView
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AuraUiState
import com.example.ui.viewmodel.AuraViewModel
import com.example.ui.viewmodel.PendingMovementAction
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.performImeAction
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var db: AppDatabase
    private lateinit var repository: AuraRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = AuraRepository(db.auraDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AuraFinance", appName)
    }

    @Test
    fun `ensureInitialized keeps user tables empty and initializes default sync config`() = runBlocking {
        repository.ensureInitialized()

        assertTrue(repository.cuentas.first().isEmpty())
        assertTrue(repository.duenos.first().isEmpty())
        assertTrue(repository.destinos.first().isEmpty())
        assertTrue(repository.categorias.first().isEmpty())
        assertTrue(repository.gastosFijos.first().isEmpty())
        assertTrue(repository.allCompromisos.first().isEmpty())
        assertTrue(repository.getAllMovimientos().first().isEmpty())
        assertTrue(repository.arqueos.first().isEmpty())
        assertTrue(repository.periodos.first().isEmpty())
        assertNotNull(repository.syncConfig.first())
    }

    @Test
    fun `calculateDeudaCruzada clears debt after LIQUIDACION_PRESTAMO`() {
        val duenos = listOf(
            DuenoEntity(id = 1, nombre = "Carlos"),
            DuenoEntity(id = 2, nombre = "Familiar")
        )
        val prestamo = MovimientoEntity(
            id = 1,
            fechaOperacion = "2026-11-15",
            mesContable = "2026-11",
            tipoMovimiento = "PRESTAMO_FAMILIAR",
            duenoOrigenId = 2,
            duenoDestinoId = 1,
            montoSalida = 1450.0,
            montoEntrada = 1450.0,
            pendienteReponer = true,
            descripcion = "Supermercado compartido"
        )
        val deudaInicial = repository.calculateDeudaCruzada(listOf(prestamo), duenos)
        assertEquals(1450.0, deudaInicial?.montoTotal ?: 0.0, 0.01)

        val liquidacion = MovimientoEntity(
            id = 2,
            fechaOperacion = "2026-11-20",
            mesContable = "2026-11",
            tipoMovimiento = "LIQUIDACION_PRESTAMO",
            duenoOrigenId = 1,
            duenoDestinoId = 2,
            montoSalida = 1450.0,
            montoEntrada = 1450.0,
            pendienteReponer = false,
            descripcion = "Liquidación"
        )
        val deudaFinal = repository.calculateDeudaCruzada(listOf(prestamo, liquidacion), duenos)
        assertNull(deudaFinal)
    }

    @Test
    fun `calculateSaldos4D tracks 4 coordinates across income expense and reassign`() {
        val movimientos = listOf(
            MovimientoEntity(
                id = 1,
                fechaOperacion = "2026-11-01",
                mesContable = "2026-11",
                tipoMovimiento = "INGRESO",
                cuentaDestinoId = 1,
                duenoDestinoId = 1,
                destinoDestinoId = 10,
                mesDestino = "2026-11",
                montoEntrada = 5000.0
            ),
            MovimientoEntity(
                id = 2,
                fechaOperacion = "2026-11-03",
                mesContable = "2026-11",
                tipoMovimiento = "REASIGNACION",
                cuentaOrigenId = 1,
                duenoOrigenId = 1,
                destinoOrigenId = 10,
                mesOrigen = "2026-11",
                montoSalida = 1200.0,
                cuentaDestinoId = 1,
                duenoDestinoId = 1,
                destinoDestinoId = 20,
                mesDestino = "2026-11",
                montoEntrada = 1200.0
            ),
            MovimientoEntity(
                id = 3,
                fechaOperacion = "2026-11-05",
                mesContable = "2026-11",
                tipoMovimiento = "GASTO",
                cuentaOrigenId = 1,
                duenoOrigenId = 1,
                destinoOrigenId = 20,
                mesOrigen = "2026-11",
                montoSalida = 450.0
            )
        )
        val saldos = repository.calculateSaldos4D(movimientos)
        val s10 = saldos.find { it.destinoId == 10L }?.saldo ?: 0.0
        val s20 = saldos.find { it.destinoId == 20L }?.saldo ?: 0.0

        assertEquals(3800.0, s10, 0.01)
        assertEquals(750.0, s20, 0.01)
    }

    @Test
    fun `creating account and budget require positive funds and deduct from General`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val duenoId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()

        // Cuenta con $0 debe tener éxito con saldo 0 y bloquear creación de apartados desde ella
        val zeroAccountId = repository.insertCuenta("Efectivo", "EFECTIVO", "MXN", 0.0, duenoId, mes).getOrThrow()
        assertTrue(repository.insertDestino(duenoId, "Comida", "shopping_cart", zeroAccountId, 100.0, mes).isFailure)

        // Cuenta con $10,000 crea cuenta y deposita en General
        val cuentaId = repository.insertCuenta("BBVA", "BANCO", "MXN", 10000.0, duenoId, mes).getOrThrow()

        // Apartado sin fondos suficientes o sin cuenta debe fallar
        assertTrue(repository.insertDestino(duenoId, "Comida", "shopping_cart", null, 1000.0, mes).isFailure)
        assertTrue(repository.insertDestino(duenoId, "Comida", "shopping_cart", cuentaId, 0.0, mes).isFailure)
        assertTrue(repository.insertDestino(duenoId, "Comida", "shopping_cart", cuentaId, 15000.0, mes).isFailure)

        // Apartar $3,000 desde BBVA para Comida debe reducir General a $7,000 en total y disponible
        val comidaId = repository.insertDestino(duenoId, "Comida", "shopping_cart", cuentaId, 3000.0, mes).getOrThrow()

        val allMovs = repository.getAllMovimientos().first()
        val saldos4D = repository.calculateSaldos4D(allMovs)
        val duenos = repository.duenos.first()
        val cuentas = repository.cuentas.first()
        val destinos = repository.destinos.first()
        val resumen = repository.calculatePresupuestosResumen(destinos, duenos, cuentas, saldos4D, allMovs, mes)

        val general = resumen.first { it.destino.nombre == "General" }
        val comida = resumen.first { it.destino.id == comidaId }

        assertEquals(7000.0, general.saldoDisponible, 0.01)
        assertEquals(7000.0, general.limite, 0.01)
        assertEquals(7000.0, general.asignadoMes, 0.01)
        assertEquals(3000.0, comida.saldoDisponible, 0.01)
        assertEquals(3000.0, comida.limite, 0.01)
    }

    @Test
    fun `visibleEnDashboard updates owner sums and rename logs audit movement`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val duenoId = repository.insertDueno("Ana", false, "#96D20A").getOrThrow()
        val c1 = repository.insertCuenta("Santander", "BANCO", "MXN", 5000.0, duenoId, mes).getOrThrow()
        val c2 = repository.insertCuenta("Efectivo", "EFECTIVO", "MXN", 2000.0, duenoId, mes).getOrThrow()

        // Ambas visibles => 7000
        repository.updateCuentasVisibility(mapOf(c1 to true, c2 to true))
        val duenos = repository.duenos.first()
        var cuentas = repository.cuentas.first()
        var movs = repository.getAllMovimientos().first()
        val saldos4D = repository.calculateSaldos4D(movs)
        var duenoResumen = repository.calculateDuenosResumen(
            duenos = duenos,
            cuentas = cuentas,
            saldos4D = saldos4D,
            compromisos = emptyList(),
            movimientos = movs,
            presupuestos = emptyList(),
            mesActual = mes
        ).first()
        assertEquals(7000.0, duenoResumen.saldoFisicoTotal, 0.01)

        // Ocultar c2 => 5000
        repository.updateCuentasVisibility(mapOf(c1 to true, c2 to false))
        cuentas = repository.cuentas.first()
        duenoResumen = repository.calculateDuenosResumen(
            duenos = duenos,
            cuentas = cuentas,
            saldos4D = saldos4D,
            compromisos = emptyList(),
            movimientos = movs,
            presupuestos = emptyList(),
            mesActual = mes
        ).first()
        assertEquals(5000.0, duenoResumen.saldoFisicoTotal, 0.01)

        // Renombrar Dueño debe generar CAMBIO_NOMBRE en movimientos
        repository.updateDueno(duenoId, "Ana Maria", false, "#96D20A", mes).getOrThrow()
        movs = repository.getAllMovimientos().first()
        val audit = movs.firstOrNull { it.tipoMovimiento == "CAMBIO_NOMBRE" && it.duenoOrigenId == duenoId }
        assertTrue(audit != null)
        assertTrue(audit!!.descripcion.contains("Ana"))
        assertTrue(audit.descripcion.contains("Ana Maria"))
    }

    @Test
    fun `deleting owner account or budget blocks while funds exist and succeeds once cleared`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val duenoId = repository.insertDueno("Luis", false, "#96D20A").getOrThrow()
        val cuentaId = repository.insertCuenta("Caja", "EFECTIVO", "MXN", 1000.0, duenoId, mes).getOrThrow()
        val catId = repository.insertCategoria("Varios", "GASTO", "tag")
        val generalId = repository.destinos.first().first { it.duenoId == duenoId }.id

        // Bloqueado mientras haya saldo y cuenta asignada
        assertTrue(repository.deleteCuenta(cuentaId).isFailure)
        assertTrue(repository.deleteDestino(generalId).isFailure)
        assertTrue(repository.deleteDueno(duenoId).isFailure)

        // Gastar el saldo completo
        repository.registrarGasto(
            fecha = "2026-11-15",
            mesContable = mes,
            cuentaOrigenId = cuentaId,
            duenoOrigenId = duenoId,
            destinoOrigenId = generalId,
            categoriaId = catId,
            monto = 1000.0,
            descripcion = "Salida total"
        )

        // Aún bloqueado eliminar dueño mientras tenga la cuenta activa asignada
        assertTrue(repository.deleteDueno(duenoId).isFailure)

        // Eliminar presupuesto, cuenta y luego dueño debe tener éxito
        assertTrue(repository.deleteDestino(generalId).isSuccess)
        assertTrue(repository.deleteCuenta(cuentaId).isSuccess)
        assertTrue(repository.deleteDueno(duenoId).isSuccess)
        assertTrue(repository.duenos.first().isEmpty())
    }

    @Test
    fun `getSelectableMonths blocks future months and phantom months`() {
        val currentMonth = "2026-11"
        val periodos = listOf(
            PeriodoContableEntity(mesContable = "2026-10", estado = "CERRADO"),
            PeriodoContableEntity(mesContable = "2026-11", estado = "ABIERTO"),
            PeriodoContableEntity(mesContable = "2026-12", estado = "ABIERTO") // futuro
        )
        val movimientos = listOf(
            MovimientoEntity(
                fechaOperacion = "2026-09-12",
                mesContable = "2026-09",
                tipoMovimiento = "INGRESO",
                montoEntrada = 1000.0
            )
        )

        val selectable = getSelectableMonths(currentMonth, periodos, movimientos)
        assertEquals(listOf("2026-11", "2026-10", "2026-09"), selectable)
        assertFalse(selectable.contains("2026-12"))
        assertFalse(selectable.contains("2026-08"))
    }

    @Test
    fun `cumulative savings and cumulative cash flow reflect staircase trajectory across months`() {
        val cuentasMap = mapOf(
            1L to CuentaEntity(id = 1, nombre = "BBVA", tipo = "BANCO", moneda = "MXN"),
            2L to CuentaEntity(id = 2, nombre = "USD", tipo = "BANCO", moneda = "USD")
        )
        val movs = listOf(
            // Mes previo 2026-10: +10,000 - 2,000 = +8,000 arranque
            MovimientoEntity(
                id = 1, fechaOperacion = "2026-10-15", mesContable = "2026-10",
                tipoMovimiento = "INGRESO", cuentaDestinoId = 1, duenoDestinoId = 1, destinoDestinoId = 10,
                montoEntrada = 10000.0
            ),
            MovimientoEntity(
                id = 2, fechaOperacion = "2026-10-20", mesContable = "2026-10",
                tipoMovimiento = "GASTO", cuentaOrigenId = 1, duenoOrigenId = 1, destinoOrigenId = 10,
                montoSalida = 2000.0
            ),
            // Mes actual 2026-11: día 5 gasto 1,000 -> 7,000; día 15 ingreso 5,000 -> 12,000; día 20 gasto 3,000 -> 9,000
            MovimientoEntity(
                id = 3, fechaOperacion = "2026-11-05", mesContable = "2026-11",
                tipoMovimiento = "GASTO", cuentaOrigenId = 1, duenoOrigenId = 1, destinoOrigenId = 10,
                montoSalida = 1000.0
            ),
            MovimientoEntity(
                id = 4, fechaOperacion = "2026-11-15", mesContable = "2026-11",
                tipoMovimiento = "INGRESO", cuentaDestinoId = 1, duenoDestinoId = 1, destinoDestinoId = 10,
                montoEntrada = 5000.0
            ),
            MovimientoEntity(
                id = 5, fechaOperacion = "2026-11-20", mesContable = "2026-11",
                tipoMovimiento = "GASTO", cuentaOrigenId = 1, duenoOrigenId = 2, destinoOrigenId = 20,
                montoSalida = 3000.0
            )
        )

        val cumAll = repository.calculateAhorrosAcumuladosHastaMes(movs, cuentasMap, "2026-11")
        assertEquals(9000.0, cumAll.ahorrosTotales, 0.01)

        val cumOwner1 = repository.calculateAhorrosAcumuladosHastaMes(movs, cuentasMap, "2026-11", filterDuenoId = 1L)
        assertEquals(12000.0, cumOwner1.ahorrosTotales, 0.01)

        val seriesNov = repository.calculateCumulativeCashFlowSeries(movs, cuentasMap, "2026-11")
        assertEquals(30, seriesNov.daysInMonth)
        assertEquals(8000.0, seriesNov.startingBalance, 0.01)
        assertEquals(7000.0, seriesNov.points.first { it.day == 5 }.balance, 0.01)
        assertEquals(12000.0, seriesNov.points.first { it.day == 15 }.balance, 0.01)
        assertEquals(9000.0, seriesNov.points.first { it.day == 20 }.balance, 0.01)
        assertEquals(9000.0, seriesNov.closingBalance, 0.01)
        assertEquals(12000.0, seriesNov.maxBalance, 0.01)
        assertEquals(7000.0, seriesNov.minBalance, 0.01)
    }

    @Test
    fun `cerrarMesContable locks period and prevents subsequent writes or double close`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val duenoId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cuentaId = repository.insertCuenta("BBVA", "BANCO", "MXN", 5000.0, duenoId, mes).getOrThrow()
        val catId = repository.insertCategoria("Varios", "GASTO", "tag")
        val generalId = repository.destinos.first().first { it.duenoId == duenoId }.id

        val cierreRes = repository.cerrarMesContable(mes)
        assertTrue(cierreRes.isSuccess)
        assertEquals("CERRADO", repository.periodos.first().first { it.mesContable == mes }.estado)

        // Intentos de escritura en mes cerrado deben fallar
        assertTrue(repository.registrarGasto("2026-11-28", mes, cuentaId, duenoId, generalId, catId, 100.0, "Tardío").isFailure)
        assertTrue(repository.registrarIngresoDividido("2026-11-28", mes, cuentaId, duenoId, catId, "Tardío", listOf(generalId to 100.0)).isFailure)
        assertTrue(repository.updateDueno(duenoId, "Carlos X", false, "#96D20A", mes).isFailure)
        assertTrue(repository.cerrarMesContable(mes).isFailure)
    }

    @Test
    fun `exportFullBackupJson and auditAndImportFullBackupJson restore valid backups and reject invalid ones`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val duenoId = repository.insertDueno("Elena", false, "#96D20A").getOrThrow()
        repository.insertCuenta("Nu", "BANCO", "MXN", 4200.0, duenoId, mes).getOrThrow()
        repository.saveSyncConfig(
            SyncConfigEntity(
                id = 1,
                workerUrl = "https://mi-worker.workers.dev/api/v1",
                databaseId = "db-123",
                apiSecretToken = "secreto-local",
                divisaBase = "MXN"
            )
        )

        val validJson = repository.exportFullBackupJson()
        // La exportación nunca debe incluir secretos de Cloudflare
        assertFalse(validJson.contains("secreto-local"))

        // Importar JSON corrupto no altera DB
        val badSyntax = repository.auditAndImportFullBackupJson("{not-valid-json")
        assertFalse(badSyntax.isValid)
        assertEquals(1, repository.duenos.first().size)

        // Importar JSON con totales de auditoría manipulados debe fallar sin alterar DB
        val tamperedObj = JSONObject(validJson).apply {
            getJSONObject("resumenAuditoria").put("sumaEntradas", 999999.0)
        }
        val badTotals = repository.auditAndImportFullBackupJson(tamperedObj.toString())
        assertFalse(badTotals.isValid)
        assertTrue(badTotals.errors.any { it.contains("Discrepancia") })
        assertEquals(1, repository.duenos.first().size)

        // Limpiar tablas de datos del usuario en DB manteniendo credenciales locales y restaurar desde el respaldo válido
        val savedCfg = repository.syncConfig.first()
        db.clearAllTables()
        savedCfg?.let { repository.saveSyncConfig(it) }
        assertTrue(repository.duenos.first().isEmpty())

        val okRestore = repository.auditAndImportFullBackupJson(validJson)
        assertTrue(okRestore.isValid)
        assertEquals("Elena", repository.duenos.first().single().nombre)
        assertEquals("Nu", repository.cuentas.first().single().nombre)
        assertEquals("secreto-local", repository.syncConfig.first()?.apiSecretToken)
    }

    @Test
    fun `registrarPrestamoEntreDuenos and abonarDeudaCruzada update physical 4D balances and pair debts accurately`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val familiarId = repository.insertDueno("Familiar", false, "#86D0F7").getOrThrow()
        val sofiaId = repository.insertDueno("Sofía", false, "#C5D2F6").getOrThrow()

        val cCarlos = repository.insertCuenta("BBVA Carlos", "BANCO", "MXN", 2000.0, carlosId, mes).getOrThrow()
        val cFamiliar = repository.insertCuenta("Santander Familiar", "BANCO", "MXN", 5000.0, familiarId, mes).getOrThrow()
        val cSofia = repository.insertCuenta("Efectivo Sofía", "EFECTIVO", "MXN", 3000.0, sofiaId, mes).getOrThrow()
        val catId = repository.insertCategoria("Gasolina", "GASTO", "directions_car")

        val destCarlos = repository.destinos.first().first { it.duenoId == carlosId }.id
        val destFamiliar = repository.destinos.first().first { it.duenoId == familiarId }.id
        val destSofia = repository.destinos.first().first { it.duenoId == sofiaId }.id

        // 1. Préstamo entre cuentas ($1,000 de Familiar -> Carlos)
        repository.registrarPrestamoEntreDuenos(
            fecha = "2026-11-10",
            mesContable = mes,
            duenoAcreedorId = familiarId,
            cuentaAcreedorId = cFamiliar,
            destinoAcreedorId = destFamiliar,
            duenoDeudorId = carlosId,
            monto = 1000.0,
            gastoDirecto = false,
            cuentaDeudorId = cCarlos,
            destinoDeudorId = destCarlos,
            descripcion = "Préstamo rápido efectivo"
        ).getOrThrow()

        // 2. Préstamo por gasto directo ($500 de Sofía pagando gasto para Carlos)
        repository.registrarPrestamoEntreDuenos(
            fecha = "2026-11-12",
            mesContable = mes,
            duenoAcreedorId = sofiaId,
            cuentaAcreedorId = cSofia,
            destinoAcreedorId = destSofia,
            duenoDeudorId = carlosId,
            monto = 500.0,
            gastoDirecto = true,
            categoriaId = catId,
            descripcion = "Gasolina"
        ).getOrThrow()

        var movs = repository.getAllMovimientos().first()
        var saldos = repository.calculateSaldos4D(movs)
        var duenos = repository.duenos.first()
        var cuentasMap = repository.cuentas.first().associateBy { it.id }

        // Verificar saldos físicos inmediatos tras ambos préstamos
        assertEquals(3000.0, saldos.filter { it.cuentaId == cCarlos }.sumOf { it.saldo }, 0.01)
        assertEquals(4000.0, saldos.filter { it.cuentaId == cFamiliar }.sumOf { it.saldo }, 0.01)
        assertEquals(2500.0, saldos.filter { it.cuentaId == cSofia }.sumOf { it.saldo }, 0.01)

        // Deben existir 2 pares de deuda independientes
        var deudas = repository.calculateDeudasCruzadasDetalle(movs, duenos, cuentasMap)
        assertEquals(2, deudas.size)
        assertEquals(1000.0, deudas.first { it.duenoAcreedorId == familiarId }.montoPendiente, 0.01)
        assertEquals(500.0, deudas.first { it.duenoAcreedorId == sofiaId }.montoPendiente, 0.01)

        // 3. Abono parcial real de $400 de Carlos -> Familiar
        repository.abonarDeudaCruzada(
            fecha = "2026-11-15",
            mesContable = mes,
            duenoDeudorId = carlosId,
            cuentaOrigenId = cCarlos,
            destinoOrigenId = destCarlos,
            duenoAcreedorId = familiarId,
            cuentaDestinoId = cFamiliar,
            destinoDestinoId = destFamiliar,
            montoSalida = 400.0,
            descripcion = "Primer abono"
        ).getOrThrow()

        movs = repository.getAllMovimientos().first()
        saldos = repository.calculateSaldos4D(movs)
        deudas = repository.calculateDeudasCruzadasDetalle(movs, duenos, cuentasMap)

        assertEquals(2600.0, saldos.filter { it.cuentaId == cCarlos }.sumOf { it.saldo }, 0.01)
        assertEquals(4400.0, saldos.filter { it.cuentaId == cFamiliar }.sumOf { it.saldo }, 0.01)
        assertEquals(600.0, deudas.first { it.duenoAcreedorId == familiarId }.montoPendiente, 0.01)

        // 4. Abono restante ($600) liquida par Carlos <-> Familiar sin tocar deuda con Sofía
        repository.abonarDeudaCruzada(
            fecha = "2026-11-16",
            mesContable = mes,
            duenoDeudorId = carlosId,
            cuentaOrigenId = cCarlos,
            destinoOrigenId = destCarlos,
            duenoAcreedorId = familiarId,
            cuentaDestinoId = cFamiliar,
            destinoDestinoId = destFamiliar,
            montoSalida = 600.0,
            descripcion = "Finiquito"
        ).getOrThrow()

        movs = repository.getAllMovimientos().first()
        saldos = repository.calculateSaldos4D(movs)
        deudas = repository.calculateDeudasCruzadasDetalle(movs, duenos, cuentasMap)
        assertEquals(5000.0, saldos.filter { it.cuentaId == cFamiliar }.sumOf { it.saldo }, 0.01)
        assertEquals(1, deudas.size)
        assertEquals(sofiaId, deudas.single().duenoAcreedorId)

        // 5. Condonación de deuda con Sofía deja saldo físico de Sofía igual (2500) y limpia deuda
        repository.condonarDeudaCruzada(carlosId, sofiaId, 500.0, mes).getOrThrow()
        movs = repository.getAllMovimientos().first()
        saldos = repository.calculateSaldos4D(movs)
        deudas = repository.calculateDeudasCruzadasDetalle(movs, duenos, cuentasMap)
        assertEquals(2500.0, saldos.filter { it.cuentaId == cSofia }.sumOf { it.saldo }, 0.01)
        assertTrue(deudas.isEmpty())

        // 6. Periodo cerrado rechaza nuevos préstamos
        repository.cerrarMesContable(mes).getOrThrow()
        assertTrue(
            repository.registrarPrestamoEntreDuenos(
                fecha = "2026-11-28",
                mesContable = mes,
                duenoAcreedorId = familiarId,
                cuentaAcreedorId = cFamiliar,
                destinoAcreedorId = destFamiliar,
                duenoDeudorId = carlosId,
                monto = 100.0,
                gastoDirecto = true,
                categoriaId = catId
            ).isFailure
        )
    }

    @Test
    fun `bimonthly fixed expense skips odd months and deleting template preserves payment history`() = runBlocking {
        repository.ensureInitialized()
        val mesNov = "2026-11"
        val duenoId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cuentaId = repository.insertCuenta("BBVA", "BANCO", "MXN", 5000.0, duenoId, mesNov).getOrThrow()
        val generalId = repository.destinos.first().first { it.duenoId == duenoId }.id
        val catId = repository.insertCategoria("Luz", "GASTO", "bolt")

        val gfId = repository.insertGastoFijo(
            nombre = "CFE Bimestral",
            monto = 900.0,
            diaVencimiento = 10,
            cuentaSugeridaId = cuentaId,
            duenoId = duenoId,
            destinoId = generalId,
            categoriaId = catId,
            mesContable = mesNov,
            frecuenciaMeses = 2,
            mesInicio = mesNov
        )

        val novComps = repository.getCompromisosPorMes(mesNov).first()
        assertEquals(1, novComps.size)
        val compNovId = novComps.single().id

        // Pagar el compromiso de noviembre
        repository.pagarCompromiso(compNovId, mesNov).getOrThrow()

        // Diciembre (mes impar respecto a inicio) no debe generar compromiso
        repository.generarCompromisosDelMes("2026-12")
        assertTrue(repository.getCompromisosPorMes("2026-12").first().isEmpty())

        // Enero 2027 (+2 meses) sí debe generar compromiso bimestral
        repository.generarCompromisosDelMes("2027-01")
        assertEquals(1, repository.getCompromisosPorMes("2027-01").first().size)

        // Borrar la plantilla debe eliminar solo la plantilla, manteniendo intacto el pago histórico de noviembre
        repository.deleteGastoFijo(gfId)
        assertTrue(repository.gastosFijos.first().isEmpty())
        val pagoMov = repository.getAllMovimientos().first().find {
            it.tipoMovimiento == "GASTO" && it.descripcion.contains("CFE Bimestral")
        }
        assertTrue(pagoMov != null)
        assertEquals("PAGADO", repository.getCompromisosPorMes(mesNov).first().single().estado)
    }

    @Test
    fun `guided deletion supports transfer and write-off for budgets accounts and owners`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val anaId = repository.insertDueno("Ana", false, "#86D0F7").getOrThrow()
        val c1 = repository.insertCuenta("BBVA", "BANCO", "MXN", 3000.0, carlosId, mes).getOrThrow()
        val c2 = repository.insertCuenta("Efectivo", "EFECTIVO", "MXN", 2000.0, anaId, mes).getOrThrow()
        val catId = repository.insertCategoria("Varios", "GASTO", "tag")

        val carlosGeneral = repository.destinos.first().first { it.duenoId == carlosId && it.nombre == "General" }.id
        val comidaId = repository.insertDestino(carlosId, "Comida", "shopping_cart", c1, 1000.0, mes).getOrThrow()
        repository.insertGastoFijo("Comida Fija", 200.0, 5, c1, carlosId, comidaId, catId, mes)

        // 1. Traspasar presupuesto Comida ($1,000) -> General de Carlos
        repository.deleteDestinoWithOption(comidaId, DeleteResolutionMode.TRANSFER, carlosGeneral, mes).getOrThrow()
        assertFalse(repository.destinos.first().any { it.id == comidaId })
        assertEquals(1, repository.gastosFijos.first().count { it.destinoId == carlosGeneral })

        val saldosAfterBudgetTransfer = repository.calculateSaldos4D(repository.getAllMovimientos().first())
        assertEquals(3000.0, saldosAfterBudgetTransfer.filter { it.destinoId == carlosGeneral }.sumOf { it.saldo }, 0.01)

        // 2. Traspasar cuenta BBVA ($3,000) -> Efectivo ($2,000) => Efectivo queda en $5,000 conservando dueños
        repository.deleteCuentaWithOption(c1, DeleteResolutionMode.TRANSFER, c2, mes).getOrThrow()
        assertFalse(repository.cuentas.first().any { it.id == c1 })
        val saldosAfterAccTransfer = repository.calculateSaldos4D(repository.getAllMovimientos().first())
        assertEquals(5000.0, saldosAfterAccTransfer.filter { it.cuentaId == c2 }.sumOf { it.saldo }, 0.01)
        assertEquals(3000.0, saldosAfterAccTransfer.filter { it.duenoId == carlosId }.sumOf { it.saldo }, 0.01)
        assertEquals(2000.0, saldosAfterAccTransfer.filter { it.duenoId == anaId }.sumOf { it.saldo }, 0.01)

        // 3. Baja definitiva del dueño Carlos ($3,000 desaparecen via AJUSTE) NO debe borrar cuenta compartida c2 con $2,000 de Ana
        repository.deleteDuenoWithOption(carlosId, DeleteResolutionMode.WRITE_OFF, null, mes).getOrThrow()
        assertFalse(repository.duenos.first().any { it.id == carlosId })
        assertTrue(repository.cuentas.first().any { it.id == c2 })
        val saldosFinal = repository.calculateSaldos4D(repository.getAllMovimientos().first())
        assertEquals(0.0, saldosFinal.filter { it.duenoId == carlosId }.sumOf { it.saldo }, 0.01)
        assertEquals(2000.0, saldosFinal.filter { it.cuentaId == c2 }.sumOf { it.saldo }, 0.01)
    }

    @Test
    fun `shared account creation splits across 3 owners and vincularDuenoACuenta links extra owner`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val anaId = repository.insertDueno("Ana", false, "#86D0F7").getOrThrow()
        val luisId = repository.insertDueno("Luis", false, "#FFB74D").getOrThrow()

        // 1. Crear cuenta compartida directamente entre 3 dueños
        val sharedId = repository.insertCuentaCompartida(
            nombre = "Casa Compartida",
            tipo = "BANCO",
            moneda = "MXN",
            aportes = listOf(carlosId to 5000.0, anaId to 3000.0, luisId to 2000.0),
            duenoPrincipalId = carlosId,
            mesContable = mes
        ).getOrThrow()

        // 2. Crear cuenta individual de Carlos y vincular después a Ana (por ingreso) y a Luis (por traspaso desde otra cuenta)
        val bbvaCarlos = repository.insertCuenta("BBVA Carlos", "BANCO", "MXN", 4000.0, carlosId, mes).getOrThrow()
        val efectivoLuis = repository.insertCuenta("Efectivo Luis", "EFECTIVO", "MXN", 1500.0, luisId, mes).getOrThrow()

        // Vincular a Ana por aporte directo de $1,000
        repository.vincularDuenoACuenta(
            cuentaId = bbvaCarlos,
            duenoId = anaId,
            monto = 1000.0,
            mesContable = mes
        ).getOrThrow()

        // Intentar vincular a Luis traspasando más de lo que tiene debe fallar
        assertTrue(
            repository.vincularDuenoACuenta(
                cuentaId = bbvaCarlos,
                duenoId = luisId,
                monto = 2000.0,
                mesContable = mes,
                cuentaOrigenId = efectivoLuis
            ).isFailure
        )

        // Vincular a Luis traspasando $500 desde Efectivo Luis
        repository.vincularDuenoACuenta(
            cuentaId = bbvaCarlos,
            duenoId = luisId,
            monto = 500.0,
            mesContable = mes,
            cuentaOrigenId = efectivoLuis
        ).getOrThrow()

        val movs = repository.getAllMovimientos().first()
        val saldos4D = repository.calculateSaldos4D(movs)
        val cuentasResumen = repository.calculateCuentasResumen(
            cuentas = repository.cuentas.first(),
            saldos4D = saldos4D,
            compromisos = emptyList()
        )

        val sharedSummary = cuentasResumen.first { it.cuenta.id == sharedId }
        assertEquals(10000.0, sharedSummary.saldoFisico, 0.01)
        assertEquals(3, sharedSummary.desglosePorDueno.size)
        assertEquals(5000.0, sharedSummary.desglosePorDueno[carlosId] ?: 0.0, 0.01)
        assertEquals(3000.0, sharedSummary.desglosePorDueno[anaId] ?: 0.0, 0.01)
        assertEquals(2000.0, sharedSummary.desglosePorDueno[luisId] ?: 0.0, 0.01)

        val bbvaSummary = cuentasResumen.first { it.cuenta.id == bbvaCarlos }
        assertEquals(5500.0, bbvaSummary.saldoFisico, 0.01)
        assertEquals(3, bbvaSummary.desglosePorDueno.size)
        assertEquals(4000.0, bbvaSummary.desglosePorDueno[carlosId] ?: 0.0, 0.01)
        assertEquals(1000.0, bbvaSummary.desglosePorDueno[anaId] ?: 0.0, 0.01)
        assertEquals(500.0, bbvaSummary.desglosePorDueno[luisId] ?: 0.0, 0.01)

        val efectivoLuisSummary = cuentasResumen.first { it.cuenta.id == efectivoLuis }
        assertEquals(1000.0, efectivoLuisSummary.saldoFisico, 0.01)
    }

    @Test
    fun `general budget normalizes USD and MXN balances to base currency using parity`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cuentaMxn = repository.insertCuenta("BBVA MXN", "BANCO", "MXN", 500.0, carlosId, mes).getOrThrow()
        val cuentaUsd = repository.insertCuenta("Broker USD", "AHORRO", "USD", 500.0, carlosId, mes).getOrThrow()
        val catId = repository.insertCategoria("Varios", "GASTO", "tag")

        val duenos = repository.duenos.first()
        val cuentas = repository.cuentas.first()
        val destinos = repository.destinos.first()
        val generalDest = destinos.first { it.duenoId == carlosId && it.nombre == "General" }

        // Sin gasto: 500 USD * 20.0 + 500 MXN = 10,500.00 MXN
        var movs = repository.getAllMovimientos().first()
        var saldos4D = repository.calculateSaldos4D(movs)
        var resumenMxn = repository.calculatePresupuestosResumen(
            destinos = destinos,
            duenos = duenos,
            cuentas = cuentas,
            saldos4D = saldos4D,
            movimientos = movs,
            mesActual = mes,
            paridadUsdMxn = 20.0,
            baseCurrency = "MXN"
        ).first { it.destino.id == generalDest.id }

        assertEquals(10500.0, resumenMxn.saldoDisponible, 0.01)
        assertEquals(10500.0, resumenMxn.asignadoMes, 0.01)
        assertEquals(10500.0, resumenMxn.limite, 0.01)
        val respaldoUsd = resumenMxn.respaldosFisicos.first { it.cuentaNombre == "Broker USD" }
        assertEquals(10000.0, respaldoUsd.monto, 0.01)
        assertEquals(500.0, respaldoUsd.montoOriginal, 0.01)
        assertEquals("USD", respaldoUsd.monedaOriginal)
        assertEquals(95.24f, respaldoUsd.porcentaje, 0.1f)

        // Gasto de 100 USD debe convertirse a 2,000 MXN en gastadoMes y dejar 8,500 MXN disponible
        repository.registrarGasto(
            fecha = "2026-11-12",
            mesContable = mes,
            cuentaOrigenId = cuentaUsd,
            duenoOrigenId = carlosId,
            destinoOrigenId = generalDest.id,
            categoriaId = catId,
            monto = 100.0,
            descripcion = "Compra en USD"
        ).getOrThrow()

        movs = repository.getAllMovimientos().first()
        saldos4D = repository.calculateSaldos4D(movs)
        resumenMxn = repository.calculatePresupuestosResumen(
            destinos = destinos,
            duenos = duenos,
            cuentas = cuentas,
            saldos4D = saldos4D,
            movimientos = movs,
            mesActual = mes,
            paridadUsdMxn = 20.0,
            baseCurrency = "MXN"
        ).first { it.destino.id == generalDest.id }

        assertEquals(8500.0, resumenMxn.saldoDisponible, 0.01)
        assertEquals(2000.0, resumenMxn.gastadoMes, 0.01)
        assertEquals(10500.0, resumenMxn.limite, 0.01)

        // Si la divisa base es USD: 400 USD + (500 MXN / 20.0) = 425.00 USD
        val resumenUsd = repository.calculatePresupuestosResumen(
            destinos = destinos,
            duenos = duenos,
            cuentas = cuentas,
            saldos4D = saldos4D,
            movimientos = movs,
            mesActual = mes,
            paridadUsdMxn = 20.0,
            baseCurrency = "USD"
        ).first { it.destino.id == generalDest.id }

        assertEquals(425.0, resumenUsd.saldoDisponible, 0.01)
        assertEquals(100.0, resumenUsd.gastadoMes, 0.01)
        assertEquals(525.0, resumenUsd.limite, 0.01)
        assertEquals(cuentaMxn, cuentas.first { it.id == cuentaMxn }.id)
    }

    @Test
    fun `disabled accounts are excluded from budgets and owner totals while hidden accounts stay in budgets`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cuentaMxn = repository.insertCuenta("BBVA MXN", "BANCO", "MXN", 1000.0, carlosId, mes).getOrThrow()
        val cuentaUsd = repository.insertCuenta("Broker USD", "AHORRO", "USD", 100.0, carlosId, mes).getOrThrow()

        val comidaId = repository.insertDestino(
            duenoId = carlosId,
            nombre = "Comida",
            icono = "restaurant",
            cuentaOrigenId = cuentaMxn,
            montoApartar = 500.0,
            mesContable = mes
        ).getOrThrow()
        val destinos = repository.destinos.first()
        val generalId = destinos.first { it.duenoId == carlosId && it.nombre == "General" }.id

        // Apartar también 50 USD hacia Comida desde Broker USD
        repository.reasignarPresupuesto(
            fecha = "2026-11-10",
            mesContable = mes,
            cuentaId = cuentaUsd,
            duenoId = carlosId,
            destinoOrigenId = generalId,
            destinoDestinoId = comidaId,
            monto = 50.0,
            descripcion = "Apartado USD para comida"
        ).getOrThrow()

        suspend fun computeTotals(): Triple<Double, Double, Double> {
            val duenos = repository.duenos.first()
            val cuentas = repository.cuentas.first()
            val movs = repository.getAllMovimientos().first()
            val saldos4D = repository.calculateSaldos4D(movs)
            val presupuestos = repository.calculatePresupuestosResumen(
                destinos = destinos,
                duenos = duenos,
                cuentas = cuentas,
                saldos4D = saldos4D,
                movimientos = movs,
                mesActual = mes,
                paridadUsdMxn = 20.0,
                baseCurrency = "MXN"
            )
            val duenoRes = repository.calculateDuenosResumen(
                duenos = duenos,
                cuentas = cuentas,
                saldos4D = saldos4D,
                compromisos = emptyList(),
                movimientos = movs,
                presupuestos = presupuestos,
                mesActual = mes,
                paridadUsdMxn = 20.0,
                baseCurrency = "MXN"
            ).first { it.dueno.id == carlosId }
            val genDisp = presupuestos.first { it.destino.id == generalId }.saldoDisponible
            val comDisp = presupuestos.first { it.destino.id == comidaId }.saldoDisponible
            return Triple(genDisp, comDisp, duenoRes.saldoFisicoTotal)
        }

        // Ambas habilitadas y visibles: General = 500 MXN + 50 USD*20 = 1500, Comida = 1500, Dueño = 3000
        val (genInit, comInit, ownerInit) = computeTotals()
        assertEquals(1500.0, genInit, 0.01)
        assertEquals(1500.0, comInit, 0.01)
        assertEquals(3000.0, ownerInit, 0.01)

        // Desactivar Broker USD: se excluye de TODOS los presupuestos y del total del dueño
        repository.updateCuentaHabilitada(cuentaUsd, false)
        assertFalse(repository.cuentas.first().first { it.id == cuentaUsd }.habilitada)
        val (genNoUsd, comNoUsd, ownerNoUsd) = computeTotals()
        assertEquals(500.0, genNoUsd, 0.01)
        assertEquals(500.0, comNoUsd, 0.01)
        assertEquals(1000.0, ownerNoUsd, 0.01)

        // Reactivar Broker USD y ocultar BBVA MXN (visibleEnDashboard = false):
        // oculta BBVA MXN del total del dueño/global (2000), pero la mantiene visible en Apartados (1500 c/u)
        repository.updateCuentaHabilitada(cuentaUsd, true)
        repository.updateCuentasVisibility(mapOf(cuentaMxn to false, cuentaUsd to true))
        val (genNoMxn, comNoMxn, ownerNoMxn) = computeTotals()
        assertEquals(1500.0, genNoMxn, 0.01)
        assertEquals(1500.0, comNoMxn, 0.01)
        assertEquals(2000.0, ownerNoMxn, 0.01)
    }

    @Test
    fun `disabled accounts block movements transfers loans budgets and commitment payments`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val anaId = repository.insertDueno("Ana", false, "#38BDF8").getOrThrow()
        val cuentaActiva = repository.insertCuenta("Efectivo", "EFECTIVO", "MXN", 1000.0, carlosId, mes).getOrThrow()
        val cuentaDesactivada = repository.insertCuenta("BBVA Bloqueada", "BANCO", "MXN", 1000.0, carlosId, mes).getOrThrow()
        val cuentaAna = repository.insertCuenta("Cuenta Ana", "BANCO", "MXN", 500.0, anaId, mes).getOrThrow()

        val catGasto = repository.insertCategoria("Varios", "GASTO", "tag")
        val catIngreso = repository.insertCategoria("Nómina", "INGRESO", "payments")
        val destinos = repository.destinos.first()
        val generalCarlos = destinos.first { it.duenoId == carlosId && it.nombre == "General" }.id
        val generalAna = destinos.first { it.duenoId == anaId && it.nombre == "General" }.id
        val extraCarlos = repository.insertDestino(
            duenoId = carlosId,
            nombre = "Ahorro Extra",
            icono = "savings",
            cuentaOrigenId = cuentaActiva,
            montoApartar = 200.0,
            mesContable = mes
        ).getOrThrow()

        // Crear gasto fijo con compromiso pendiente sobre cuentaDesactivada antes de apagarla
        repository.insertGastoFijo(
            nombre = "Internet",
            monto = 300.0,
            diaVencimiento = 15,
            cuentaSugeridaId = cuentaDesactivada,
            duenoId = carlosId,
            destinoId = generalCarlos,
            categoriaId = catGasto,
            mesContable = mes
        )
        val compromisoId = repository.getCompromisosPorMes(mes).first().first().id

        // Desactivar cuentaDesactivada
        repository.updateCuentaHabilitada(cuentaDesactivada, false)

        // 1. Gasto bloqueado
        assertTrue(
            repository.registrarGasto(
                fecha = "2026-11-12",
                mesContable = mes,
                cuentaOrigenId = cuentaDesactivada,
                duenoOrigenId = carlosId,
                destinoOrigenId = generalCarlos,
                categoriaId = catGasto,
                monto = 50.0,
                descripcion = "Bloqueado"
            ).isFailure
        )

        // 2. Ingreso bloqueado
        assertTrue(
            repository.registrarIngresoDividido(
                fecha = "2026-11-12",
                mesContable = mes,
                cuentaDestinoId = cuentaDesactivada,
                duenoDestinoId = carlosId,
                categoriaId = catIngreso,
                descripcion = "Bloqueado",
                asignaciones = listOf(generalCarlos to 100.0)
            ).isFailure
        )

        // 3. Transferencias bloqueadas tanto en origen como en destino
        assertTrue(
            repository.moverEntreCuentas(
                fecha = "2026-11-12",
                mesContable = mes,
                cuentaOrigenId = cuentaDesactivada,
                cuentaDestinoId = cuentaActiva,
                duenoId = carlosId,
                destinoOrigenId = generalCarlos,
                destinoDestinoId = generalCarlos,
                montoOrigen = 100.0,
                montoDestino = 100.0,
                descripcion = "Desde desactivada"
            ).isFailure
        )
        assertTrue(
            repository.moverEntreCuentas(
                fecha = "2026-11-12",
                mesContable = mes,
                cuentaOrigenId = cuentaActiva,
                cuentaDestinoId = cuentaDesactivada,
                duenoId = carlosId,
                destinoOrigenId = generalCarlos,
                destinoDestinoId = generalCarlos,
                montoOrigen = 100.0,
                montoDestino = 100.0,
                descripcion = "Hacia desactivada"
            ).isFailure
        )

        // 4. Reasignación de presupuesto y creación de presupuesto usando cuenta desactivada bloqueadas
        assertTrue(
            repository.reasignarPresupuesto(
                fecha = "2026-11-12",
                mesContable = mes,
                cuentaId = cuentaDesactivada,
                duenoId = carlosId,
                destinoOrigenId = generalCarlos,
                destinoDestinoId = extraCarlos,
                monto = 50.0,
                descripcion = "Bloqueado"
            ).isFailure
        )
        assertTrue(
            repository.insertDestino(
                duenoId = carlosId,
                nombre = "Nuevo Bloqueado",
                icono = "wallet",
                cuentaOrigenId = cuentaDesactivada,
                montoApartar = 50.0,
                mesContable = mes
            ).isFailure
        )

        // 5. Préstamos entre dueños bloqueados si acreedor o deudor usa cuenta desactivada
        assertTrue(
            repository.registrarPrestamoEntreDuenos(
                fecha = "2026-11-12",
                mesContable = mes,
                duenoAcreedorId = carlosId,
                cuentaAcreedorId = cuentaDesactivada,
                destinoAcreedorId = generalCarlos,
                duenoDeudorId = anaId,
                monto = 100.0,
                gastoDirecto = true,
                descripcion = "Préstamo origen bloqueado"
            ).isFailure
        )
        assertTrue(
            repository.registrarPrestamoEntreDuenos(
                fecha = "2026-11-12",
                mesContable = mes,
                duenoAcreedorId = anaId,
                cuentaAcreedorId = cuentaAna,
                destinoAcreedorId = generalAna,
                duenoDeudorId = carlosId,
                monto = 100.0,
                gastoDirecto = false,
                cuentaDeudorId = cuentaDesactivada,
                destinoDeudorId = generalCarlos,
                descripcion = "Préstamo destino bloqueado"
            ).isFailure
        )

        // 6. Cuadre, vinculación de dueño y pago de compromiso bloqueados
        assertTrue(
            repository.cuadrarCuenta(
                cuentaId = cuentaDesactivada,
                mesContable = mes,
                saldoTeorico = 1000.0,
                saldoFisicoReal = 950.0,
                duenoAbsorbeId = carlosId,
                destinoAbsorbeId = generalCarlos,
                nota = "Bloqueado"
            ).isFailure
        )
        assertTrue(
            repository.vincularDuenoACuenta(
                cuentaId = cuentaDesactivada,
                duenoId = anaId,
                monto = 100.0,
                mesContable = mes
            ).isFailure
        )
        assertTrue(repository.pagarCompromiso(compromisoId, mes).isFailure)

        // Confirmar que cuentaActiva sigue operando con normalidad
        assertTrue(
            repository.registrarGasto(
                fecha = "2026-11-12",
                mesContable = mes,
                cuentaOrigenId = cuentaActiva,
                duenoOrigenId = carlosId,
                destinoOrigenId = generalCarlos,
                categoriaId = catGasto,
                monto = 50.0,
                descripcion = "Gasto válido"
            ).isSuccess
        )
    }

    @Test
    fun `sanitizeDecimalAmountValue normalizes commas leading dots and limits two decimals`() {
        val prev = TextFieldValue("")
        assertEquals("0.", sanitizeDecimalAmountValue(TextFieldValue("."), prev).text)
        assertEquals("12.50", sanitizeDecimalAmountValue(TextFieldValue("12,50"), prev).text)
        assertEquals("45", sanitizeDecimalAmountValue(TextFieldValue("045"), prev).text)
        assertEquals("0.25", sanitizeDecimalAmountValue(TextFieldValue("0.25"), prev).text)

        val twoDecimals = TextFieldValue("10.25")
        assertEquals("10.25", sanitizeDecimalAmountValue(TextFieldValue("10.259"), twoDecimals).text)
        assertEquals("10.25", sanitizeDecimalAmountValue(TextFieldValue("10.25a"), twoDecimals).text)
    }

    @Test
    fun `transaction capture modals omit custom keypad and expose native decimal input with dirty tracking`() {
        val sampleCuentas = listOf(
            CuentaResumen(
                cuenta = CuentaEntity(id = 1L, nombre = "BBVA", tipo = "BANCO", moneda = "MXN", habilitada = true, duenoPrincipalId = 1L),
                saldoFisico = 5000.0,
                saldoDisponibleReal = 5000.0,
                desglosePorDueno = mapOf(1L to 5000.0)
            ),
            CuentaResumen(
                cuenta = CuentaEntity(id = 2L, nombre = "Efectivo", tipo = "EFECTIVO", moneda = "MXN", habilitada = true, duenoPrincipalId = 1L),
                saldoFisico = 1500.0,
                saldoDisponibleReal = 1500.0,
                desglosePorDueno = mapOf(1L to 1500.0)
            )
        )
        val sampleDuenos = listOf(
            DuenoResumen(
                dueno = DuenoEntity(id = 1L, nombre = "Carlos"),
                saldoFisicoTotal = 6500.0,
                dineroLibre = 6500.0,
                compromisosFijos = 0.0,
                porcentajePatrimonio = 100f,
                cuentasCount = 2
            ),
            DuenoResumen(
                dueno = DuenoEntity(id = 2L, nombre = "Ana"),
                saldoFisicoTotal = 0.0,
                dineroLibre = 0.0,
                compromisosFijos = 0.0,
                porcentajePatrimonio = 0f,
                cuentasCount = 0
            )
        )
        val samplePresupuestos = listOf(
            PresupuestoResumen(
                destino = DestinoEntity(id = 1L, duenoId = 1L, nombre = "General"),
                duenoNombre = "Carlos",
                saldoDisponible = 6500.0,
                asignadoMes = 6500.0,
                gastadoMes = 0.0,
                limite = 6500.0
            )
        )
        val sampleCats = listOf(
            CategoriaEntity(id = 1L, nombre = "Varios", tipo = "AMBOS", icono = "tag")
        )

        var expenseDirty = false
        var incomeDirty = false
        var moveDirty = false
        var reconcileDirty = false
        var fixedDirty = false

        var activeModal by mutableStateOf(0)

        composeTestRule.setContent {
            MyApplicationTheme {
                when (activeModal) {
                    0 -> RegisterExpenseSheet(
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        categorias = sampleCats,
                        onDismiss = {},
                        onSubmit = { _, _, _, _, _, _, _, _, _, _ -> },
                        onOpenNewCategory = {},
                        onDirtyChange = { expenseDirty = it }
                    )
                    1 -> RegisterIncomeSheet(
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        categorias = sampleCats,
                        onDismiss = {},
                        onOpenNewBudget = {},
                        onSubmit = { _, _, _, _, _, _ -> },
                        onDirtyChange = { incomeDirty = it }
                    )
                    2 -> MoveOrReassignSheet(
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        categorias = sampleCats,
                        saldos4D = emptyList(),
                        deudasCruzadas = emptyList(),
                        paridadUsdMxn = 20.0,
                        baseCurrency = "MXN",
                        onDismiss = {},
                        onConfirmTransfer = { _, _, _, _, _, _, _, _, _, _ -> },
                        onConfirmReassign = { _, _, _, _, _, _, _ -> },
                        onRegistrarPrestamo = { _, _, _, _, _, _, _, _, _, _, _ -> },
                        onAbonarDeuda = { _, _, _, _, _, _, _, _, _ -> },
                        onCondonarDeuda = { _, _, _, _, _ -> },
                        onDirtyChange = { moveDirty = it }
                    )
                    3 -> ReconcileSheet(
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        onDismiss = {},
                        onConfirm = { _, _, _, _, _, _, _ -> },
                        onDirtyChange = { reconcileDirty = it }
                    )
                    4 -> NewFixedExpenseSheet(
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        categorias = sampleCats,
                        onDismiss = {},
                        onSubmit = { _, _, _, _, _, _, _, _ -> },
                        onDirtyChange = { fixedDirty = it }
                    )
                }
            }
        }

        // 1. Gasto rápido
        composeTestRule.onNodeWithTag("keypad_btn_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("expense_amount_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("expense_amount_input").performTextInput("120.50")
        composeTestRule.waitForIdle()
        assertTrue(expenseDirty)

        // 2. Ingreso
        activeModal = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("keypad_btn_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("income_amount_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("income_amount_input").performTextInput("800")
        composeTestRule.waitForIdle()
        assertTrue(incomeDirty)

        // 3. Mover / Reasignar / Préstamo
        activeModal = 2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("keypad_btn_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("move_amount_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_amount_input").performTextInput("350")
        composeTestRule.waitForIdle()
        assertTrue(moveDirty)

        // 4. Cuadrar
        activeModal = 3
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("keypad_btn_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("reconcile_amount_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reconcile_amount_input").performTextReplacement("4850.00")
        composeTestRule.waitForIdle()
        assertTrue(reconcileDirty)

        // 5. Gasto fijo
        activeModal = 4
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("keypad_btn_1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("fixed_expense_amount_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fixed_expense_amount_input").performTextInput("499")
        composeTestRule.waitForIdle()
        assertTrue(fixedDirty)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun `dirty capture modal intercepts swipe or close with discard confirmation dialog`() {
        val sampleCuentas = listOf(
            CuentaResumen(
                cuenta = CuentaEntity(id = 1L, nombre = "BBVA", tipo = "BANCO", moneda = "MXN", habilitada = true, duenoPrincipalId = 1L),
                saldoFisico = 5000.0,
                saldoDisponibleReal = 5000.0,
                desglosePorDueno = mapOf(1L to 5000.0)
            )
        )
        val sampleDuenos = listOf(
            DuenoResumen(
                dueno = DuenoEntity(id = 1L, nombre = "Carlos"),
                saldoFisicoTotal = 5000.0,
                dineroLibre = 5000.0,
                compromisosFijos = 0.0,
                porcentajePatrimonio = 100f,
                cuentasCount = 1
            )
        )
        val samplePresupuestos = listOf(
            PresupuestoResumen(
                destino = DestinoEntity(id = 1L, duenoId = 1L, nombre = "General"),
                duenoNombre = "Carlos",
                saldoDisponible = 5000.0,
                asignadoMes = 5000.0,
                gastadoMes = 0.0,
                limite = 5000.0
            )
        )
        val sampleCats = listOf(
            CategoriaEntity(id = 1L, nombre = "Varios", tipo = "AMBOS", icono = "tag")
        )

        var showSheet by mutableStateOf(true)
        var capturedConfirmValueChange: ((SheetValue) -> Boolean)? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                if (showSheet) {
                    var hasUnsavedChanges by remember { mutableStateOf(false) }
                    var showDiscardDialog by remember { mutableStateOf(false) }
                    val currentDirty by rememberUpdatedState(hasUnsavedChanges)

                    val confirmChange: (SheetValue) -> Boolean = { target ->
                        if (target == SheetValue.Hidden && currentDirty) {
                            showDiscardDialog = true
                            false
                        } else {
                            true
                        }
                    }
                    capturedConfirmValueChange = confirmChange

                    val sheetState = rememberModalBottomSheetState(
                        skipPartiallyExpanded = true,
                        confirmValueChange = confirmChange
                    )

                    ModalBottomSheet(
                        onDismissRequest = {
                            if (hasUnsavedChanges) showDiscardDialog = true else showSheet = false
                        },
                        sheetState = sheetState,
                        dragHandle = null
                    ) {
                        RegisterExpenseSheet(
                            cuentas = sampleCuentas,
                            duenos = sampleDuenos,
                            presupuestos = samplePresupuestos,
                            categorias = sampleCats,
                            onDismiss = {
                                if (hasUnsavedChanges) showDiscardDialog = true else showSheet = false
                            },
                            onSubmit = { _, _, _, _, _, _, _, _, _, _ -> showSheet = false },
                            onOpenNewCategory = {},
                            onDirtyChange = { hasUnsavedChanges = it }
                        )
                    }

                    if (showDiscardDialog) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showDiscardDialog = false },
                            title = { androidx.compose.material3.Text("¿Descartar cambios?") },
                            text = { androidx.compose.material3.Text("Tienes datos capturados sin guardar.") },
                            confirmButton = {
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        showDiscardDialog = false
                                        hasUnsavedChanges = false
                                        showSheet = false
                                    }
                                ) { androidx.compose.material3.Text("Descartar") }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(
                                    onClick = { showDiscardDialog = false }
                                ) { androidx.compose.material3.Text("Seguir editando") }
                            }
                        )
                    }
                }
            }
        }

        // Sin datos: cerrar cierra inmediatamente sin confirmación
        composeTestRule.waitForIdle()
        assertTrue(capturedConfirmValueChange!!.invoke(SheetValue.Hidden))
        composeTestRule.onNodeWithContentDescription("Cerrar").performClick()
        composeTestRule.waitForIdle()
        assertFalse(showSheet)

        // Reabrir y capturar un monto
        showSheet = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expense_amount_input").performTextInput("245.50")
        composeTestRule.waitForIdle()

        // Intento de swipe (SheetValue.Hidden) debe bloquearse y mostrar diálogo
        assertFalse(capturedConfirmValueChange.invoke(SheetValue.Hidden))
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("¿Descartar cambios?").assertIsDisplayed()

        // "Seguir editando" mantiene el modal abierto con los datos capturados
        composeTestRule.onNodeWithText("Seguir editando").performClick()
        composeTestRule.waitForIdle()
        assertTrue(showSheet)
        composeTestRule.onNodeWithTag("expense_amount_input").assertIsDisplayed()

        // Pulsar Cerrar también muestra el diálogo y "Descartar" cierra el modal
        composeTestRule.onNodeWithContentDescription("Cerrar").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("¿Descartar cambios?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Descartar").performClick()
        composeTestRule.waitForIdle()
        assertFalse(showSheet)
    }

    @Test
    fun `fixed expense and capture modals strictly scope coordinates per selected owner without cross-owner leakage`() {
        val sampleCuentas = listOf(
            CuentaResumen(
                cuenta = CuentaEntity(id = 1L, nombre = "BBVA Carlos", tipo = "BANCO", moneda = "MXN", habilitada = true, duenoPrincipalId = 1L),
                saldoFisico = 5000.0,
                saldoDisponibleReal = 5000.0,
                desglosePorDueno = mapOf(1L to 5000.0)
            ),
            CuentaResumen(
                cuenta = CuentaEntity(id = 2L, nombre = "Nu Ana", tipo = "BANCO", moneda = "MXN", habilitada = true, duenoPrincipalId = 2L),
                saldoFisico = 3000.0,
                saldoDisponibleReal = 3000.0,
                desglosePorDueno = mapOf(2L to 3000.0)
            )
        )
        val sampleDuenos = listOf(
            DuenoResumen(dueno = DuenoEntity(id = 1L, nombre = "Carlos"), saldoFisicoTotal = 5000.0, dineroLibre = 5000.0, compromisosFijos = 0.0, porcentajePatrimonio = 62f, cuentasCount = 1),
            DuenoResumen(dueno = DuenoEntity(id = 2L, nombre = "Ana"), saldoFisicoTotal = 3000.0, dineroLibre = 3000.0, compromisosFijos = 0.0, porcentajePatrimonio = 38f, cuentasCount = 1),
            DuenoResumen(dueno = DuenoEntity(id = 3L, nombre = "Pedro"), saldoFisicoTotal = 0.0, dineroLibre = 0.0, compromisosFijos = 0.0, porcentajePatrimonio = 0f, cuentasCount = 0)
        )
        val samplePresupuestos = listOf(
            PresupuestoResumen(destino = DestinoEntity(id = 10L, duenoId = 1L, nombre = "Hogar Carlos"), duenoNombre = "Carlos", saldoDisponible = 5000.0, asignadoMes = 5000.0, gastadoMes = 0.0, limite = 5000.0),
            PresupuestoResumen(destino = DestinoEntity(id = 20L, duenoId = 2L, nombre = "Personal Ana"), duenoNombre = "Ana", saldoDisponible = 3000.0, asignadoMes = 3000.0, gastadoMes = 0.0, limite = 3000.0)
        )
        val sampleCats = listOf(
            CategoriaEntity(id = 1L, nombre = "Servicios", tipo = "AMBOS", icono = "bolt")
        )

        var activeModal by mutableStateOf(0)

        composeTestRule.setContent {
            MyApplicationTheme {
                when (activeModal) {
                    0 -> NewFixedExpenseSheet(
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        categorias = sampleCats,
                        onDismiss = {},
                        onSubmit = { _, _, _, _, _, _, _, _ -> }
                    )
                    1 -> RegisterExpenseSheet(
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        categorias = sampleCats,
                        onDismiss = {},
                        onSubmit = { _, _, _, _, _, _, _, _, _, _ -> },
                        onOpenNewCategory = {}
                    )
                    2 -> RegisterIncomeSheet(
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        categorias = sampleCats,
                        onDismiss = {},
                        onOpenNewBudget = {},
                        onSubmit = { _, _, _, _, _, _ -> }
                    )
                    3 -> MoveOrReassignSheet(
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        categorias = sampleCats,
                        saldos4D = listOf(
                            Saldo4D(cuentaId = 1L, duenoId = 1L, destinoId = 10L, mesOrigen = "2026-11", saldo = 5000.0)
                        ),
                        deudasCruzadas = emptyList(),
                        paridadUsdMxn = 20.0,
                        baseCurrency = "MXN",
                        initialTab = 0,
                        onDismiss = {},
                        onConfirmTransfer = { _, _, _, _, _, _, _, _, _, _ -> },
                        onConfirmReassign = { _, _, _, _, _, _, _ -> },
                        onRegistrarPrestamo = { _, _, _, _, _, _, _, _, _, _, _ -> },
                        onAbonarDeuda = { _, _, _, _, _, _, _, _, _ -> },
                        onCondonarDeuda = { _, _, _, _, _ -> }
                    )
                    4 -> ReconcileSheet(
                        cuentas = listOf(
                            sampleCuentas[0],
                            CuentaResumen(
                                cuenta = CuentaEntity(id = 3L, nombre = "Banco Pedro", tipo = "BANCO", moneda = "MXN", habilitada = true, duenoPrincipalId = 3L),
                                saldoFisico = 200.0,
                                saldoDisponibleReal = 200.0,
                                desglosePorDueno = mapOf(3L to 200.0)
                            )
                        ),
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        onDismiss = {},
                        onConfirm = { _, _, _, _, _, _, _ -> }
                    )
                }
            }
        }

        // 1. NewFixedExpenseSheet: Carlos -> Ana -> Pedro (sin cuentas ni presupuestos)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fixed_expense_amount_input").performTextInput("350")
        composeTestRule.onNodeWithTag("fixed_expense_concept_input").performScrollTo().performTextInput("Internet")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fixed_budget_selector").performScrollTo()
        composeTestRule.onNodeWithText("Hogar Carlos").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fixed_account_selector").performScrollTo()
        composeTestRule.onNodeWithText("BBVA Carlos").assertIsDisplayed()
        composeTestRule.onNodeWithTag("submit_fixed_expense_btn").assertIsEnabled()

        composeTestRule.onNodeWithTag("fixed_owner_chip_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fixed_budget_selector").performScrollTo()
        composeTestRule.onNodeWithText("Personal Ana").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fixed_account_selector").performScrollTo()
        composeTestRule.onNodeWithText("Nu Ana").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hogar Carlos").assertDoesNotExist()
        composeTestRule.onNodeWithTag("submit_fixed_expense_btn").assertIsEnabled()

        composeTestRule.onNodeWithTag("fixed_owner_chip_3").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("fixed_budget_selector").performScrollTo()
        composeTestRule.onNodeWithText("Sin apartados para este dueño").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fixed_account_selector").performScrollTo()
        composeTestRule.onNodeWithText("Sin cuentas para este dueño").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hogar Carlos").assertDoesNotExist()
        composeTestRule.onNodeWithText("BBVA Carlos").assertDoesNotExist()
        composeTestRule.onNodeWithTag("submit_fixed_expense_btn").assertIsNotEnabled()

        // 2. RegisterExpenseSheet: al seleccionar Pedro muestra coordenadas vacías y bloquea envío
        activeModal = 1
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expense_amount_input").performTextInput("100")
        composeTestRule.onNodeWithTag("expense_owner_selector").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pedro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expense_account_selector").performScrollTo()
        composeTestRule.onNodeWithText("Sin cuentas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("expense_budget_selector").performScrollTo()
        composeTestRule.onNodeWithText("Sin apart.").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hogar Carlos").assertDoesNotExist()

        // 3. RegisterIncomeSheet: al seleccionar Pedro muestra cuenta vacía
        activeModal = 2
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("income_owner_selector").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pedro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("income_account_selector").performScrollTo()
        composeTestRule.onNodeWithText("Sin cuentas").assertIsDisplayed()
        composeTestRule.onNodeWithText("BBVA Carlos").assertDoesNotExist()

        // 4. MoveOrReassignSheet: elegir Pedro mantiene selector de dueño accesible y muestra aviso por dueño
        activeModal = 3
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_owner_selector").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pedro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("move_owner_missing_coords_warning").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_owner_selector").performScrollTo().assertIsDisplayed()

        // Préstamos: si el deudor es Pedro (sin cuentas/presupuestos), "Pasar a cuenta" bloquea envío y "Lo gasté directo" lo habilita
        composeTestRule.onNodeWithTag("move_tab_loans").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("loan_borrow_amount_input").performTextInput("200")
        composeTestRule.onNodeWithTag("loan_deudor_selector").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Pedro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("loan_dest_account_selector").performScrollTo()
        composeTestRule.onNodeWithText("Sin cuentas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("submit_loan_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("loan_mode_direct").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("submit_loan_button").assertIsEnabled()

        // 5. ReconcileSheet: seleccionar Banco Pedro actualiza dueño a Pedro y muestra "Sin apartados para este dueño"
        activeModal = 4
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reconcile_account_selector").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Banco Pedro ($200.00 MXN)").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("reconcile_budget_selector").performScrollTo()
        composeTestRule.onNodeWithText("Sin apartados para este dueño").assertIsDisplayed()
        composeTestRule.onNodeWithText("Hogar Carlos").assertDoesNotExist()
    }

    @Test
    fun `cancelarMovimiento reverts GASTO and restores funds to origin owner account and budget`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val duenoId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cuentaId = repository.insertCuenta("BBVA", "BANCO", "MXN", 5000.0, duenoId, mes).getOrThrow()
        val catId = repository.insertCategoria("Comida", "GASTO", "restaurant")
        val generalId = repository.destinos.first().first { it.duenoId == duenoId && it.nombre == "General" }.id

        // Registrar un gasto de $1,200
        repository.registrarGasto("2026-11-10", mes, cuentaId, duenoId, generalId, catId, 1200.0, "Supermercado").getOrThrow()

        var movs = repository.getAllMovimientos().first()
        var saldos = repository.calculateSaldos4D(movs)
        var saldoRestante = saldos.filter { it.cuentaId == cuentaId && it.duenoId == duenoId && it.destinoId == generalId }.sumOf { it.saldo }
        assertEquals(3800.0, saldoRestante, 0.01)

        val gastoMov = movs.first { it.tipoMovimiento == "GASTO" }

        // Cancelar el gasto (Control Z)
        val cancelRes = repository.cancelarMovimiento(gastoMov.id)
        assertTrue(cancelRes.isSuccess)

        // Los $1,200 deben regresar inmediatamente
        movs = repository.getAllMovimientos().first()
        saldos = repository.calculateSaldos4D(movs)
        saldoRestante = saldos.filter { it.cuentaId == cuentaId && it.duenoId == duenoId && it.destinoId == generalId }.sumOf { it.saldo }
        assertEquals(5000.0, saldoRestante, 0.01)
        assertFalse(movs.any { it.id == gastoMov.id })
    }

    @Test
    fun `cancelarMovimiento reverts divided INGRESO atomically across all target budgets`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val duenoId = repository.insertDueno("Ana", false, "#86D0F7").getOrThrow()
        val cuentaId = repository.insertCuenta("Nu", "BANCO", "MXN", 1000.0, duenoId, mes).getOrThrow()
        val catId = repository.insertCategoria("Sueldo", "INGRESO", "payments")
        val generalId = repository.destinos.first().first { it.duenoId == duenoId && it.nombre == "General" }.id
        val ahorroId = repository.insertDestino(duenoId, "Ahorro", "savings", cuentaId, 500.0, mes).getOrThrow()

        // Ingreso dividido: $2,000 hacia General y $1,000 hacia Ahorro
        repository.registrarIngresoDividido(
            fecha = "2026-11-15",
            mesContable = mes,
            cuentaDestinoId = cuentaId,
            duenoDestinoId = duenoId,
            categoriaId = catId,
            descripcion = "Bono dividido",
            asignaciones = listOf(generalId to 2000.0, ahorroId to 1000.0)
        ).getOrThrow()

        var movs = repository.getAllMovimientos().first()
        var saldos = repository.calculateSaldos4D(movs)
        assertEquals(4000.0, saldos.filter { it.cuentaId == cuentaId }.sumOf { it.saldo }, 0.01)

        val ingresoPart = movs.first {
            it.tipoMovimiento == "INGRESO" && it.destinoDestinoId == generalId && it.descripcion == "Bono dividido"
        }
        assertNotNull(ingresoPart.operacionPadreId)

        // Cancelar cualquiera de las partes de la operación atómica
        val cancelRes = repository.cancelarMovimiento(ingresoPart.id)
        assertTrue(cancelRes.isSuccess)

        // Todo el bono de $3,000 se revierte
        movs = repository.getAllMovimientos().first()
        saldos = repository.calculateSaldos4D(movs)
        assertEquals(1000.0, saldos.filter { it.cuentaId == cuentaId }.sumOf { it.saldo }, 0.01)
        assertFalse(movs.any { it.operacionPadreId == ingresoPart.operacionPadreId })
    }

    @Test
    fun `cancelarMovimiento restores fixed expense commitment to PENDIENTE`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val duenoId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cuentaId = repository.insertCuenta("BBVA", "BANCO", "MXN", 3000.0, duenoId, mes).getOrThrow()
        val catId = repository.insertCategoria("Servicios", "GASTO", "bolt")
        val generalId = repository.destinos.first().first { it.duenoId == duenoId && it.nombre == "General" }.id

        repository.insertGastoFijo("CFE", 500.0, 10, cuentaId, duenoId, generalId, catId, mes)
        val comp = repository.getCompromisosPorMes(mes).first().first { it.nombre == "CFE" }
        assertEquals("PENDIENTE", comp.estado)

        // Pagar compromiso
        repository.pagarCompromiso(comp.id, mes).getOrThrow()
        val compPagado = repository.getCompromisosPorMes(mes).first().first { it.id == comp.id }
        assertEquals("PAGADO", compPagado.estado)
        val movPagoId = compPagado.movimientoId!!

        var saldos = repository.calculateSaldos4D(repository.getAllMovimientos().first())
        assertEquals(2500.0, saldos.filter { it.cuentaId == cuentaId }.sumOf { it.saldo }, 0.01)

        // Cancelar el pago
        val cancelRes = repository.cancelarMovimiento(movPagoId)
        assertTrue(cancelRes.isSuccess)

        // El dinero regresa y el compromiso vuelve a figurar PENDIENTE
        saldos = repository.calculateSaldos4D(repository.getAllMovimientos().first())
        assertEquals(3000.0, saldos.filter { it.cuentaId == cuentaId }.sumOf { it.saldo }, 0.01)
        val compRestaurado = repository.getCompromisosPorMes(mes).first().first { it.id == comp.id }
        assertEquals("PENDIENTE", compRestaurado.estado)
        assertNull(compRestaurado.movimientoId)
    }

    @Test
    fun `cancelarMovimiento reverts cross loan and restores prior balances and debt`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val familiarId = repository.insertDueno("Familiar", false, "#86D0F7").getOrThrow()
        val cCarlos = repository.insertCuenta("BBVA Carlos", "BANCO", "MXN", 1000.0, carlosId, mes).getOrThrow()
        val cFamiliar = repository.insertCuenta("Santander Familiar", "BANCO", "MXN", 5000.0, familiarId, mes).getOrThrow()
        val destCarlos = repository.destinos.first().first { it.duenoId == carlosId }.id
        val destFamiliar = repository.destinos.first().first { it.duenoId == familiarId }.id

        // Familiar presta $1,000 a Carlos
        repository.registrarPrestamoEntreDuenos(
            fecha = "2026-11-10",
            mesContable = mes,
            duenoAcreedorId = familiarId,
            cuentaAcreedorId = cFamiliar,
            destinoAcreedorId = destFamiliar,
            duenoDeudorId = carlosId,
            monto = 1000.0,
            gastoDirecto = false,
            cuentaDeudorId = cCarlos,
            destinoDeudorId = destCarlos,
            descripcion = "Préstamo"
        ).getOrThrow()

        var movs = repository.getAllMovimientos().first()
        val prestamoMov = movs.first { it.tipoMovimiento == "PRESTAMO_FAMILIAR" }
        var duenos = repository.duenos.first()
        var cuentasMap = repository.cuentas.first().associateBy { it.id }
        var deudas = repository.calculateDeudasCruzadasDetalle(movs, duenos, cuentasMap)
        assertEquals(1000.0, deudas.single().montoPendiente, 0.01)

        // Cancelar el préstamo
        repository.cancelarMovimiento(prestamoMov.id).getOrThrow()

        movs = repository.getAllMovimientos().first()
        var saldos = repository.calculateSaldos4D(movs)
        deudas = repository.calculateDeudasCruzadasDetalle(movs, duenos, cuentasMap)
        assertEquals(1000.0, saldos.filter { it.cuentaId == cCarlos }.sumOf { it.saldo }, 0.01)
        assertEquals(5000.0, saldos.filter { it.cuentaId == cFamiliar }.sumOf { it.saldo }, 0.01)
        assertTrue(deudas.isEmpty())
    }

    @Test
    fun `negative balance account creates pre-existing debt without touching creditor balance and supports liquidation`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val familiarId = repository.insertDueno("Familiar", false, "#86D0F7").getOrThrow()

        val cCarlosPos = repository.insertCuenta("BBVA Carlos", "BANCO", "MXN", 3000.0, carlosId, mes).getOrThrow()
        val cFamiliar = repository.insertCuenta("Santander Familiar", "BANCO", "MXN", 4000.0, familiarId, mes).getOrThrow()
        val destCarlosGen = repository.destinos.first().first { it.duenoId == carlosId && it.nombre == "General" }.id
        val destFamiliarGen = repository.destinos.first().first { it.duenoId == familiarId && it.nombre == "General" }.id

        // 1. Cuenta con saldo negativo sin acreedor debe fallar
        assertTrue(repository.insertCuenta("Tarjeta Roja", "BANCO", "MXN", -500.0, carlosId, mes).isFailure)

        // 2. Cuenta de Carlos con -$500 adeudados a Familiar (deuda previa existente -> NO altera los $4,000 de Familiar)
        val cTarjeta = repository.insertCuenta(
            nombre = "Tarjeta Roja",
            tipo = "BANCO",
            moneda = "MXN",
            saldoInicial = -500.0,
            duenoId = carlosId,
            mesContable = mes,
            acreedorDuenoId = familiarId,
            acreedorCuentaId = cFamiliar,
            acreedorDestinoId = destFamiliarGen
        ).getOrThrow()

        var movs = repository.getAllMovimientos().first()
        var saldos = repository.calculateSaldos4D(movs)
        val duenos = repository.duenos.first()
        val cuentasMap = repository.cuentas.first().associateBy { it.id }

        assertEquals(-500.0, saldos.filter { it.cuentaId == cTarjeta }.sumOf { it.saldo }, 0.01)
        assertEquals(4000.0, saldos.filter { it.cuentaId == cFamiliar }.sumOf { it.saldo }, 0.01)

        // Bloqueado apartar desde cuenta con saldo negativo
        assertTrue(repository.insertDestino(carlosId, "Extra", "savings", cTarjeta, 100.0, mes).isFailure)

        // La deuda automática aparece pendiente en Deudas Cruzadas
        var deudas = repository.calculateDeudasCruzadasDetalle(movs, duenos, cuentasMap)
        assertEquals(1, deudas.size)
        assertEquals(carlosId, deudas[0].duenoDeudorId)
        assertEquals(familiarId, deudas[0].duenoAcreedorId)
        assertEquals(500.0, deudas[0].montoPendiente, 0.01)

        // Liquidar la deuda desde BBVA Carlos -> Santander Familiar
        repository.abonarDeudaCruzada(
            fecha = "2026-11-18",
            mesContable = mes,
            duenoDeudorId = carlosId,
            cuentaOrigenId = cCarlosPos,
            destinoOrigenId = destCarlosGen,
            duenoAcreedorId = familiarId,
            cuentaDestinoId = cFamiliar,
            destinoDestinoId = destFamiliarGen,
            montoSalida = 500.0,
            descripcion = "Liquidación deuda tarjeta"
        ).getOrThrow()

        movs = repository.getAllMovimientos().first()
        saldos = repository.calculateSaldos4D(movs)
        deudas = repository.calculateDeudasCruzadasDetalle(movs, duenos, cuentasMap)
        assertTrue(deudas.isEmpty())
        assertEquals(2500.0, saldos.filter { it.cuentaId == cCarlosPos }.sumOf { it.saldo }, 0.01)
        assertEquals(4500.0, saldos.filter { it.cuentaId == cFamiliar }.sumOf { it.saldo }, 0.01)
    }

    @Test
    fun `same-owner negative balance account and self-loan work across own accounts`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cAhorro = repository.insertCuenta("Ahorro Carlos", "AHORRO", "MXN", 2000.0, carlosId, mes).getOrThrow()
        val destCarlosGen = repository.destinos.first().first { it.duenoId == carlosId && it.nombre == "General" }.id

        // 1. Cuenta de Carlos con -$300 adeudados a su propia cuenta Ahorro Carlos
        val cSobregiro = repository.insertCuenta(
            nombre = "Efectivo Sobregirado",
            tipo = "EFECTIVO",
            moneda = "MXN",
            saldoInicial = -300.0,
            duenoId = carlosId,
            mesContable = mes,
            acreedorDuenoId = carlosId,
            acreedorCuentaId = cAhorro,
            acreedorDestinoId = destCarlosGen
        ).getOrThrow()

        var movs = repository.getAllMovimientos().first()
        var saldos = repository.calculateSaldos4D(movs)
        val duenos = repository.duenos.first()
        val cuentasMap = repository.cuentas.first().associateBy { it.id }

        // Ahorro permanece intacto en $2,000, Efectivo Sobregirado en -$300, deuda propia pendiente = $300
        assertEquals(2000.0, saldos.filter { it.cuentaId == cAhorro }.sumOf { it.saldo }, 0.01)
        assertEquals(-300.0, saldos.filter { it.cuentaId == cSobregiro }.sumOf { it.saldo }, 0.01)
        var deudas = repository.calculateDeudasCruzadasDetalle(movs, duenos, cuentasMap)
        assertEquals(1, deudas.size)
        assertEquals(carlosId, deudas[0].duenoDeudorId)
        assertEquals(carlosId, deudas[0].duenoAcreedorId)
        assertEquals(300.0, deudas[0].montoPendiente, 0.01)

        // 2. Autopréstamo desde Ahorro Carlos -> Efectivo Sobregirado por $300 via registrarPrestamoEntreDuenos
        repository.registrarPrestamoEntreDuenos(
            fecha = "2026-11-20",
            mesContable = mes,
            duenoAcreedorId = carlosId,
            cuentaAcreedorId = cAhorro,
            destinoAcreedorId = destCarlosGen,
            duenoDeudorId = carlosId,
            monto = 300.0,
            gastoDirecto = false,
            cuentaDeudorId = cSobregiro,
            destinoDeudorId = destCarlosGen,
            descripcion = "Cubrir sobregiro"
        ).getOrThrow()

        movs = repository.getAllMovimientos().first()
        saldos = repository.calculateSaldos4D(movs)
        assertEquals(1700.0, saldos.filter { it.cuentaId == cAhorro }.sumOf { it.saldo }, 0.01)
        assertEquals(0.0, saldos.filter { it.cuentaId == cSobregiro }.sumOf { it.saldo }, 0.01)
    }

    @Test
    fun `insertDestinoMultifuente funds single apartado across MXN and USD accounts, validates errors, and cancels atomically`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        repository.saveSyncConfig(
            SyncConfigEntity(id = 1, paridadUsdMxn = 20.0, divisaBase = "MXN")
        )

        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val familiarId = repository.insertDueno("Familiar", false, "#86D0F7").getOrThrow()

        val cBbva = repository.insertCuenta("BBVA", "BANCO", "MXN", 1500.0, carlosId, mes).getOrThrow()
        val cEfectivo = repository.insertCuenta("Efectivo", "EFECTIVO", "MXN", 1000.0, carlosId, mes).getOrThrow()
        val cUsd = repository.insertCuenta("Broker USD", "AHORRO", "USD", 100.0, carlosId, mes).getOrThrow()
        repository.insertCuenta("Cuenta Familiar", "BANCO", "MXN", 500.0, familiarId, mes).getOrThrow()

        val destFamiliarGen = repository.destinos.first().first { it.duenoId == familiarId && it.nombre == "General" }.id
        val catIngresoId = repository.insertCategoria("Salario", "INGRESO", "payments")
        repository.registrarIngresoDividido(
            fecha = "2026-11-05",
            mesContable = mes,
            cuentaDestinoId = cEfectivo,
            duenoDestinoId = familiarId,
            categoriaId = catIngresoId,
            descripcion = "Aporte Familiar",
            asignaciones = listOf(destFamiliarGen to 2000.0)
        ).getOrThrow()

        val destinosAntes = repository.destinos.first().size

        // 1. Suma no coincide con montoTotalEsperadoBase -> falla sin crear apartado huérfano
        val mismatchRes = repository.insertDestinoMultifuente(
            duenoId = carlosId,
            nombre = "Vacaciones",
            icono = "savings",
            asignacionesPorCuenta = listOf(cBbva to 800.0, cUsd to 50.0), // 800 + 1000 = 1800 != 2000
            mesContable = mes,
            montoTotalEsperadoBase = 2000.0
        )
        assertTrue(mismatchRes.isFailure)
        assertEquals(destinosAntes, repository.destinos.first().size)

        // 2. Excede saldo de una cuenta (BBVA tiene 1500) -> falla sin crear apartado huérfano
        val exceedRes = repository.insertDestinoMultifuente(
            duenoId = carlosId,
            nombre = "Vacaciones",
            icono = "savings",
            asignacionesPorCuenta = listOf(cBbva to 1600.0, cEfectivo to 400.0),
            mesContable = mes,
            montoTotalEsperadoBase = 2000.0
        )
        assertTrue(exceedRes.isFailure)
        assertEquals(destinosAntes, repository.destinos.first().size)

        // 3. Excede participación de Carlos en cuenta compartida (Carlos 1000, Familiar 2000) -> falla
        val sharedExceedRes = repository.insertDestinoMultifuente(
            duenoId = carlosId,
            nombre = "Vacaciones",
            icono = "savings",
            asignacionesPorCuenta = listOf(cEfectivo to 1200.0, cBbva to 800.0),
            mesContable = mes,
            montoTotalEsperadoBase = 2000.0
        )
        assertTrue(sharedExceedRes.isFailure)
        assertEquals(destinosAntes, repository.destinos.first().size)

        // 4. Creación multifuente exitosa: 1,000 MXN (BBVA) + 500 MXN (Efectivo) + 50 USD (Broker = 1,000 MXN) = 2,500 MXN
        val vacId = repository.insertDestinoMultifuente(
            duenoId = carlosId,
            nombre = "Vacaciones",
            icono = "savings",
            asignacionesPorCuenta = listOf(cBbva to 1000.0, cEfectivo to 500.0, cUsd to 50.0),
            mesContable = mes,
            montoTotalEsperadoBase = 2500.0
        ).getOrThrow()

        var movs = repository.getAllMovimientos().first()
        var saldos = repository.calculateSaldos4D(movs)
        val cuentasList = repository.cuentas.first()
        val duenosList = repository.duenos.first()
        val destinosList = repository.destinos.first()

        val resumenes = repository.calculatePresupuestosResumen(
            destinos = destinosList,
            duenos = duenosList,
            cuentas = cuentasList,
            saldos4D = saldos,
            movimientos = movs,
            mesActual = mes,
            paridadUsdMxn = 20.0,
            baseCurrency = "MXN"
        )
        val vacResumen = resumenes.first { it.destino.id == vacId }
        assertEquals(2500.0, vacResumen.saldoDisponible, 0.01)
        assertEquals(3, vacResumen.respaldosFisicos.size)
        assertEquals(1000.0, vacResumen.respaldosFisicos.first { it.cuentaNombre == "BBVA" }.montoOriginal, 0.01)
        assertEquals(500.0, vacResumen.respaldosFisicos.first { it.cuentaNombre == "Efectivo" }.montoOriginal, 0.01)
        assertEquals(50.0, vacResumen.respaldosFisicos.first { it.cuentaNombre == "Broker USD" }.montoOriginal, 0.01)
        assertEquals(1000.0, vacResumen.respaldosFisicos.first { it.cuentaNombre == "Broker USD" }.monto, 0.01)

        // Participación de Familiar en Efectivo intacta ($2,000)
        assertEquals(2000.0, saldos.filter { it.cuentaId == cEfectivo && it.duenoId == familiarId }.sumOf { it.saldo }, 0.01)

        // 5. Cancelar uno de los movimientos ligados debe revertir todas las fuentes atómicamente
        val reasignacionesVac = movs.filter { it.tipoMovimiento == "REASIGNACION" && it.destinoDestinoId == vacId }
        assertEquals(3, reasignacionesVac.size)
        assertNotNull(reasignacionesVac.first().operacionPadreId)
        repository.cancelarMovimiento(reasignacionesVac.first().id).getOrThrow()

        movs = repository.getAllMovimientos().first()
        saldos = repository.calculateSaldos4D(movs)
        val destCarlosGen = destinosList.first { it.duenoId == carlosId && it.nombre == "General" }.id
        assertEquals(0.0, saldos.filter { it.destinoId == vacId }.sumOf { it.saldo }, 0.01)
        assertEquals(1500.0, saldos.filter { it.cuentaId == cBbva && it.duenoId == carlosId && it.destinoId == destCarlosGen }.sumOf { it.saldo }, 0.01)
        assertEquals(1000.0, saldos.filter { it.cuentaId == cEfectivo && it.duenoId == carlosId && it.destinoId == destCarlosGen }.sumOf { it.saldo }, 0.01)
        assertEquals(100.0, saldos.filter { it.cuentaId == cUsd && it.duenoId == carlosId && it.destinoId == destCarlosGen }.sumOf { it.saldo }, 0.01)
    }

    @Test
    fun `newBudgetDialog_multifuente_validates_sum_and_submits_with_currency_conversion`() {
        val carlos = DuenoEntity(id = 1L, nombre = "Carlos", esFondoAhorro = false, colorHex = "#96D20A")
        val duenos = listOf(
            DuenoResumen(
                dueno = carlos,
                saldoFisicoTotal = 3500.0,
                dineroLibre = 3500.0,
                compromisosFijos = 0.0,
                porcentajePatrimonio = 100f,
                cuentasCount = 2
            )
        )
        val cBbva = CuentaResumen(
            cuenta = CuentaEntity(id = 1L, nombre = "BBVA", tipo = "BANCO", moneda = "MXN", habilitada = true),
            saldoFisico = 1500.0,
            saldoDisponibleReal = 1500.0,
            desglosePorDueno = mapOf(1L to 1500.0),
            desglosePorPresupuesto = emptyMap()
        )
        val cUsd = CuentaResumen(
            cuenta = CuentaEntity(id = 2L, nombre = "Broker USD", tipo = "AHORRO", moneda = "USD", habilitada = true),
            saldoFisico = 100.0,
            saldoDisponibleReal = 100.0,
            desglosePorDueno = mapOf(1L to 100.0),
            desglosePorPresupuesto = emptyMap()
        )

        var submittedArgs: Triple<String, List<Pair<Long, Double>>, Double>? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                NewBudgetDialog(
                    duenos = duenos,
                    cuentas = listOf(cBbva, cUsd),
                    initialDuenoId = 1L,
                    paridadUsdMxn = 20.0,
                    baseCurrency = "MXN",
                    onDismiss = {},
                    onSubmit = { _, nombre, _, asignaciones, total ->
                        submittedArgs = Triple(nombre, asignaciones, total)
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("budget_name_input").performTextInput("Viaje")
        composeTestRule.onNodeWithTag("budget_total_amount_input").performScrollTo().performTextInput("2500.00")

        // Primera cuenta (BBVA) preseleccionada: ingresa 1500 MXN -> falta 1000 MXN, botón bloqueado
        composeTestRule.onNodeWithTag("budget_source_amount_input_1").performScrollTo().performTextInput("1500")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_budget_submit_btn").performScrollTo().assertIsNotEnabled()

        // Seleccionar Broker USD e ingresar 60 USD (1500 + 1200 = 2700 MXN != 2500 MXN) -> bloqueado
        composeTestRule.onNodeWithTag("budget_source_checkbox_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("budget_source_amount_input_2").performScrollTo().performTextInput("60")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_budget_submit_btn").performScrollTo().assertIsNotEnabled()

        // Pulsar "Completar 50.00 USD" -> suma exacta 2500.00 MXN -> botón habilitado
        composeTestRule.onNodeWithTag("budget_source_fill_2").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_budget_submit_btn").performScrollTo().assertIsEnabled()

        composeTestRule.onNodeWithTag("create_budget_submit_btn").performClick()
        composeTestRule.waitForIdle()

        val result = submittedArgs
        assertNotNull(result)
        assertEquals("Viaje", result!!.first)
        assertEquals(listOf(1L to 1500.0, 2L to 50.0), result.second)
        assertEquals(2500.0, result.third, 0.01)
    }

    @Test
    fun `insertCategoriaSafe prevents case-insensitive duplicates and returns new category id`() = runBlocking {
        repository.ensureInitialized()
        val firstId = repository.insertCategoriaSafe("Gimnasio", "GASTO", "fitness_center").getOrThrow()
        assertTrue(firstId > 0L)

        val dupRes = repository.insertCategoriaSafe("  gimnasio ", "GASTO", "restaurant")
        assertTrue(dupRes.isFailure)

        val cats = repository.categorias.first()
        assertEquals(1, cats.count { it.nombre.equals("Gimnasio", ignoreCase = true) })
        assertEquals("fitness_center", cats.first { it.id == firstId }.icono)
    }

    @Test
    fun `cuadrarCuenta and custom fecha movements store selected date`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-10"
        val duenoId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cuentaId = repository.insertCuenta("Efectivo", "EFECTIVO", "MXN", 1000.0, duenoId, mes).getOrThrow()
        val generalId = repository.destinos.first().first { it.duenoId == duenoId && it.nombre == "General" }.id
        val catId = repository.insertCategoriaSafe("Varios", "AMBOS", "category").getOrThrow()

        repository.registrarGasto("2026-10-08", mes, cuentaId, duenoId, generalId, catId, 150.0, "Café").getOrThrow()
        repository.cuadrarCuenta(
            cuentaId = cuentaId,
            mesContable = mes,
            saldoTeorico = 850.0,
            saldoFisicoReal = 800.0,
            duenoAbsorbeId = duenoId,
            destinoAbsorbeId = generalId,
            nota = "Conteo manual",
            fecha = "2026-10-12"
        ).getOrThrow()

        val movs = repository.getAllMovimientos().first()
        assertTrue(movs.any { it.tipoMovimiento == "GASTO" && it.fechaOperacion == "2026-10-08" && it.mesContable == "2026-10" })
        assertTrue(movs.any { it.tipoMovimiento == "AJUSTE" && it.fechaOperacion == "2026-10-12" && it.mesContable == "2026-10" })
    }

    @Test
    fun `auraIconCatalog has rich lightweight vector catalog and UTC date roundtrip is exact`() {
        assertTrue(AURA_ICON_CATALOG.size >= 40)
        AURA_ICON_CATALOG.forEach { option ->
            assertNotNull(getAuraIcon(option.key))
        }
        assertEquals("2026-10-15", utcMillisToDateStr(dateStrToUtcMillis("2026-10-15")))
        assertEquals("2026-01-01", utcMillisToDateStr(dateStrToUtcMillis("2026-01-01")))
        assertTrue(formatAuraDateLabel("2026-10-15").contains("15"))
    }

    @Test
    fun `registerExpenseSheet inline category creation preserves draft state and selects new category`() {
        val sampleCuentas = listOf(
            CuentaResumen(
                cuenta = CuentaEntity(id = 1L, nombre = "BBVA", tipo = "BANCO", moneda = "MXN", habilitada = true, duenoPrincipalId = 1L),
                saldoFisico = 5000.0,
                saldoDisponibleReal = 5000.0,
                desglosePorDueno = mapOf(1L to 5000.0)
            )
        )
        val sampleDuenos = listOf(
            DuenoResumen(dueno = DuenoEntity(id = 1L, nombre = "Carlos"), saldoFisicoTotal = 5000.0, dineroLibre = 5000.0, compromisosFijos = 0.0, porcentajePatrimonio = 100f, cuentasCount = 1)
        )
        val samplePresupuestos = listOf(
            PresupuestoResumen(destino = DestinoEntity(id = 10L, duenoId = 1L, nombre = "General"), duenoNombre = "Carlos", saldoDisponible = 5000.0, asignadoMes = 5000.0, gastadoMes = 0.0, limite = 5000.0)
        )
        var categoriesState by mutableStateOf(
            listOf(CategoriaEntity(id = 1L, nombre = "Comida", tipo = "GASTO", icono = "restaurant"))
        )
        var submittedCatId: Long? = null
        var submittedAmount: Double? = null
        var submittedDesc: String? = null
        var submittedDate: String? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                RegisterExpenseSheet(
                    cuentas = sampleCuentas,
                    duenos = sampleDuenos,
                    presupuestos = samplePresupuestos,
                    categorias = categoriesState,
                    mesContable = "2026-10",
                    onDismiss = {},
                    onSubmit = { _, _, _, catId, monto, desc, _, _, _, fecha ->
                        submittedCatId = catId
                        submittedAmount = monto
                        submittedDesc = desc
                        submittedDate = fecha
                    },
                    onCreateCategory = { nombre, tipo, icono, onCreated ->
                        val newId = 99L
                        categoriesState = categoriesState + CategoriaEntity(id = newId, nombre = nombre, tipo = tipo, icono = icono)
                        onCreated(newId)
                    }
                )
            }
        }

        // Llenar borrador del gasto antes de crear nueva categoría
        composeTestRule.onNodeWithTag("expense_amount_input").performTextInput("420.50")
        composeTestRule.onNodeWithTag("expense_concept_input").performScrollTo().performTextInput("Mensualidad gym")
        composeTestRule.waitForIdle()

        // Abrir creación inline de categoría desde el gasto
        composeTestRule.onNodeWithTag("expense_categories_row").performScrollTo()
        composeTestRule.onNodeWithTag("expense_new_category_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("new_category_name_input").performScrollTo().performTextInput("Gimnasio")
        composeTestRule.onNodeWithTag("icon_picker_expand_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("icon_option_fitness_center").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("new_category_submit_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Vuelve al mismo gasto conservando monto y concepto, con "Gimnasio" autoseleccionada
        composeTestRule.onNodeWithText("Gimnasio").assertIsDisplayed()
        composeTestRule.onNodeWithTag("submit_expense_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(99L, submittedCatId)
        assertEquals(420.50, submittedAmount ?: 0.0, 0.01)
        assertEquals("Mensualidad gym", submittedDesc)
        assertNotNull(submittedDate)
        assertTrue(submittedDate!!.startsWith("2026-10-"))
    }

    @Test
    fun `registerIncomeSheet inline category creation preserves draft state and selects new category`() {
        val sampleCuentas = listOf(
            CuentaResumen(
                cuenta = CuentaEntity(id = 1L, nombre = "BBVA", tipo = "BANCO", moneda = "MXN", habilitada = true, duenoPrincipalId = 1L),
                saldoFisico = 1000.0,
                saldoDisponibleReal = 1000.0,
                desglosePorDueno = mapOf(1L to 1000.0)
            )
        )
        val sampleDuenos = listOf(
            DuenoResumen(dueno = DuenoEntity(id = 1L, nombre = "Carlos"), saldoFisicoTotal = 1000.0, dineroLibre = 1000.0, compromisosFijos = 0.0, porcentajePatrimonio = 100f, cuentasCount = 1)
        )
        val samplePresupuestos = listOf(
            PresupuestoResumen(destino = DestinoEntity(id = 10L, duenoId = 1L, nombre = "General"), duenoNombre = "Carlos", saldoDisponible = 1000.0, asignadoMes = 1000.0, gastadoMes = 0.0, limite = 1000.0)
        )
        var categoriesState by mutableStateOf(
            listOf(CategoriaEntity(id = 1L, nombre = "Nómina", tipo = "INGRESO", icono = "payments"))
        )
        var submittedCatId: Long? = null
        var submittedDesc: String? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                RegisterIncomeSheet(
                    cuentas = sampleCuentas,
                    duenos = sampleDuenos,
                    presupuestos = samplePresupuestos,
                    categorias = categoriesState,
                    mesContable = "2026-11",
                    onDismiss = {},
                    onOpenNewBudget = {},
                    onSubmit = { _, _, catId, desc, _, _ ->
                        submittedCatId = catId
                        submittedDesc = desc
                    },
                    onCreateCategory = { nombre, tipo, icono, onCreated ->
                        val newId = 77L
                        categoriesState = categoriesState + CategoriaEntity(id = newId, nombre = nombre, tipo = tipo, icono = icono)
                        onCreated(newId)
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("income_amount_input").performTextInput("1500")
        composeTestRule.onNodeWithTag("income_concept_input").performScrollTo().performTextInput("Venta laptop")
        composeTestRule.onNodeWithTag("income_categories_row").performScrollTo()
        composeTestRule.onNodeWithTag("income_new_category_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("new_category_name_input").performScrollTo().performTextInput("Ventas")
        composeTestRule.onNodeWithTag("icon_picker_expand_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("icon_option_work").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("new_category_submit_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Ventas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("submit_income_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(77L, submittedCatId)
        assertEquals("Venta laptop", submittedDesc)
    }

    @Test
    fun `heroAmountField clears focus on IME Done and does not re-grab focus on subsequent edits`() {
        var amount by mutableStateOf(TextFieldValue(""))

        composeTestRule.setContent {
            MyApplicationTheme {
                HeroAmountField(
                    value = amount,
                    onValueChange = { amount = it },
                    currency = "MXN",
                    autoFocus = true,
                    testTag = "hero_test_input"
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(200)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hero_test_input").assertIsFocused()

        composeTestRule.onNodeWithTag("hero_test_input").performTextInput("250")
        composeTestRule.onNodeWithTag("hero_test_input").performImeAction()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hero_test_input").assertIsNotFocused()
    }

    @Test
    fun `updateMovimiento recalculates origin and destination account balances and records EDITADO audit`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cBbva = repository.insertCuenta("BBVA", "BANCO", "MXN", 1000.0, carlosId, mes).getOrThrow()
        val cEfectivo = repository.insertCuenta("Efectivo", "EFECTIVO", "MXN", 200.0, carlosId, mes).getOrThrow()
        val generalId = repository.destinos.first().first { it.duenoId == carlosId && it.nombre == "General" }.id

        repository.moverEntreCuentas(
            fecha = "2026-11-10",
            mesContable = mes,
            cuentaOrigenId = cBbva,
            cuentaDestinoId = cEfectivo,
            duenoId = carlosId,
            destinoOrigenId = generalId,
            destinoDestinoId = generalId,
            montoOrigen = 150.0,
            montoDestino = 150.0,
            descripcion = "Retiro cajero"
        ).getOrThrow()

        val transfer = repository.getAllMovimientos().first().first { it.tipoMovimiento == "MOVIMIENTO_INTERNO" }
        repository.updateMovimiento(
            updated = transfer.copy(
                montoSalida = 100.0,
                montoEntrada = 100.0,
                fechaOperacion = "2026-11-12",
                descripcion = "Retiro ajustado a 100"
            ),
            forceAllowNegative = false
        ).getOrThrow()

        val saldos = repository.calculateSaldos4D(repository.getAllMovimientos().first())
        assertEquals(900.0, saldos.filter { it.cuentaId == cBbva }.sumOf { it.saldo }, 0.01)
        assertEquals(300.0, saldos.filter { it.cuentaId == cEfectivo }.sumOf { it.saldo }, 0.01)

        val logs = repository.auditLogs.first()
        val editLog = logs.firstOrNull { it.accion == "EDITADO" && it.entidadTipo == "MOVIMIENTO" && it.entidadId == transfer.id }
        assertNotNull(editLog)
        assertEquals(carlosId, editLog!!.duenoPrincipalId)
        assertFalse(editLog.huboDobleConfirmacion)
        assertTrue(editLog.valorNuevo!!.contains("Retiro ajustado a 100"))
    }

    @Test
    fun `negative balance preview blocks without double confirm and succeeds with forceAllowNegative`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cBbva = repository.insertCuenta("BBVA", "BANCO", "MXN", 1000.0, carlosId, mes).getOrThrow()
        val generalId = repository.destinos.first().first { it.duenoId == carlosId && it.nombre == "General" }.id
        val catId = repository.insertCategoriaSafe("Varios", "AMBOS", "category").getOrThrow()

        // +500 ingreso => 1500; -1200 gasto => 300
        repository.registrarIngresoDividido("2026-11-05", mes, cBbva, carlosId, catId, "Bono", listOf(generalId to 500.0)).getOrThrow()
        repository.registrarGasto("2026-11-06", mes, cBbva, carlosId, generalId, catId, 1200.0, "Renta").getOrThrow()

        val allMovs = repository.getAllMovimientos().first()
        val incomeMov = allMovs.first { it.tipoMovimiento == "INGRESO" && it.descripcion == "Bono" }
        val gastoMov = allMovs.first { it.tipoMovimiento == "GASTO" && it.descripcion == "Renta" }

        // Cancelar el ingreso (+500) dejaría BBVA en 300 - 500 = -200
        val cancelPreview = repository.previewCancelarMovimiento(incomeMov.id).getOrThrow()
        assertFalse(cancelPreview.isBlocked)
        assertTrue(cancelPreview.requiresDoubleConfirm)
        val warn = cancelPreview.impacts.first { it.isNegativeWarning }
        assertEquals(300.0, warn.saldoAntes, 0.01)
        assertEquals(-200.0, warn.saldoDespues, 0.01)

        // Sin doble confirmación debe fallar
        assertTrue(repository.cancelarMovimiento(incomeMov.id, forceAllowNegative = false).isFailure)
        assertNotNull(db.auraDao().getMovimientoById(incomeMov.id))

        // Con doble confirmación debe cancelar, dejar saldo en -200 y auditar huboDobleConfirmacion = true
        repository.cancelarMovimiento(incomeMov.id, forceAllowNegative = true).getOrThrow()
        assertNull(db.auraDao().getMovimientoById(incomeMov.id))
        val saldosAfterCancel = repository.calculateSaldos4D(repository.getAllMovimientos().first())
        assertEquals(-200.0, saldosAfterCancel.filter { it.cuentaId == cBbva }.sumOf { it.saldo }, 0.01)

        val cancelLog = repository.auditLogs.first().first { it.accion == "CANCELADO" && it.entidadId == incomeMov.id }
        assertTrue(cancelLog.huboDobleConfirmacion)

        // Editar el gasto de 1200 -> 1400 empeora el negativo a -400 -> exige doble confirmación
        val editPreview = repository.previewUpdateMovimiento(gastoMov.copy(montoSalida = 1400.0)).getOrThrow()
        assertTrue(editPreview.requiresDoubleConfirm)
        assertTrue(repository.updateMovimiento(gastoMov.copy(montoSalida = 1400.0), forceAllowNegative = false).isFailure)
        repository.updateMovimiento(gastoMov.copy(montoSalida = 1400.0), forceAllowNegative = true).getOrThrow()

        val saldosAfterEdit = repository.calculateSaldos4D(repository.getAllMovimientos().first())
        assertEquals(-400.0, saldosAfterEdit.filter { it.cuentaId == cBbva }.sumOf { it.saldo }, 0.01)
    }

    @Test
    fun `category CRUD updates icon and reassigns references on deletion with audit logs`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cBbva = repository.insertCuenta("BBVA", "BANCO", "MXN", 3000.0, carlosId, mes).getOrThrow()
        val generalId = repository.destinos.first().first { it.duenoId == carlosId && it.nombre == "General" }.id

        val comidaId = repository.insertCategoriaSafe("Comida", "GASTO", "restaurant").getOrThrow()
        val restId = repository.insertCategoriaSafe("Restaurante", "GASTO", "local_cafe").getOrThrow()

        repository.registrarGasto("2026-11-08", mes, cBbva, carlosId, generalId, restId, 250.0, "Cena").getOrThrow()
        val gfId = repository.insertGastoFijo("Cafetería semanal", 200.0, 5, cBbva, carlosId, generalId, restId, mes)

        // Actualizar nombre e ícono
        repository.updateCategoria(restId, "Dining Out", "AMBOS", "fastfood").getOrThrow()
        val updatedCat = repository.categorias.first().first { it.id == restId }
        assertEquals("Dining Out", updatedCat.nombre)
        assertEquals("AMBOS", updatedCat.tipo)
        assertEquals("fastfood", updatedCat.icono)

        // Intentar eliminar sin categoría reemplazo teniendo referencias debe fallar
        assertTrue(repository.deleteCategoria(restId, replacementCategoriaId = null).isFailure)

        // Eliminar reasignando hacia Comida debe actualizar movimiento y gasto fijo
        repository.deleteCategoria(restId, replacementCategoriaId = comidaId).getOrThrow()
        assertFalse(repository.categorias.first().any { it.id == restId })
        val mov = repository.getAllMovimientos().first().first { it.descripcion == "Cena" }
        assertEquals(comidaId, mov.categoriaId)
        val gf = repository.gastosFijos.first().first { it.id == gfId }
        assertEquals(comidaId, gf.categoriaId)

        val logs = repository.auditLogs.first()
        assertTrue(logs.any { it.entidadTipo == "CATEGORIA" && it.accion == "EDITADO" })
        assertTrue(logs.any { it.entidadTipo == "CATEGORIA" && it.accion == "ELIMINADO" })
    }

    @Test
    fun `updateGastoFijo syncs pending open commitments while preserving paid ones`() = runBlocking {
        repository.ensureInitialized()
        val mesNov = "2026-11"
        val mesDic = "2026-12"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cBbva = repository.insertCuenta("BBVA", "BANCO", "MXN", 5000.0, carlosId, mesNov).getOrThrow()
        val generalId = repository.destinos.first().first { it.duenoId == carlosId && it.nombre == "General" }.id
        val catId = repository.insertCategoriaSafe("Servicios", "GASTO", "bolt").getOrThrow()

        val gfId = repository.insertGastoFijo("Internet", 500.0, 10, cBbva, carlosId, generalId, catId, mesNov)
        val compNov = repository.getCompromisosPorMes(mesNov).first().single()
        repository.pagarCompromiso(compNov.id, mesNov).getOrThrow()

        repository.generarCompromisosDelMes(mesDic)

        repository.updateGastoFijo(
            gastoFijoId = gfId,
            nombre = "Internet Fibra",
            monto = 650.0,
            diaVencimiento = 15,
            cuentaSugeridaId = cBbva,
            duenoId = carlosId,
            destinoId = generalId,
            categoriaId = catId,
            frecuenciaMeses = 1,
            mesContable = mesDic
        ).getOrThrow()

        val novAfter = repository.getCompromisosPorMes(mesNov).first().single()
        val dicAfter = repository.getCompromisosPorMes(mesDic).first().single()

        // Pagado en noviembre conserva sus valores históricos
        assertEquals("PAGADO", novAfter.estado)
        assertEquals(500.0, novAfter.montoEsperado, 0.01)
        assertEquals(10, novAfter.diaVencimiento)

        // Pendiente en diciembre se sincroniza con la plantilla actualizada
        assertEquals("PENDIENTE", dicAfter.estado)
        assertEquals("Internet Fibra", dicAfter.nombre)
        assertEquals(650.0, dicAfter.montoEsperado, 0.01)
        assertEquals(15, dicAfter.diaVencimiento)
    }

    @Test
    fun `auditLogs are exported and restored cleanly in full JSON backup`() = runBlocking {
        repository.ensureInitialized()
        val mes = "2026-11"
        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cBbva = repository.insertCuenta("BBVA", "BANCO", "MXN", 1200.0, carlosId, mes).getOrThrow()
        repository.updateCuenta(cBbva, "BBVA Digital", "BANCO", "MXN", carlosId, mes).getOrThrow()

        val logsBefore = repository.auditLogs.first()
        assertTrue(logsBefore.size >= 3)

        val backupJson = repository.exportFullBackupJson()
        val dataNode = JSONObject(backupJson).getJSONObject("data")
        assertTrue(dataNode.has("auditLogs"))
        assertEquals(logsBefore.size, dataNode.getJSONArray("auditLogs").length())

        db.clearAllTables()
        repository.ensureInitialized()
        assertTrue(repository.auditLogs.first().isEmpty())

        val importResult = repository.auditAndImportFullBackupJson(backupJson)
        assertTrue(importResult.isValid)
        assertEquals(logsBefore.size, repository.auditLogs.first().size)
    }

    @Test
    fun `double confirm dialog requires two accepts and movement detail exposes edit for editable types`() {
        var stepConfirmedCount = 0
        var editedClicked = false
        val fakePreview = MovementImpactPreview(
            requiresDoubleConfirm = true,
            impacts = listOf(
                AccountImpactDetail(
                    duenoId = 1L,
                    duenoNombre = "Carlos",
                    cuentaId = 1L,
                    cuentaNombre = "BBVA",
                    moneda = "MXN",
                    destinoId = 10L,
                    destinoNombre = "General",
                    saldoAntes = 300.0,
                    saldoDespues = -200.0,
                    isNegativeWarning = true
                )
            )
        )
        val gastoMov = MovimientoEntity(
            id = 50L,
            fechaOperacion = "2026-11-10",
            mesContable = "2026-11",
            tipoMovimiento = "GASTO",
            cuentaOrigenId = 1L,
            duenoOrigenId = 1L,
            destinoOrigenId = 10L,
            montoSalida = 100.0,
            descripcion = "Café"
        )

        var showDoubleConfirm by mutableStateOf(false)

        composeTestRule.setContent {
            MyApplicationTheme {
                if (showDoubleConfirm) {
                    MovementImpactDoubleConfirmDialog(
                        pendingAction = PendingMovementAction.Cancel(
                            movimientoId = 50L,
                            onComplete = null,
                            preview = fakePreview
                        ),
                        onDismiss = { showDoubleConfirm = false },
                        onConfirmForce = {
                            stepConfirmedCount++
                            showDoubleConfirm = false
                        }
                    )
                } else {
                    MovementDetailDialog(
                        movimiento = gastoMov,
                        duenos = listOf(DuenoResumen(DuenoEntity(id = 1L, nombre = "Carlos"), 300.0, 300.0, 0.0, 100f, 1)),
                        cuentas = listOf(CuentaResumen(CuentaEntity(id = 1L, nombre = "BBVA", tipo = "BANCO", moneda = "MXN"), 300.0, 300.0)),
                        presupuestos = listOf(PresupuestoResumen(DestinoEntity(id = 10L, duenoId = 1L, nombre = "General"), "Carlos", 300.0, 300.0, 0.0, 300.0)),
                        categorias = emptyList(),
                        onDismiss = {},
                        onEditMovement = { editedClicked = true },
                        onCancelMovement = {}
                    )
                }
            }
        }

        // 1. MovementDetailDialog muestra Editar para GASTO
        composeTestRule.onNodeWithTag("edit_movement_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertTrue(editedClicked)

        // 2. MovementImpactDoubleConfirmDialog exige 2 clics explícitos
        showDoubleConfirm = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("movement_impact_double_confirm_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("double_confirm_step1_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, stepConfirmedCount)

        composeTestRule.onNodeWithTag("double_confirm_step2_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, stepConfirmedCount)
    }

    @Test
    fun `categoriesManagerSheet edits category and reassigns references on deletion`() {
        val cats = listOf(
            CategoriaEntity(id = 1L, nombre = "Comida", tipo = "GASTO", icono = "restaurant"),
            CategoriaEntity(id = 2L, nombre = "Transporte", tipo = "GASTO", icono = "directions_car")
        )
        val movs = listOf(
            MovimientoEntity(id = 1L, fechaOperacion = "2026-11-10", mesContable = "2026-11", tipoMovimiento = "GASTO", categoriaId = 2L, montoSalida = 50.0)
        )
        var updatedCall: Triple<Long, String, String>? = null
        var deletedCall: Pair<Long, Long?>? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                CategoriesManagerSheet(
                    categorias = cats,
                    movimientos = movs,
                    gastosFijos = emptyList(),
                    compromisos = emptyList(),
                    onDismiss = {},
                    onCreateCategory = { _, _, _ -> },
                    onUpdateCategory = { id, nombre, tipo, _ -> updatedCall = Triple(id, nombre, tipo) },
                    onDeleteCategory = { id, repId -> deletedCall = id to repId }
                )
            }
        }

        // Editar Comida -> Comida Diaria
        composeTestRule.onNodeWithTag("edit_category_btn_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_category_name_input").performTextReplacement("Comida Diaria")
        composeTestRule.onNodeWithTag("edit_category_type_AMBOS").performClick()
        composeTestRule.onNodeWithTag("edit_category_submit_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(Triple(1L, "Comida Diaria", "AMBOS"), updatedCall)

        // Eliminar Transporte (1 uso) -> abre selector de reemplazo y confirma reasignación a Comida (1L)
        composeTestRule.onNodeWithTag("delete_category_btn_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("delete_category_replacement_dropdown").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_delete_category_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2L to 1L, deletedCall)
    }

    @Test
    fun `sequential month close blocks December while November is open preserves balances and clones fixed expenses idempotently`() = runBlocking {
        repository.ensureInitialized()
        val mesNov = "2026-11"
        val mesDic = "2026-12"

        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val vaultId = repository.insertDueno("Bóveda Ahorro", true, "#C5D2F6").getOrThrow()
        val cBbva = repository.insertCuenta("BBVA", "BANCO", "MXN", 3000.0, carlosId, mesNov).getOrThrow()
        val cVault = repository.insertCuenta("Vault", "BANCO", "MXN", 500.0, vaultId, mesNov).getOrThrow()
        val generalId = repository.destinos.first().first { it.duenoId == carlosId && it.nombre == "General" }.id
        val catId = repository.insertCategoriaSafe("Servicios", "GASTO", "bolt").getOrThrow()

        repository.insertGastoFijo("Internet Fibra", 600.0, 10, cBbva, carlosId, generalId, catId, mesNov)
        // Registrar un movimiento en diciembre para simular actividad ya iniciada en diciembre
        repository.registrarGasto("2026-12-01", mesDic, cBbva, carlosId, generalId, catId, 100.0, "Café Dic").getOrThrow()

        // Intentar cerrar diciembre mientras noviembre sigue abierto debe fallar indicando cerrar noviembre primero
        val decEarlyClose = repository.cerrarMesContable(mesDic)
        assertTrue(decEarlyClose.isFailure)
        assertTrue(decEarlyClose.exceptionOrNull()?.message?.contains("2026-11") == true)

        // Cerrar noviembre no debe traspasar dinero a Bóveda ni crear CIERRE_MES
        repository.cerrarMesContable(mesNov).getOrThrow()
        val allMovsAfterNovClose = repository.getAllMovimientos().first()
        assertFalse(allMovsAfterNovClose.any { it.tipoMovimiento == "CIERRE_MES" })

        val saldos = repository.calculateSaldos4D(allMovsAfterNovClose)
        assertEquals(2900.0, saldos.filter { it.cuentaId == cBbva }.sumOf { it.saldo }, 0.01)
        assertEquals(500.0, saldos.filter { it.cuentaId == cVault }.sumOf { it.saldo }, 0.01)

        // Clonación de gastos fijos a diciembre y llamada repetida deben ser idempotentes
        val dicCompsFirst = repository.getCompromisosPorMes(mesDic).first()
        assertEquals(1, dicCompsFirst.size)
        repository.generarCompromisosDelMes(mesDic)
        val dicCompsSecond = repository.getCompromisosPorMes(mesDic).first()
        assertEquals(1, dicCompsSecond.size)

        // Ahora sí permite cerrar diciembre
        repository.cerrarMesContable(mesDic).getOrThrow()
        assertEquals("CERRADO", repository.periodos.first().first { it.mesContable == mesDic }.estado)
    }

    @Test
    fun `liquidating overdue November commitment from closed November records expense in open December`() = runBlocking {
        repository.ensureInitialized()
        val mesNov = "2026-11"
        val mesDic = "2026-12"

        val carlosId = repository.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val cBbva = repository.insertCuenta("BBVA", "BANCO", "MXN", 4000.0, carlosId, mesNov).getOrThrow()
        val generalId = repository.destinos.first().first { it.duenoId == carlosId && it.nombre == "General" }.id
        val catId = repository.insertCategoriaSafe("Servicios", "GASTO", "bolt").getOrThrow()

        repository.insertGastoFijo("Luz CFE", 750.0, 18, cBbva, carlosId, generalId, catId, mesNov)
        val compNov = repository.getCompromisosPorMes(mesNov).first().single()

        // Cerrar noviembre sin haber pagado Luz CFE
        repository.cerrarMesContable(mesNov).getOrThrow()
        assertEquals("CERRADO", repository.periodos.first().first { it.mesContable == mesNov }.estado)

        // Liquidar el compromiso rezagado en diciembre abierto (01 Dic)
        repository.pagarCompromiso(
            compromisoId = compNov.id,
            mesContable = mesDic,
            fecha = "2026-12-01"
        ).getOrThrow()

        val compAfter = repository.getCompromisosPorMes(mesNov).first().single()
        assertEquals("PAGADO", compAfter.estado)
        assertNotNull(compAfter.movimientoId)

        val gastoMov = repository.getAllMovimientos().first().first { it.id == compAfter.movimientoId }
        assertEquals(mesDic, gastoMov.mesContable)
        assertEquals("2026-12-01", gastoMov.fechaOperacion)
        assertEquals(750.0, gastoMov.montoSalida ?: 0.0, 0.01)
    }

    @Test
    fun `isMesCerrado blocks closed months and earlier months while keeping later open months selectable`() {
        val periodos = listOf(
            PeriodoContableEntity(mesContable = "2026-10", estado = "CERRADO", fechaCierre = "2026-10-31"),
            PeriodoContableEntity(mesContable = "2026-11", estado = "ABIERTO")
        )
        assertTrue(isMesCerrado("2026-09", periodos))
        assertTrue(isMesCerrado("2026-10", periodos))
        assertFalse(isMesCerrado("2026-11", periodos))
        assertFalse(isMesCerrado("2026-12", periodos))
    }

    @Test
    fun `closed month movement opens MovementDetailDialog and EditMovementSheet immediately in read-only mode`() {
        val closedPeriodos = listOf(
            PeriodoContableEntity(mesContable = "2026-11", estado = "CERRADO", fechaCierre = "2026-11-30")
        )
        val closedMov = MovimientoEntity(
            id = 88L,
            fechaOperacion = "2026-11-15",
            mesContable = "2026-11",
            tipoMovimiento = "GASTO",
            cuentaOrigenId = 1L,
            duenoOrigenId = 1L,
            destinoOrigenId = 10L,
            montoSalida = 250.0,
            descripcion = "Compra cerrada"
        )
        val sampleDuenos = listOf(DuenoResumen(DuenoEntity(id = 1L, nombre = "Carlos"), 1000.0, 1000.0, 0.0, 100f, 1))
        val sampleCuentas = listOf(CuentaResumen(CuentaEntity(id = 1L, nombre = "BBVA", tipo = "BANCO", moneda = "MXN"), 1000.0, 1000.0))
        val samplePresupuestos = listOf(PresupuestoResumen(DestinoEntity(id = 10L, duenoId = 1L, nombre = "General"), "Carlos", 1000.0, 1000.0, 0.0, 1000.0))
        var showEdit by mutableStateOf(false)

        composeTestRule.setContent {
            MyApplicationTheme {
                if (showEdit) {
                    EditMovementSheet(
                        movimiento = closedMov,
                        cuentas = sampleCuentas,
                        duenos = sampleDuenos,
                        presupuestos = samplePresupuestos,
                        categorias = emptyList(),
                        periodos = closedPeriodos,
                        onDismiss = {},
                        onSave = {}
                    )
                } else {
                    MovementDetailDialog(
                        movimiento = closedMov,
                        duenos = sampleDuenos,
                        cuentas = sampleCuentas,
                        presupuestos = samplePresupuestos,
                        categorias = emptyList(),
                        periodos = closedPeriodos,
                        onDismiss = {},
                        onEditMovement = {},
                        onCancelMovement = {}
                    )
                }
            }
        }

        // En MovementDetailDialog de mes cerrado se muestra candado de solo lectura y se ocultan Editar y Deshacer
        composeTestRule.onNodeWithTag("closed_period_readonly_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_movement_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("open_cancel_movement_confirm_btn").assertDoesNotExist()

        // En EditMovementSheet de mes cerrado se muestra candado de solo lectura, campos deshabilitados y sin Guardar Cambios
        showEdit = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_movement_readonly_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_movement_concept_input").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("save_edited_movement_btn").assertDoesNotExist()
    }

    @Test
    fun `analytics cumulative savings and cash flow support multi-select filters for duenos, cuentas, and presupuestos`() {
        val cuentasMap = mapOf(
            1L to CuentaEntity(id = 1, nombre = "BBVA", tipo = "BANCO", moneda = "MXN", duenoPrincipalId = 1),
            2L to CuentaEntity(id = 2, nombre = "Efectivo", tipo = "EFECTIVO", moneda = "MXN", duenoPrincipalId = 2)
        )
        val movs = listOf(
            MovimientoEntity(
                id = 1, fechaOperacion = "2026-11-05", mesContable = "2026-11",
                tipoMovimiento = "GASTO", cuentaOrigenId = 1, duenoOrigenId = 1, destinoOrigenId = 10,
                montoSalida = 1000.0
            ),
            MovimientoEntity(
                id = 2, fechaOperacion = "2026-11-10", mesContable = "2026-11",
                tipoMovimiento = "GASTO", cuentaOrigenId = 2, duenoOrigenId = 2, destinoOrigenId = 20,
                montoSalida = 500.0
            ),
            MovimientoEntity(
                id = 3, fechaOperacion = "2026-11-15", mesContable = "2026-11",
                tipoMovimiento = "INGRESO", cuentaDestinoId = 1, duenoDestinoId = 1, destinoDestinoId = 10,
                montoEntrada = 6000.0
            ),
            MovimientoEntity(
                id = 4, fechaOperacion = "2026-11-20", mesContable = "2026-11",
                tipoMovimiento = "INGRESO", cuentaDestinoId = 2, duenoDestinoId = 2, destinoDestinoId = 20,
                montoEntrada = 3000.0
            )
        )

        // Sin filtro (todos)
        val statsAll = repository.calculateAhorrosAcumuladosHastaMes(
            movimientos = movs,
            cuentasMap = cuentasMap,
            hastaMes = "2026-11",
            filterDuenoIds = emptySet()
        )
        // Ingresos: 6000 + 3000 = 9000, Gastos: 1000 + 500 = 1500, Ahorros: 7500
        assertEquals(9000.0, statsAll.totalIngresos, 0.01)
        assertEquals(1500.0, statsAll.totalGastos, 0.01)
        assertEquals(7500.0, statsAll.ahorrosTotales, 0.01)

        // Filtro multi-select: solo Dueño 1
        val statsOwner1 = repository.calculateAhorrosAcumuladosHastaMes(
            movimientos = movs,
            cuentasMap = cuentasMap,
            hastaMes = "2026-11",
            filterDuenoIds = setOf(1L)
        )
        // Ingresos: 6000, Gastos: 1000, Ahorros: 5000
        assertEquals(6000.0, statsOwner1.totalIngresos, 0.01)
        assertEquals(1000.0, statsOwner1.totalGastos, 0.01)
        assertEquals(5000.0, statsOwner1.ahorrosTotales, 0.01)

        // Filtro multi-select: Dueño 1 y Dueño 2
        val statsBothOwners = repository.calculateAhorrosAcumuladosHastaMes(
            movimientos = movs,
            cuentasMap = cuentasMap,
            hastaMes = "2026-11",
            filterDuenoIds = setOf(1L, 2L)
        )
        assertEquals(9000.0, statsBothOwners.totalIngresos, 0.01)
        assertEquals(1500.0, statsBothOwners.totalGastos, 0.01)
        assertEquals(7500.0, statsBothOwners.ahorrosTotales, 0.01)

        // Filtro multi-select: solo Cuenta 2
        val statsCuenta2 = repository.calculateAhorrosAcumuladosHastaMes(
            movimientos = movs,
            cuentasMap = cuentasMap,
            hastaMes = "2026-11",
            filterCuentaIds = setOf(2L)
        )
        assertEquals(3000.0, statsCuenta2.totalIngresos, 0.01)
        assertEquals(500.0, statsCuenta2.totalGastos, 0.01)
        assertEquals(2500.0, statsCuenta2.ahorrosTotales, 0.01)

        // Cash flow series con multi-select de presupuestos
        val seriesPres10 = repository.calculateCumulativeCashFlowSeries(
            movimientos = movs,
            cuentasMap = cuentasMap,
            mesContable = "2026-11",
            filterPresupuestoIds = setOf(10L)
        )
        assertNotNull(seriesPres10)
        assertTrue(seriesPres10.points.isNotEmpty())
    }

    @Test
    fun `analytics filter hierarchy derives available accounts and apartados and prunes orphaned selections`() {
        val cuenta1 = CuentaResumen(
            cuenta = CuentaEntity(id = 101, nombre = "BBVA Carlos", tipo = "BANCO", moneda = "MXN", duenoPrincipalId = 1),
            saldoFisico = 5000.0, saldoDisponibleReal = 4000.0, desglosePorDueno = mapOf(1L to 5000.0)
        )
        val cuenta2 = CuentaResumen(
            cuenta = CuentaEntity(id = 102, nombre = "Santander María", tipo = "BANCO", moneda = "MXN", duenoPrincipalId = 2),
            saldoFisico = 3000.0, saldoDisponibleReal = 2500.0, desglosePorDueno = mapOf(2L to 3000.0)
        )
        val cuentasList = listOf(cuenta1, cuenta2)

        val pres1 = PresupuestoResumen(
            destino = DestinoEntity(id = 201, duenoId = 1, nombre = "Comida"),
            duenoNombre = "Carlos", saldoDisponible = 2000.0, asignadoMes = 2500.0, gastadoMes = 500.0, limite = 2500.0
        )
        val pres2 = PresupuestoResumen(
            destino = DestinoEntity(id = 202, duenoId = 2, nombre = "Gimnasio"),
            duenoNombre = "María", saldoDisponible = 800.0, asignadoMes = 1000.0, gastadoMes = 200.0, limite = 1000.0
        )
        val presupuestosList = listOf(pres1, pres2)

        // Jerarquía 1: Sin selección de dueños (Todos) -> Todas las cuentas y todos los apartados disponibles
        var selectedDuenoIds = emptySet<Long>()
        val availableCuentasAll = if (selectedDuenoIds.isEmpty()) cuentasList else cuentasList.filter { c -> selectedDuenoIds.any { dId -> c.belongsToOwner(dId) } }
        val availablePresAll = if (selectedDuenoIds.isNotEmpty()) presupuestosList.filter { it.destino.duenoId in selectedDuenoIds } else presupuestosList
        assertEquals(2, availableCuentasAll.size)
        assertEquals(2, availablePresAll.size)

        // Jerarquía 2: Seleccionar un solo dueño (Carlos, id = 1) -> Solo cuentas y apartados de Carlos
        selectedDuenoIds = setOf(1L)
        val availableCuentasCarlos = if (selectedDuenoIds.isEmpty()) cuentasList else cuentasList.filter { c -> selectedDuenoIds.any { dId -> c.belongsToOwner(dId) } }
        val availablePresCarlos = if (selectedDuenoIds.isNotEmpty()) presupuestosList.filter { it.destino.duenoId in selectedDuenoIds } else presupuestosList
        assertEquals(1, availableCuentasCarlos.size)
        assertEquals(101L, availableCuentasCarlos.first().cuenta.id)
        assertEquals(1, availablePresCarlos.size)
        assertEquals(201L, availablePresCarlos.first().destino.id)

        // Poda reactiva: Si el usuario tenía seleccionada la cuenta 102 (de María) y cambia a Carlos, la cuenta 102 se poda
        val selectedCuentaIds = setOf(101L, 102L)
        val validCuentaIds = availableCuentasCarlos.map { it.cuenta.id }.toSet()
        val prunedCuentaIds = selectedCuentaIds.filter { it in validCuentaIds }.toSet()
        assertEquals(setOf(101L), prunedCuentaIds)

        // Jerarquía 3: Multi-selección de dueños (Carlos y María) -> Ambas cuentas y apartados disponibles
        selectedDuenoIds = setOf(1L, 2L)
        val availableCuentasBoth = if (selectedDuenoIds.isEmpty()) cuentasList else cuentasList.filter { c -> selectedDuenoIds.any { dId -> c.belongsToOwner(dId) } }
        val availablePresBoth = if (selectedDuenoIds.isNotEmpty()) presupuestosList.filter { it.destino.duenoId in selectedDuenoIds } else presupuestosList
        assertEquals(2, availableCuentasBoth.size)
        assertEquals(2, availablePresBoth.size)
    }

    @Test
    fun `new category dialog keeps save button visible and clickable in compact viewport with expanded icon picker`() {
        var submittedName = ""
        var submittedTipo = ""
        var submittedIcon = ""

        composeTestRule.setContent {
            MyApplicationTheme {
                Box(modifier = Modifier.width(360.dp).height(420.dp)) {
                    NewCategoryDialog(
                        initialTipo = "GASTO",
                        onDismiss = {},
                        onSubmit = { nombre, tipo, icono ->
                            submittedName = nombre
                            submittedTipo = tipo
                            submittedIcon = icono
                        }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("new_category_name_input").performTextInput("Veterinaria")
        composeTestRule.onNodeWithTag("icon_picker_expand_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // El botón Guardar Categoría permanece anclado y visible sin quedar oculto tras el selector de íconos
        composeTestRule.onNodeWithTag("new_category_submit_btn").assertIsDisplayed().assertIsEnabled()
        composeTestRule.onNodeWithTag("new_category_submit_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Veterinaria", submittedName)
        assertEquals("GASTO", submittedTipo)
        assertTrue(submittedIcon.isNotBlank())
    }

    @Test
    fun `register expense sheet preserves entered inputs and inline category dialog across state restoration`() {
        val restorationTester = StateRestorationTester(composeTestRule)
        val sampleCuentas = listOf(
            CuentaResumen(
                cuenta = CuentaEntity(id = 1L, nombre = "BBVA", tipo = "BANCO", moneda = "MXN", habilitada = true, duenoPrincipalId = 1L),
                saldoFisico = 5000.0,
                saldoDisponibleReal = 5000.0,
                desglosePorDueno = mapOf(1L to 5000.0)
            )
        )
        val sampleDuenos = listOf(
            DuenoResumen(
                dueno = DuenoEntity(id = 1L, nombre = "Carlos"),
                saldoFisicoTotal = 5000.0,
                dineroLibre = 5000.0,
                compromisosFijos = 0.0,
                porcentajePatrimonio = 100f,
                cuentasCount = 1
            )
        )
        val samplePresupuestos = listOf(
            PresupuestoResumen(
                destino = DestinoEntity(id = 10L, duenoId = 1L, nombre = "General"),
                duenoNombre = "Carlos",
                saldoDisponible = 5000.0,
                asignadoMes = 5000.0,
                gastadoMes = 0.0,
                limite = 5000.0
            )
        )
        var cats by mutableStateOf(
            listOf(CategoriaEntity(id = 1L, nombre = "Varios", tipo = "AMBOS", icono = "tag"))
        )

        var submittedAmount = 0.0
        var submittedConcept = ""
        var submittedCategoryId = 0L

        restorationTester.setContent {
            MyApplicationTheme {
                RegisterExpenseSheet(
                    cuentas = sampleCuentas,
                    duenos = sampleDuenos,
                    presupuestos = samplePresupuestos,
                    categorias = cats,
                    mesContable = "2026-12",
                    onDismiss = {},
                    onSubmit = { _, _, _, catId, monto, desc, _, _, _, _ ->
                        submittedCategoryId = catId
                        submittedAmount = monto
                        submittedConcept = desc
                    },
                    onCreateCategory = { nombre, tipo, icono, onCreated ->
                        val newId = 99L
                        cats = cats + CategoriaEntity(id = newId, nombre = nombre, tipo = tipo, icono = icono)
                        onCreated(newId)
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("expense_amount_input").performTextInput("250.75")
        composeTestRule.onNodeWithTag("expense_concept_input").performScrollTo().performTextInput("Croquetas")
        composeTestRule.onNodeWithTag("expense_categories_row").performScrollTo()
        composeTestRule.onNodeWithTag("expense_new_category_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("new_category_dialog").assertExists()
        composeTestRule.onNodeWithTag("new_category_name_input").performTextInput("Mascotas")
        composeTestRule.waitForIdle()

        // Simula recreación / rotación de estado
        restorationTester.emulateSavedInstanceStateRestore()
        composeTestRule.waitForIdle()

        // El diálogo inline y su texto siguen abiertos y sin perderse
        composeTestRule.onNodeWithTag("new_category_dialog").assertExists()
        composeTestRule.onNodeWithTag("new_category_name_input").assertTextContains("Mascotas")
        composeTestRule.onNodeWithTag("new_category_submit_btn").assertExists().performClick()
        composeTestRule.waitForIdle()

        // Los datos del gasto siguen intactos y la nueva categoría quedó seleccionada
        composeTestRule.onNodeWithTag("expense_amount_input").assertTextContains("250.75")
        composeTestRule.onNodeWithTag("expense_concept_input").assertTextContains("Croquetas")
        composeTestRule.onNodeWithTag("submit_expense_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(250.75, submittedAmount, 0.01)
        assertEquals("Croquetas", submittedConcept)
        assertEquals(99L, submittedCategoryId)
    }

    @Test
    fun `per-owner Cuentas Sumadas excludes hidden share from owner and global totals while preserving Apartados and co-owner sums`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_owner_prefs_visibility", Context.MODE_PRIVATE).apply {
            edit().clear().commit()
        }
        val prefsStore = OwnerAccountPrefsStore(prefs)
        val scopedRepo = AuraRepository(db.auraDao(), prefsStore)
        scopedRepo.ensureInitialized()
        val mes = "2026-12"

        val carlosId = scopedRepo.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val mariaId = scopedRepo.insertDueno("María", false, "#86D0F7").getOrThrow()

        val cCarlosPropia = scopedRepo.insertCuenta("BBVA Carlos", "BANCO", "MXN", 1000.0, carlosId, mes).getOrThrow()
        val cCompartida = scopedRepo.insertCuentaCompartida(
            nombre = "Casa Compartida",
            tipo = "BANCO",
            moneda = "MXN",
            aportes = listOf(carlosId to 600.0, mariaId to 400.0),
            duenoPrincipalId = carlosId,
            mesContable = mes
        ).getOrThrow()

        // Antes de ocultar: Carlos = 1000 + 600 = 1600 (2/2), María = 400 (1/1), Global = 2000
        var cuentasRaw = scopedRepo.cuentas.first()
        var duenosRaw = scopedRepo.duenos.first()
        var destinosRaw = scopedRepo.destinos.first()
        var movs = scopedRepo.getAllMovimientos().first()
        var saldos4D = scopedRepo.calculateSaldos4D(movs)
        var comps = scopedRepo.getCompromisosPorMes(mes).first()
        var prefsSnap = prefsStore.snapshot()

        var cuentasRes = scopedRepo.calculateCuentasResumen(cuentasRaw, saldos4D, comps, duenosRaw, prefsSnap)
        var presupuestosRes = scopedRepo.calculatePresupuestosResumen(
            destinos = destinosRaw,
            duenos = duenosRaw,
            cuentas = cuentasRaw,
            saldos4D = saldos4D,
            movimientos = movs,
            mesActual = mes,
            paridadUsdMxn = 20.0,
            baseCurrency = "MXN",
            prefsSnapshot = prefsSnap
        )
        var duenosRes = scopedRepo.calculateDuenosResumen(duenosRaw, cuentasRaw, saldos4D, comps, movs, presupuestosRes, mes, 20.0, "MXN", prefsSnap)
        var global = scopedRepo.calculatePatrimonioGlobal(cuentasRaw, saldos4D, 20.0, "MXN", prefsSnap)

        assertEquals(2000.0, global, 0.01)
        assertEquals(1600.0, duenosRes.first { it.dueno.id == carlosId }.saldoFisicoTotal, 0.01)
        assertEquals(2, duenosRes.first { it.dueno.id == carlosId }.cuentasActivasSumadasCount)
        assertEquals(400.0, duenosRes.first { it.dueno.id == mariaId }.saldoFisicoTotal, 0.01)
        assertEquals(1, duenosRes.first { it.dueno.id == mariaId }.cuentasActivasSumadasCount)

        // Carlos oculta Casa Compartida en sus Cuentas Sumadas
        scopedRepo.updateCuentaVisibility(cCompartida, visible = false, duenoId = carlosId)
        prefsSnap = prefsStore.snapshot()
        cuentasRaw = scopedRepo.cuentas.first()

        cuentasRes = scopedRepo.calculateCuentasResumen(cuentasRaw, saldos4D, comps, duenosRaw, prefsSnap)
        presupuestosRes = scopedRepo.calculatePresupuestosResumen(
            destinos = destinosRaw,
            duenos = duenosRaw,
            cuentas = cuentasRaw,
            saldos4D = saldos4D,
            movimientos = movs,
            mesActual = mes,
            paridadUsdMxn = 20.0,
            baseCurrency = "MXN",
            prefsSnapshot = prefsSnap
        )
        duenosRes = scopedRepo.calculateDuenosResumen(duenosRaw, cuentasRaw, saldos4D, comps, movs, presupuestosRes, mes, 20.0, "MXN", prefsSnap)
        global = scopedRepo.calculatePatrimonioGlobal(cuentasRaw, saldos4D, 20.0, "MXN", prefsSnap)

        val sharedRes = cuentasRes.first { it.cuenta.id == cCompartida }
        assertFalse(sharedRes.isVisiblePara(carlosId))
        assertTrue(sharedRes.isVisiblePara(mariaId))

        // Carlos baja a 1000 (1/2) y global a 1400; María conserva sus 400 (1/1)
        assertEquals(1000.0, duenosRes.first { it.dueno.id == carlosId }.saldoFisicoTotal, 0.01)
        assertEquals(1, duenosRes.first { it.dueno.id == carlosId }.cuentasActivasSumadasCount)
        assertEquals(400.0, duenosRes.first { it.dueno.id == mariaId }.saldoFisicoTotal, 0.01)
        assertEquals(1, duenosRes.first { it.dueno.id == mariaId }.cuentasActivasSumadasCount)
        assertEquals(1400.0, global, 0.01)

        // Apartados de Carlos SIGUEN mostrando los 1,600 (incluidos los 600 de Casa Compartida oculta)
        val carlosGeneral = presupuestosRes.first { it.destino.duenoId == carlosId && it.destino.nombre == "General" }
        assertEquals(1600.0, carlosGeneral.saldoDisponible, 0.01)
        assertTrue(carlosGeneral.respaldosFisicos.any { it.cuentaNombre == "Casa Compartida" && kotlin.math.abs(it.monto - 600.0) < 0.01 })
        // BBVA Carlos sigue visible para Carlos
        assertTrue(cuentasRes.first { it.cuenta.id == cCarlosPropia }.isVisiblePara(carlosId))
    }

    @Test
    fun `per-owner account deactivation blocks owner movements and excludes share while keeping co-owner active`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("test_owner_prefs_enabled", Context.MODE_PRIVATE).apply {
            edit().clear().commit()
        }
        val prefsStore = OwnerAccountPrefsStore(prefs)
        val scopedRepo = AuraRepository(db.auraDao(), prefsStore)
        scopedRepo.ensureInitialized()
        val mes = "2026-12"

        val carlosId = scopedRepo.insertDueno("Carlos", false, "#96D20A").getOrThrow()
        val mariaId = scopedRepo.insertDueno("María", false, "#86D0F7").getOrThrow()
        val cCompartida = scopedRepo.insertCuentaCompartida(
            nombre = "Casa Compartida",
            tipo = "BANCO",
            moneda = "MXN",
            aportes = listOf(carlosId to 600.0, mariaId to 400.0),
            duenoPrincipalId = carlosId,
            mesContable = mes
        ).getOrThrow()

        val catId = scopedRepo.insertCategoriaSafe("Varios", "AMBOS", "category").getOrThrow()
        val destinosRaw = scopedRepo.destinos.first()
        val carlosGenId = destinosRaw.first { it.duenoId == carlosId && it.nombre == "General" }.id
        val mariaGenId = destinosRaw.first { it.duenoId == mariaId && it.nombre == "General" }.id
        scopedRepo.insertGastoFijo("Agua compartida", 100.0, 15, cCompartida, carlosId, carlosGenId, catId, mes)
        val compCarlos = scopedRepo.getCompromisosPorMes(mes).first().single()

        // Carlos desactiva su parte de Casa Compartida
        scopedRepo.updateCuentaHabilitada(cCompartida, habilitada = false, duenoId = carlosId)
        val prefsSnap = prefsStore.snapshot()
        val cuentasRaw = scopedRepo.cuentas.first()
        val duenosRaw = scopedRepo.duenos.first()
        var movs = scopedRepo.getAllMovimientos().first()
        var saldos4D = scopedRepo.calculateSaldos4D(movs)
        val comps = scopedRepo.getCompromisosPorMes(mes).first()

        val cuentasRes = scopedRepo.calculateCuentasResumen(cuentasRaw, saldos4D, comps, duenosRaw, prefsSnap)
        val sharedRes = cuentasRes.first { it.cuenta.id == cCompartida }
        assertFalse(sharedRes.isHabilitadaPara(carlosId))
        assertTrue(sharedRes.isHabilitadaPara(mariaId))

        // Carlos queda excluido de saldos, global y apartados; María conserva sus 400
        val presupuestosRes = scopedRepo.calculatePresupuestosResumen(destinosRaw, duenosRaw, cuentasRaw, saldos4D, movs, mes, 20.0, "MXN", prefsSnap)
        val duenosRes = scopedRepo.calculateDuenosResumen(duenosRaw, cuentasRaw, saldos4D, comps, movs, presupuestosRes, mes, 20.0, "MXN", prefsSnap)
        val global = scopedRepo.calculatePatrimonioGlobal(cuentasRaw, saldos4D, 20.0, "MXN", prefsSnap)

        assertEquals(0.0, duenosRes.first { it.dueno.id == carlosId }.saldoFisicoTotal, 0.01)
        assertEquals(400.0, duenosRes.first { it.dueno.id == mariaId }.saldoFisicoTotal, 0.01)
        assertEquals(400.0, global, 0.01)
        assertEquals(0.0, presupuestosRes.first { it.destino.id == carlosGenId }.saldoDisponible, 0.01)
        assertEquals(400.0, presupuestosRes.first { it.destino.id == mariaGenId }.saldoDisponible, 0.01)

        // Carlos no puede gastar, ingresar ni pagar compromiso desde Casa Compartida
        assertTrue(scopedRepo.registrarGasto("2026-12-10", mes, cCompartida, carlosId, carlosGenId, catId, 50.0, "Café").isFailure)
        assertTrue(scopedRepo.registrarIngresoDividido("2026-12-10", mes, cCompartida, carlosId, catId, "Bono", listOf(carlosGenId to 100.0)).isFailure)
        assertTrue(scopedRepo.pagarCompromiso(compCarlos.id, mes, "2026-12-10").isFailure)

        // María sí puede gastar e ingresar en esa misma cuenta compartida
        scopedRepo.registrarGasto("2026-12-10", mes, cCompartida, mariaId, mariaGenId, catId, 100.0, "Despensa María").getOrThrow()
        scopedRepo.registrarIngresoDividido("2026-12-11", mes, cCompartida, mariaId, catId, "Reembolso María", listOf(mariaGenId to 50.0)).getOrThrow()

        movs = scopedRepo.getAllMovimientos().first()
        saldos4D = scopedRepo.calculateSaldos4D(movs)
        assertEquals(350.0, saldos4D.filter { it.cuentaId == cCompartida && it.duenoId == mariaId }.sumOf { it.saldo }, 0.01)
        assertEquals(600.0, saldos4D.filter { it.cuentaId == cCompartida && it.duenoId == carlosId }.sumOf { it.saldo }, 0.01)
    }

    @Test
    fun `visibleAccountsSheet scopes list and shared portion to selected owner`() {
        val owner1Accounts = listOf(
            CuentaResumen(
                cuenta = CuentaEntity(id = 1L, nombre = "BBVA Carlos", tipo = "BANCO", moneda = "MXN", duenoPrincipalId = 1L),
                saldoFisico = 1000.0,
                saldoDisponibleReal = 1000.0,
                desglosePorDueno = mapOf(1L to 1000.0),
                visiblePorDueno = mapOf(1L to true),
                habilitadaPorDueno = mapOf(1L to true)
            ),
            CuentaResumen(
                cuenta = CuentaEntity(id = 2L, nombre = "Casa Compartida", tipo = "BANCO", moneda = "MXN", duenoPrincipalId = 1L),
                saldoFisico = 1000.0,
                saldoDisponibleReal = 1000.0,
                desglosePorDueno = mapOf(1L to 600.0, 2L to 400.0),
                visiblePorDueno = mapOf(1L to true, 2L to true),
                habilitadaPorDueno = mapOf(1L to true, 2L to true)
            )
        )
        var appliedSelection: Map<Long, Boolean>? = null

        composeTestRule.setContent {
            MyApplicationTheme {
                VisibleAccountsSheet(
                    cuentas = owner1Accounts,
                    duenoId = 1L,
                    duenoNombre = "Carlos",
                    paridadUsdMxn = 20.0,
                    baseCurrency = "MXN",
                    onDismiss = {},
                    onApply = { appliedSelection = it }
                )
            }
        }

        composeTestRule.onNodeWithText("Cuentas Sumadas • Carlos").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tu parte • Total: $1,000.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("$600.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Cuentas activas: 2 de 2").assertIsDisplayed()

        // Desmarcar Casa Compartida solo cambia la selección de Carlos
        composeTestRule.onNodeWithTag("visible_account_row_2").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cuentas activas: 1 de 2").assertIsDisplayed()

        composeTestRule.onNodeWithTag("visible_accounts_apply_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(mapOf(1L to true, 2L to false), appliedSelection)
    }

    @Test
    fun `accountDetailView and registerExpenseSheet enforce per-owner activation independently on shared accounts`() {
        val carlos = DuenoResumen(
            dueno = DuenoEntity(id = 1L, nombre = "Carlos"),
            saldoFisicoTotal = 0.0, dineroLibre = 0.0, compromisosFijos = 0.0, porcentajePatrimonio = 0f, cuentasCount = 1
        )
        val maria = DuenoResumen(
            dueno = DuenoEntity(id = 2L, nombre = "María"),
            saldoFisicoTotal = 400.0, dineroLibre = 400.0, compromisosFijos = 0.0, porcentajePatrimonio = 100f, cuentasCount = 1
        )
        val sharedCuenta = CuentaResumen(
            cuenta = CuentaEntity(id = 5L, nombre = "Casa Compartida", tipo = "BANCO", moneda = "MXN", habilitada = true, duenoPrincipalId = 1L),
            saldoFisico = 1000.0,
            saldoDisponibleReal = 1000.0,
            desglosePorDueno = mapOf(1L to 600.0, 2L to 400.0),
            visiblePorDueno = mapOf(1L to true, 2L to true),
            habilitadaPorDueno = mapOf(1L to false, 2L to true)
        )
        val presupuestos = listOf(
            PresupuestoResumen(DestinoEntity(id = 11L, duenoId = 1L, nombre = "General Carlos"), "Carlos", 0.0, 0.0, 0.0, 0.0),
            PresupuestoResumen(DestinoEntity(id = 22L, duenoId = 2L, nombre = "General María"), "María", 400.0, 400.0, 0.0, 400.0)
        )
        val categorias = listOf(CategoriaEntity(id = 1L, nombre = "Comida", tipo = "GASTO", icono = "restaurant"))
        var showExpense by mutableStateOf(false)
        var submittedOwnerId = 0L

        composeTestRule.setContent {
            MyApplicationTheme {
                if (!showExpense) {
                    AccountDetailView(
                        cuenta = sharedCuenta,
                        uiState = AuraUiState(
                            duenos = listOf(carlos, maria),
                            cuentas = listOf(sharedCuenta),
                            presupuestos = presupuestos
                        ),
                        contextDuenoId = 1L,
                        onBack = {},
                        onEdit = {},
                        onDelete = {}
                    )
                } else {
                    RegisterExpenseSheet(
                        cuentas = listOf(sharedCuenta),
                        duenos = listOf(carlos, maria),
                        presupuestos = presupuestos,
                        categorias = categorias,
                        mesContable = "2026-12",
                        onDismiss = {},
                        onSubmit = { _, duenoId, _, _, _, _, _, _, _, _ ->
                            submittedOwnerId = duenoId
                        }
                    )
                }
            }
        }

        // En AccountDetailView desde Carlos: switch de Carlos está apagado, switch de María sigue encendido
        composeTestRule.onNodeWithTag("account_enable_switch").assertIsOff()
        composeTestRule.onNodeWithTag("participant_enable_switch_1").performScrollTo().assertIsOff()
        composeTestRule.onNodeWithTag("participant_enable_switch_2").performScrollTo().assertIsOn()

        // En RegisterExpenseSheet: Carlos tiene Casa Compartida desactivada; al cambiar a María queda activa y permite guardar
        showExpense = true
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expense_amount_input").performTextInput("120")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("submit_expense_button").assertIsNotEnabled()

        composeTestRule.onNodeWithTag("expense_owner_selector").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("María").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("submit_expense_button").assertIsEnabled().performClick()
        composeTestRule.waitForIdle()
        assertEquals(2L, submittedOwnerId)
    }

    @Test
    fun `settingsScreen omits dangerous Recargar Demo and Reiniciar a Cero buttons`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = AuraViewModel(context as android.app.Application)

        composeTestRule.setContent {
            MyApplicationTheme {
                SettingsScreen(
                    uiState = AuraUiState(),
                    viewModel = vm
                )
            }
        }

        composeTestRule.onNodeWithTag("import_json_backup_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reload_demo_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("reset_db_btn").assertDoesNotExist()
        composeTestRule.onNodeWithText("Recargar Demo").assertDoesNotExist()
        composeTestRule.onNodeWithText("Reiniciar a Cero").assertDoesNotExist()
    }

    @Test
    fun `purgeDemoDataIfPresent purges preloaded demo data and clears tables`() = runBlocking {
        val user = com.example.data.model.UsuarioEntity(id = 1, nombre = "Carlos Arenas", email = "carlos@aurafinance.app")
        db.auraDao().insertUsuario(user)
        repository.insertDueno("Carlos", false, "#73CC33")
        repository.insertDueno("Familiar", false, "#86D0F7")
        assertEquals(2, repository.duenos.first().size)

        val purged = repository.purgeDemoDataIfPresent()
        assertTrue(purged)
        assertTrue(repository.duenos.first().isEmpty())
        assertNull(db.auraDao().getUsuario().first())
    }
}


