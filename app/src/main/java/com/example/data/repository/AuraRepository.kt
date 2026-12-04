package com.example.data.repository

import com.example.data.dao.AuraDao
import com.example.data.model.ArqueoEntity
import com.example.data.model.AuditLogEntity
import com.example.data.model.CategoriaEntity
import com.example.data.model.CompromisoMesEntity
import com.example.data.model.CuentaEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.DestinoEntity
import com.example.data.model.DeudaCruzada
import com.example.data.model.DeudaRelacionDetalle
import com.example.data.model.DuenoEntity
import com.example.data.model.DuenoResumen
import com.example.data.model.GastoFijoEntity
import com.example.data.model.MovimientoEntity
import com.example.data.model.PeriodoContableEntity
import com.example.data.model.PresupuestoResumen
import com.example.data.model.RespaldoFisico
import com.example.data.model.Saldo4D
import com.example.data.model.SyncConfigEntity
import com.example.data.model.UsuarioEntity
import com.example.data.preferences.OwnerAccountPrefsSnapshot
import com.example.data.preferences.OwnerAccountPrefsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.round

data class CumulativeBalancePoint(
    val day: Int,
    val balance: Double,
    val dayIncome: Double,
    val dayExpense: Double
)

data class CumulativeCashFlowSeries(
    val startingBalance: Double,
    val points: List<CumulativeBalancePoint>,
    val minBalance: Double,
    val maxBalance: Double,
    val closingBalance: Double,
    val daysInMonth: Int
)

data class CumulativeSavingsStats(
    val totalIngresos: Double,
    val totalGastos: Double,
    val ahorrosTotales: Double,
    val tasaAhorroPct: Double
)

data class BackupAuditResult(
    val isValid: Boolean,
    val errors: List<String>,
    val summary: String = ""
)

enum class DeleteResolutionMode {
    ONLY_IF_EMPTY,
    TRANSFER,
    WRITE_OFF
}

data class AccountImpactDetail(
    val duenoId: Long,
    val duenoNombre: String,
    val cuentaId: Long,
    val cuentaNombre: String,
    val moneda: String,
    val destinoId: Long?,
    val destinoNombre: String?,
    val saldoAntes: Double,
    val saldoDespues: Double,
    val isNegativeWarning: Boolean
)

data class MovementImpactPreview(
    val isBlocked: Boolean = false,
    val blockReason: String? = null,
    val requiresDoubleConfirm: Boolean = false,
    val impacts: List<AccountImpactDetail> = emptyList(),
    val affectedOwnerIds: Set<Long> = emptySet(),
    val linkedMovementsCount: Int = 1
)

class AuraRepository(
    private val dao: AuraDao,
    private val ownerAccountPrefs: OwnerAccountPrefsStore? = null
) {

    val cuentas: Flow<List<CuentaEntity>> = dao.getCuentasActivas()
    val duenos: Flow<List<DuenoEntity>> = dao.getDuenosActivos()
    val destinos: Flow<List<DestinoEntity>> = dao.getDestinos()
    val categorias: Flow<List<CategoriaEntity>> = dao.getCategorias()
    val gastosFijos: Flow<List<GastoFijoEntity>> = dao.getGastosFijos()
    val arqueos: Flow<List<ArqueoEntity>> = dao.getArqueos()
    val periodos: Flow<List<PeriodoContableEntity>> = dao.getPeriodos()
    val allCompromisos: Flow<List<CompromisoMesEntity>> = dao.getAllCompromisos()
    val syncConfig: Flow<SyncConfigEntity?> = dao.getSyncConfig()
    val auditLogs: Flow<List<AuditLogEntity>> = dao.getAuditLogs()

    fun getAllMovimientos(): Flow<List<MovimientoEntity>> = dao.getAllMovimientos()

    fun getCompromisosPorMes(mes: String): Flow<List<CompromisoMesEntity>> =
        dao.getCompromisosPorMes(mes)

    suspend fun purgeDemoDataIfPresent(forceIfSeeded: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        val duenos = dao.getAllDuenosRaw()
        val user = dao.getUsuario().first()
        val hasDemoData = forceIfSeeded ||
            user?.email == "carlos@aurafinance.app" ||
            duenos.any {
                it.nombre.equals("Carlos", ignoreCase = true) ||
                it.nombre.equals("Familiar", ignoreCase = true) ||
                it.nombre.equals("Bóveda Ahorro", ignoreCase = true)
            }
        if (hasDemoData) {
            dao.clearAuditLogs()
            dao.clearMovimientos()
            dao.clearCompromisos()
            dao.clearGastosFijos()
            dao.clearDestinos()
            dao.clearCuentas()
            dao.clearDuenos()
            dao.clearCategorias()
            dao.clearArqueos()
            dao.clearPeriodos()
            dao.clearUsuarios()
            val currentConfig = dao.getSyncConfig().first() ?: SyncConfigEntity()
            dao.insertSyncConfig(currentConfig.copy(ultimaSincronizacion = null))
            ownerAccountPrefs?.clearAll()
            true
        } else {
            false
        }
    }

    suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        val existingConfig = dao.getSyncConfig().first()
        if (existingConfig == null) {
            dao.insertSyncConfig(SyncConfigEntity())
        }
    }

    private suspend fun logAudit(
        accion: String,
        entidadTipo: String,
        entidadId: Long? = null,
        titulo: String,
        resumenCambio: String,
        valorAnterior: String? = null,
        valorNuevo: String? = null,
        duenoPrincipalId: Long? = null,
        duenoSecundarioId: Long? = null,
        cuentaId: Long? = null,
        destinoId: Long? = null,
        mesContable: String = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date()),
        fechaDia: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
        huboDobleConfirmacion: Boolean = false
    ) {
        val ahora = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        dao.insertAuditLog(
            AuditLogEntity(
                usuarioId = 1,
                fechaHora = ahora,
                fechaDia = fechaDia,
                mesContable = mesContable,
                accion = accion,
                entidadTipo = entidadTipo,
                entidadId = entidadId,
                titulo = titulo,
                resumenCambio = resumenCambio,
                valorAnterior = valorAnterior,
                valorNuevo = valorNuevo,
                duenoPrincipalId = duenoPrincipalId,
                duenoSecundarioId = duenoSecundarioId,
                cuentaId = cuentaId,
                destinoId = destinoId,
                huboDobleConfirmacion = huboDobleConfirmacion
            )
        )
    }

    private fun fmtMoney(amount: Double, moneda: String = "MXN"): String =
        "$%.2f %s".format(Locale.US, round(amount * 100.0) / 100.0, moneda)

    private suspend fun ensurePeriodoAbierto(mesContable: String) {
        val current = dao.getPeriodos().first().find { it.mesContable == mesContable }
        if (current == null) {
            dao.insertPeriodo(PeriodoContableEntity(usuarioId = 1, mesContable = mesContable, estado = "ABIERTO"))
        }
    }

    private suspend fun requirePeriodoAbierto(mesContable: String): String? {
        val periodosList = dao.getPeriodos().first()
        val current = periodosList.find { it.mesContable == mesContable }
        if (current?.estado == "CERRADO") {
            return "El periodo $mesContable está cerrado y no admite modificaciones."
        }
        val latestClosed = periodosList.filter { it.estado == "CERRADO" }.maxOfOrNull { it.mesContable }
        if (latestClosed != null && mesContable <= latestClosed) {
            return "El periodo $mesContable ya quedó atrás de un mes cerrado ($latestClosed) y no admite modificaciones."
        }
        return null
    }

    // --- CÁLCULO DEL LIBRO MAYOR EN 4 COORDENADAS ---
    fun calculateSaldos4D(movimientos: List<MovimientoEntity>): List<Saldo4D> {
        val map = mutableMapOf<String, Double>()

        for (m in movimientos) {
            if (m.cuentaDestinoId != null && m.duenoDestinoId != null && m.destinoDestinoId != null && m.montoEntrada != null) {
                val mesDest = m.mesDestino ?: m.mesContable
                val key = "${m.cuentaDestinoId}:${m.duenoDestinoId}:${m.destinoDestinoId}:$mesDest"
                map[key] = (map[key] ?: 0.0) + m.montoEntrada
            }
            if (m.cuentaOrigenId != null && m.duenoOrigenId != null && m.destinoOrigenId != null && m.montoSalida != null) {
                val mesOrig = m.mesOrigen ?: m.mesContable
                val key = "${m.cuentaOrigenId}:${m.duenoOrigenId}:${m.destinoOrigenId}:$mesOrig"
                map[key] = (map[key] ?: 0.0) - m.montoSalida
            }
        }

        return map.mapNotNull { (key, saldo) ->
            val parts = key.split(":")
            if (parts.size == 4) {
                val rounded = round(saldo * 100.0) / 100.0
                if (rounded != 0.0) {
                    Saldo4D(
                        cuentaId = parts[0].toLong(),
                        duenoId = parts[1].toLong(),
                        destinoId = parts[2].toLong(),
                        mesOrigen = parts[3],
                        saldo = rounded
                    )
                } else null
            } else null
        }
    }

    fun isCuentaVisibleForOwner(
        cuenta: CuentaEntity,
        duenoId: Long?,
        prefsSnapshot: OwnerAccountPrefsSnapshot = ownerAccountPrefs?.snapshot() ?: OwnerAccountPrefsSnapshot()
    ): Boolean = prefsSnapshot.isVisible(cuenta, duenoId)

    fun isCuentaEnabledForOwner(
        cuenta: CuentaEntity,
        duenoId: Long?,
        prefsSnapshot: OwnerAccountPrefsSnapshot = ownerAccountPrefs?.snapshot() ?: OwnerAccountPrefsSnapshot()
    ): Boolean = prefsSnapshot.isEnabled(cuenta, duenoId)

    fun calculatePatrimonioGlobal(
        cuentas: List<CuentaEntity>,
        saldos4D: List<Saldo4D>,
        paridadUsdMxn: Double = 20.45,
        baseCurrency: String = "MXN",
        prefsSnapshot: OwnerAccountPrefsSnapshot = ownerAccountPrefs?.snapshot() ?: OwnerAccountPrefsSnapshot()
    ): Double {
        val cuentasMap = cuentas.associateBy { it.id }
        val total = saldos4D.sumOf { s ->
            val c = cuentasMap[s.cuentaId] ?: return@sumOf 0.0
            if (isCuentaVisibleForOwner(c, s.duenoId, prefsSnapshot) &&
                isCuentaEnabledForOwner(c, s.duenoId, prefsSnapshot)
            ) {
                convertToBase(s.saldo, c.moneda, baseCurrency, paridadUsdMxn)
            } else {
                0.0
            }
        }
        return round(total * 100.0) / 100.0
    }

    fun calculateCuentasResumen(
        cuentas: List<CuentaEntity>,
        saldos4D: List<Saldo4D>,
        compromisos: List<CompromisoMesEntity>,
        duenos: List<DuenoEntity> = emptyList(),
        prefsSnapshot: OwnerAccountPrefsSnapshot = ownerAccountPrefs?.snapshot() ?: OwnerAccountPrefsSnapshot()
    ): List<CuentaResumen> {
        return cuentas.map { cuenta ->
            val saldosCuenta = saldos4D.filter { it.cuentaId == cuenta.id }
            val saldoFisico = round(saldosCuenta.sumOf { it.saldo } * 100.0) / 100.0

            val compromisosCuenta = compromisos
                .filter { it.cuentaId == cuenta.id && it.estado == "PENDIENTE" }
                .sumOf { it.montoEsperado }

            val disponibleReal = round((saldoFisico - compromisosCuenta) * 100.0) / 100.0

            val desgloseDueno = mutableMapOf<Long, Double>()
            for (s in saldosCuenta) {
                desgloseDueno[s.duenoId] = round(((desgloseDueno[s.duenoId] ?: 0.0) + s.saldo) * 100.0) / 100.0
            }

            val desgloseDestino = mutableMapOf<Long, Double>()
            for (s in saldosCuenta) {
                desgloseDestino[s.destinoId] = round(((desgloseDestino[s.destinoId] ?: 0.0) + s.saldo) * 100.0) / 100.0
            }

            val ownerIds = buildSet {
                addAll(desgloseDueno.keys)
                cuenta.duenoPrincipalId?.let { add(it) }
                duenos.forEach { add(it.id) }
                prefsSnapshot.visibilityOverrides.keys.filter { it.first == cuenta.id }.forEach { add(it.second) }
                prefsSnapshot.enabledOverrides.keys.filter { it.first == cuenta.id }.forEach { add(it.second) }
            }
            val visiblePorDueno = ownerIds.associateWith { dId ->
                isCuentaVisibleForOwner(cuenta, dId, prefsSnapshot)
            }
            val habilitadaPorDueno = ownerIds.associateWith { dId ->
                isCuentaEnabledForOwner(cuenta, dId, prefsSnapshot)
            }

            CuentaResumen(
                cuenta = cuenta,
                saldoFisico = saldoFisico,
                saldoDisponibleReal = disponibleReal,
                desglosePorDueno = desgloseDueno,
                desglosePorPresupuesto = desgloseDestino,
                visiblePorDueno = visiblePorDueno,
                habilitadaPorDueno = habilitadaPorDueno
            )
        }
    }

    fun convertToBase(
        amount: Double,
        accountCurrency: String,
        baseCurrency: String,
        paridadUsdMxn: Double
    ): Double {
        if (accountCurrency == baseCurrency) return amount
        val rate = if (paridadUsdMxn > 0.0) paridadUsdMxn else 20.45
        return when {
            accountCurrency == "USD" && baseCurrency == "MXN" -> amount * rate
            accountCurrency == "MXN" && baseCurrency == "USD" -> amount / rate
            accountCurrency == "EUR" && baseCurrency == "MXN" -> amount * rate
            accountCurrency == "MXN" && baseCurrency == "EUR" -> amount / rate
            else -> amount
        }
    }

    fun calculateDuenosResumen(
        duenos: List<DuenoEntity>,
        cuentas: List<CuentaEntity>,
        saldos4D: List<Saldo4D>,
        compromisos: List<CompromisoMesEntity>,
        movimientos: List<MovimientoEntity>,
        presupuestos: List<PresupuestoResumen>,
        mesActual: String,
        paridadUsdMxn: Double = 20.45,
        baseCurrency: String = "MXN",
        prefsSnapshot: OwnerAccountPrefsSnapshot = ownerAccountPrefs?.snapshot() ?: OwnerAccountPrefsSnapshot()
    ): List<DuenoResumen> {
        val cuentasMap = cuentas.associateBy { it.id }

        fun saldoToBase(s: Saldo4D): Double {
            val moneda = cuentasMap[s.cuentaId]?.moneda ?: baseCurrency
            return convertToBase(s.saldo, moneda, baseCurrency, paridadUsdMxn)
        }

        val totalPatrimonioVisibleGlobal = saldos4D
            .filter { s ->
                val c = cuentasMap[s.cuentaId] ?: return@filter false
                isCuentaVisibleForOwner(c, s.duenoId, prefsSnapshot) &&
                    isCuentaEnabledForOwner(c, s.duenoId, prefsSnapshot)
            }
            .sumOf { saldoToBase(it) }

        return duenos.map { dueno ->
            val saldosDuenoAll = saldos4D.filter { it.duenoId == dueno.id }
            val saldosDuenoVisibles = saldosDuenoAll.filter { s ->
                val c = cuentasMap[s.cuentaId] ?: return@filter false
                isCuentaVisibleForOwner(c, dueno.id, prefsSnapshot) &&
                    isCuentaEnabledForOwner(c, dueno.id, prefsSnapshot)
            }
            val saldoFisico = round(saldosDuenoVisibles.sumOf { saldoToBase(it) } * 100.0) / 100.0

            val fijosPendientes = round(
                compromisos
                    .filter { it.duenoId == dueno.id && it.estado == "PENDIENTE" }
                    .sumOf { comp ->
                        val moneda = cuentasMap[comp.cuentaId]?.moneda ?: baseCurrency
                        convertToBase(comp.montoEsperado, moneda, baseCurrency, paridadUsdMxn)
                    } * 100.0
            ) / 100.0

            val dineroLibre = round((saldoFisico - fijosPendientes) * 100.0) / 100.0

            val pctPatrimonio = if (totalPatrimonioVisibleGlobal > 0) {
                ((saldoFisico / totalPatrimonioVisibleGlobal) * 100).toFloat()
            } else 0f

            val saldosCuentaIdsForOwner = saldosDuenoAll.map { it.cuentaId }.toSet()
            val allSaldosCuentaIds = saldos4D.map { it.cuentaId }.toSet()
            val ownerAccountIds = cuentas.filter { c ->
                c.id in saldosCuentaIdsForOwner ||
                    c.duenoPrincipalId == dueno.id ||
                    (c.id !in allSaldosCuentaIds && c.duenoPrincipalId == null)
            }.map { it.id }.toSet()

            val cuentasAsociadas = ownerAccountIds.size
            val cuentasActivasSumadas = ownerAccountIds.count { cId ->
                val c = cuentasMap[cId] ?: return@count false
                isCuentaVisibleForOwner(c, dueno.id, prefsSnapshot) &&
                    isCuentaEnabledForOwner(c, dueno.id, prefsSnapshot)
            }

            val movsMes = movimientos.filter { it.mesContable == mesActual }
            val gastoMes = round(
                movsMes
                    .filter { it.tipoMovimiento == "GASTO" && it.duenoOrigenId == dueno.id }
                    .sumOf { m ->
                        val moneda = cuentasMap[m.cuentaOrigenId]?.moneda ?: baseCurrency
                        convertToBase(m.montoSalida ?: 0.0, moneda, baseCurrency, paridadUsdMxn)
                    } * 100.0
            ) / 100.0

            val ingresoMes = round(
                movsMes
                    .filter { it.tipoMovimiento == "INGRESO" && it.duenoDestinoId == dueno.id }
                    .sumOf { m ->
                        val moneda = cuentasMap[m.cuentaDestinoId]?.moneda ?: baseCurrency
                        convertToBase(m.montoEntrada ?: 0.0, moneda, baseCurrency, paridadUsdMxn)
                    } * 100.0
            ) / 100.0

            val presupuestosDueno = presupuestos.filter { it.destino.duenoId == dueno.id }
            val limiteDinamico = round(
                presupuestosDueno.sumOf { it.limite } * 100.0
            ) / 100.0

            DuenoResumen(
                dueno = dueno,
                saldoFisicoTotal = saldoFisico,
                dineroLibre = dineroLibre,
                compromisosFijos = fijosPendientes,
                porcentajePatrimonio = pctPatrimonio,
                cuentasCount = cuentasAsociadas,
                cuentasActivasSumadasCount = cuentasActivasSumadas,
                gastoMes = gastoMes,
                ingresoMes = ingresoMes,
                limitePresupuesto = limiteDinamico,
                gastadoPresupuesto = gastoMes
            )
        }
    }

    fun calculateDeudasCruzadasDetalle(
        movimientos: List<MovimientoEntity>,
        duenos: List<DuenoEntity>,
        cuentasMap: Map<Long, CuentaEntity> = emptyMap(),
        paridadUsdMxn: Double = 20.45,
        baseCurrency: String = "MXN"
    ): List<DeudaRelacionDetalle> {
        val duenosMap = duenos.associateBy { it.id }

        fun amountInBase(m: MovimientoEntity, preferDest: Boolean): Double {
            if (cuentasMap.isEmpty()) {
                return if (preferDest) (m.montoEntrada ?: m.montoSalida ?: 0.0)
                else (m.montoSalida ?: m.montoEntrada ?: 0.0)
            }
            val curId = if (preferDest) (m.cuentaDestinoId ?: m.cuentaOrigenId) else (m.cuentaOrigenId ?: m.cuentaDestinoId)
            val raw = if (preferDest) (m.montoEntrada ?: m.montoSalida ?: 0.0) else (m.montoSalida ?: m.montoEntrada ?: 0.0)
            val moneda = curId?.let { cuentasMap[it]?.moneda } ?: baseCurrency
            return convertToBase(raw, moneda, baseCurrency, paridadUsdMxn)
        }

        val pairMovs = mutableMapOf<Pair<Long, Long>, MutableList<MovimientoEntity>>()
        val pairBalances = mutableMapOf<Pair<Long, Long>, Double>() // >0 means first owes second; <0 means second owes first

        for (m in movimientos) {
            val orig = m.duenoOrigenId ?: continue
            val dest = m.duenoDestinoId ?: continue

            val isPrestamo = m.tipoMovimiento == "PRESTAMO_FAMILIAR" && m.pendienteReponer
            val isLiquidacion = m.tipoMovimiento == "LIQUIDACION_PRESTAMO"
            if (!isPrestamo && !isLiquidacion) continue

            val low = minOf(orig, dest)
            val high = maxOf(orig, dest)
            val pairKey = low to high
            pairMovs.getOrPut(pairKey) { mutableListOf() }.add(m)

            if (orig == dest) {
                if (isPrestamo) {
                    val amt = amountInBase(m, preferDest = false)
                    pairBalances[pairKey] = (pairBalances[pairKey] ?: 0.0) + amt
                } else {
                    val amt = amountInBase(m, preferDest = true)
                    pairBalances[pairKey] = (pairBalances[pairKey] ?: 0.0) - amt
                }
            } else if (isPrestamo) {
                // orig = Acreedor (prestó), dest = Deudor (recibió)
                val amt = amountInBase(m, preferDest = false)
                val delta = if (dest == low) amt else -amt
                pairBalances[pairKey] = (pairBalances[pairKey] ?: 0.0) + delta
            } else {
                // LIQUIDACION_PRESTAMO: orig = Deudor (pagó), dest = Acreedor (recibió)
                val amt = amountInBase(m, preferDest = true)
                val delta = if (orig == low) -amt else amt
                pairBalances[pairKey] = (pairBalances[pairKey] ?: 0.0) + delta
            }
        }

        return pairBalances.mapNotNull { (pairKey, rawBalance) ->
            val rounded = round(rawBalance * 100.0) / 100.0
            val isSelfDebt = pairKey.first == pairKey.second
            if (isSelfDebt && rounded < 0.01) return@mapNotNull null
            if (!isSelfDebt && kotlin.math.abs(rounded) < 0.01) return@mapNotNull null

            val deudorId = if (rounded > 0) pairKey.first else pairKey.second
            val acreedorId = if (rounded > 0) pairKey.second else pairKey.first
            val deudorObj = duenosMap[deudorId]
            val acreedorObj = duenosMap[acreedorId]
            if (duenosMap.isNotEmpty() && (deudorObj == null || acreedorObj == null)) {
                return@mapNotNull null
            }
            val history = pairMovs[pairKey].orEmpty()
                .sortedWith(compareByDescending<MovimientoEntity> { it.fechaOperacion }.thenByDescending { it.id })
            val recentDesc = history
                .firstOrNull { it.tipoMovimiento == "PRESTAMO_FAMILIAR" && it.descripcion.isNotBlank() }
                ?.descripcion
                ?: if (isSelfDebt) "Deuda propia entre cuentas" else "Saldo pendiente entre dueños"

            DeudaRelacionDetalle(
                duenoDeudorId = deudorId,
                duenoDeudorNombre = deudorObj?.nombre ?: "Deudor",
                duenoAcreedorId = acreedorId,
                duenoAcreedorNombre = acreedorObj?.nombre ?: "Acreedor",
                montoPendiente = kotlin.math.abs(rounded),
                descripcionReciente = recentDesc,
                historial = history
            )
        }.sortedByDescending { it.montoPendiente }
    }

    fun calculateDeudaCruzada(
        movimientos: List<MovimientoEntity>,
        duenos: List<DuenoEntity>,
        cuentasMap: Map<Long, CuentaEntity> = emptyMap(),
        paridadUsdMxn: Double = 20.45,
        baseCurrency: String = "MXN"
    ): DeudaCruzada? {
        val top = calculateDeudasCruzadasDetalle(
            movimientos = movimientos,
            duenos = duenos,
            cuentasMap = cuentasMap,
            paridadUsdMxn = paridadUsdMxn,
            baseCurrency = baseCurrency
        ).firstOrNull() ?: return null

        return DeudaCruzada(
            duenoDeudorId = top.duenoDeudorId,
            duenoDeudorNombre = top.duenoDeudorNombre,
            duenoAcreedorId = top.duenoAcreedorId,
            duenoAcreedorNombre = top.duenoAcreedorNombre,
            montoTotal = top.montoPendiente,
            descripcion = top.descripcionReciente
        )
    }

    fun calculatePresupuestosResumen(
        destinos: List<DestinoEntity>,
        duenos: List<DuenoEntity>,
        cuentas: List<CuentaEntity>,
        saldos4D: List<Saldo4D>,
        movimientos: List<MovimientoEntity>,
        mesActual: String,
        paridadUsdMxn: Double = 20.45,
        baseCurrency: String = "MXN",
        prefsSnapshot: OwnerAccountPrefsSnapshot = ownerAccountPrefs?.snapshot() ?: OwnerAccountPrefsSnapshot()
    ): List<PresupuestoResumen> {
        val cuentasMap = cuentas.associateBy { it.id }

        fun amountToBase(amount: Double, cuentaId: Long?): Double {
            val moneda = cuentaId?.let { cuentasMap[it]?.moneda } ?: baseCurrency
            return convertToBase(amount, moneda, baseCurrency, paridadUsdMxn)
        }

        return destinos.map { dest ->
            val dueno = duenos.find { it.id == dest.duenoId }
            // Apartados mantiene visibles las cuentas ocultadas de la suma global; solo excluye cuentas/partes desactivadas.
            val saldosDestino = saldos4D.filter { s ->
                s.destinoId == dest.id &&
                    (cuentasMap[s.cuentaId]?.let { isCuentaEnabledForOwner(it, dest.duenoId, prefsSnapshot) } == true)
            }
            val saldoDisponible = round(
                saldosDestino.sumOf { amountToBase(it.saldo, it.cuentaId) } * 100.0
            ) / 100.0

            val movsMes = movimientos.filter { it.mesContable == mesActual }
            val gastado = round(
                movsMes
                    .filter { it.tipoMovimiento == "GASTO" && it.destinoOrigenId == dest.id }
                    .sumOf { amountToBase(it.montoSalida ?: 0.0, it.cuentaOrigenId) } * 100.0
            ) / 100.0

            val sameBudgetInternalTypes = setOf("MOVIMIENTO_INTERNO", "CAMBIO_DIVISA", "REASIGNACION")
            val entradasAsignadas = round(
                movsMes
                    .filter { m ->
                        m.destinoDestinoId == dest.id &&
                            m.tipoMovimiento != "GASTO" &&
                            m.montoEntrada != null &&
                            !(m.destinoOrigenId == dest.id && m.tipoMovimiento in sameBudgetInternalTypes)
                    }
                    .sumOf { amountToBase(it.montoEntrada ?: 0.0, it.cuentaDestinoId) } * 100.0
            ) / 100.0

            val salidasReasignadas = round(
                movsMes
                    .filter { m ->
                        m.destinoOrigenId == dest.id &&
                            m.tipoMovimiento != "GASTO" &&
                            m.montoSalida != null &&
                            !(m.destinoDestinoId == dest.id && m.tipoMovimiento in sameBudgetInternalTypes)
                    }
                    .sumOf { amountToBase(it.montoSalida ?: 0.0, it.cuentaOrigenId) } * 100.0
            ) / 100.0

            val netoAsignadoMes = round((entradasAsignadas - salidasReasignadas).coerceAtLeast(0.0) * 100.0) / 100.0
            val totalRespaldoConGastado = round((saldoDisponible + gastado).coerceAtLeast(0.0) * 100.0) / 100.0
            val baseLimite = totalRespaldoConGastado
            val asignadoMostrar = if (netoAsignadoMes > 0.0) netoAsignadoMes else baseLimite

            val respaldos = saldosDestino
                .groupBy { it.cuentaId }
                .mapNotNull { (cuentaId, list) ->
                    val montoOriginal = round(list.sumOf { it.saldo } * 100.0) / 100.0
                    val c = cuentasMap[cuentaId]
                    if (c != null && montoOriginal > 0.0) {
                        val montoBase = round(
                            convertToBase(montoOriginal, c.moneda, baseCurrency, paridadUsdMxn) * 100.0
                        ) / 100.0
                        val pct = if (saldoDisponible > 0) ((montoBase / saldoDisponible) * 100).toFloat() else 0f
                        RespaldoFisico(
                            cuentaNombre = c.nombre,
                            monto = montoBase,
                            porcentaje = pct,
                            monedaOriginal = c.moneda,
                            montoOriginal = montoOriginal
                        )
                    } else null
                }

            PresupuestoResumen(
                destino = dest,
                duenoNombre = dueno?.nombre ?: "",
                saldoDisponible = saldoDisponible,
                asignadoMes = asignadoMostrar,
                gastadoMes = gastado,
                limite = baseLimite,
                respaldosFisicos = respaldos
            )
        }
    }

    // --- ANALÍTICA ACUMULADA Y FLUJO DE CAJA ESCALONADO ---

    fun calculateAhorrosAcumuladosHastaMes(
        movimientos: List<MovimientoEntity>,
        cuentasMap: Map<Long, CuentaEntity>,
        hastaMes: String,
        filterDuenoId: Long? = null,
        filterCuentaId: Long? = null,
        filterPresupuestoId: Long? = null,
        paridadUsdMxn: Double = 20.45,
        baseCurrency: String = "MXN",
        filterDuenoIds: Set<Long>? = null,
        filterCuentaIds: Set<Long>? = null,
        filterPresupuestoIds: Set<Long>? = null
    ): CumulativeSavingsStats {
        fun matchesFilter(m: MovimientoEntity): Boolean {
            val ownerOk = when {
                filterDuenoIds != null -> filterDuenoIds.isEmpty() ||
                    (m.duenoOrigenId != null && m.duenoOrigenId in filterDuenoIds) ||
                    (m.duenoDestinoId != null && m.duenoDestinoId in filterDuenoIds)
                filterDuenoId != null -> m.duenoOrigenId == filterDuenoId || m.duenoDestinoId == filterDuenoId
                else -> true
            }
            val accOk = when {
                filterCuentaIds != null -> filterCuentaIds.isEmpty() ||
                    (m.cuentaOrigenId != null && m.cuentaOrigenId in filterCuentaIds) ||
                    (m.cuentaDestinoId != null && m.cuentaDestinoId in filterCuentaIds)
                filterCuentaId != null -> m.cuentaOrigenId == filterCuentaId || m.cuentaDestinoId == filterCuentaId
                else -> true
            }
            val presOk = when {
                filterPresupuestoIds != null -> filterPresupuestoIds.isEmpty() ||
                    (m.destinoOrigenId != null && m.destinoOrigenId in filterPresupuestoIds) ||
                    (m.destinoDestinoId != null && m.destinoDestinoId in filterPresupuestoIds)
                filterPresupuestoId != null -> m.destinoOrigenId == filterPresupuestoId || m.destinoDestinoId == filterPresupuestoId
                else -> true
            }
            return ownerOk && accOk && presOk
        }

        val relevant = movimientos.filter { it.mesContable <= hastaMes && matchesFilter(it) }
        val totalIngresos = round(
            relevant.filter { it.tipoMovimiento == "INGRESO" }.sumOf { m ->
                val cur = cuentasMap[m.cuentaDestinoId]?.moneda ?: baseCurrency
                convertToBase(m.montoEntrada ?: 0.0, cur, baseCurrency, paridadUsdMxn)
            } * 100.0
        ) / 100.0

        val totalGastos = round(
            relevant.filter { it.tipoMovimiento == "GASTO" }.sumOf { m ->
                val cur = cuentasMap[m.cuentaOrigenId]?.moneda ?: baseCurrency
                convertToBase(m.montoSalida ?: 0.0, cur, baseCurrency, paridadUsdMxn)
            } * 100.0
        ) / 100.0

        val ahorros = round((totalIngresos - totalGastos) * 100.0) / 100.0
        val tasa = if (totalIngresos > 0.0) ((ahorros / totalIngresos) * 100.0).coerceIn(-100.0, 100.0) else 0.0
        return CumulativeSavingsStats(
            totalIngresos = totalIngresos,
            totalGastos = totalGastos,
            ahorrosTotales = ahorros,
            tasaAhorroPct = tasa
        )
    }

    fun calculateCumulativeCashFlowSeries(
        movimientos: List<MovimientoEntity>,
        cuentasMap: Map<Long, CuentaEntity>,
        mesContable: String,
        filterDuenoId: Long? = null,
        filterCuentaId: Long? = null,
        filterPresupuestoId: Long? = null,
        paridadUsdMxn: Double = 20.45,
        baseCurrency: String = "MXN",
        filterDuenoIds: Set<Long>? = null,
        filterCuentaIds: Set<Long>? = null,
        filterPresupuestoIds: Set<Long>? = null
    ): CumulativeCashFlowSeries {
        fun getDaysInMonth(mes: String): Int {
            val parts = mes.split("-")
            val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
            val month = parts.getOrNull(1)?.toIntOrNull() ?: 11
            return when (month) {
                1, 3, 5, 7, 8, 10, 12 -> 31
                4, 6, 9, 11 -> 30
                2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
                else -> 30
            }
        }

        fun matchesOrigin(m: MovimientoEntity): Boolean {
            if (m.cuentaOrigenId == null || m.destinoOrigenId == null || m.montoSalida == null) return false
            val ownerOk = when {
                filterDuenoIds != null -> filterDuenoIds.isEmpty() || (m.duenoOrigenId != null && m.duenoOrigenId in filterDuenoIds)
                filterDuenoId != null -> m.duenoOrigenId == filterDuenoId
                else -> true
            }
            val accOk = when {
                filterCuentaIds != null -> filterCuentaIds.isEmpty() || (m.cuentaOrigenId != null && m.cuentaOrigenId in filterCuentaIds)
                filterCuentaId != null -> m.cuentaOrigenId == filterCuentaId
                else -> true
            }
            val presOk = when {
                filterPresupuestoIds != null -> filterPresupuestoIds.isEmpty() || (m.destinoOrigenId != null && m.destinoOrigenId in filterPresupuestoIds)
                filterPresupuestoId != null -> m.destinoOrigenId == filterPresupuestoId
                else -> true
            }
            return ownerOk && accOk && presOk
        }

        fun matchesDest(m: MovimientoEntity): Boolean {
            if (m.cuentaDestinoId == null || m.destinoDestinoId == null || m.montoEntrada == null) return false
            val ownerOk = when {
                filterDuenoIds != null -> filterDuenoIds.isEmpty() || (m.duenoDestinoId != null && m.duenoDestinoId in filterDuenoIds)
                filterDuenoId != null -> m.duenoDestinoId == filterDuenoId
                else -> true
            }
            val accOk = when {
                filterCuentaIds != null -> filterCuentaIds.isEmpty() || (m.cuentaDestinoId != null && m.cuentaDestinoId in filterCuentaIds)
                filterCuentaId != null -> m.cuentaDestinoId == filterCuentaId
                else -> true
            }
            val presOk = when {
                filterPresupuestoIds != null -> filterPresupuestoIds.isEmpty() || (m.destinoDestinoId != null && m.destinoDestinoId in filterPresupuestoIds)
                filterPresupuestoId != null -> m.destinoDestinoId == filterPresupuestoId
                else -> true
            }
            return ownerOk && accOk && presOk
        }

        fun netDeltaForMovement(m: MovimientoEntity): Pair<Double, Double> {
            if (m.tipoMovimiento == "CAMBIO_NOMBRE") return 0.0 to 0.0
            // When unfiltered, ignore cross-owner loan/settlement internal movements that net to 0 on physical cash
            val noFilter = (filterDuenoIds == null || filterDuenoIds.isEmpty()) &&
                (filterCuentaIds == null || filterCuentaIds.isEmpty()) &&
                (filterPresupuestoIds == null || filterPresupuestoIds.isEmpty()) &&
                filterDuenoId == null && filterCuentaId == null && filterPresupuestoId == null
            if (noFilter && (m.tipoMovimiento == "PRESTAMO_FAMILIAR" || m.tipoMovimiento == "LIQUIDACION_PRESTAMO" || m.tipoMovimiento == "CIERRE_MES")) {
                return 0.0 to 0.0
            }
            val inAmt = if (matchesDest(m)) {
                val cur = cuentasMap[m.cuentaDestinoId]?.moneda ?: baseCurrency
                convertToBase(m.montoEntrada ?: 0.0, cur, baseCurrency, paridadUsdMxn)
            } else 0.0

            val outAmt = if (matchesOrigin(m)) {
                val cur = cuentasMap[m.cuentaOrigenId]?.moneda ?: baseCurrency
                convertToBase(m.montoSalida ?: 0.0, cur, baseCurrency, paridadUsdMxn)
            } else 0.0

            return inAmt to outAmt
        }

        val priorMovs = movimientos.filter { it.mesContable < mesContable }
        var runningBalance = priorMovs.sumOf { m ->
            val (inc, out) = netDeltaForMovement(m)
            inc - out
        }
        runningBalance = round(runningBalance * 100.0) / 100.0
        val startingBalance = runningBalance

        val daysInMonth = getDaysInMonth(mesContable)
        val dayIncomes = DoubleArray(daysInMonth + 1)
        val dayExpenses = DoubleArray(daysInMonth + 1)

        movimientos.filter { it.mesContable == mesContable }.forEach { m ->
            val day = m.fechaOperacion.takeLast(2).toIntOrNull()?.coerceIn(1, daysInMonth) ?: 1
            val (inc, out) = netDeltaForMovement(m)
            dayIncomes[day] += inc
            dayExpenses[day] += out
        }

        val points = mutableListOf<CumulativeBalancePoint>()
        var minBal = startingBalance
        var maxBal = startingBalance
        for (d in 1..daysInMonth) {
            val inc = round(dayIncomes[d] * 100.0) / 100.0
            val exp = round(dayExpenses[d] * 100.0) / 100.0
            runningBalance = round((runningBalance + inc - exp) * 100.0) / 100.0
            if (runningBalance < minBal) minBal = runningBalance
            if (runningBalance > maxBal) maxBal = runningBalance
            points.add(
                CumulativeBalancePoint(
                    day = d,
                    balance = runningBalance,
                    dayIncome = inc,
                    dayExpense = exp
                )
            )
        }

        return CumulativeCashFlowSeries(
            startingBalance = startingBalance,
            points = points,
            minBalance = minBal,
            maxBalance = maxBal,
            closingBalance = runningBalance,
            daysInMonth = daysInMonth
        )
    }

    // --- OPERACIONES FINANCIERAS ATÓMICAS ---

    private suspend fun requireCuentaHabilitada(
        cuentaId: Long,
        role: String = "seleccionada",
        duenoId: Long? = null
    ): String? {
        val cuenta = dao.getCuentaById(cuentaId)
            ?: return "La cuenta $role no existe"
        if (!cuenta.activa) {
            return "La cuenta '${cuenta.nombre}' fue eliminada"
        }
        if (!isCuentaEnabledForOwner(cuenta, duenoId)) {
            val duenoNombre = duenoId?.let { dao.getDuenoById(it)?.nombre }
            return if (duenoNombre != null) {
                "La cuenta '${cuenta.nombre}' está desactivada para $duenoNombre. Actívala en Detalles de Cuenta para operar con ella."
            } else {
                "La cuenta '${cuenta.nombre}' está desactivada. Actívala en Detalles de Cuenta para operar con ella."
            }
        }
        return null
    }

    suspend fun registrarGasto(
        fecha: String,
        mesContable: String,
        cuentaOrigenId: Long,
        duenoOrigenId: Long,
        destinoOrigenId: Long,
        categoriaId: Long,
        monto: Double,
        descripcion: String,
        usarPrestamoSiNoAlcanza: Boolean = false,
        duenoRespaldoId: Long? = null,
        destinoRespaldoId: Long? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        requireCuentaHabilitada(cuentaOrigenId, "origen", duenoOrigenId)?.let { return@withContext Result.failure(Exception(it)) }
        if (usarPrestamoSiNoAlcanza && duenoRespaldoId != null && destinoRespaldoId != null) {
            requireCuentaHabilitada(cuentaOrigenId, "de respaldo", duenoRespaldoId)?.let { return@withContext Result.failure(Exception(it)) }
        }
        ensurePeriodoAbierto(mesContable)
        val allMovs = dao.getAllMovimientos().first()
        val saldos = calculateSaldos4D(allMovs)
        val saldoDisponible = saldos
            .filter { it.cuentaId == cuentaOrigenId && it.duenoId == duenoOrigenId && it.destinoId == destinoOrigenId }
            .sumOf { it.saldo }

        val listToInsert = mutableListOf<MovimientoEntity>()
        val parentId = UUID.randomUUID().toString()

        if (saldoDisponible < monto && usarPrestamoSiNoAlcanza && duenoRespaldoId != null && destinoRespaldoId != null) {
            val faltante = round((monto - saldoDisponible) * 100.0) / 100.0
            listToInsert.add(
                MovimientoEntity(
                    usuarioId = 1,
                    operacionPadreId = parentId,
                    fechaOperacion = fecha,
                    mesContable = mesContable,
                    tipoMovimiento = "PRESTAMO_FAMILIAR",
                    duenoOrigenId = duenoRespaldoId,
                    destinoOrigenId = destinoRespaldoId,
                    cuentaOrigenId = cuentaOrigenId,
                    duenoDestinoId = duenoOrigenId,
                    destinoDestinoId = destinoOrigenId,
                    cuentaDestinoId = cuentaOrigenId,
                    montoSalida = faltante,
                    montoEntrada = faltante,
                    pendienteReponer = true,
                    descripcion = "Préstamo automático por faltante: $descripcion"
                )
            )
        }

        listToInsert.add(
            MovimientoEntity(
                usuarioId = 1,
                operacionPadreId = parentId,
                fechaOperacion = fecha,
                mesContable = mesContable,
                tipoMovimiento = "GASTO",
                categoriaId = categoriaId,
                cuentaOrigenId = cuentaOrigenId,
                duenoOrigenId = duenoOrigenId,
                destinoOrigenId = destinoOrigenId,
                mesOrigen = mesContable,
                montoSalida = monto,
                descripcion = descripcion
            )
        )

        val insertedIds = dao.insertMovimientos(listToInsert)
        val cuentaNombre = dao.getCuentaById(cuentaOrigenId)?.nombre ?: "Cuenta"
        val moneda = dao.getCuentaById(cuentaOrigenId)?.moneda ?: "MXN"
        logAudit(
            accion = "CREADO",
            entidadTipo = "MOVIMIENTO",
            entidadId = insertedIds.lastOrNull(),
            titulo = "Gasto: ${descripcion.ifBlank { "Sin concepto" }}",
            resumenCambio = "Gasto de ${fmtMoney(monto, moneda)} desde $cuentaNombre",
            valorNuevo = "${fmtMoney(monto, moneda)} • $fecha",
            duenoPrincipalId = duenoOrigenId,
            duenoSecundarioId = duenoRespaldoId?.takeIf { it != duenoOrigenId },
            cuentaId = cuentaOrigenId,
            destinoId = destinoOrigenId,
            mesContable = mesContable,
            fechaDia = fecha
        )
        Result.success(Unit)
    }

    suspend fun registrarIngresoDividido(
        fecha: String,
        mesContable: String,
        cuentaDestinoId: Long,
        duenoDestinoId: Long,
        categoriaId: Long,
        descripcion: String,
        asignaciones: List<Pair<Long, Double>>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        requireCuentaHabilitada(cuentaDestinoId, "destino", duenoDestinoId)?.let { return@withContext Result.failure(Exception(it)) }
        ensurePeriodoAbierto(mesContable)
        val parentId = UUID.randomUUID().toString()
        val list = asignaciones.map { (destinoId, monto) ->
            MovimientoEntity(
                usuarioId = 1,
                operacionPadreId = parentId,
                fechaOperacion = fecha,
                mesContable = mesContable,
                tipoMovimiento = "INGRESO",
                categoriaId = categoriaId,
                cuentaDestinoId = cuentaDestinoId,
                duenoDestinoId = duenoDestinoId,
                destinoDestinoId = destinoId,
                mesDestino = mesContable,
                montoEntrada = monto,
                descripcion = descripcion
            )
        }
        val ids = dao.insertMovimientos(list)
        val cuenta = dao.getCuentaById(cuentaDestinoId)
        val total = asignaciones.sumOf { it.second }
        logAudit(
            accion = "CREADO",
            entidadTipo = "MOVIMIENTO",
            entidadId = ids.firstOrNull(),
            titulo = "Ingreso: ${descripcion.ifBlank { "Sin concepto" }}",
            resumenCambio = "Ingreso de ${fmtMoney(total, cuenta?.moneda ?: "MXN")} en ${cuenta?.nombre ?: "Cuenta"} (${asignaciones.size} apartado${if (asignaciones.size > 1) "s" else ""})",
            valorNuevo = "${fmtMoney(total, cuenta?.moneda ?: "MXN")} • $fecha",
            duenoPrincipalId = duenoDestinoId,
            cuentaId = cuentaDestinoId,
            destinoId = asignaciones.firstOrNull()?.first,
            mesContable = mesContable,
            fechaDia = fecha
        )
        Result.success(Unit)
    }

    suspend fun moverEntreCuentas(
        fecha: String,
        mesContable: String,
        cuentaOrigenId: Long,
        cuentaDestinoId: Long,
        duenoId: Long,
        destinoOrigenId: Long,
        destinoDestinoId: Long,
        montoOrigen: Double,
        montoDestino: Double,
        tipoCambio: Double = 1.0,
        descripcion: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        requireCuentaHabilitada(cuentaOrigenId, "origen", duenoId)?.let { return@withContext Result.failure(Exception(it)) }
        requireCuentaHabilitada(cuentaDestinoId, "destino", duenoId)?.let { return@withContext Result.failure(Exception(it)) }
        ensurePeriodoAbierto(mesContable)
        val mov = MovimientoEntity(
            usuarioId = 1,
            fechaOperacion = fecha,
            mesContable = mesContable,
            tipoMovimiento = "MOVIMIENTO_INTERNO",
            cuentaOrigenId = cuentaOrigenId,
            duenoOrigenId = duenoId,
            destinoOrigenId = destinoOrigenId,
            mesOrigen = mesContable,
            montoSalida = montoOrigen,
            cuentaDestinoId = cuentaDestinoId,
            duenoDestinoId = duenoId,
            destinoDestinoId = destinoDestinoId,
            mesDestino = mesContable,
            montoEntrada = montoDestino,
            tipoCambio = tipoCambio,
            descripcion = descripcion
        )
        val newId = dao.insertMovimiento(mov)
        val cOrig = dao.getCuentaById(cuentaOrigenId)
        val cDest = dao.getCuentaById(cuentaDestinoId)
        logAudit(
            accion = "CREADO",
            entidadTipo = "MOVIMIENTO",
            entidadId = newId,
            titulo = "Transferencia: ${descripcion.ifBlank { "Entre cuentas" }}",
            resumenCambio = "${cOrig?.nombre ?: "Origen"} (${fmtMoney(montoOrigen, cOrig?.moneda ?: "MXN")}) → ${cDest?.nombre ?: "Destino"} (${fmtMoney(montoDestino, cDest?.moneda ?: "MXN")})",
            valorNuevo = "${fmtMoney(montoOrigen, cOrig?.moneda ?: "MXN")} → ${fmtMoney(montoDestino, cDest?.moneda ?: "MXN")}",
            duenoPrincipalId = duenoId,
            cuentaId = cuentaOrigenId,
            destinoId = destinoOrigenId,
            mesContable = mesContable,
            fechaDia = fecha
        )
        Result.success(Unit)
    }

    suspend fun reasignarPresupuesto(
        fecha: String,
        mesContable: String,
        cuentaId: Long,
        duenoId: Long,
        destinoOrigenId: Long,
        destinoDestinoId: Long,
        monto: Double,
        descripcion: String,
        operacionPadreId: String? = null,
        skipAudit: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        requireCuentaHabilitada(cuentaId, duenoId = duenoId)?.let { return@withContext Result.failure(Exception(it)) }
        ensurePeriodoAbierto(mesContable)
        val mov = MovimientoEntity(
            usuarioId = 1,
            fechaOperacion = fecha,
            mesContable = mesContable,
            tipoMovimiento = "REASIGNACION",
            cuentaOrigenId = cuentaId,
            duenoOrigenId = duenoId,
            destinoOrigenId = destinoOrigenId,
            mesOrigen = mesContable,
            montoSalida = monto,
            cuentaDestinoId = cuentaId,
            duenoDestinoId = duenoId,
            destinoDestinoId = destinoDestinoId,
            mesDestino = mesContable,
            montoEntrada = monto,
            operacionPadreId = operacionPadreId,
            descripcion = descripcion
        )
        val newId = dao.insertMovimiento(mov)
        if (!skipAudit) {
            val cuenta = dao.getCuentaById(cuentaId)
            val dOrig = dao.getDestinoById(destinoOrigenId)?.nombre ?: "Origen"
            val dDest = dao.getDestinoById(destinoDestinoId)?.nombre ?: "Destino"
            logAudit(
                accion = "CREADO",
                entidadTipo = "MOVIMIENTO",
                entidadId = newId,
                titulo = "Reasignación entre apartados",
                resumenCambio = "$dOrig → $dDest (${fmtMoney(monto, cuenta?.moneda ?: "MXN")})",
                valorNuevo = fmtMoney(monto, cuenta?.moneda ?: "MXN"),
                duenoPrincipalId = duenoId,
                cuentaId = cuentaId,
                destinoId = destinoDestinoId,
                mesContable = mesContable,
                fechaDia = fecha
            )
        }
        Result.success(Unit)
    }

    suspend fun cuadrarCuenta(
        cuentaId: Long,
        mesContable: String,
        saldoTeorico: Double,
        saldoFisicoReal: Double,
        duenoAbsorbeId: Long,
        destinoAbsorbeId: Long,
        nota: String?,
        fecha: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    ): Result<Unit> = withContext(Dispatchers.IO) {
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        requireCuentaHabilitada(cuentaId, duenoId = duenoAbsorbeId)?.let { return@withContext Result.failure(Exception(it)) }
        ensurePeriodoAbierto(mesContable)
        val diferencia = round((saldoFisicoReal - saldoTeorico) * 100.0) / 100.0

        val arqueoId = dao.insertArqueo(
            ArqueoEntity(
                usuarioId = 1,
                fechaArqueo = fecha,
                creadoEn = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
                mesContable = mesContable,
                cuentaId = cuentaId,
                saldoTeorico = saldoTeorico,
                saldoFisicoReal = saldoFisicoReal,
                diferencia = diferencia,
                nota = nota,
                resuelto = true
            )
        )

        var ajusteId: Long? = null
        if (kotlin.math.abs(diferencia) >= 0.01) {
            val ajuste = if (diferencia > 0) {
                MovimientoEntity(
                    usuarioId = 1,
                    arqueoId = arqueoId,
                    fechaOperacion = fecha,
                    mesContable = mesContable,
                    tipoMovimiento = "AJUSTE",
                    cuentaDestinoId = cuentaId,
                    duenoDestinoId = duenoAbsorbeId,
                    destinoDestinoId = destinoAbsorbeId,
                    mesDestino = mesContable,
                    montoEntrada = diferencia,
                    descripcion = "Ajuste al cuadrar cuenta (Sobrante): ${nota?.ifBlank { null } ?: "Cuadre físico"}"
                )
            } else {
                MovimientoEntity(
                    usuarioId = 1,
                    arqueoId = arqueoId,
                    fechaOperacion = fecha,
                    mesContable = mesContable,
                    tipoMovimiento = "AJUSTE",
                    cuentaOrigenId = cuentaId,
                    duenoOrigenId = duenoAbsorbeId,
                    destinoOrigenId = destinoAbsorbeId,
                    mesOrigen = mesContable,
                    montoSalida = kotlin.math.abs(diferencia),
                    descripcion = "Ajuste al cuadrar cuenta (Faltante): ${nota?.ifBlank { null } ?: "Cuadre físico"}"
                )
            }
            ajusteId = dao.insertMovimiento(ajuste)
        }
        val cuenta = dao.getCuentaById(cuentaId)
        val moneda = cuenta?.moneda ?: "MXN"
        logAudit(
            accion = "CREADO",
            entidadTipo = "MOVIMIENTO",
            entidadId = ajusteId,
            titulo = "Cuadre de ${cuenta?.nombre ?: "Cuenta"}",
            resumenCambio = "Teórico ${fmtMoney(saldoTeorico, moneda)} → Físico ${fmtMoney(saldoFisicoReal, moneda)} (Dif: ${fmtMoney(diferencia, moneda)})",
            valorAnterior = fmtMoney(saldoTeorico, moneda),
            valorNuevo = fmtMoney(saldoFisicoReal, moneda),
            duenoPrincipalId = duenoAbsorbeId,
            cuentaId = cuentaId,
            destinoId = destinoAbsorbeId,
            mesContable = mesContable,
            fechaDia = fecha
        )
        Result.success(Unit)
    }

    suspend fun pagarCompromiso(
        compromisoId: Long,
        mesContable: String,
        fecha: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val comp = dao.getAllCompromisos().first().find { it.id == compromisoId }
            ?: return@withContext Result.failure(Exception("Compromiso no encontrado"))
        if (comp.estado == "PAGADO") {
            return@withContext Result.failure(Exception("Este compromiso ya fue liquidado"))
        }

        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val normalizedFecha = if (fecha.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) fecha else todayStr
        val fechaMes = normalizedFecha.substring(0, 7)
        val isOriginClosed = requirePeriodoAbierto(comp.mesContable) != null

        val targetPaymentMes: String
        val targetPaymentFecha: String
        if (isOriginClosed || comp.mesContable != mesContable) {
            // Compromiso rezagado o liquidado desde otro mes: siempre se registra en el mes abierto de la fecha actual
            val openFecha = if (requirePeriodoAbierto(fechaMes) == null) normalizedFecha else todayStr
            targetPaymentFecha = openFecha
            targetPaymentMes = openFecha.substring(0, 7)
        } else {
            // Compromiso dentro de su propio mes aún abierto
            targetPaymentMes = mesContable
            targetPaymentFecha = normalizedFecha
        }

        requirePeriodoAbierto(targetPaymentMes)?.let { return@withContext Result.failure(Exception(it)) }
        requireCuentaHabilitada(comp.cuentaId, "asociada", comp.duenoId)?.let { return@withContext Result.failure(Exception(it)) }
        ensurePeriodoAbierto(targetPaymentMes)

        val isRezagado = comp.mesContable != targetPaymentMes
        val movDesc = if (isRezagado) {
            "Pago compromiso rezagado (${comp.mesContable}): ${comp.nombre}"
        } else {
            "Pago compromiso: ${comp.nombre}"
        }

        val movId = dao.insertMovimiento(
            MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = targetPaymentFecha,
                mesContable = targetPaymentMes,
                tipoMovimiento = "GASTO",
                categoriaId = comp.categoriaId,
                cuentaOrigenId = comp.cuentaId,
                duenoOrigenId = comp.duenoId,
                destinoOrigenId = comp.destinoId,
                mesOrigen = targetPaymentMes,
                montoSalida = comp.montoEsperado,
                descripcion = movDesc
            )
        )

        dao.updateCompromisoMes(
            comp.copy(estado = "PAGADO", movimientoId = movId)
        )
        val moneda = dao.getCuentaById(comp.cuentaId)?.moneda ?: "MXN"
        logAudit(
            accion = "CREADO",
            entidadTipo = "MOVIMIENTO",
            entidadId = movId,
            titulo = if (isRezagado) "Pago rezagado: ${comp.nombre}" else "Pago fijo: ${comp.nombre}",
            resumenCambio = if (isRezagado) {
                "Compromiso de ${comp.mesContable} liquidado en $targetPaymentFecha por ${fmtMoney(comp.montoEsperado, moneda)}"
            } else {
                "Compromiso liquidado por ${fmtMoney(comp.montoEsperado, moneda)}"
            },
            valorNuevo = fmtMoney(comp.montoEsperado, moneda),
            duenoPrincipalId = comp.duenoId,
            cuentaId = comp.cuentaId,
            destinoId = comp.destinoId,
            mesContable = targetPaymentMes,
            fechaDia = targetPaymentFecha
        )
        Result.success(Unit)
    }

    suspend fun registrarPrestamoEntreDuenos(
        fecha: String,
        mesContable: String,
        duenoAcreedorId: Long,
        cuentaAcreedorId: Long,
        destinoAcreedorId: Long,
        duenoDeudorId: Long,
        monto: Double,
        gastoDirecto: Boolean,
        cuentaDeudorId: Long? = null,
        destinoDeudorId: Long? = null,
        categoriaId: Long? = null,
        descripcion: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        if (monto <= 0.0) {
            return@withContext Result.failure(Exception("El monto del préstamo debe ser mayor a $0.00"))
        }
        val isSameOwner = duenoAcreedorId == duenoDeudorId
        if (isSameOwner && gastoDirecto) {
            return@withContext Result.failure(Exception("Para un autopréstamo entre cuentas propias selecciona 'Pasar a cuenta / apartado'."))
        }
        if (isSameOwner && (cuentaDeudorId == null || cuentaDeudorId == cuentaAcreedorId)) {
            return@withContext Result.failure(Exception("Para transferirte a ti mismo, selecciona una cuenta destino diferente a la de origen."))
        }

        val allMovs = dao.getAllMovimientos().first()
        val saldos4D = calculateSaldos4D(allMovs)
        val saldoDisponible = round(
            saldos4D
                .filter {
                    it.cuentaId == cuentaAcreedorId &&
                        it.duenoId == duenoAcreedorId &&
                        it.destinoId == destinoAcreedorId
                }
                .sumOf { it.saldo } * 100.0
        ) / 100.0

        if (saldoDisponible < monto - 0.009) {
            return@withContext Result.failure(
                Exception("Fondos insuficientes en la cuenta/apartado del acreedor (disponible: $%.2f)".format(saldoDisponible))
            )
        }

        val cuentasMap = dao.getCuentasActivas().first().associateBy { it.id }
        val cuentaOrig = cuentasMap[cuentaAcreedorId]
            ?: return@withContext Result.failure(Exception("Cuenta de origen no encontrada"))
        requireCuentaHabilitada(cuentaAcreedorId, "origen", duenoAcreedorId)?.let { return@withContext Result.failure(Exception(it)) }
        val config = dao.getSyncConfig().first()
        val paridad = (config?.paridadUsdMxn ?: 20.45).takeIf { it > 0.0 } ?: 20.45

        ensurePeriodoAbierto(mesContable)
        val nota = descripcion.trim().ifBlank {
            when {
                isSameOwner -> "Autopréstamo entre cuentas propias"
                gastoDirecto -> "Gasto cubierto con dinero prestado"
                else -> "Préstamo entre dueños"
            }
        }

        if (gastoDirecto) {
            val catId = categoriaId ?: dao.getCategorias().first().firstOrNull()?.id
                ?: return@withContext Result.failure(Exception("Selecciona una categoría para el gasto"))
            val parentId = UUID.randomUUID().toString()
            val prestamoMov = MovimientoEntity(
                usuarioId = 1,
                operacionPadreId = parentId,
                fechaOperacion = fecha,
                mesContable = mesContable,
                tipoMovimiento = "PRESTAMO_FAMILIAR",
                duenoOrigenId = duenoAcreedorId,
                duenoDestinoId = duenoDeudorId,
                montoSalida = monto,
                montoEntrada = monto,
                pendienteReponer = true,
                descripcion = "$nota (Préstamo directo)"
            )
            val gastoMov = MovimientoEntity(
                usuarioId = 1,
                operacionPadreId = parentId,
                fechaOperacion = fecha,
                mesContable = mesContable,
                tipoMovimiento = "GASTO",
                categoriaId = catId,
                cuentaOrigenId = cuentaAcreedorId,
                duenoOrigenId = duenoAcreedorId,
                destinoOrigenId = destinoAcreedorId,
                mesOrigen = mesContable,
                montoSalida = monto,
                descripcion = nota
            )
            val ids = dao.insertMovimientos(listOf(prestamoMov, gastoMov))
            logAudit(
                accion = "CREADO",
                entidadTipo = "MOVIMIENTO",
                entidadId = ids.firstOrNull(),
                titulo = "Préstamo directo: $nota",
                resumenCambio = "${fmtMoney(monto, cuentaOrig.moneda)} desde ${cuentaOrig.nombre}",
                valorNuevo = fmtMoney(monto, cuentaOrig.moneda),
                duenoPrincipalId = duenoAcreedorId,
                duenoSecundarioId = duenoDeudorId.takeIf { it != duenoAcreedorId },
                cuentaId = cuentaAcreedorId,
                destinoId = destinoAcreedorId,
                mesContable = mesContable,
                fechaDia = fecha
            )
        } else {
            val cDestId = cuentaDeudorId
                ?: return@withContext Result.failure(Exception("Selecciona la cuenta destino"))
            val dDestId = destinoDeudorId
                ?: return@withContext Result.failure(Exception("Selecciona el apartado destino"))
            val cuentaDest = cuentasMap[cDestId]
                ?: return@withContext Result.failure(Exception("Cuenta destino no encontrada"))
            requireCuentaHabilitada(cDestId, "destino", duenoDeudorId)?.let { return@withContext Result.failure(Exception(it)) }

            val rate = when {
                cuentaOrig.moneda == "USD" && cuentaDest.moneda == "MXN" -> paridad
                cuentaOrig.moneda == "MXN" && cuentaDest.moneda == "USD" -> 1.0 / paridad
                else -> 1.0
            }
            val montoEntrada = round((monto * rate) * 100.0) / 100.0

            val mov = MovimientoEntity(
                usuarioId = 1,
                fechaOperacion = fecha,
                mesContable = mesContable,
                tipoMovimiento = "PRESTAMO_FAMILIAR",
                cuentaOrigenId = cuentaAcreedorId,
                duenoOrigenId = duenoAcreedorId,
                destinoOrigenId = destinoAcreedorId,
                mesOrigen = mesContable,
                montoSalida = monto,
                cuentaDestinoId = cDestId,
                duenoDestinoId = duenoDeudorId,
                destinoDestinoId = dDestId,
                mesDestino = mesContable,
                montoEntrada = montoEntrada,
                tipoCambio = rate,
                pendienteReponer = true,
                descripcion = nota
            )
            val newId = dao.insertMovimiento(mov)
            logAudit(
                accion = "CREADO",
                entidadTipo = "MOVIMIENTO",
                entidadId = newId,
                titulo = "Préstamo: $nota",
                resumenCambio = "${cuentaOrig.nombre} (${fmtMoney(monto, cuentaOrig.moneda)}) → ${cuentaDest.nombre} (${fmtMoney(montoEntrada, cuentaDest.moneda)})",
                valorNuevo = fmtMoney(monto, cuentaOrig.moneda),
                duenoPrincipalId = duenoAcreedorId,
                duenoSecundarioId = duenoDeudorId.takeIf { it != duenoAcreedorId },
                cuentaId = cuentaAcreedorId,
                destinoId = destinoAcreedorId,
                mesContable = mesContable,
                fechaDia = fecha
            )
        }
        Result.success(Unit)
    }

    suspend fun abonarDeudaCruzada(
        fecha: String,
        mesContable: String,
        duenoDeudorId: Long,
        cuentaOrigenId: Long,
        destinoOrigenId: Long,
        duenoAcreedorId: Long,
        cuentaDestinoId: Long,
        destinoDestinoId: Long,
        montoSalida: Double,
        descripcion: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        if (montoSalida <= 0.0) {
            return@withContext Result.failure(Exception("El monto a devolver debe ser mayor a $0.00"))
        }
        if (duenoDeudorId == duenoAcreedorId && cuentaOrigenId == cuentaDestinoId) {
            return@withContext Result.failure(Exception("Para liquidar una deuda propia, selecciona una cuenta destino distinta a la cuenta de origen"))
        }

        val allMovs = dao.getAllMovimientos().first()
        val saldos4D = calculateSaldos4D(allMovs)
        val saldoDeudorSlot = round(
            saldos4D
                .filter {
                    it.cuentaId == cuentaOrigenId &&
                        it.duenoId == duenoDeudorId &&
                        it.destinoId == destinoOrigenId
                }
                .sumOf { it.saldo } * 100.0
        ) / 100.0

        if (saldoDeudorSlot < montoSalida - 0.009) {
            return@withContext Result.failure(
                Exception("Fondos insuficientes en esa cuenta/apartado para devolver (disponible: $%.2f)".format(saldoDeudorSlot))
            )
        }

        val cuentasMap = dao.getCuentasActivas().first().associateBy { it.id }
        val cuentaOrig = cuentasMap[cuentaOrigenId]
            ?: return@withContext Result.failure(Exception("Cuenta origen no encontrada"))
        requireCuentaHabilitada(cuentaOrigenId, "origen", duenoDeudorId)?.let { return@withContext Result.failure(Exception(it)) }
        val cuentaDest = cuentasMap[cuentaDestinoId]
            ?: return@withContext Result.failure(Exception("Cuenta destino no encontrada"))
        requireCuentaHabilitada(cuentaDestinoId, "destino", duenoAcreedorId)?.let { return@withContext Result.failure(Exception(it)) }

        val config = dao.getSyncConfig().first()
        val paridad = (config?.paridadUsdMxn ?: 20.45).takeIf { it > 0.0 } ?: 20.45
        val baseCurrency = config?.divisaBase ?: "MXN"

        val rate = when {
            cuentaOrig.moneda == "USD" && cuentaDest.moneda == "MXN" -> paridad
            cuentaOrig.moneda == "MXN" && cuentaDest.moneda == "USD" -> 1.0 / paridad
            else -> 1.0
        }
        val montoEntrada = round((montoSalida * rate) * 100.0) / 100.0

        val duenosList = dao.getDuenosActivos().first()
        val deudaPair = calculateDeudasCruzadasDetalle(
            movimientos = allMovs,
            duenos = duenosList,
            cuentasMap = cuentasMap,
            paridadUsdMxn = paridad,
            baseCurrency = baseCurrency
        ).find { it.duenoDeudorId == duenoDeudorId && it.duenoAcreedorId == duenoAcreedorId }

        val montoEntradaEnBase = convertToBase(montoEntrada, cuentaDest.moneda, baseCurrency, paridad)
        if (deudaPair != null && montoEntradaEnBase > deudaPair.montoPendiente + 0.50) {
            return@withContext Result.failure(
                Exception("El monto a devolver supera la deuda pendiente ($%.2f $baseCurrency)".format(deudaPair.montoPendiente))
            )
        }

        ensurePeriodoAbierto(mesContable)
        val mov = MovimientoEntity(
            usuarioId = 1,
            fechaOperacion = fecha,
            mesContable = mesContable,
            tipoMovimiento = "LIQUIDACION_PRESTAMO",
            cuentaOrigenId = cuentaOrigenId,
            duenoOrigenId = duenoDeudorId,
            destinoOrigenId = destinoOrigenId,
            mesOrigen = mesContable,
            montoSalida = montoSalida,
            cuentaDestinoId = cuentaDestinoId,
            duenoDestinoId = duenoAcreedorId,
            destinoDestinoId = destinoDestinoId,
            mesDestino = mesContable,
            montoEntrada = montoEntrada,
            tipoCambio = rate,
            pendienteReponer = false,
            descripcion = descripcion.trim().ifBlank { "Devolución de préstamo entre dueños" }
        )
        val newId = dao.insertMovimiento(mov)
        logAudit(
            accion = "CREADO",
            entidadTipo = "MOVIMIENTO",
            entidadId = newId,
            titulo = "Abono a deuda: ${mov.descripcion}",
            resumenCambio = "${cuentaOrig.nombre} (${fmtMoney(montoSalida, cuentaOrig.moneda)}) → ${cuentaDest.nombre} (${fmtMoney(montoEntrada, cuentaDest.moneda)})",
            valorNuevo = fmtMoney(montoSalida, cuentaOrig.moneda),
            duenoPrincipalId = duenoDeudorId,
            duenoSecundarioId = duenoAcreedorId.takeIf { it != duenoDeudorId },
            cuentaId = cuentaOrigenId,
            destinoId = destinoOrigenId,
            mesContable = mesContable,
            fechaDia = fecha
        )
        Result.success(Unit)
    }

    suspend fun condonarDeudaCruzada(
        duenoDeudorId: Long,
        duenoAcreedorId: Long,
        monto: Double,
        mesContable: String,
        descripcion: String = "Condonación y compensación por acuerdo",
        fecha: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    ): Result<Unit> = withContext(Dispatchers.IO) {
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        if (monto <= 0.0) {
            return@withContext Result.failure(Exception("El monto a condonar debe ser mayor a $0.00"))
        }
        ensurePeriodoAbierto(mesContable)
        val mov = MovimientoEntity(
            usuarioId = 1,
            fechaOperacion = fecha,
            mesContable = mesContable,
            tipoMovimiento = "LIQUIDACION_PRESTAMO",
            duenoOrigenId = duenoDeudorId,
            duenoDestinoId = duenoAcreedorId,
            montoSalida = monto,
            montoEntrada = monto,
            pendienteReponer = false,
            descripcion = descripcion.trim().ifBlank { "Condonación y compensación por acuerdo" }
        )
        val newId = dao.insertMovimiento(mov)
        logAudit(
            accion = "CREADO",
            entidadTipo = "MOVIMIENTO",
            entidadId = newId,
            titulo = "Condonación de deuda",
            resumenCambio = "${mov.descripcion} (${fmtMoney(monto)})",
            valorNuevo = fmtMoney(monto),
            duenoPrincipalId = duenoDeudorId,
            duenoSecundarioId = duenoAcreedorId.takeIf { it != duenoDeudorId },
            mesContable = mesContable,
            fechaDia = fecha
        )
        Result.success(Unit)
    }

    suspend fun liquidarDeudaCruzada(
        duenoDeudorId: Long,
        duenoAcreedorId: Long,
        monto: Double,
        mesContable: String
    ): Result<Unit> = condonarDeudaCruzada(
        duenoDeudorId = duenoDeudorId,
        duenoAcreedorId = duenoAcreedorId,
        monto = monto,
        mesContable = mesContable,
        descripcion = "Liquidación y compensación de deuda cruzada"
    )

    // --- MOTOR DE SIMULACIÓN Y EDICIÓN RESPONSIVA DE MOVIMIENTOS ---

    private suspend fun simulateMovementChange(
        oldMovs: List<MovimientoEntity>,
        proposedMovs: List<MovimientoEntity>,
        linkedMovementsCount: Int = 1
    ): MovementImpactPreview {
        val oldSaldos = calculateSaldos4D(oldMovs)
        val newSaldos = calculateSaldos4D(proposedMovs)

        val oldByTriple = mutableMapOf<Triple<Long, Long, Long>, Double>()
        for (s in oldSaldos) {
            val k = Triple(s.cuentaId, s.duenoId, s.destinoId)
            oldByTriple[k] = round(((oldByTriple[k] ?: 0.0) + s.saldo) * 100.0) / 100.0
        }
        val newByTriple = mutableMapOf<Triple<Long, Long, Long>, Double>()
        for (s in newSaldos) {
            val k = Triple(s.cuentaId, s.duenoId, s.destinoId)
            newByTriple[k] = round(((newByTriple[k] ?: 0.0) + s.saldo) * 100.0) / 100.0
        }

        val allTriples = oldByTriple.keys + newByTriple.keys
        val cuentasMap = dao.getAllCuentasRaw().associateBy { it.id }
        val duenosMap = dao.getAllDuenosRaw().associateBy { it.id }
        val destinosMap = dao.getAllDestinosRaw().associateBy { it.id }

        val impacts = mutableListOf<AccountImpactDetail>()
        val affectedOwners = linkedSetOf<Long>()

        for (triple in allTriples) {
            val before = oldByTriple[triple] ?: 0.0
            val after = newByTriple[triple] ?: 0.0
            if (abs(after - before) < 0.005) continue

            val (cId, dId, destId) = triple
            val cuenta = cuentasMap[cId]
            val dueno = duenosMap[dId]
            val dest = destinosMap[destId]
            val warns = after < -0.005 && after < before - 0.005
            affectedOwners.add(dId)
            impacts.add(
                AccountImpactDetail(
                    duenoId = dId,
                    duenoNombre = dueno?.nombre ?: "Dueño #$dId",
                    cuentaId = cId,
                    cuentaNombre = cuenta?.nombre ?: "Cuenta #$cId",
                    moneda = cuenta?.moneda ?: "MXN",
                    destinoId = destId,
                    destinoNombre = dest?.nombre ?: "Apartado #$destId",
                    saldoAntes = before,
                    saldoDespues = after,
                    isNegativeWarning = warns
                )
            )
        }

        val sortedImpacts = impacts.sortedWith(
            compareByDescending<AccountImpactDetail> { it.isNegativeWarning }
                .thenBy { it.cuentaNombre }
                .thenBy { it.duenoNombre }
        )
        return MovementImpactPreview(
            isBlocked = false,
            blockReason = null,
            requiresDoubleConfirm = sortedImpacts.any { it.isNegativeWarning },
            impacts = sortedImpacts,
            affectedOwnerIds = affectedOwners,
            linkedMovementsCount = linkedMovementsCount
        )
    }

    private fun normalizeEditableMovimiento(
        existing: MovimientoEntity,
        updated: MovimientoEntity
    ): Result<MovimientoEntity> {
        val fecha = updated.fechaOperacion.trim()
        if (!fecha.matches(Regex("^\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$"))) {
            return Result.failure(Exception("Ingresa una fecha válida con formato YYYY-MM-DD."))
        }
        val mesContable = fecha.substring(0, 7)

        return when (existing.tipoMovimiento) {
            "GASTO" -> {
                val cOrig = updated.cuentaOrigenId ?: return Result.failure(Exception("Selecciona cuenta de origen"))
                val dOrig = updated.duenoOrigenId ?: return Result.failure(Exception("Selecciona dueño de origen"))
                val pOrig = updated.destinoOrigenId ?: return Result.failure(Exception("Selecciona apartado de origen"))
                val salida = round((updated.montoSalida ?: 0.0) * 100.0) / 100.0
                if (salida <= 0.0) return Result.failure(Exception("El monto debe ser mayor a $0.00"))
                Result.success(
                    existing.copy(
                        fechaOperacion = fecha,
                        mesContable = mesContable,
                        categoriaId = updated.categoriaId,
                        cuentaOrigenId = cOrig,
                        duenoOrigenId = dOrig,
                        destinoOrigenId = pOrig,
                        mesOrigen = mesContable,
                        montoSalida = salida,
                        cuentaDestinoId = null,
                        duenoDestinoId = null,
                        destinoDestinoId = null,
                        mesDestino = null,
                        montoEntrada = null,
                        descripcion = updated.descripcion.trim()
                    )
                )
            }

            "INGRESO" -> {
                val cDest = updated.cuentaDestinoId ?: return Result.failure(Exception("Selecciona cuenta destino"))
                val dDest = updated.duenoDestinoId ?: return Result.failure(Exception("Selecciona dueño destino"))
                val pDest = updated.destinoDestinoId ?: return Result.failure(Exception("Selecciona apartado destino"))
                val entrada = round((updated.montoEntrada ?: 0.0) * 100.0) / 100.0
                if (entrada <= 0.0) return Result.failure(Exception("El monto debe ser mayor a $0.00"))
                Result.success(
                    existing.copy(
                        fechaOperacion = fecha,
                        mesContable = mesContable,
                        categoriaId = updated.categoriaId,
                        cuentaOrigenId = null,
                        duenoOrigenId = null,
                        destinoOrigenId = null,
                        mesOrigen = null,
                        montoSalida = null,
                        cuentaDestinoId = cDest,
                        duenoDestinoId = dDest,
                        destinoDestinoId = pDest,
                        mesDestino = mesContable,
                        montoEntrada = entrada,
                        descripcion = updated.descripcion.trim()
                    )
                )
            }

            "MOVIMIENTO_INTERNO" -> {
                val cOrig = updated.cuentaOrigenId ?: return Result.failure(Exception("Selecciona cuenta de origen"))
                val dOrig = updated.duenoOrigenId ?: return Result.failure(Exception("Selecciona dueño de origen"))
                val pOrig = updated.destinoOrigenId ?: return Result.failure(Exception("Selecciona apartado de origen"))
                val cDest = updated.cuentaDestinoId ?: return Result.failure(Exception("Selecciona cuenta destino"))
                val dDest = updated.duenoDestinoId ?: return Result.failure(Exception("Selecciona dueño destino"))
                val pDest = updated.destinoDestinoId ?: return Result.failure(Exception("Selecciona apartado destino"))
                if (cOrig == cDest && dOrig == dDest && pOrig == pDest) {
                    return Result.failure(Exception("El origen y destino no pueden ser idénticos."))
                }
                val salida = round((updated.montoSalida ?: 0.0) * 100.0) / 100.0
                val entrada = round((updated.montoEntrada ?: salida) * 100.0) / 100.0
                if (salida <= 0.0 || entrada <= 0.0) return Result.failure(Exception("Los montos deben ser mayores a $0.00"))
                val tc = updated.tipoCambio.takeIf { !it.isNaN() && it > 0.0 } ?: (entrada / salida)
                Result.success(
                    existing.copy(
                        fechaOperacion = fecha,
                        mesContable = mesContable,
                        categoriaId = updated.categoriaId,
                        cuentaOrigenId = cOrig,
                        duenoOrigenId = dOrig,
                        destinoOrigenId = pOrig,
                        mesOrigen = mesContable,
                        montoSalida = salida,
                        cuentaDestinoId = cDest,
                        duenoDestinoId = dDest,
                        destinoDestinoId = pDest,
                        mesDestino = mesContable,
                        montoEntrada = entrada,
                        tipoCambio = tc,
                        descripcion = updated.descripcion.trim()
                    )
                )
            }

            "REASIGNACION" -> {
                val cOrig = updated.cuentaOrigenId ?: return Result.failure(Exception("Selecciona cuenta"))
                val dOrig = updated.duenoOrigenId ?: return Result.failure(Exception("Selecciona dueño"))
                val pOrig = updated.destinoOrigenId ?: return Result.failure(Exception("Selecciona apartado origen"))
                val pDest = updated.destinoDestinoId ?: return Result.failure(Exception("Selecciona apartado destino"))
                if (pOrig == pDest) {
                    return Result.failure(Exception("El apartado origen y destino deben ser distintos."))
                }
                val monto = round((updated.montoSalida ?: updated.montoEntrada ?: 0.0) * 100.0) / 100.0
                if (monto <= 0.0) return Result.failure(Exception("El monto debe ser mayor a $0.00"))
                Result.success(
                    existing.copy(
                        fechaOperacion = fecha,
                        mesContable = mesContable,
                        categoriaId = updated.categoriaId,
                        cuentaOrigenId = cOrig,
                        duenoOrigenId = dOrig,
                        destinoOrigenId = pOrig,
                        mesOrigen = mesContable,
                        montoSalida = monto,
                        cuentaDestinoId = cOrig,
                        duenoDestinoId = dOrig,
                        destinoDestinoId = pDest,
                        mesDestino = mesContable,
                        montoEntrada = monto,
                        tipoCambio = 1.0,
                        descripcion = updated.descripcion.trim()
                    )
                )
            }

            "PRESTAMO_FAMILIAR", "LIQUIDACION_PRESTAMO" -> {
                val dOrig = updated.duenoOrigenId ?: return Result.failure(Exception("Selecciona dueño origen"))
                val dDest = updated.duenoDestinoId ?: return Result.failure(Exception("Selecciona dueño destino"))
                val salida = round((updated.montoSalida ?: updated.montoEntrada ?: 0.0) * 100.0) / 100.0
                val entrada = round((updated.montoEntrada ?: salida) * 100.0) / 100.0
                if (salida <= 0.0 || entrada <= 0.0) return Result.failure(Exception("El monto debe ser mayor a $0.00"))
                if (dOrig == dDest && updated.cuentaOrigenId != null && updated.cuentaOrigenId == updated.cuentaDestinoId) {
                    return Result.failure(Exception("Para movimientos entre cuentas propias selecciona cuentas distintas."))
                }
                val tc = updated.tipoCambio.takeIf { !it.isNaN() && it > 0.0 } ?: (entrada / salida)
                Result.success(
                    existing.copy(
                        fechaOperacion = fecha,
                        mesContable = mesContable,
                        categoriaId = updated.categoriaId,
                        cuentaOrigenId = updated.cuentaOrigenId,
                        duenoOrigenId = dOrig,
                        destinoOrigenId = if (updated.cuentaOrigenId != null) updated.destinoOrigenId else null,
                        mesOrigen = if (updated.cuentaOrigenId != null && updated.destinoOrigenId != null) mesContable else null,
                        montoSalida = salida,
                        cuentaDestinoId = updated.cuentaDestinoId,
                        duenoDestinoId = dDest,
                        destinoDestinoId = if (updated.cuentaDestinoId != null) updated.destinoDestinoId else null,
                        mesDestino = if (updated.cuentaDestinoId != null && updated.destinoDestinoId != null) mesContable else null,
                        montoEntrada = entrada,
                        tipoCambio = tc,
                        descripcion = updated.descripcion.trim()
                    )
                )
            }

            else -> Result.failure(Exception("Este tipo de movimiento (${existing.tipoMovimiento}) no admite edición directa."))
        }
    }

    suspend fun previewUpdateMovimiento(updated: MovimientoEntity): Result<MovementImpactPreview> =
        withContext(Dispatchers.IO) {
            val existing = dao.getMovimientoById(updated.id)
                ?: return@withContext Result.failure(Exception("El movimiento no existe o fue eliminado"))

            requirePeriodoAbierto(existing.mesContable)?.let { reason ->
                return@withContext Result.success(MovementImpactPreview(isBlocked = true, blockReason = reason))
            }

            val normalizedRes = normalizeEditableMovimiento(existing, updated)
            val normalized = normalizedRes.getOrElse { err ->
                return@withContext Result.success(MovementImpactPreview(isBlocked = true, blockReason = err.message))
            }

            requirePeriodoAbierto(normalized.mesContable)?.let { reason ->
                return@withContext Result.success(MovementImpactPreview(isBlocked = true, blockReason = reason))
            }

            listOfNotNull(
                normalized.cuentaOrigenId?.let { it to normalized.duenoOrigenId },
                normalized.cuentaDestinoId?.let { it to normalized.duenoDestinoId }
            ).distinct().forEach { (cId, dId) ->
                requireCuentaHabilitada(cId, duenoId = dId)?.let { reason ->
                    return@withContext Result.success(MovementImpactPreview(isBlocked = true, blockReason = reason))
                }
            }

            val allMovs = dao.getAllMovimientos().first()
            val proposedMovs = allMovs.map { if (it.id == existing.id) normalized else it }
            Result.success(simulateMovementChange(allMovs, proposedMovs, linkedMovementsCount = 1))
        }

    suspend fun updateMovimiento(
        updated: MovimientoEntity,
        forceAllowNegative: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val existing = dao.getMovimientoById(updated.id)
            ?: return@withContext Result.failure(Exception("El movimiento no existe o fue eliminado"))

        val preview = previewUpdateMovimiento(updated).getOrElse {
            return@withContext Result.failure(it)
        }
        if (preview.isBlocked) {
            return@withContext Result.failure(Exception(preview.blockReason ?: "No es posible editar este movimiento"))
        }
        if (preview.requiresDoubleConfirm && !forceAllowNegative) {
            return@withContext Result.failure(
                Exception("Esta edición dejaría saldos negativos en cuentas o apartados involucrados. Confírmalo con doble aceptación.")
            )
        }

        val normalized = normalizeEditableMovimiento(existing, updated).getOrThrow()
        ensurePeriodoAbierto(normalized.mesContable)

        val cuentasMap = dao.getAllCuentasRaw().associateBy { it.id }
        val duenosMap = dao.getAllDuenosRaw().associateBy { it.id }
        val destinosMap = dao.getAllDestinosRaw().associateBy { it.id }
        val beforeDesc = describeMovimientoSummary(existing, cuentasMap, duenosMap, destinosMap)
        val afterDesc = describeMovimientoSummary(normalized, cuentasMap, duenosMap, destinosMap)

        dao.updateMovimiento(normalized)

        val comp = dao.getCompromisoByMovimientoId(existing.id)
        if (comp != null && normalized.tipoMovimiento == "GASTO") {
            dao.updateCompromisoMes(
                comp.copy(
                    montoEsperado = normalized.montoSalida ?: comp.montoEsperado,
                    cuentaId = normalized.cuentaOrigenId ?: comp.cuentaId,
                    duenoId = normalized.duenoOrigenId ?: comp.duenoId,
                    destinoId = normalized.destinoOrigenId ?: comp.destinoId,
                    categoriaId = normalized.categoriaId ?: comp.categoriaId
                )
            )
        }

        val primaryOwner = normalized.duenoOrigenId ?: normalized.duenoDestinoId ?: existing.duenoOrigenId ?: existing.duenoDestinoId
        val secondaryOwner = listOfNotNull(
            normalized.duenoDestinoId,
            existing.duenoOrigenId,
            existing.duenoDestinoId
        ).firstOrNull { it != primaryOwner }

        logAudit(
            accion = "EDITADO",
            entidadTipo = "MOVIMIENTO",
            entidadId = existing.id,
            titulo = "Edición: ${normalized.descripcion.ifBlank { normalized.tipoMovimiento }}",
            resumenCambio = buildString {
                append("$beforeDesc → $afterDesc")
                if (preview.requiresDoubleConfirm && forceAllowNegative) {
                    append(" (Aceptado con saldo negativo)")
                }
            },
            valorAnterior = beforeDesc,
            valorNuevo = afterDesc,
            duenoPrincipalId = primaryOwner,
            duenoSecundarioId = secondaryOwner,
            cuentaId = normalized.cuentaOrigenId ?: normalized.cuentaDestinoId,
            destinoId = normalized.destinoOrigenId ?: normalized.destinoDestinoId,
            mesContable = normalized.mesContable,
            fechaDia = normalized.fechaOperacion,
            huboDobleConfirmacion = preview.requiresDoubleConfirm && forceAllowNegative
        )

        Result.success(Unit)
    }

    private fun describeMovimientoSummary(
        m: MovimientoEntity,
        cuentasMap: Map<Long, CuentaEntity>,
        duenosMap: Map<Long, DuenoEntity>,
        destinosMap: Map<Long, DestinoEntity>
    ): String {
        val cOrig = m.cuentaOrigenId?.let { cuentasMap[it] }
        val cDest = m.cuentaDestinoId?.let { cuentasMap[it] }
        val dOrig = m.duenoOrigenId?.let { duenosMap[it]?.nombre }
        val dDest = m.duenoDestinoId?.let { duenosMap[it]?.nombre }
        val pOrig = m.destinoOrigenId?.let { destinosMap[it]?.nombre }
        val pDest = m.destinoDestinoId?.let { destinosMap[it]?.nombre }
        val outMoneda = cOrig?.moneda ?: cDest?.moneda ?: "MXN"
        val inMoneda = cDest?.moneda ?: cOrig?.moneda ?: "MXN"
        val amtOut = m.montoSalida
        val amtIn = m.montoEntrada
        val amtLabel = when {
            amtOut != null && amtIn != null && abs(amtOut - amtIn) > 0.005 ->
                "${fmtMoney(amtOut, outMoneda)} → ${fmtMoney(amtIn, inMoneda)}"
            amtOut != null -> fmtMoney(amtOut, outMoneda)
            amtIn != null -> fmtMoney(amtIn, inMoneda)
            else -> "$0.00"
        }
        val route = listOfNotNull(
            listOfNotNull(dOrig, cOrig?.nombre, pOrig).takeIf { it.isNotEmpty() }?.joinToString("/"),
            listOfNotNull(dDest, cDest?.nombre, pDest).takeIf { it.isNotEmpty() }?.joinToString("/")
        ).distinct().joinToString(" → ")
        return buildString {
            append(amtLabel)
            if (route.isNotBlank()) append(" [$route]")
            append(" (${m.fechaOperacion})")
            if (m.descripcion.isNotBlank()) append(" • ${m.descripcion}")
        }
    }

    suspend fun previewCancelarMovimiento(movimientoId: Long): Result<MovementImpactPreview> =
        withContext(Dispatchers.IO) {
            val target = dao.getMovimientoById(movimientoId)
                ?: return@withContext Result.failure(Exception("El movimiento no existe o ya fue eliminado"))

            requirePeriodoAbierto(target.mesContable)?.let { reason ->
                return@withContext Result.success(MovementImpactPreview(isBlocked = true, blockReason = reason))
            }

            val operacionPadre = target.operacionPadreId
            val movimientosToCancel = if (!operacionPadre.isNullOrBlank()) {
                val linked = dao.getMovimientosByOperacionPadre(operacionPadre)
                if (linked.isNotEmpty()) linked else listOf(target)
            } else {
                listOf(target)
            }

            for (m in movimientosToCancel) {
                requirePeriodoAbierto(m.mesContable)?.let { reason ->
                    return@withContext Result.success(MovementImpactPreview(isBlocked = true, blockReason = reason))
                }
            }

            val cancelIds = movimientosToCancel.map { it.id }.toSet()
            val allMovs = dao.getAllMovimientos().first()
            val proposedMovs = allMovs.filter { it.id !in cancelIds }
            Result.success(
                simulateMovementChange(
                    oldMovs = allMovs,
                    proposedMovs = proposedMovs,
                    linkedMovementsCount = movimientosToCancel.size
                )
            )
        }

    suspend fun cancelarMovimiento(
        movimientoId: Long,
        forceAllowNegative: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val target = dao.getMovimientoById(movimientoId)
            ?: return@withContext Result.failure(Exception("El movimiento no existe o ya fue eliminado"))

        requirePeriodoAbierto(target.mesContable)?.let {
            return@withContext Result.failure(Exception(it))
        }

        // Si tiene operación padre (ej. ingreso dividido o gasto con préstamo de respaldo automático),
        // revertimos todos los movimientos asociados a esa misma operación atómica.
        val operacionPadre = target.operacionPadreId
        val movimientosToCancel = if (!operacionPadre.isNullOrBlank()) {
            val linked = dao.getMovimientosByOperacionPadre(operacionPadre)
            if (linked.isNotEmpty()) linked else listOf(target)
        } else {
            listOf(target)
        }

        for (m in movimientosToCancel) {
            requirePeriodoAbierto(m.mesContable)?.let {
                return@withContext Result.failure(Exception(it))
            }
        }

        val cancelIds = movimientosToCancel.map { it.id }.toSet()
        val allMovs = dao.getAllMovimientos().first()
        val preview = simulateMovementChange(
            oldMovs = allMovs,
            proposedMovs = allMovs.filter { it.id !in cancelIds },
            linkedMovementsCount = movimientosToCancel.size
        )
        if (preview.requiresDoubleConfirm && !forceAllowNegative) {
            return@withContext Result.failure(
                Exception("Cancelar este movimiento dejaría saldos negativos. Confírmalo con doble aceptación.")
            )
        }

        val cuentasMap = dao.getAllCuentasRaw().associateBy { it.id }
        val duenosMap = dao.getAllDuenosRaw().associateBy { it.id }
        val destinosMap = dao.getAllDestinosRaw().associateBy { it.id }
        val prevSummary = describeMovimientoSummary(target, cuentasMap, duenosMap, destinosMap)

        val movIds = movimientosToCancel.map { it.id }

        // Si alguno de los movimientos correspondía al pago de un gasto fijo (compromiso del mes),
        // restauramos el compromiso a PENDIENTE para que vuelva a figurar pendiente de pago.
        for (m in movimientosToCancel) {
            val comp = dao.getCompromisoByMovimientoId(m.id)
            if (comp != null) {
                dao.updateCompromisoMes(
                    comp.copy(estado = "PENDIENTE", movimientoId = null)
                )
            }
            if (m.arqueoId != null) {
                dao.deleteArqueoById(m.arqueoId)
            }
        }

        if (movIds.size == 1) {
            dao.deleteMovimiento(movIds.first())
        } else {
            dao.deleteMovimientosByIds(movIds)
        }

        val primaryOwner = target.duenoOrigenId ?: target.duenoDestinoId
        val secondaryOwner = movimientosToCancel
            .flatMap { listOfNotNull(it.duenoOrigenId, it.duenoDestinoId) }
            .firstOrNull { it != primaryOwner }

        logAudit(
            accion = "CANCELADO",
            entidadTipo = "MOVIMIENTO",
            entidadId = target.id,
            titulo = "Cancelación: ${target.descripcion.ifBlank { target.tipoMovimiento }}",
            resumenCambio = buildString {
                append("Movimiento revertido: $prevSummary")
                if (movIds.size > 1) append(" (${movIds.size} registros vinculados)")
            },
            valorAnterior = prevSummary,
            valorNuevo = "Cancelado / Revertido",
            duenoPrincipalId = primaryOwner,
            duenoSecundarioId = secondaryOwner,
            cuentaId = target.cuentaOrigenId ?: target.cuentaDestinoId,
            destinoId = target.destinoOrigenId ?: target.destinoDestinoId,
            mesContable = target.mesContable,
            fechaDia = target.fechaOperacion,
            huboDobleConfirmacion = preview.requiresDoubleConfirm && forceAllowNegative
        )

        Result.success(Unit)
    }

    suspend fun findEarliestOpenMonthBefore(targetMes: String): String? = withContext(Dispatchers.IO) {
        val monthRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
        val periodosList = dao.getPeriodos().first()
        val closedSet = periodosList.filter { it.estado == "CERRADO" }.map { it.mesContable }.toSet()
        val candidateMonths = buildSet {
            periodosList.forEach { if (it.mesContable.matches(monthRegex)) add(it.mesContable) }
            dao.getAllMovimientos().first().forEach { if (it.mesContable.matches(monthRegex)) add(it.mesContable) }
            dao.getAllCompromisos().first().forEach { if (it.mesContable.matches(monthRegex)) add(it.mesContable) }
        }
        candidateMonths
            .filter { it < targetMes && it !in closedSet }
            .minOrNull()
    }

    suspend fun cerrarMesContable(mesContable: String): Result<String> = withContext(Dispatchers.IO) {
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }

        val earliestOpenBefore = findEarliestOpenMonthBefore(mesContable)
        if (earliestOpenBefore != null) {
            return@withContext Result.failure(
                Exception("Primero debes cerrar $earliestOpenBefore (sigue abierto) antes de cerrar $mesContable.")
            )
        }

        val fechaCierre = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        dao.insertPeriodo(
            PeriodoContableEntity(
                usuarioId = 1,
                mesContable = mesContable,
                estado = "CERRADO",
                fechaCierre = fechaCierre
            )
        )

        // Clonar gastos fijos activos al siguiente mes de forma idempotente (sin mover saldos)
        val nextMes = getNextMonth(mesContable)
        generarCompromisosDelMes(nextMes)

        logAudit(
            accion = "CREADO",
            entidadTipo = "PERIODO",
            titulo = "Mes cerrado: $mesContable",
            resumenCambio = "Mes bloqueado contra cambios sin mover saldos; gastos fijos preparados para $nextMes",
            valorAnterior = "ABIERTO",
            valorNuevo = "CERRADO",
            mesContable = mesContable,
            fechaDia = fechaCierre.substring(0, 10)
        )

        Result.success("Mes $mesContable cerrado. Tus saldos siguen intactos y se preparó $nextMes.")
    }

    private fun getNextMonth(mesContable: String): String {
        val parts = mesContable.split("-")
        if (parts.size != 2) return mesContable
        val year = parts[0].toIntOrNull() ?: return mesContable
        val month = parts[1].toIntOrNull() ?: return mesContable
        return if (month == 12) "%04d-01".format(year + 1) else "%04d-%02d".format(year, month + 1)
    }

    private fun monthsBetweenMonths(startMes: String, targetMes: String): Int? {
        val sp = startMes.split("-")
        val tp = targetMes.split("-")
        if (sp.size != 2 || tp.size != 2) return null
        val sy = sp[0].toIntOrNull() ?: return null
        val sm = sp[1].toIntOrNull() ?: return null
        val ty = tp[0].toIntOrNull() ?: return null
        val tm = tp[1].toIntOrNull() ?: return null
        return (ty - sy) * 12 + (tm - sm)
    }

    fun shouldGenerateInMonth(gf: GastoFijoEntity, targetMes: String): Boolean {
        val freq = gf.frecuenciaMeses.coerceAtLeast(1)
        if (freq == 1 || gf.mesInicio.isBlank()) return true
        val diff = monthsBetweenMonths(gf.mesInicio, targetMes) ?: return true
        return diff >= 0 && (diff % freq == 0)
    }

    suspend fun generarCompromisosDelMes(mesContable: String) = withContext(Dispatchers.IO) {
        if (requirePeriodoAbierto(mesContable) != null) return@withContext
        ensurePeriodoAbierto(mesContable)
        val plantillas = dao.getGastosFijos().first().filter { it.activo }
        val existentes = dao.getCompromisosPorMes(mesContable).first()
        val existingIds = existentes.mapNotNull { it.gastoFijoId }.toSet()

        val nuevos = plantillas
            .filter { gf ->
                val alreadyById = gf.id in existingIds
                val alreadyBySignature = existentes.any { e ->
                    e.gastoFijoId == null &&
                        e.nombre.equals(gf.nombre, ignoreCase = true) &&
                        e.duenoId == gf.duenoId &&
                        e.cuentaId == gf.cuentaSugeridaId
                }
                !alreadyById && !alreadyBySignature && shouldGenerateInMonth(gf, mesContable)
            }
            .map { gf ->
                CompromisoMesEntity(
                    usuarioId = 1,
                    gastoFijoId = gf.id,
                    mesContable = mesContable,
                    nombre = gf.nombre,
                    montoEsperado = gf.montoEstimado,
                    diaVencimiento = gf.diaVencimiento,
                    fechaVencimiento = "%s-%02d".format(mesContable, gf.diaVencimiento.coerceIn(1, 28)),
                    cuentaId = gf.cuentaSugeridaId,
                    duenoId = gf.duenoId,
                    destinoId = gf.destinoId,
                    categoriaId = gf.categoriaId,
                    estado = "PENDIENTE"
                )
            }
        if (nuevos.isNotEmpty()) {
            dao.insertCompromisosMes(nuevos)
        }
    }

    private suspend fun getParticipatingOwnerIds(cuenta: CuentaEntity): Set<Long> {
        val allMovs = dao.getAllMovimientos().first()
        val saldos = calculateSaldos4D(allMovs).filter { it.cuentaId == cuenta.id }
        val prefsSnap = ownerAccountPrefs?.snapshot()
        return buildSet {
            cuenta.duenoPrincipalId?.let { add(it) }
            saldos.forEach { add(it.duenoId) }
            prefsSnap?.visibilityOverrides?.keys?.filter { it.first == cuenta.id }?.forEach { add(it.second) }
            prefsSnap?.enabledOverrides?.keys?.filter { it.first == cuenta.id }?.forEach { add(it.second) }
        }
    }

    suspend fun updateCuentaVisibility(cuentaId: Long, visible: Boolean, duenoId: Long? = null) = withContext(Dispatchers.IO) {
        updateCuentasVisibility(mapOf(cuentaId to visible), duenoId = duenoId)
    }

    suspend fun updateCuentaHabilitada(cuentaId: Long, habilitada: Boolean, duenoId: Long? = null) = withContext(Dispatchers.IO) {
        val cuenta = dao.getCuentaById(cuentaId) ?: return@withContext
        val owners = getParticipatingOwnerIds(cuenta)
        val targetOwnerId = duenoId?.takeIf { it > 0L }
        if (targetOwnerId != null && ownerAccountPrefs != null) {
            val snapshotBefore = ownerAccountPrefs.snapshot()
            val prevForOwner = snapshotBefore.isEnabled(cuenta, targetOwnerId)
            val updates = LinkedHashMap<Pair<Long, Long>, Boolean>()
            for (oId in owners) {
                if (oId != targetOwnerId && (cuentaId to oId) !in snapshotBefore.enabledOverrides) {
                    updates[cuentaId to oId] = cuenta.habilitada
                }
            }
            updates[cuentaId to targetOwnerId] = habilitada
            ownerAccountPrefs.setEnabledOverrides(updates)

            val effectiveAfter = ownerAccountPrefs.snapshot()
            val anyEnabled = (owners + targetOwnerId).any { effectiveAfter.isEnabled(cuenta, it) }
            if (cuenta.habilitada != anyEnabled) {
                dao.updateCuenta(cuenta.copy(habilitada = anyEnabled))
            }

            val duenoNombre = dao.getDuenoById(targetOwnerId)?.nombre
            val scopeSuffix = if (owners.size > 1 && duenoNombre != null) " ($duenoNombre)" else ""
            logAudit(
                accion = "EDITADO",
                entidadTipo = "CUENTA",
                entidadId = cuentaId,
                titulo = "Cuenta ${if (habilitada) "habilitada" else "desactivada"}$scopeSuffix: ${cuenta.nombre}",
                resumenCambio = "Disponibilidad$scopeSuffix: ${if (prevForOwner) "Activa" else "Desactivada"} → ${if (habilitada) "Activa" else "Desactivada"}",
                valorAnterior = if (prevForOwner) "Activa" else "Desactivada",
                valorNuevo = if (habilitada) "Activa" else "Desactivada",
                duenoPrincipalId = targetOwnerId,
                cuentaId = cuentaId
            )
        } else {
            if (ownerAccountPrefs != null && owners.isNotEmpty()) {
                ownerAccountPrefs.setEnabledOverrides(owners.associate { (cuentaId to it) to habilitada })
            }
            dao.updateCuenta(cuenta.copy(habilitada = habilitada))
            logAudit(
                accion = "EDITADO",
                entidadTipo = "CUENTA",
                entidadId = cuentaId,
                titulo = "Cuenta ${if (habilitada) "habilitada" else "desactivada"}: ${cuenta.nombre}",
                resumenCambio = "Disponibilidad: ${if (cuenta.habilitada) "Activa" else "Desactivada"} → ${if (habilitada) "Activa" else "Desactivada"}",
                valorAnterior = if (cuenta.habilitada) "Activa" else "Desactivada",
                valorNuevo = if (habilitada) "Activa" else "Desactivada",
                duenoPrincipalId = cuenta.duenoPrincipalId,
                cuentaId = cuentaId
            )
        }
    }

    suspend fun updateCuentasVisibility(visibilityMap: Map<Long, Boolean>, duenoId: Long? = null) = withContext(Dispatchers.IO) {
        val targetOwnerId = duenoId?.takeIf { it > 0L }
        if (targetOwnerId != null && ownerAccountPrefs != null) {
            val allMovs = dao.getAllMovimientos().first()
            val saldosByCuenta = calculateSaldos4D(allMovs).groupBy { it.cuentaId }
            val snapshotBefore = ownerAccountPrefs.snapshot()
            val updates = LinkedHashMap<Pair<Long, Long>, Boolean>()
            val cuentaUpdates = mutableListOf<CuentaEntity>()

            for ((cuentaId, visible) in visibilityMap) {
                val cuenta = dao.getCuentaById(cuentaId) ?: continue
                if (!isCuentaEnabledForOwner(cuenta, targetOwnerId, snapshotBefore)) continue
                val owners = buildSet {
                    cuenta.duenoPrincipalId?.let { add(it) }
                    saldosByCuenta[cuentaId]?.forEach { add(it.duenoId) }
                    snapshotBefore.visibilityOverrides.keys.filter { it.first == cuentaId }.forEach { add(it.second) }
                    snapshotBefore.enabledOverrides.keys.filter { it.first == cuentaId }.forEach { add(it.second) }
                }
                for (oId in owners) {
                    if (oId != targetOwnerId && (cuentaId to oId) !in snapshotBefore.visibilityOverrides) {
                        updates[cuentaId to oId] = cuenta.visibleEnDashboard
                    }
                }
                updates[cuentaId to targetOwnerId] = visible
                val mergedMap = snapshotBefore.visibilityOverrides + updates
                val anyVisible = (owners + targetOwnerId).any { mergedMap[cuentaId to it] ?: cuenta.visibleEnDashboard }
                if (cuenta.visibleEnDashboard != anyVisible) {
                    cuentaUpdates.add(cuenta.copy(visibleEnDashboard = anyVisible))
                }
            }
            ownerAccountPrefs.setVisibleOverrides(updates)
            for (c in cuentaUpdates) {
                dao.updateCuenta(c)
            }
        } else {
            for ((cuentaId, visible) in visibilityMap) {
                val cuenta = dao.getCuentaById(cuentaId) ?: continue
                if (!cuenta.habilitada) continue
                if (ownerAccountPrefs != null) {
                    val owners = getParticipatingOwnerIds(cuenta)
                    if (owners.isNotEmpty()) {
                        ownerAccountPrefs.setVisibleOverrides(owners.associate { (cuentaId to it) to visible })
                    }
                }
                if (cuenta.visibleEnDashboard != visible) {
                    dao.updateCuenta(cuenta.copy(visibleEnDashboard = visible))
                }
            }
        }
    }

    suspend fun saveSyncConfig(config: SyncConfigEntity) = withContext(Dispatchers.IO) {
        dao.insertSyncConfig(config)
    }

    suspend fun insertDueno(nombre: String, esFondoAhorro: Boolean, colorHex: String): Result<Long> = withContext(Dispatchers.IO) {
        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre del dueño no puede estar vacío"))
        }
        val existing = dao.getDuenosActivos().first()
        if (existing.any { it.nombre.equals(trimmed, ignoreCase = true) }) {
            return@withContext Result.failure(Exception("Ya existe un dueño llamado '$trimmed'"))
        }
        val newId = dao.insertDueno(
            DuenoEntity(usuarioId = 1, nombre = trimmed, esFondoAhorro = esFondoAhorro, colorHex = colorHex)
        )
        logAudit(
            accion = "CREADO",
            entidadTipo = "DUENO",
            entidadId = newId,
            titulo = "Dueño creado: $trimmed",
            resumenCambio = if (esFondoAhorro) "Alta como Bóveda de Ahorro (manual)" else "Alta de nuevo dueño",
            valorAnterior = null,
            valorNuevo = trimmed,
            duenoPrincipalId = newId
        )
        Result.success(newId)
    }

    suspend fun updateDueno(
        duenoId: Long,
        nombre: String,
        esFondoAhorro: Boolean,
        colorHex: String,
        mesContable: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre del dueño no puede estar vacío"))
        }
        val current = dao.getDuenoById(duenoId)
            ?: return@withContext Result.failure(Exception("Dueño no encontrado"))
        val existing = dao.getDuenosActivos().first()
        if (existing.any { it.id != duenoId && it.nombre.equals(trimmed, ignoreCase = true) }) {
            return@withContext Result.failure(Exception("Ya existe otro dueño llamado '$trimmed'"))
        }
        val oldNombre = current.nombre
        if (oldNombre != trimmed) {
            requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        }
        dao.updateDueno(
            current.copy(
                nombre = trimmed,
                esFondoAhorro = esFondoAhorro,
                colorHex = colorHex
            )
        )
        if (oldNombre != trimmed) {
            ensurePeriodoAbierto(mesContable)
            val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val ahora = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            dao.insertMovimiento(
                MovimientoEntity(
                    usuarioId = 1,
                    fechaOperacion = fecha,
                    creadoEn = ahora,
                    mesContable = mesContable,
                    tipoMovimiento = "CAMBIO_NOMBRE",
                    duenoOrigenId = duenoId,
                    duenoDestinoId = duenoId,
                    descripcion = "Cambio de nombre de dueño: '$oldNombre' → '$trimmed'"
                )
            )
        }
        logAudit(
            accion = "EDITADO",
            entidadTipo = "DUENO",
            entidadId = duenoId,
            titulo = "Dueño editado: $trimmed",
            resumenCambio = "Perfil de dueño: $oldNombre → $trimmed",
            valorAnterior = "$oldNombre (${if (current.esFondoAhorro) "Bóveda" else "Regular"})",
            valorNuevo = "$trimmed (${if (esFondoAhorro) "Bóveda" else "Regular"})",
            duenoPrincipalId = duenoId,
            mesContable = mesContable
        )
        Result.success(Unit)
    }

    suspend fun deleteDueno(duenoId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        val current = dao.getDuenoById(duenoId)
            ?: return@withContext Result.failure(Exception("Dueño no encontrado"))

        val allMovs = dao.getAllMovimientos().first()
        val allDuenos = dao.getDuenosActivos().first()
        val deudasActivas = calculateDeudasCruzadasDetalle(allMovs, allDuenos)
        if (deudasActivas.any { it.duenoDeudorId == duenoId || it.duenoAcreedorId == duenoId }) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: tiene deuda cruzada pendiente entre dueños.")
            )
        }

        val pendingCompromisos = dao.getAllCompromisos().first().count {
            it.duenoId == duenoId && it.estado == "PENDIENTE"
        }
        if (pendingCompromisos > 0) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: tiene $pendingCompromisos compromiso(s) pendiente(s) por pagar.")
            )
        }

        val saldos = calculateSaldos4D(allMovs).filter { it.duenoId == duenoId }
        val saldoTotal = round(saldos.sumOf { it.saldo } * 100.0) / 100.0
        if (kotlin.math.abs(saldoTotal) >= 0.01) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: aún tiene saldo disponible. Transfiere o retira los fondos primero.")
            )
        }

        val cuentasAsignadas = dao.getCuentasActivas().first().filter { it.duenoPrincipalId == duenoId }
        if (cuentasAsignadas.isNotEmpty()) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: aún tiene ${cuentasAsignadas.size} cuenta(s) asignada(s). Elimínalas o reasígnalas primero.")
            )
        }

        val gastosFijosActivos = dao.getGastosFijos().first().any { it.duenoId == duenoId && it.activo }
        if (gastosFijosActivos) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: tiene plantillas de gastos fijos activas.")
            )
        }

        // Limpiar presupuestos sin saldo ni pendientes del dueño
        val destinosDueno = dao.getDestinosPorDueno(duenoId).first()
        for (dest in destinosDueno) {
            val destMovCount = dao.countMovimientosForDestino(dest.id)
            dao.deleteGastosFijosByDestino(dest.id)
            dao.deleteNonPendingCompromisosByDestino(dest.id)
            if (destMovCount > 0) {
                dao.updateDestino(dest.copy(activo = false, nombre = "${dest.nombre} (archivado #${dest.id})"))
            } else {
                dao.deleteDestinoById(dest.id)
            }
        }

        dao.deleteGastosFijosByDueno(duenoId)
        dao.deleteNonPendingCompromisosByDueno(duenoId)

        val movCount = dao.countMovimientosForDueno(duenoId)
        if (movCount > 0) {
            dao.updateDueno(current.copy(activo = false, nombre = "${current.nombre} (eliminado #$duenoId)"))
        } else {
            dao.deleteDuenoById(duenoId)
        }
        logAudit(
            accion = "ELIMINADO",
            entidadTipo = "DUENO",
            entidadId = duenoId,
            titulo = "Dueño eliminado: ${current.nombre}",
            resumenCambio = "Baja de dueño sin saldo",
            valorAnterior = current.nombre,
            valorNuevo = "Eliminado",
            duenoPrincipalId = duenoId
        )
        Result.success(Unit)
    }

    suspend fun deleteDuenoWithOption(
        duenoId: Long,
        mode: DeleteResolutionMode,
        targetDuenoId: Long?,
        mesContable: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (mode == DeleteResolutionMode.ONLY_IF_EMPTY) {
            return@withContext deleteDueno(duenoId)
        }

        val current = dao.getDuenoById(duenoId)
            ?: return@withContext Result.failure(Exception("Dueño no encontrado"))

        val allMovs = dao.getAllMovimientos().first()
        val allDuenos = dao.getDuenosActivos().first()
        val deudasActivas = calculateDeudasCruzadasDetalle(allMovs, allDuenos)
        if (deudasActivas.any { it.duenoDeudorId == duenoId || it.duenoAcreedorId == duenoId }) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: este dueño tiene deudas activas entre dueños. Liquídalas o condónalas primero en Mover / Préstamo.")
            )
        }

        val saldosDueno = calculateSaldos4D(allMovs).filter { it.duenoId == duenoId && abs(it.saldo) > 0.0 }
        val cuentasAsignadas = dao.getCuentasActivas().first().filter { it.duenoPrincipalId == duenoId }
        val destinosDueno = dao.getDestinosPorDueno(duenoId).first()
        val plantillasDueno = dao.getGastosFijos().first().filter { it.duenoId == duenoId }
        val pendingCompromisos = dao.getAllCompromisos().first().filter {
            it.duenoId == duenoId && it.estado == "PENDIENTE"
        }

        if (saldosDueno.isNotEmpty() || pendingCompromisos.isNotEmpty() || plantillasDueno.isNotEmpty() || cuentasAsignadas.isNotEmpty()) {
            requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
            ensurePeriodoAbierto(mesContable)
        }

        val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        when (mode) {
            DeleteResolutionMode.TRANSFER -> {
                if (targetDuenoId == null || targetDuenoId == duenoId) {
                    return@withContext Result.failure(Exception("Selecciona otro dueño destino válido para el traspaso."))
                }
                val targetDueno = dao.getDuenoById(targetDuenoId)
                if (targetDueno == null || !targetDueno.activo) {
                    return@withContext Result.failure(Exception("El dueño destino no existe o no está activo."))
                }

                val targetDestinos = dao.getDestinosPorDueno(targetDuenoId).first().toMutableList()
                val sourceDestinosById = destinosDueno.associateBy { it.id }
                val mappedDestinoIds = mutableMapOf<Long, Long>()

                suspend fun resolveTargetDestinoId(srcDestId: Long): Long {
                    mappedDestinoIds[srcDestId]?.let { return it }
                    val srcDest = sourceDestinosById[srcDestId] ?: dao.getDestinoById(srcDestId)
                    val targetName = srcDest?.nombre ?: "General"
                    val existing = targetDestinos.find { it.nombre.equals(targetName, ignoreCase = true) }
                    val resolvedId = if (existing != null) {
                        existing.id
                    } else {
                        val created = DestinoEntity(
                            usuarioId = 1,
                            duenoId = targetDuenoId,
                            nombre = targetName,
                            icono = srcDest?.icono ?: "folder_open",
                            activo = true
                        )
                        val id = dao.insertDestino(created)
                        targetDestinos.add(created.copy(id = id))
                        id
                    }
                    mappedDestinoIds[srcDestId] = resolvedId
                    return resolvedId
                }

                // Garantizar traslado de presupuestos del dueño incluso si tienen $0
                for (dest in destinosDueno) {
                    resolveTargetDestinoId(dest.id)
                }

                // Traspasar saldos 4D conservando cuenta física y mesOrigen
                for (s in saldosDueno) {
                    val destDestino = resolveTargetDestinoId(s.destinoId)
                    val montoAbs = round(abs(s.saldo) * 100.0) / 100.0
                    if (montoAbs <= 0.0) continue
                    if (s.saldo > 0) {
                        dao.insertMovimiento(
                            MovimientoEntity(
                                usuarioId = 1,
                                fechaOperacion = fecha,
                                mesContable = mesContable,
                                tipoMovimiento = "MOVIMIENTO_INTERNO",
                                cuentaOrigenId = s.cuentaId,
                                duenoOrigenId = duenoId,
                                destinoOrigenId = s.destinoId,
                                mesOrigen = s.mesOrigen,
                                montoSalida = montoAbs,
                                cuentaDestinoId = s.cuentaId,
                                duenoDestinoId = targetDuenoId,
                                destinoDestinoId = destDestino,
                                mesDestino = s.mesOrigen,
                                montoEntrada = montoAbs,
                                pendienteReponer = false,
                                descripcion = "Traspaso de fondos por eliminación de dueño '${current.nombre}'"
                            )
                        )
                    } else {
                        dao.insertMovimiento(
                            MovimientoEntity(
                                usuarioId = 1,
                                fechaOperacion = fecha,
                                mesContable = mesContable,
                                tipoMovimiento = "MOVIMIENTO_INTERNO",
                                cuentaOrigenId = s.cuentaId,
                                duenoOrigenId = targetDuenoId,
                                destinoOrigenId = destDestino,
                                mesOrigen = s.mesOrigen,
                                montoSalida = montoAbs,
                                cuentaDestinoId = s.cuentaId,
                                duenoDestinoId = duenoId,
                                destinoDestinoId = s.destinoId,
                                mesDestino = s.mesOrigen,
                                montoEntrada = montoAbs,
                                pendienteReponer = false,
                                descripcion = "Ajuste de saldo negativo traspasado al eliminar '${current.nombre}'"
                            )
                        )
                    }
                }

                // Reasignar cuentas principales al dueño destino
                for (c in cuentasAsignadas) {
                    dao.updateCuenta(c.copy(duenoPrincipalId = targetDuenoId))
                }

                // Reasignar plantillas de gastos fijos
                for (gf in plantillasDueno) {
                    val newDestId = resolveTargetDestinoId(gf.destinoId)
                    dao.updateGastoFijo(gf.copy(duenoId = targetDuenoId, destinoId = newDestId))
                }

                // Reasignar compromisos pendientes del dueño
                for (comp in pendingCompromisos) {
                    val newDestId = resolveTargetDestinoId(comp.destinoId)
                    dao.updateCompromisoMes(comp.copy(duenoId = targetDuenoId, destinoId = newDestId))
                }
            }

            DeleteResolutionMode.WRITE_OFF -> {
                for (s in saldosDueno) {
                    val montoAbs = round(abs(s.saldo) * 100.0) / 100.0
                    if (montoAbs <= 0.0) continue
                    val mov = if (s.saldo > 0) {
                        MovimientoEntity(
                            usuarioId = 1,
                            fechaOperacion = fecha,
                            mesContable = mesContable,
                            tipoMovimiento = "AJUSTE",
                            cuentaOrigenId = s.cuentaId,
                            duenoOrigenId = duenoId,
                            destinoOrigenId = s.destinoId,
                            mesOrigen = s.mesOrigen,
                            montoSalida = montoAbs,
                            descripcion = "Baja definitiva al eliminar dueño '${current.nombre}'"
                        )
                    } else {
                        MovimientoEntity(
                            usuarioId = 1,
                            fechaOperacion = fecha,
                            mesContable = mesContable,
                            tipoMovimiento = "AJUSTE",
                            cuentaDestinoId = s.cuentaId,
                            duenoDestinoId = duenoId,
                            destinoDestinoId = s.destinoId,
                            mesDestino = s.mesOrigen,
                            montoEntrada = montoAbs,
                            descripcion = "Ajuste de cierre por eliminación de dueño '${current.nombre}'"
                        )
                    }
                    dao.insertMovimiento(mov)
                }

                dao.deleteGastosFijosByDueno(duenoId)
                dao.deletePendingCompromisosByDueno(duenoId)

                val allSaldosAfter = calculateSaldos4D(dao.getAllMovimientos().first())
                val otherPlantillas = dao.getGastosFijos().first().filter { it.duenoId != duenoId }
                val otherPending = dao.getAllCompromisos().first().filter { it.duenoId != duenoId && it.estado == "PENDIENTE" }

                for (c in cuentasAsignadas) {
                    val otherSaldosInAccount = allSaldosAfter.filter { it.cuentaId == c.id && it.duenoId != duenoId && abs(it.saldo) > 0.0 }
                    val newOwnerId = otherSaldosInAccount
                        .groupBy { it.duenoId }
                        .maxByOrNull { (_, rows) -> rows.sumOf { it.saldo } }
                        ?.key
                        ?: otherPlantillas.firstOrNull { it.cuentaSugeridaId == c.id }?.duenoId
                        ?: otherPending.firstOrNull { it.cuentaId == c.id }?.duenoId

                    if (newOwnerId != null) {
                        dao.updateCuenta(c.copy(duenoPrincipalId = newOwnerId))
                    } else {
                        dao.deleteGastosFijosByCuenta(c.id)
                        dao.deletePendingCompromisosByCuenta(c.id)
                        val cMovCount = dao.countMovimientosForCuenta(c.id)
                        if (cMovCount > 0) {
                            dao.updateCuenta(
                                c.copy(
                                    activa = false,
                                    visibleEnDashboard = false,
                                    nombre = "${c.nombre} (eliminada #${c.id})"
                                )
                            )
                        } else {
                            dao.deleteCuentaById(c.id)
                        }
                    }
                }
            }

            DeleteResolutionMode.ONLY_IF_EMPTY -> Unit
        }

        for (dest in destinosDueno) {
            dao.deleteGastosFijosByDestino(dest.id)
            dao.deletePendingCompromisosByDestino(dest.id)
            val destMovCount = dao.countMovimientosForDestino(dest.id)
            if (destMovCount > 0) {
                dao.updateDestino(dest.copy(activo = false, nombre = "${dest.nombre} (archivado #${dest.id})"))
            } else {
                dao.deleteDestinoById(dest.id)
            }
        }

        val movCount = dao.countMovimientosForDueno(duenoId)
        if (movCount > 0) {
            dao.updateDueno(current.copy(activo = false, nombre = "${current.nombre} (eliminado #$duenoId)"))
        } else {
            dao.deleteDuenoById(duenoId)
        }
        logAudit(
            accion = "ELIMINADO",
            entidadTipo = "DUENO",
            entidadId = duenoId,
            titulo = "Dueño eliminado: ${current.nombre}",
            resumenCambio = "Eliminación (${mode.name})" + (targetDuenoId?.let { " → Dueño #$it" } ?: ""),
            valorAnterior = current.nombre,
            valorNuevo = "Eliminado (${mode.name})",
            duenoPrincipalId = duenoId,
            duenoSecundarioId = targetDuenoId,
            mesContable = mesContable
        )
        Result.success(Unit)
    }

    suspend fun insertCuenta(
        nombre: String,
        tipo: String,
        moneda: String,
        saldoInicial: Double,
        duenoId: Long,
        mesContable: String,
        acreedorDuenoId: Long? = null,
        acreedorCuentaId: Long? = null,
        acreedorDestinoId: Long? = null
    ): Result<Long> = withContext(Dispatchers.IO) {
        if (saldoInicial.isNaN() || !saldoInicial.isFinite()) {
            return@withContext Result.failure(Exception("Ingresa un saldo inicial numérico válido."))
        }
        val roundedSaldo = round(saldoInicial * 100.0) / 100.0
        if (roundedSaldo > 0.0) {
            return@withContext insertCuentaCompartida(
                nombre = nombre,
                tipo = tipo,
                moneda = moneda,
                aportes = listOf(duenoId to roundedSaldo),
                duenoPrincipalId = duenoId,
                mesContable = mesContable
            )
        }

        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre de la cuenta no puede estar vacío"))
        }
        val existingCuentas = dao.getCuentasActivas().first()
        if (existingCuentas.any { it.nombre.equals(trimmed, ignoreCase = true) }) {
            return@withContext Result.failure(Exception("Ya existe una cuenta llamada '$trimmed'"))
        }
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }

        if (roundedSaldo < 0.0) {
            if (acreedorDuenoId == null || acreedorCuentaId == null || acreedorDestinoId == null) {
                return@withContext Result.failure(
                    Exception("Para saldo inicial negativo debes seleccionar dueño acreedor, cuenta y apartado al que se le debe.")
                )
            }
            val acreedorDueno = dao.getDuenoById(acreedorDuenoId)
                ?: return@withContext Result.failure(Exception("El dueño acreedor seleccionado no existe"))
            val acreedorCuenta = dao.getCuentaById(acreedorCuentaId)
                ?: return@withContext Result.failure(Exception("La cuenta acreedora seleccionada no existe"))
            requireCuentaHabilitada(acreedorCuentaId, "acreedora", acreedorDuenoId)?.let {
                return@withContext Result.failure(Exception(it))
            }
            val acreedorDestino = dao.getDestinoById(acreedorDestinoId)
                ?: return@withContext Result.failure(Exception("El apartado acreedor seleccionado no existe"))
            if (!acreedorDestino.activo || acreedorDestino.duenoId != acreedorDuenoId) {
                return@withContext Result.failure(Exception("El apartado acreedor no pertenece al dueño seleccionado"))
            }

            ensurePeriodoAbierto(mesContable)
            val cuentaId = dao.insertCuenta(
                CuentaEntity(
                    usuarioId = 1,
                    nombre = trimmed,
                    tipo = tipo,
                    moneda = moneda,
                    activa = true,
                    visibleEnDashboard = true,
                    duenoPrincipalId = duenoId
                )
            )
            val destinosDeudor = dao.getDestinosPorDueno(duenoId).first()
            val generalDeudorId = destinosDeudor.find { it.nombre.equals("General", ignoreCase = true) }?.id
                ?: dao.insertDestino(
                    DestinoEntity(usuarioId = 1, duenoId = duenoId, nombre = "General", icono = "account_balance_wallet")
                )

            val absSaldo = round(kotlin.math.abs(roundedSaldo) * 100.0) / 100.0
            val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val parentId = UUID.randomUUID().toString()

            val ajusteInicial = MovimientoEntity(
                usuarioId = 1,
                operacionPadreId = parentId,
                fechaOperacion = fecha,
                mesContable = mesContable,
                tipoMovimiento = "AJUSTE",
                cuentaOrigenId = cuentaId,
                duenoOrigenId = duenoId,
                destinoOrigenId = generalDeudorId,
                mesOrigen = mesContable,
                montoSalida = absSaldo,
                descripcion = "Saldo inicial negativo de apertura en '$trimmed'"
            )
            val deudaPrevia = MovimientoEntity(
                usuarioId = 1,
                operacionPadreId = parentId,
                fechaOperacion = fecha,
                mesContable = mesContable,
                tipoMovimiento = "PRESTAMO_FAMILIAR",
                duenoOrigenId = acreedorDueno.id,
                duenoDestinoId = duenoId,
                cuentaDestinoId = cuentaId,
                destinoDestinoId = null, // No suma positivo a la nueva cuenta ni descuenta al acreedor
                montoSalida = absSaldo,
                montoEntrada = absSaldo,
                pendienteReponer = true,
                descripcion = "Deuda inicial '$trimmed' → ${acreedorCuenta.nombre} / ${acreedorDestino.nombre}"
            )
            dao.insertMovimientos(listOf(ajusteInicial, deudaPrevia))
            logAudit(
                accion = "CREADO",
                entidadTipo = "CUENTA",
                entidadId = cuentaId,
                titulo = "Cuenta creada: $trimmed",
                resumenCambio = "Apertura con saldo negativo ${fmtMoney(roundedSaldo, moneda)} (deuda a ${acreedorDueno.nombre})",
                valorAnterior = null,
                valorNuevo = "$trimmed • ${fmtMoney(roundedSaldo, moneda)}",
                duenoPrincipalId = duenoId,
                duenoSecundarioId = acreedorDueno.id.takeIf { it != duenoId },
                cuentaId = cuentaId,
                mesContable = mesContable
            )
            return@withContext Result.success(cuentaId)
        }

        // Saldo inicial == 0.00
        ensurePeriodoAbierto(mesContable)
        val cuentaId = dao.insertCuenta(
            CuentaEntity(
                usuarioId = 1,
                nombre = trimmed,
                tipo = tipo,
                moneda = moneda,
                activa = true,
                visibleEnDashboard = true,
                duenoPrincipalId = duenoId
            )
        )
        val destinosDeudor = dao.getDestinosPorDueno(duenoId).first()
        if (destinosDeudor.none { it.nombre.equals("General", ignoreCase = true) }) {
            dao.insertDestino(
                DestinoEntity(usuarioId = 1, duenoId = duenoId, nombre = "General", icono = "account_balance_wallet")
            )
        }
        logAudit(
            accion = "CREADO",
            entidadTipo = "CUENTA",
            entidadId = cuentaId,
            titulo = "Cuenta creada: $trimmed",
            resumenCambio = "Apertura de cuenta ($moneda) con saldo $0.00",
            valorAnterior = null,
            valorNuevo = "$trimmed • ${fmtMoney(0.0, moneda)}",
            duenoPrincipalId = duenoId,
            cuentaId = cuentaId,
            mesContable = mesContable
        )
        Result.success(cuentaId)
    }

    suspend fun insertCuentaCompartida(
        nombre: String,
        tipo: String,
        moneda: String,
        aportes: List<Pair<Long, Double>>,
        duenoPrincipalId: Long?,
        mesContable: String
    ): Result<Long> = withContext(Dispatchers.IO) {
        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre de la cuenta no puede estar vacío"))
        }
        if (aportes.isEmpty()) {
            return@withContext Result.failure(Exception("Debes asignar al menos un dueño a la cuenta"))
        }
        if (aportes.any { it.second.isNaN() || !it.second.isFinite() }) {
            return@withContext Result.failure(Exception("Ingresa montos numéricos válidos"))
        }
        if (aportes.any { it.second < 0.0 }) {
            return@withContext Result.failure(Exception("En cuenta compartida los aportes deben ser >= $0.00 (para saldo negativo inicial usa cuenta individual)"))
        }
        val groupedAportes = linkedMapOf<Long, Double>()
        for ((dId, monto) in aportes) {
            groupedAportes[dId] = round(((groupedAportes[dId] ?: 0.0) + monto) * 100.0) / 100.0
        }
        val existingCuentas = dao.getCuentasActivas().first()
        if (existingCuentas.any { it.nombre.equals(trimmed, ignoreCase = true) }) {
            return@withContext Result.failure(Exception("Ya existe una cuenta llamada '$trimmed'"))
        }

        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        ensurePeriodoAbierto(mesContable)

        val principalId = duenoPrincipalId?.takeIf { groupedAportes.containsKey(it) } ?: groupedAportes.keys.first()
        val cuentaId = dao.insertCuenta(
            CuentaEntity(
                usuarioId = 1,
                nombre = trimmed,
                tipo = tipo,
                moneda = moneda,
                activa = true,
                visibleEnDashboard = true,
                duenoPrincipalId = principalId
            )
        )

        val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val positiveAportes = groupedAportes.filterValues { it > 0.0 }
        val parentId = if (positiveAportes.size > 1) UUID.randomUUID().toString() else null
        val desc = if (groupedAportes.size > 1) {
            "Saldo inicial compartido de apertura de cuenta"
        } else {
            "Saldo inicial de apertura de cuenta"
        }

        val movsToInsert = mutableListOf<MovimientoEntity>()
        for ((duenoId, monto) in groupedAportes) {
            val destinos = dao.getDestinosPorDueno(duenoId).first()
            val destinoId = destinos.find { it.nombre.equals("General", ignoreCase = true) }?.id
                ?: dao.insertDestino(
                    DestinoEntity(usuarioId = 1, duenoId = duenoId, nombre = "General", icono = "account_balance_wallet")
                )
            if (monto > 0.0) {
                movsToInsert.add(
                    MovimientoEntity(
                        usuarioId = 1,
                        operacionPadreId = parentId,
                        fechaOperacion = fecha,
                        mesContable = mesContable,
                        tipoMovimiento = "INGRESO",
                        cuentaDestinoId = cuentaId,
                        duenoDestinoId = duenoId,
                        destinoDestinoId = destinoId,
                        mesDestino = mesContable,
                        montoEntrada = monto,
                        descripcion = desc
                    )
                )
            }
        }
        if (movsToInsert.isNotEmpty()) {
            dao.insertMovimientos(movsToInsert)
        }
        val totalApertura = groupedAportes.values.sum()
        logAudit(
            accion = "CREADO",
            entidadTipo = "CUENTA",
            entidadId = cuentaId,
            titulo = "Cuenta creada: $trimmed",
            resumenCambio = if (groupedAportes.size > 1) {
                "Cuenta compartida ($tipo/$moneda) entre ${groupedAportes.size} dueños • ${fmtMoney(totalApertura, moneda)}"
            } else {
                "Apertura ($tipo/$moneda) con ${fmtMoney(totalApertura, moneda)}"
            },
            valorAnterior = null,
            valorNuevo = "$trimmed • ${fmtMoney(totalApertura, moneda)}",
            duenoPrincipalId = principalId,
            duenoSecundarioId = groupedAportes.keys.firstOrNull { it != principalId },
            cuentaId = cuentaId,
            mesContable = mesContable
        )
        Result.success(cuentaId)
    }

    suspend fun vincularDuenoACuenta(
        cuentaId: Long,
        duenoId: Long,
        monto: Double,
        mesContable: String,
        cuentaOrigenId: Long? = null,
        destinoOrigenId: Long? = null,
        categoriaId: Long? = null,
        descripcion: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val montoClean = round(monto * 100.0) / 100.0
        if (montoClean <= 0.0) {
            return@withContext Result.failure(Exception("El monto debe ser mayor a $0.00"))
        }
        val targetCuenta = dao.getCuentaById(cuentaId)
            ?: return@withContext Result.failure(Exception("Cuenta no encontrada"))
        if (!targetCuenta.activa) {
            return@withContext Result.failure(Exception("La cuenta seleccionada no está activa"))
        }
        val alreadyLinkedEnabled = isCuentaEnabledForOwner(targetCuenta, duenoId)
        if (!alreadyLinkedEnabled) {
            return@withContext Result.failure(Exception("La cuenta '${targetCuenta.nombre}' está desactivada para este dueño"))
        }
        val dueno = dao.getDuenoById(duenoId)
            ?: return@withContext Result.failure(Exception("Dueño no encontrado"))
        if (!dueno.activo) {
            return@withContext Result.failure(Exception("El dueño no está activo"))
        }

        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        ensurePeriodoAbierto(mesContable)

        val destinos = dao.getDestinosPorDueno(duenoId).first()
        val destinoGeneralId = destinos.find { it.nombre.equals("General", ignoreCase = true) }?.id
            ?: dao.insertDestino(
                DestinoEntity(usuarioId = 1, duenoId = duenoId, nombre = "General", icono = "account_balance_wallet")
            )
        val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        if (cuentaOrigenId == null) {
            val desc = descripcion.trim().ifBlank { "Aporte de ${dueno.nombre} al vincularse a ${targetCuenta.nombre}" }
            dao.insertMovimiento(
                MovimientoEntity(
                    usuarioId = 1,
                    fechaOperacion = fecha,
                    mesContable = mesContable,
                    tipoMovimiento = "INGRESO",
                    categoriaId = categoriaId,
                    cuentaDestinoId = cuentaId,
                    duenoDestinoId = duenoId,
                    destinoDestinoId = destinoGeneralId,
                    mesDestino = mesContable,
                    montoEntrada = montoClean,
                    descripcion = desc
                )
            )
            logAudit(
                accion = "EDITADO",
                entidadTipo = "CUENTA",
                entidadId = cuentaId,
                titulo = "Dueño vinculado: ${targetCuenta.nombre}",
                resumenCambio = "${dueno.nombre} ingresó ${fmtMoney(montoClean, targetCuenta.moneda)} al vincularse",
                valorAnterior = targetCuenta.nombre,
                valorNuevo = "+${dueno.nombre} (${fmtMoney(montoClean, targetCuenta.moneda)})",
                duenoPrincipalId = duenoId,
                duenoSecundarioId = targetCuenta.duenoPrincipalId?.takeIf { it != duenoId },
                cuentaId = cuentaId,
                destinoId = destinoGeneralId,
                mesContable = mesContable
            )
            if (ownerAccountPrefs != null) {
                ownerAccountPrefs.setEnabledForOwner(cuentaId, duenoId, true)
                ownerAccountPrefs.setVisibleForOwner(cuentaId, duenoId, true)
                if (!targetCuenta.visibleEnDashboard) {
                    dao.updateCuenta(targetCuenta.copy(visibleEnDashboard = true))
                }
            }
            return@withContext Result.success(Unit)
        }

        if (cuentaOrigenId == cuentaId) {
            return@withContext Result.failure(Exception("Selecciona una cuenta origen distinta a la actual"))
        }
        val origenCuenta = dao.getCuentaById(cuentaOrigenId)
            ?: return@withContext Result.failure(Exception("Cuenta origen no encontrada"))
        requireCuentaHabilitada(cuentaOrigenId, "origen", duenoId)?.let {
            return@withContext Result.failure(Exception(it))
        }

        val allMovs = dao.getAllMovimientos().first()
        val saldosOrigen = calculateSaldos4D(allMovs)
            .filter { it.cuentaId == cuentaOrigenId && it.duenoId == duenoId && it.saldo > 0.0 }
        val filteredByDest = if (destinoOrigenId != null) {
            saldosOrigen.filter { it.destinoId == destinoOrigenId }
        } else {
            saldosOrigen
        }
        val disponible = round(filteredByDest.sumOf { it.saldo } * 100.0) / 100.0
        if (montoClean > disponible + 0.009) {
            return@withContext Result.failure(
                Exception("Fondos insuficientes de ${dueno.nombre} en ${origenCuenta.nombre} (disponible: $disponible ${origenCuenta.moneda})")
            )
        }

        val config = dao.getSyncConfig().first()
        val paridad = (config?.paridadUsdMxn ?: 20.45).takeIf { it > 0.0 } ?: 20.45
        val rate = when {
            origenCuenta.moneda == "USD" && targetCuenta.moneda == "MXN" -> paridad
            origenCuenta.moneda == "MXN" && targetCuenta.moneda == "USD" -> 1.0 / paridad
            origenCuenta.moneda == "EUR" && targetCuenta.moneda == "MXN" -> paridad
            origenCuenta.moneda == "MXN" && targetCuenta.moneda == "EUR" -> 1.0 / paridad
            else -> 1.0
        }

        val generalIds = destinos.filter { it.nombre.equals("General", ignoreCase = true) }.map { it.id }.toSet()
        val ordenados = filteredByDest.sortedWith(
            compareByDescending<Saldo4D> { it.destinoId in generalIds }.thenByDescending { it.saldo }
        )

        val desc = descripcion.trim().ifBlank { "Traspaso de ${dueno.nombre} para vincularse a ${targetCuenta.nombre}" }
        val parentId = if (ordenados.size > 1) UUID.randomUUID().toString() else null
        var restante = montoClean
        val movs = mutableListOf<MovimientoEntity>()
        for (origen in ordenados) {
            if (restante <= 0.0) break
            val tomar = round(minOf(restante, origen.saldo) * 100.0) / 100.0
            if (tomar <= 0.0) continue
            val entrada = round((tomar * rate) * 100.0) / 100.0
            movs.add(
                MovimientoEntity(
                    usuarioId = 1,
                    operacionPadreId = parentId,
                    fechaOperacion = fecha,
                    mesContable = mesContable,
                    tipoMovimiento = "MOVIMIENTO_INTERNO",
                    cuentaOrigenId = cuentaOrigenId,
                    duenoOrigenId = duenoId,
                    destinoOrigenId = origen.destinoId,
                    mesOrigen = origen.mesOrigen,
                    montoSalida = tomar,
                    cuentaDestinoId = cuentaId,
                    duenoDestinoId = duenoId,
                    destinoDestinoId = destinoGeneralId,
                    mesDestino = mesContable,
                    montoEntrada = entrada,
                    tipoCambio = rate,
                    descripcion = desc
                )
            )
            restante = round((restante - tomar) * 100.0) / 100.0
        }
        dao.insertMovimientos(movs)
        logAudit(
            accion = "EDITADO",
            entidadTipo = "CUENTA",
            entidadId = cuentaId,
            titulo = "Dueño vinculado: ${targetCuenta.nombre}",
            resumenCambio = "${dueno.nombre} traspasó ${fmtMoney(montoClean, origenCuenta.moneda)} desde ${origenCuenta.nombre}",
            valorAnterior = origenCuenta.nombre,
            valorNuevo = "${targetCuenta.nombre} (+${dueno.nombre})",
            duenoPrincipalId = duenoId,
            duenoSecundarioId = targetCuenta.duenoPrincipalId?.takeIf { it != duenoId },
            cuentaId = cuentaId,
            destinoId = destinoGeneralId,
            mesContable = mesContable
        )
        if (ownerAccountPrefs != null) {
            ownerAccountPrefs.setEnabledForOwner(cuentaId, duenoId, true)
            ownerAccountPrefs.setVisibleForOwner(cuentaId, duenoId, true)
            if (!targetCuenta.visibleEnDashboard) {
                dao.updateCuenta(targetCuenta.copy(visibleEnDashboard = true))
            }
        }
        Result.success(Unit)
    }

    suspend fun updateCuenta(
        cuentaId: Long,
        nombre: String,
        tipo: String,
        moneda: String,
        duenoPrincipalId: Long,
        mesContable: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre de la cuenta no puede estar vacío"))
        }
        val current = dao.getCuentaById(cuentaId)
            ?: return@withContext Result.failure(Exception("Cuenta no encontrada"))
        val existing = dao.getCuentasActivas().first()
        if (existing.any { it.id != cuentaId && it.nombre.equals(trimmed, ignoreCase = true) }) {
            return@withContext Result.failure(Exception("Ya existe otra cuenta llamada '$trimmed'"))
        }
        val oldNombre = current.nombre
        if (oldNombre != trimmed) {
            requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        }
        dao.updateCuenta(
            current.copy(
                nombre = trimmed,
                tipo = tipo,
                moneda = moneda,
                duenoPrincipalId = duenoPrincipalId
            )
        )
        if (oldNombre != trimmed) {
            ensurePeriodoAbierto(mesContable)
            val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val ahora = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            dao.insertMovimiento(
                MovimientoEntity(
                    usuarioId = 1,
                    fechaOperacion = fecha,
                    creadoEn = ahora,
                    mesContable = mesContable,
                    tipoMovimiento = "CAMBIO_NOMBRE",
                    cuentaOrigenId = cuentaId,
                    cuentaDestinoId = cuentaId,
                    duenoOrigenId = duenoPrincipalId,
                    duenoDestinoId = duenoPrincipalId,
                    descripcion = "Cambio de nombre de cuenta: '$oldNombre' → '$trimmed'"
                )
            )
        }
        logAudit(
            accion = "EDITADO",
            entidadTipo = "CUENTA",
            entidadId = cuentaId,
            titulo = "Cuenta editada: $trimmed",
            resumenCambio = "$oldNombre (${current.tipo}/${current.moneda}) → $trimmed ($tipo/$moneda)",
            valorAnterior = "$oldNombre • ${current.tipo} • ${current.moneda}",
            valorNuevo = "$trimmed • $tipo • $moneda",
            duenoPrincipalId = duenoPrincipalId,
            duenoSecundarioId = current.duenoPrincipalId?.takeIf { it != duenoPrincipalId },
            cuentaId = cuentaId,
            mesContable = mesContable
        )
        Result.success(Unit)
    }

    suspend fun deleteCuenta(cuentaId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        val current = dao.getCuentaById(cuentaId)
            ?: return@withContext Result.failure(Exception("Cuenta no encontrada"))

        val pendingCompromisos = dao.getAllCompromisos().first().count {
            it.cuentaId == cuentaId && it.estado == "PENDIENTE"
        }
        if (pendingCompromisos > 0) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: tiene $pendingCompromisos compromiso(s) pendiente(s) en esta cuenta.")
            )
        }

        val gastosFijosActivos = dao.getGastosFijos().first().any { it.cuentaSugeridaId == cuentaId && it.activo }
        if (gastosFijosActivos) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: tiene plantillas de gastos fijos activas asociadas.")
            )
        }

        val allMovs = dao.getAllMovimientos().first()
        val saldoCuenta = round(
            calculateSaldos4D(allMovs).filter { it.cuentaId == cuentaId }.sumOf { it.saldo } * 100.0
        ) / 100.0
        if (kotlin.math.abs(saldoCuenta) >= 0.01) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: la cuenta aún tiene fondos. Transfiere o gasta su saldo antes de eliminarla.")
            )
        }

        dao.deleteGastosFijosByCuenta(cuentaId)
        dao.deleteNonPendingCompromisosByCuenta(cuentaId)

        val movCount = dao.countMovimientosForCuenta(cuentaId)
        if (movCount > 0) {
            dao.updateCuenta(
                current.copy(
                    activa = false,
                    visibleEnDashboard = false,
                    nombre = "${current.nombre} (eliminada #$cuentaId)"
                )
            )
        } else {
            dao.deleteCuentaById(cuentaId)
        }
        ownerAccountPrefs?.clearAccount(cuentaId)
        logAudit(
            accion = "ELIMINADO",
            entidadTipo = "CUENTA",
            entidadId = cuentaId,
            titulo = "Cuenta eliminada: ${current.nombre}",
            resumenCambio = "Baja de cuenta sin saldo (${current.moneda})",
            valorAnterior = current.nombre,
            valorNuevo = "Eliminada",
            duenoPrincipalId = current.duenoPrincipalId,
            cuentaId = cuentaId
        )
        Result.success(Unit)
    }

    suspend fun deleteCuentaWithOption(
        cuentaId: Long,
        mode: DeleteResolutionMode,
        targetCuentaId: Long?,
        mesContable: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (mode == DeleteResolutionMode.ONLY_IF_EMPTY) {
            return@withContext deleteCuenta(cuentaId)
        }

        val current = dao.getCuentaById(cuentaId)
            ?: return@withContext Result.failure(Exception("Cuenta no encontrada"))

        val allMovs = dao.getAllMovimientos().first()
        val saldosCuenta = calculateSaldos4D(allMovs).filter { it.cuentaId == cuentaId && abs(it.saldo) > 0.0 }
        val pendingCompromisos = dao.getAllCompromisos().first().filter { it.cuentaId == cuentaId && it.estado == "PENDIENTE" }
        val plantillas = dao.getGastosFijos().first().filter { it.cuentaSugeridaId == cuentaId }

        if (saldosCuenta.isNotEmpty() || pendingCompromisos.isNotEmpty() || plantillas.isNotEmpty()) {
            requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
            ensurePeriodoAbierto(mesContable)
        }

        val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        when (mode) {
            DeleteResolutionMode.TRANSFER -> {
                if (targetCuentaId == null || targetCuentaId == cuentaId) {
                    return@withContext Result.failure(Exception("Selecciona otra cuenta destino válida para transferir los fondos."))
                }
                val targetCuenta = dao.getCuentaById(targetCuentaId)
                if (targetCuenta == null || !targetCuenta.activa || !targetCuenta.habilitada) {
                    return@withContext Result.failure(Exception("La cuenta destino no existe o está desactivada."))
                }
                val ownersInTransfer = saldosCuenta.map { it.duenoId }.distinct()
                for (oId in ownersInTransfer) {
                    requireCuentaHabilitada(targetCuentaId, "destino", oId)?.let {
                        return@withContext Result.failure(Exception(it))
                    }
                }

                val config = dao.getSyncConfig().first()
                val paridad = (config?.paridadUsdMxn ?: 20.45).takeIf { it > 0.0 } ?: 20.45
                val rate = when {
                    current.moneda == "USD" && targetCuenta.moneda == "MXN" -> paridad
                    current.moneda == "MXN" && targetCuenta.moneda == "USD" -> 1.0 / paridad
                    current.moneda == "EUR" && targetCuenta.moneda == "MXN" -> paridad
                    current.moneda == "MXN" && targetCuenta.moneda == "EUR" -> 1.0 / paridad
                    else -> 1.0
                }

                for (s in saldosCuenta) {
                    val montoOut = round(abs(s.saldo) * 100.0) / 100.0
                    val montoIn = round((montoOut * rate) * 100.0) / 100.0
                    if (montoOut <= 0.0) continue
                    if (s.saldo > 0) {
                        dao.insertMovimiento(
                            MovimientoEntity(
                                usuarioId = 1,
                                fechaOperacion = fecha,
                                mesContable = mesContable,
                                tipoMovimiento = "MOVIMIENTO_INTERNO",
                                cuentaOrigenId = cuentaId,
                                duenoOrigenId = s.duenoId,
                                destinoOrigenId = s.destinoId,
                                mesOrigen = s.mesOrigen,
                                montoSalida = montoOut,
                                cuentaDestinoId = targetCuentaId,
                                duenoDestinoId = s.duenoId,
                                destinoDestinoId = s.destinoId,
                                mesDestino = s.mesOrigen,
                                montoEntrada = montoIn,
                                tipoCambio = rate,
                                pendienteReponer = false,
                                descripcion = "Traspaso por eliminación de cuenta '${current.nombre}'"
                            )
                        )
                    } else {
                        dao.insertMovimiento(
                            MovimientoEntity(
                                usuarioId = 1,
                                fechaOperacion = fecha,
                                mesContable = mesContable,
                                tipoMovimiento = "MOVIMIENTO_INTERNO",
                                cuentaOrigenId = targetCuentaId,
                                duenoOrigenId = s.duenoId,
                                destinoOrigenId = s.destinoId,
                                mesOrigen = s.mesOrigen,
                                montoSalida = montoIn,
                                cuentaDestinoId = cuentaId,
                                duenoDestinoId = s.duenoId,
                                destinoDestinoId = s.destinoId,
                                mesDestino = s.mesOrigen,
                                montoEntrada = montoOut,
                                tipoCambio = rate,
                                pendienteReponer = false,
                                descripcion = "Ajuste de cierre por eliminación de cuenta '${current.nombre}'"
                            )
                        )
                    }
                }

                for (gf in plantillas) {
                    dao.updateGastoFijo(gf.copy(cuentaSugeridaId = targetCuentaId))
                }
                for (comp in pendingCompromisos) {
                    dao.updateCompromisoMes(comp.copy(cuentaId = targetCuentaId))
                }
            }

            DeleteResolutionMode.WRITE_OFF -> {
                for (s in saldosCuenta) {
                    val montoAbs = round(abs(s.saldo) * 100.0) / 100.0
                    if (montoAbs <= 0.0) continue
                    val mov = if (s.saldo > 0) {
                        MovimientoEntity(
                            usuarioId = 1,
                            fechaOperacion = fecha,
                            mesContable = mesContable,
                            tipoMovimiento = "AJUSTE",
                            cuentaOrigenId = cuentaId,
                            duenoOrigenId = s.duenoId,
                            destinoOrigenId = s.destinoId,
                            mesOrigen = s.mesOrigen,
                            montoSalida = montoAbs,
                            descripcion = "Baja definitiva de fondos al eliminar cuenta '${current.nombre}'"
                        )
                    } else {
                        MovimientoEntity(
                            usuarioId = 1,
                            fechaOperacion = fecha,
                            mesContable = mesContable,
                            tipoMovimiento = "AJUSTE",
                            cuentaDestinoId = cuentaId,
                            duenoDestinoId = s.duenoId,
                            destinoDestinoId = s.destinoId,
                            mesDestino = s.mesOrigen,
                            montoEntrada = montoAbs,
                            descripcion = "Ajuste de cierre al eliminar cuenta '${current.nombre}'"
                        )
                    }
                    dao.insertMovimiento(mov)
                }

                dao.deleteGastosFijosByCuenta(cuentaId)
                dao.deletePendingCompromisosByCuenta(cuentaId)
            }

            DeleteResolutionMode.ONLY_IF_EMPTY -> Unit
        }

        val movCount = dao.countMovimientosForCuenta(cuentaId)
        if (movCount > 0) {
            dao.updateCuenta(
                current.copy(
                    activa = false,
                    visibleEnDashboard = false,
                    nombre = "${current.nombre} (eliminada #$cuentaId)"
                )
            )
        } else {
            dao.deleteCuentaById(cuentaId)
        }
        logAudit(
            accion = "ELIMINADO",
            entidadTipo = "CUENTA",
            entidadId = cuentaId,
            titulo = "Cuenta eliminada: ${current.nombre}",
            resumenCambio = "Eliminación (${mode.name})" + (targetCuentaId?.let { " → Cuenta #$it" } ?: ""),
            valorAnterior = current.nombre,
            valorNuevo = "Eliminada (${mode.name})",
            duenoPrincipalId = current.duenoPrincipalId,
            cuentaId = cuentaId,
            mesContable = mesContable
        )
        Result.success(Unit)
    }

    suspend fun insertDestino(
        duenoId: Long,
        nombre: String,
        icono: String,
        cuentaOrigenId: Long?,
        montoApartar: Double,
        mesContable: String
    ): Result<Long> {
        if (cuentaOrigenId == null || montoApartar <= 0.0) {
            return Result.failure(Exception("Debes seleccionar una cuenta con fondos y un monto mayor a $0.00"))
        }
        return insertDestinoMultifuente(
            duenoId = duenoId,
            nombre = nombre,
            icono = icono,
            asignacionesPorCuenta = listOf(cuentaOrigenId to montoApartar),
            mesContable = mesContable,
            montoTotalEsperadoBase = null
        )
    }

    suspend fun insertDestinoMultifuente(
        duenoId: Long,
        nombre: String,
        icono: String,
        asignacionesPorCuenta: List<Pair<Long, Double>>,
        mesContable: String,
        montoTotalEsperadoBase: Double? = null
    ): Result<Long> = withContext(Dispatchers.IO) {
        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre del apartado no puede estar vacío"))
        }
        if (asignacionesPorCuenta.isEmpty()) {
            return@withContext Result.failure(Exception("Debes seleccionar al menos una cuenta con fondos para el apartado."))
        }
        val existingDestinos = dao.getDestinosPorDueno(duenoId).first()
        if (existingDestinos.any { it.nombre.equals(trimmed, ignoreCase = true) }) {
            return@withContext Result.failure(Exception("Este dueño ya tiene un apartado llamado '$trimmed'"))
        }

        val consolidated = linkedMapOf<Long, Double>()
        for ((cuentaId, rawMonto) in asignacionesPorCuenta) {
            if (rawMonto.isNaN() || !rawMonto.isFinite() || rawMonto <= 0.0) {
                return@withContext Result.failure(Exception("Cada cuenta seleccionada debe aportar un monto mayor a $0.00."))
            }
            val rounded = round(rawMonto * 100.0) / 100.0
            consolidated[cuentaId] = round(((consolidated[cuentaId] ?: 0.0) + rounded) * 100.0) / 100.0
        }

        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }

        val config = dao.getSyncConfig().first()
        val baseCurrency = config?.divisaBase ?: "MXN"
        val paridadUsdMxn = (config?.paridadUsdMxn ?: 20.45).takeIf { it > 0.0 } ?: 20.45

        val allMovs = dao.getAllMovimientos().first()
        val allSaldos4D = calculateSaldos4D(allMovs)

        val cuentaData = mutableMapOf<Long, Pair<CuentaEntity, List<Saldo4D>>>()
        var sumaAsignadaBase = 0.0
        var hasForeignCurrency = false

        for ((cuentaId, montoCuenta) in consolidated) {
            requireCuentaHabilitada(cuentaId, "origen", duenoId)?.let { return@withContext Result.failure(Exception(it)) }
            val cuenta = dao.getCuentaById(cuentaId)
                ?: return@withContext Result.failure(Exception("Cuenta origen no encontrada"))

            val saldoFisicoCuenta = round(allSaldos4D.filter { it.cuentaId == cuentaId }.sumOf { it.saldo } * 100.0) / 100.0
            val saldoNetoDuenoEnCuenta = round(
                allSaldos4D.filter { it.cuentaId == cuentaId && it.duenoId == duenoId }.sumOf { it.saldo } * 100.0
            ) / 100.0
            if (saldoFisicoCuenta <= 0.0 || saldoNetoDuenoEnCuenta <= 0.0) {
                return@withContext Result.failure(
                    Exception("La cuenta '${cuenta.nombre}' debe tener saldo disponible mayor a $0.00 para crear un apartado.")
                )
            }
            val saldosCuentaDueno = allSaldos4D
                .filter { it.cuentaId == cuentaId && it.duenoId == duenoId && it.saldo > 0.0 }
            val totalDisponible = minOf(
                saldoNetoDuenoEnCuenta,
                round(saldosCuentaDueno.sumOf { it.saldo } * 100.0) / 100.0
            )
            if (montoCuenta > totalDisponible + 0.009) {
                return@withContext Result.failure(
                    Exception("Fondos insuficientes de este dueño en '${cuenta.nombre}' (disponible: $totalDisponible ${cuenta.moneda})")
                )
            }
            if (cuenta.moneda != baseCurrency) hasForeignCurrency = true
            sumaAsignadaBase += convertToBase(montoCuenta, cuenta.moneda, baseCurrency, paridadUsdMxn)
            cuentaData[cuentaId] = cuenta to saldosCuentaDueno
        }

        if (montoTotalEsperadoBase != null) {
            if (montoTotalEsperadoBase.isNaN() || !montoTotalEsperadoBase.isFinite() || montoTotalEsperadoBase <= 0.0) {
                return@withContext Result.failure(Exception("El total del apartado debe ser mayor a $0.00"))
            }
            val tolerance = if (hasForeignCurrency) {
                maxOf(0.02, round((paridadUsdMxn * 0.0055) * 100.0) / 100.0)
            } else {
                0.01
            }
            if (abs(sumaAsignadaBase - montoTotalEsperadoBase) > tolerance) {
                val sumaRounded = round(sumaAsignadaBase * 100.0) / 100.0
                val espRounded = round(montoTotalEsperadoBase * 100.0) / 100.0
                return@withContext Result.failure(
                    Exception("La suma de asignaciones ($sumaRounded $baseCurrency) no coincide con el total del apartado ($espRounded $baseCurrency).")
                )
            }
        }

        ensurePeriodoAbierto(mesContable)
        val destId = dao.insertDestino(
            DestinoEntity(usuarioId = 1, duenoId = duenoId, nombre = trimmed, icono = icono, activo = true)
        )

        val generalIds = existingDestinos.filter { it.nombre.equals("General", ignoreCase = true) }.map { it.id }.toSet()
        val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val opPadreId = if (consolidated.size > 1) "APT-${UUID.randomUUID()}" else null

        for ((cuentaId, montoCuenta) in consolidated) {
            val (cuenta, saldosCuentaDueno) = cuentaData.getValue(cuentaId)
            val ordenados = saldosCuentaDueno.sortedWith(
                compareByDescending<Saldo4D> { it.destinoId in generalIds }.thenByDescending { it.saldo }
            )
            var restante = round(montoCuenta * 100.0) / 100.0
            for (origen in ordenados) {
                if (restante <= 0.0) break
                if (origen.destinoId == destId) continue
                val tomar = round(minOf(restante, origen.saldo) * 100.0) / 100.0
                if (tomar > 0.0) {
                    reasignarPresupuesto(
                        fecha = fecha,
                        mesContable = mesContable,
                        cuentaId = cuentaId,
                        duenoId = duenoId,
                        destinoOrigenId = origen.destinoId,
                        destinoDestinoId = destId,
                        monto = tomar,
                        descripcion = "Asignación inicial al apartado $trimmed (${cuenta.nombre})",
                        operacionPadreId = opPadreId,
                        skipAudit = true
                    )
                    restante = round((restante - tomar) * 100.0) / 100.0
                }
            }
        }
        val fuentesDesc = consolidated.entries.joinToString(", ") { (cId, amt) ->
            val c = cuentaData[cId]?.first
            "${c?.nombre ?: "Cuenta"}: ${fmtMoney(amt, c?.moneda ?: baseCurrency)}"
        }
        logAudit(
            accion = "CREADO",
            entidadTipo = "APARTADO",
            entidadId = destId,
            titulo = "Apartado creado: $trimmed",
            resumenCambio = "Fondeado con ${fmtMoney(sumaAsignadaBase, baseCurrency)} ($fuentesDesc)",
            valorAnterior = null,
            valorNuevo = "$trimmed • ${fmtMoney(sumaAsignadaBase, baseCurrency)}",
            duenoPrincipalId = duenoId,
            destinoId = destId,
            mesContable = mesContable
        )
        Result.success(destId)
    }

    suspend fun updateDestino(
        destinoId: Long,
        nombre: String,
        icono: String,
        mesContable: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre del apartado no puede estar vacío"))
        }
        val current = dao.getDestinoById(destinoId)
            ?: return@withContext Result.failure(Exception("Apartado no encontrado"))
        val existing = dao.getDestinosPorDueno(current.duenoId).first()
        if (existing.any { it.id != destinoId && it.nombre.equals(trimmed, ignoreCase = true) }) {
            return@withContext Result.failure(Exception("Ya existe otro apartado llamado '$trimmed'"))
        }
        val oldNombre = current.nombre
        if (oldNombre != trimmed) {
            requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        }
        dao.updateDestino(current.copy(nombre = trimmed, icono = icono))
        if (oldNombre != trimmed) {
            ensurePeriodoAbierto(mesContable)
            val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val ahora = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
            dao.insertMovimiento(
                MovimientoEntity(
                    usuarioId = 1,
                    fechaOperacion = fecha,
                    creadoEn = ahora,
                    mesContable = mesContable,
                    tipoMovimiento = "CAMBIO_NOMBRE",
                    duenoOrigenId = current.duenoId,
                    duenoDestinoId = current.duenoId,
                    destinoOrigenId = destinoId,
                    destinoDestinoId = destinoId,
                    descripcion = "Cambio de nombre de apartado: '$oldNombre' → '$trimmed'"
                )
            )
        }
        logAudit(
            accion = "EDITADO",
            entidadTipo = "APARTADO",
            entidadId = destinoId,
            titulo = "Apartado editado: $trimmed",
            resumenCambio = "$oldNombre (${current.icono}) → $trimmed ($icono)",
            valorAnterior = "$oldNombre • ${current.icono}",
            valorNuevo = "$trimmed • $icono",
            duenoPrincipalId = current.duenoId,
            destinoId = destinoId,
            mesContable = mesContable
        )
        Result.success(Unit)
    }

    suspend fun deleteDestino(destinoId: Long): Result<Unit> = withContext(Dispatchers.IO) {
        val current = dao.getDestinoById(destinoId)
            ?: return@withContext Result.failure(Exception("Apartado no encontrado"))

        val pendingCompromisos = dao.getAllCompromisos().first().count {
            it.destinoId == destinoId && it.estado == "PENDIENTE"
        }
        if (pendingCompromisos > 0) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: tiene $pendingCompromisos compromiso(s) pendiente(s) asignados.")
            )
        }

        val gastosFijosActivos = dao.getGastosFijos().first().any { it.destinoId == destinoId && it.activo }
        if (gastosFijosActivos) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: tiene plantillas de gastos fijos activas asociadas.")
            )
        }

        val allMovs = dao.getAllMovimientos().first()
        val saldo = round(
            calculateSaldos4D(allMovs).filter { it.destinoId == destinoId }.sumOf { it.saldo } * 100.0
        ) / 100.0
        if (kotlin.math.abs(saldo) >= 0.01) {
            return@withContext Result.failure(
                Exception("No se puede eliminar: aún tiene fondos disponibles. Reasigna su saldo antes de eliminarlo.")
            )
        }

        dao.deleteGastosFijosByDestino(destinoId)
        dao.deleteNonPendingCompromisosByDestino(destinoId)

        val movCount = dao.countMovimientosForDestino(destinoId)
        if (movCount > 0) {
            dao.updateDestino(current.copy(activo = false, nombre = "${current.nombre} (eliminado #$destinoId)"))
        } else {
            dao.deleteDestinoById(destinoId)
        }
        logAudit(
            accion = "ELIMINADO",
            entidadTipo = "APARTADO",
            entidadId = destinoId,
            titulo = "Apartado eliminado: ${current.nombre}",
            resumenCambio = "Baja de apartado sin saldo",
            valorAnterior = current.nombre,
            valorNuevo = "Eliminado",
            duenoPrincipalId = current.duenoId,
            destinoId = destinoId
        )
        Result.success(Unit)
    }

    suspend fun deleteDestinoWithOption(
        destinoId: Long,
        mode: DeleteResolutionMode,
        targetDestinoId: Long?,
        mesContable: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (mode == DeleteResolutionMode.ONLY_IF_EMPTY) {
            return@withContext deleteDestino(destinoId)
        }

        val current = dao.getDestinoById(destinoId)
            ?: return@withContext Result.failure(Exception("Apartado no encontrado"))

        val allMovs = dao.getAllMovimientos().first()
        val saldosDestino = calculateSaldos4D(allMovs).filter { it.destinoId == destinoId && abs(it.saldo) > 0.0 }
        val pendingCompromisos = dao.getAllCompromisos().first().filter { it.destinoId == destinoId && it.estado == "PENDIENTE" }
        val plantillas = dao.getGastosFijos().first().filter { it.destinoId == destinoId }

        if (saldosDestino.isNotEmpty() || pendingCompromisos.isNotEmpty() || plantillas.isNotEmpty()) {
            requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
            ensurePeriodoAbierto(mesContable)
        }

        val fecha = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        when (mode) {
            DeleteResolutionMode.TRANSFER -> {
                if (targetDestinoId == null || targetDestinoId == destinoId) {
                    return@withContext Result.failure(Exception("Selecciona otro apartado destino válido para transferir el saldo."))
                }
                val targetDestino = dao.getDestinoById(targetDestinoId)
                if (targetDestino == null || !targetDestino.activo || targetDestino.duenoId != current.duenoId) {
                    return@withContext Result.failure(Exception("El apartado destino debe pertenecer al mismo dueño y estar activo."))
                }

                for (s in saldosDestino) {
                    val montoAbs = round(abs(s.saldo) * 100.0) / 100.0
                    if (montoAbs <= 0.0) continue
                    if (s.saldo > 0) {
                        dao.insertMovimiento(
                            MovimientoEntity(
                                usuarioId = 1,
                                fechaOperacion = fecha,
                                mesContable = mesContable,
                                tipoMovimiento = "REASIGNACION",
                                cuentaOrigenId = s.cuentaId,
                                duenoOrigenId = s.duenoId,
                                destinoOrigenId = destinoId,
                                mesOrigen = s.mesOrigen,
                                montoSalida = montoAbs,
                                cuentaDestinoId = s.cuentaId,
                                duenoDestinoId = s.duenoId,
                                destinoDestinoId = targetDestinoId,
                                mesDestino = s.mesOrigen,
                                montoEntrada = montoAbs,
                                descripcion = "Traspaso de apartado por eliminación de '${current.nombre}'"
                            )
                        )
                    } else {
                        dao.insertMovimiento(
                            MovimientoEntity(
                                usuarioId = 1,
                                fechaOperacion = fecha,
                                mesContable = mesContable,
                                tipoMovimiento = "REASIGNACION",
                                cuentaOrigenId = s.cuentaId,
                                duenoOrigenId = s.duenoId,
                                destinoOrigenId = targetDestinoId,
                                mesOrigen = s.mesOrigen,
                                montoSalida = montoAbs,
                                cuentaDestinoId = s.cuentaId,
                                duenoDestinoId = s.duenoId,
                                destinoDestinoId = destinoId,
                                mesDestino = s.mesOrigen,
                                montoEntrada = montoAbs,
                                descripcion = "Ajuste de apartado por eliminación de '${current.nombre}'"
                            )
                        )
                    }
                }

                for (gf in plantillas) {
                    dao.updateGastoFijo(gf.copy(destinoId = targetDestinoId))
                }
                for (comp in pendingCompromisos) {
                    dao.updateCompromisoMes(comp.copy(destinoId = targetDestinoId))
                }
            }

            DeleteResolutionMode.WRITE_OFF -> {
                for (s in saldosDestino) {
                    val montoAbs = round(abs(s.saldo) * 100.0) / 100.0
                    if (montoAbs <= 0.0) continue
                    val mov = if (s.saldo > 0) {
                        MovimientoEntity(
                            usuarioId = 1,
                            fechaOperacion = fecha,
                            mesContable = mesContable,
                            tipoMovimiento = "AJUSTE",
                            cuentaOrigenId = s.cuentaId,
                            duenoOrigenId = s.duenoId,
                            destinoOrigenId = destinoId,
                            mesOrigen = s.mesOrigen,
                            montoSalida = montoAbs,
                            descripcion = "Baja definitiva al eliminar apartado '${current.nombre}'"
                        )
                    } else {
                        MovimientoEntity(
                            usuarioId = 1,
                            fechaOperacion = fecha,
                            mesContable = mesContable,
                            tipoMovimiento = "AJUSTE",
                            cuentaDestinoId = s.cuentaId,
                            duenoDestinoId = s.duenoId,
                            destinoDestinoId = destinoId,
                            mesDestino = s.mesOrigen,
                            montoEntrada = montoAbs,
                            descripcion = "Ajuste de cierre al eliminar apartado '${current.nombre}'"
                        )
                    }
                    dao.insertMovimiento(mov)
                }

                dao.deleteGastosFijosByDestino(destinoId)
                dao.deletePendingCompromisosByDestino(destinoId)
            }

            DeleteResolutionMode.ONLY_IF_EMPTY -> Unit
        }

        val movCount = dao.countMovimientosForDestino(destinoId)
        if (movCount > 0) {
            dao.updateDestino(current.copy(activo = false, nombre = "${current.nombre} (eliminado #$destinoId)"))
        } else {
            dao.deleteDestinoById(destinoId)
        }
        logAudit(
            accion = "ELIMINADO",
            entidadTipo = "APARTADO",
            entidadId = destinoId,
            titulo = "Apartado eliminado: ${current.nombre}",
            resumenCambio = "Eliminación (${mode.name})",
            valorAnterior = current.nombre,
            valorNuevo = "Eliminado (${mode.name})",
            duenoPrincipalId = current.duenoId,
            destinoId = destinoId,
            mesContable = mesContable
        )
        Result.success(Unit)
    }

    suspend fun insertCategoria(nombre: String, tipo: String, icono: String): Long = withContext(Dispatchers.IO) {
        val id = dao.insertCategoria(
            CategoriaEntity(usuarioId = 1, nombre = nombre, tipo = tipo, icono = icono, activa = true)
        )
        logAudit(
            accion = "CREADO",
            entidadTipo = "CATEGORIA",
            entidadId = id,
            titulo = "Categoría creada: ${nombre.trim()}",
            resumenCambio = "Nueva categoría de tipo $tipo ($icono)",
            valorAnterior = null,
            valorNuevo = "${nombre.trim()} • $tipo"
        )
        id
    }

    suspend fun insertCategoriaSafe(nombre: String, tipo: String, icono: String): Result<Long> = withContext(Dispatchers.IO) {
        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre de la categoría no puede estar vacío"))
        }
        val existing = dao.getAllCategoriasRaw().find { it.nombre.equals(trimmed, ignoreCase = true) }
        if (existing != null) {
            if (!existing.activa) {
                val newTipo = if (existing.tipo != tipo) "AMBOS" else existing.tipo
                val updated = existing.copy(activa = true, tipo = newTipo, icono = icono)
                dao.insertCategoria(updated)
                logAudit(
                    accion = "CREADO",
                    entidadTipo = "CATEGORIA",
                    entidadId = existing.id,
                    titulo = "Categoría reactivada: $trimmed",
                    resumenCambio = "Categoría reactivada como $newTipo ($icono)",
                    valorAnterior = "Inactiva",
                    valorNuevo = "$trimmed • $newTipo"
                )
                return@withContext Result.success(existing.id)
            }
            return@withContext Result.failure(Exception("Ya existe una categoría llamada '$trimmed'"))
        }
        val id = dao.insertCategoria(
            CategoriaEntity(usuarioId = 1, nombre = trimmed, tipo = tipo, icono = icono, activa = true)
        )
        logAudit(
            accion = "CREADO",
            entidadTipo = "CATEGORIA",
            entidadId = id,
            titulo = "Categoría creada: $trimmed",
            resumenCambio = "Nueva categoría ($tipo • $icono)",
            valorAnterior = null,
            valorNuevo = "$trimmed • $tipo"
        )
        Result.success(id)
    }

    suspend fun updateCategoria(
        categoriaId: Long,
        nombre: String,
        tipo: String,
        icono: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre de la categoría no puede estar vacío"))
        }
        if (tipo !in setOf("GASTO", "INGRESO", "AMBOS")) {
            return@withContext Result.failure(Exception("Tipo de categoría inválido"))
        }
        val current = dao.getCategoriaById(categoriaId)
            ?: return@withContext Result.failure(Exception("Categoría no encontrada"))
        val existing = dao.getCategorias().first()
        if (existing.any { it.id != categoriaId && it.nombre.equals(trimmed, ignoreCase = true) }) {
            return@withContext Result.failure(Exception("Ya existe otra categoría llamada '$trimmed'"))
        }
        dao.updateCategoria(
            current.copy(nombre = trimmed, tipo = tipo, icono = icono, activa = true)
        )
        logAudit(
            accion = "EDITADO",
            entidadTipo = "CATEGORIA",
            entidadId = categoriaId,
            titulo = "Categoría editada: $trimmed",
            resumenCambio = "${current.nombre} (${current.tipo}) → $trimmed ($tipo)",
            valorAnterior = "${current.nombre} • ${current.tipo} • ${current.icono}",
            valorNuevo = "$trimmed • $tipo • $icono"
        )
        Result.success(Unit)
    }

    suspend fun deleteCategoria(
        categoriaId: Long,
        replacementCategoriaId: Long? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val current = dao.getCategoriaById(categoriaId)
            ?: return@withContext Result.failure(Exception("Categoría no encontrada"))
        val activas = dao.getCategorias().first()
        if (activas.count { it.id != categoriaId } == 0) {
            return@withContext Result.failure(
                Exception("Debe existir al menos una categoría activa en el catálogo.")
            )
        }

        val usedCount = dao.countMovimientosForCategoria(categoriaId) +
            dao.countGastosFijosForCategoria(categoriaId) +
            dao.countCompromisosForCategoria(categoriaId)

        var replacementName: String? = null
        if (usedCount > 0) {
            if (replacementCategoriaId == null || replacementCategoriaId == categoriaId) {
                return@withContext Result.failure(
                    Exception("Esta categoría tiene $usedCount registro(s) asociado(s). Selecciona una categoría de reemplazo.")
                )
            }
            val replacement = dao.getCategoriaById(replacementCategoriaId)
            if (replacement == null || !replacement.activa) {
                return@withContext Result.failure(Exception("La categoría de reemplazo seleccionada no es válida."))
            }
            replacementName = replacement.nombre
            dao.reassignMovimientosCategoria(categoriaId, replacementCategoriaId)
            dao.reassignGastosFijosCategoria(categoriaId, replacementCategoriaId)
            dao.reassignCompromisosCategoria(categoriaId, replacementCategoriaId)
        }

        dao.deleteCategoriaById(categoriaId)
        logAudit(
            accion = "ELIMINADO",
            entidadTipo = "CATEGORIA",
            entidadId = categoriaId,
            titulo = "Categoría eliminada: ${current.nombre}",
            resumenCambio = if (usedCount > 0 && replacementName != null) {
                "Eliminada tras reasignar $usedCount registro(s) a '$replacementName'"
            } else {
                "Categoría eliminada del catálogo"
            },
            valorAnterior = "${current.nombre} (${current.tipo})",
            valorNuevo = replacementName?.let { "Reasignada a $it" } ?: "Eliminada"
        )
        Result.success(Unit)
    }

    suspend fun insertGastoFijo(
        nombre: String,
        monto: Double,
        diaVencimiento: Int,
        cuentaSugeridaId: Long,
        duenoId: Long,
        destinoId: Long,
        categoriaId: Long,
        mesContable: String,
        frecuenciaMeses: Int = 1,
        mesInicio: String = mesContable
    ): Long = withContext(Dispatchers.IO) {
        ensurePeriodoAbierto(mesContable)
        val freq = frecuenciaMeses.coerceIn(1, 24)
        val startMes = mesInicio.ifBlank { mesContable }
        val gfId = dao.insertGastoFijo(
            GastoFijoEntity(
                usuarioId = 1,
                nombre = nombre,
                montoEstimado = monto,
                diaVencimiento = diaVencimiento,
                cuentaSugeridaId = cuentaSugeridaId,
                duenoId = duenoId,
                destinoId = destinoId,
                categoriaId = categoriaId,
                activo = true,
                frecuenciaMeses = freq,
                mesInicio = startMes
            )
        )
        dao.insertCompromisosMes(
            listOf(
                CompromisoMesEntity(
                    usuarioId = 1,
                    gastoFijoId = gfId,
                    mesContable = mesContable,
                    nombre = nombre,
                    montoEsperado = monto,
                    diaVencimiento = diaVencimiento,
                    fechaVencimiento = "%s-%02d".format(mesContable, diaVencimiento.coerceIn(1, 28)),
                    cuentaId = cuentaSugeridaId,
                    duenoId = duenoId,
                    destinoId = destinoId,
                    categoriaId = categoriaId,
                    estado = "PENDIENTE"
                )
            )
        )
        val cuentaMoneda = dao.getCuentaById(cuentaSugeridaId)?.moneda ?: "MXN"
        logAudit(
            accion = "CREADO",
            entidadTipo = "GASTO_FIJO",
            entidadId = gfId,
            titulo = "Gasto fijo creado: $nombre",
            resumenCambio = "${fmtMoney(monto, cuentaMoneda)} cada $freq mes(es), día $diaVencimiento",
            valorAnterior = null,
            valorNuevo = "$nombre • ${fmtMoney(monto, cuentaMoneda)}",
            duenoPrincipalId = duenoId,
            cuentaId = cuentaSugeridaId,
            destinoId = destinoId,
            mesContable = mesContable
        )
        gfId
    }

    suspend fun updateGastoFijo(
        gastoFijoId: Long,
        nombre: String,
        monto: Double,
        diaVencimiento: Int,
        cuentaSugeridaId: Long,
        duenoId: Long,
        destinoId: Long,
        categoriaId: Long,
        frecuenciaMeses: Int,
        mesContable: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = nombre.trim()
        if (trimmed.isBlank()) {
            return@withContext Result.failure(Exception("El nombre del gasto fijo no puede estar vacío"))
        }
        val cleanMonto = round(monto * 100.0) / 100.0
        if (cleanMonto <= 0.0 || cleanMonto.isNaN() || !cleanMonto.isFinite()) {
            return@withContext Result.failure(Exception("El monto estimado debe ser mayor a $0.00"))
        }
        requirePeriodoAbierto(mesContable)?.let { return@withContext Result.failure(Exception(it)) }
        requireCuentaHabilitada(cuentaSugeridaId, "sugerida", duenoId)?.let { return@withContext Result.failure(Exception(it)) }

        val current = dao.getGastoFijoById(gastoFijoId)
            ?: return@withContext Result.failure(Exception("La plantilla de gasto fijo no existe"))
        val freq = frecuenciaMeses.coerceIn(1, 24)
        val cleanDia = diaVencimiento.coerceIn(1, 31)

        val updated = current.copy(
            nombre = trimmed,
            montoEstimado = cleanMonto,
            diaVencimiento = cleanDia,
            cuentaSugeridaId = cuentaSugeridaId,
            duenoId = duenoId,
            destinoId = destinoId,
            categoriaId = categoriaId,
            frecuenciaMeses = freq
        )
        dao.updateGastoFijo(updated)

        // Sincronizar compromisos PENDIENTE vinculados en meses no cerrados
        val periodosCerrados = dao.getPeriodos().first().filter { it.estado == "CERRADO" }.map { it.mesContable }.toSet()
        val linkedComps = dao.getCompromisosByGastoFijoId(gastoFijoId)
        for (comp in linkedComps) {
            if (comp.estado == "PENDIENTE" && comp.mesContable !in periodosCerrados) {
                dao.updateCompromisoMes(
                    comp.copy(
                        nombre = trimmed,
                        montoEsperado = cleanMonto,
                        diaVencimiento = cleanDia,
                        fechaVencimiento = "%s-%02d".format(comp.mesContable, cleanDia.coerceIn(1, 28)),
                        cuentaId = cuentaSugeridaId,
                        duenoId = duenoId,
                        destinoId = destinoId,
                        categoriaId = categoriaId
                    )
                )
            }
        }

        val oldMoneda = dao.getCuentaById(current.cuentaSugeridaId)?.moneda ?: "MXN"
        val newMoneda = dao.getCuentaById(cuentaSugeridaId)?.moneda ?: "MXN"
        val oldVal = "${current.nombre} • ${fmtMoney(current.montoEstimado, oldMoneda)} (Día ${current.diaVencimiento})"
        val newVal = "$trimmed • ${fmtMoney(cleanMonto, newMoneda)} (Día $cleanDia)"
        logAudit(
            accion = "EDITADO",
            entidadTipo = "GASTO_FIJO",
            entidadId = gastoFijoId,
            titulo = "Gasto fijo editado: $trimmed",
            resumenCambio = "$oldVal → $newVal",
            valorAnterior = oldVal,
            valorNuevo = newVal,
            duenoPrincipalId = duenoId,
            duenoSecundarioId = current.duenoId.takeIf { it != duenoId },
            cuentaId = cuentaSugeridaId,
            destinoId = destinoId,
            mesContable = mesContable
        )
        Result.success(Unit)
    }

    suspend fun toggleGastoFijoActivo(gastoFijo: GastoFijoEntity) = withContext(Dispatchers.IO) {
        val nextActive = !gastoFijo.activo
        dao.updateGastoFijo(gastoFijo.copy(activo = nextActive))
        logAudit(
            accion = "EDITADO",
            entidadTipo = "GASTO_FIJO",
            entidadId = gastoFijo.id,
            titulo = "Gasto fijo ${if (nextActive) "activado" else "pausado"}: ${gastoFijo.nombre}",
            resumenCambio = "${if (gastoFijo.activo) "Activo" else "Pausado"} → ${if (nextActive) "Activo" else "Pausado"}",
            valorAnterior = if (gastoFijo.activo) "Activo" else "Pausado",
            valorNuevo = if (nextActive) "Activo" else "Pausado",
            duenoPrincipalId = gastoFijo.duenoId,
            cuentaId = gastoFijo.cuentaSugeridaId,
            destinoId = gastoFijo.destinoId
        )
    }

    suspend fun deleteGastoFijo(id: Long) = withContext(Dispatchers.IO) {
        val current = dao.getGastoFijoById(id)
        dao.deleteGastoFijo(id)
        if (current != null) {
            val moneda = dao.getCuentaById(current.cuentaSugeridaId)?.moneda ?: "MXN"
            logAudit(
                accion = "ELIMINADO",
                entidadTipo = "GASTO_FIJO",
                entidadId = id,
                titulo = "Gasto fijo eliminado: ${current.nombre}",
                resumenCambio = "Plantilla eliminada (${fmtMoney(current.montoEstimado, moneda)})",
                valorAnterior = "${current.nombre} • ${fmtMoney(current.montoEstimado, moneda)}",
                valorNuevo = "Eliminada",
                duenoPrincipalId = current.duenoId,
                cuentaId = current.cuentaSugeridaId,
                destinoId = current.destinoId
            )
        }
    }

    fun exportLibroMayorCsv(
        movimientos: List<MovimientoEntity>,
        cuentas: List<CuentaEntity>,
        duenos: List<DuenoEntity>,
        destinos: List<DestinoEntity>,
        categorias: List<CategoriaEntity>
    ): String {
        val cuentasMap = cuentas.associateBy { it.id }
        val duenosMap = duenos.associateBy { it.id }
        val destinosMap = destinos.associateBy { it.id }
        val categoriasMap = categorias.associateBy { it.id }

        val sb = StringBuilder()
        sb.append("\uFEFF")
        sb.append("ID,Fecha,Mes,Tipo,Categoría,Cuenta Origen,Dueño Origen,Apartado Origen,Monto Salida,Cuenta Destino,Dueño Destino,Apartado Destino,Monto Entrada,Tipo Cambio,Deuda Cruzada,Descripción\n")

        for (m in movimientos) {
            val cat = categoriasMap[m.categoriaId]?.nombre ?: ""
            val cOrig = cuentasMap[m.cuentaOrigenId]?.nombre ?: ""
            val dOrig = duenosMap[m.duenoOrigenId]?.nombre ?: ""
            val pOrig = destinosMap[m.destinoOrigenId]?.nombre ?: ""
            val cDest = cuentasMap[m.cuentaDestinoId]?.nombre ?: ""
            val dDest = duenosMap[m.duenoDestinoId]?.nombre ?: ""
            val pDest = destinosMap[m.destinoDestinoId]?.nombre ?: ""

            sb.append("${m.id},")
            sb.append("${m.fechaOperacion},")
            sb.append("${m.mesContable},")
            sb.append("${m.tipoMovimiento},")
            sb.append("\"$cat\",")
            sb.append("\"$cOrig\",")
            sb.append("\"$dOrig\",")
            sb.append("\"$pOrig\",")
            sb.append("${m.montoSalida ?: ""},")
            sb.append("\"$cDest\",")
            sb.append("\"$dDest\",")
            sb.append("\"$pDest\",")
            sb.append("${m.montoEntrada ?: ""},")
            sb.append("${m.tipoCambio},")
            sb.append("${if (m.pendienteReponer) "SÍ" else "NO"},")
            sb.append("\"${m.descripcion.replace("\"", "\"\"")}\"\n")
        }

        return sb.toString()
    }

    // --- RESPALDO COMPLETO JSON + IMPORTACIÓN AUDITADA (6 ETAPAS) ---

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val usuario = dao.getUsuario().first()
        val periodos = dao.getPeriodos().first()
        val duenos = dao.getAllDuenosRaw()
        val cuentas = dao.getAllCuentasRaw()
        val destinos = dao.getAllDestinosRaw()
        val categorias = dao.getAllCategoriasRaw()
        val gastosFijos = dao.getGastosFijos().first()
        val compromisos = dao.getAllCompromisos().first()
        val arqueos = dao.getArqueos().first()
        val movimientos = dao.getAllMovimientos().first()
        val auditLogsList = dao.getAllAuditLogsRaw()
        val config = dao.getSyncConfig().first() ?: SyncConfigEntity()

        val root = JSONObject()
        root.put("app", "AuraFinance")
        root.put("version", 1)
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))

        val prefsObj = JSONObject().apply {
            put("divisaBase", config.divisaBase)
            put("paridadUsdMxn", config.paridadUsdMxn)
            put("diaRecordatorioCierre", config.diaRecordatorioCierre)
        }
        root.put("preferencias", prefsObj)

        val usuariosArr = JSONArray()
        if (usuario != null) {
            usuariosArr.put(JSONObject().apply {
                put("id", usuario.id)
                put("nombre", usuario.nombre)
                put("email", usuario.email ?: JSONObject.NULL)
                put("creadoEn", usuario.creadoEn)
            })
        }

        val periodosArr = JSONArray().apply {
            periodos.forEach { p ->
                put(JSONObject().apply {
                    put("usuarioId", p.usuarioId)
                    put("mesContable", p.mesContable)
                    put("estado", p.estado)
                    put("fechaCierre", p.fechaCierre ?: JSONObject.NULL)
                })
            }
        }

        val duenosArr = JSONArray().apply {
            duenos.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("usuarioId", d.usuarioId)
                    put("nombre", d.nombre)
                    put("esFondoAhorro", d.esFondoAhorro)
                    put("activo", d.activo)
                    put("colorHex", d.colorHex)
                })
            }
        }

        val cuentasArr = JSONArray().apply {
            cuentas.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("usuarioId", c.usuarioId)
                    put("nombre", c.nombre)
                    put("tipo", c.tipo)
                    put("moneda", c.moneda)
                    put("activa", c.activa)
                    put("visibleEnDashboard", c.visibleEnDashboard)
                    put("habilitada", c.habilitada)
                    put("duenoPrincipalId", c.duenoPrincipalId ?: JSONObject.NULL)
                })
            }
        }

        val destinosArr = JSONArray().apply {
            destinos.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("usuarioId", d.usuarioId)
                    put("duenoId", d.duenoId)
                    put("nombre", d.nombre)
                    put("icono", d.icono)
                    put("activo", d.activo)
                })
            }
        }

        val categoriasArr = JSONArray().apply {
            categorias.forEach { cat ->
                put(JSONObject().apply {
                    put("id", cat.id)
                    put("usuarioId", cat.usuarioId)
                    put("nombre", cat.nombre)
                    put("tipo", cat.tipo)
                    put("icono", cat.icono)
                    put("activa", cat.activa)
                })
            }
        }

        val gastosFijosArr = JSONArray().apply {
            gastosFijos.forEach { gf ->
                put(JSONObject().apply {
                    put("id", gf.id)
                    put("usuarioId", gf.usuarioId)
                    put("nombre", gf.nombre)
                    put("montoEstimado", gf.montoEstimado)
                    put("diaVencimiento", gf.diaVencimiento)
                    put("cuentaSugeridaId", gf.cuentaSugeridaId)
                    put("duenoId", gf.duenoId)
                    put("destinoId", gf.destinoId)
                    put("categoriaId", gf.categoriaId)
                    put("activo", gf.activo)
                    put("frecuenciaMeses", gf.frecuenciaMeses)
                    put("mesInicio", gf.mesInicio)
                })
            }
        }

        val compromisosArr = JSONArray().apply {
            compromisos.forEach { comp ->
                put(JSONObject().apply {
                    put("id", comp.id)
                    put("usuarioId", comp.usuarioId)
                    put("gastoFijoId", comp.gastoFijoId ?: JSONObject.NULL)
                    put("mesContable", comp.mesContable)
                    put("nombre", comp.nombre)
                    put("montoEsperado", comp.montoEsperado)
                    put("fechaVencimiento", comp.fechaVencimiento ?: JSONObject.NULL)
                    put("diaVencimiento", comp.diaVencimiento)
                    put("cuentaId", comp.cuentaId)
                    put("duenoId", comp.duenoId)
                    put("destinoId", comp.destinoId)
                    put("categoriaId", comp.categoriaId)
                    put("estado", comp.estado)
                    put("movimientoId", comp.movimientoId ?: JSONObject.NULL)
                })
            }
        }

        val arqueosArr = JSONArray().apply {
            arqueos.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("usuarioId", a.usuarioId)
                    put("fechaArqueo", a.fechaArqueo)
                    put("creadoEn", a.creadoEn)
                    put("mesContable", a.mesContable)
                    put("cuentaId", a.cuentaId)
                    put("saldoTeorico", a.saldoTeorico)
                    put("saldoFisicoReal", a.saldoFisicoReal)
                    put("diferencia", a.diferencia)
                    put("nota", a.nota ?: JSONObject.NULL)
                    put("resuelto", a.resuelto)
                })
            }
        }

        val movimientosArr = JSONArray().apply {
            movimientos.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id)
                    put("usuarioId", m.usuarioId)
                    put("operacionPadreId", m.operacionPadreId ?: JSONObject.NULL)
                    put("arqueoId", m.arqueoId ?: JSONObject.NULL)
                    put("fechaOperacion", m.fechaOperacion)
                    put("creadoEn", m.creadoEn)
                    put("mesContable", m.mesContable)
                    put("tipoMovimiento", m.tipoMovimiento)
                    put("categoriaId", m.categoriaId ?: JSONObject.NULL)
                    put("cuentaOrigenId", m.cuentaOrigenId ?: JSONObject.NULL)
                    put("duenoOrigenId", m.duenoOrigenId ?: JSONObject.NULL)
                    put("destinoOrigenId", m.destinoOrigenId ?: JSONObject.NULL)
                    put("mesOrigen", m.mesOrigen ?: JSONObject.NULL)
                    put("montoSalida", m.montoSalida ?: JSONObject.NULL)
                    put("cuentaDestinoId", m.cuentaDestinoId ?: JSONObject.NULL)
                    put("duenoDestinoId", m.duenoDestinoId ?: JSONObject.NULL)
                    put("destinoDestinoId", m.destinoDestinoId ?: JSONObject.NULL)
                    put("mesDestino", m.mesDestino ?: JSONObject.NULL)
                    put("montoEntrada", m.montoEntrada ?: JSONObject.NULL)
                    put("tipoCambio", m.tipoCambio)
                    put("pendienteReponer", m.pendienteReponer)
                    put("descripcion", m.descripcion)
                })
            }
        }

        val auditLogsArr = JSONArray().apply {
            auditLogsList.forEach { a ->
                put(JSONObject().apply {
                    put("id", a.id)
                    put("usuarioId", a.usuarioId)
                    put("fechaHora", a.fechaHora)
                    put("fechaDia", a.fechaDia)
                    put("mesContable", a.mesContable)
                    put("accion", a.accion)
                    put("entidadTipo", a.entidadTipo)
                    put("entidadId", a.entidadId ?: JSONObject.NULL)
                    put("titulo", a.titulo)
                    put("resumenCambio", a.resumenCambio)
                    put("valorAnterior", a.valorAnterior ?: JSONObject.NULL)
                    put("valorNuevo", a.valorNuevo ?: JSONObject.NULL)
                    put("duenoPrincipalId", a.duenoPrincipalId ?: JSONObject.NULL)
                    put("duenoSecundarioId", a.duenoSecundarioId ?: JSONObject.NULL)
                    put("cuentaId", a.cuentaId ?: JSONObject.NULL)
                    put("destinoId", a.destinoId ?: JSONObject.NULL)
                    put("huboDobleConfirmacion", a.huboDobleConfirmacion)
                })
            }
        }

        val dataObj = JSONObject().apply {
            put("usuarios", usuariosArr)
            put("periodos", periodosArr)
            put("duenos", duenosArr)
            put("cuentas", cuentasArr)
            put("destinos", destinosArr)
            put("categorias", categoriasArr)
            put("gastosFijos", gastosFijosArr)
            put("compromisos", compromisosArr)
            put("arqueos", arqueosArr)
            put("movimientos", movimientosArr)
            put("auditLogs", auditLogsArr)
        }
        root.put("data", dataObj)

        val sumaEntradas = round(movimientos.sumOf { it.montoEntrada ?: 0.0 } * 100.0) / 100.0
        val sumaSalidas = round(movimientos.sumOf { it.montoSalida ?: 0.0 } * 100.0) / 100.0
        root.put("resumenAuditoria", JSONObject().apply {
            put("totalDuenos", duenos.size)
            put("totalCuentas", cuentas.size)
            put("totalDestinos", destinos.size)
            put("totalCategorias", categorias.size)
            put("totalMovimientos", movimientos.size)
            put("totalAuditLogs", auditLogsList.size)
            put("sumaEntradas", sumaEntradas)
            put("sumaSalidas", sumaSalidas)
        })

        root.toString(2)
    }

    suspend fun auditAndImportFullBackupJson(rawJson: String): BackupAuditResult = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()

        // Etapa 1: Sintaxis JSON, identidad y estructura de esquema
        val root = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            return@withContext BackupAuditResult(
                isValid = false,
                errors = listOf("El archivo no es un JSON válido (${e.message ?: "error de sintaxis"}). No se modificó tu base de datos.")
            )
        }

        val appName = root.optString("app", "")
        if (appName != "AuraFinance") {
            errors.add("El archivo no pertenece a AuraFinance (campo 'app' inválido o ausente).")
        }
        val version = root.optInt("version", -1)
        if (version != 1) {
            errors.add("Versión de respaldo no compatible ($version). Se requiere versión 1.")
        }
        val dataObj = root.optJSONObject("data")
        if (dataObj == null) {
            errors.add("Falta la sección principal 'data' en el respaldo.")
            return@withContext BackupAuditResult(isValid = false, errors = errors)
        }

        val requiredArrays = listOf(
            "periodos", "duenos", "cuentas", "destinos",
            "categorias", "gastosFijos", "compromisos", "arqueos", "movimientos"
        )
        for (arrKey in requiredArrays) {
            if (dataObj.optJSONArray(arrKey) == null) {
                errors.add("Falta la colección obligatoria '$arrKey' en el respaldo.")
            }
        }
        if (errors.isNotEmpty()) {
            return@withContext BackupAuditResult(isValid = false, errors = errors)
        }

        fun optNullableLong(obj: JSONObject, key: String): Long? =
            if (obj.isNull(key) || !obj.has(key)) null else obj.optLong(key, -1L).takeIf { it > 0 }

        fun optNullableDouble(obj: JSONObject, key: String): Double? =
            if (obj.isNull(key) || !obj.has(key)) null else obj.optDouble(key, Double.NaN)

        fun optNullableString(obj: JSONObject, key: String): String? =
            if (obj.isNull(key) || !obj.has(key)) null else obj.optString(key, "")

        val mesRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
        val fechaRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\\d|3[01])$")
        val validAccountTypes = setOf("BANCO", "EFECTIVO", "AHORRO", "CREDITO")
        val validCurrencies = setOf("MXN", "USD", "EUR")
        val validCatTypes = setOf("INGRESO", "GASTO", "AMBOS")
        val validPeriodoStates = setOf("ABIERTO", "CERRADO")
        val validCompStates = setOf("PENDIENTE", "PAGADO", "OMITIDO")
        val validMovTypes = setOf(
            "INGRESO", "GASTO", "MOVIMIENTO_INTERNO", "REASIGNACION",
            "PRESTAMO_FAMILIAR", "LIQUIDACION_PRESTAMO", "CAMBIO_DIVISA",
            "CIERRE_MES", "AJUSTE", "CAMBIO_NOMBRE"
        )

        // Etapa 2 y 3: Parseo, tipos, valores válidos y unicidad
        val usuarios = mutableListOf<UsuarioEntity>()
        dataObj.optJSONArray("usuarios")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optLong("id", 0L)
                val nombre = o.optString("nombre", "").trim()
                if (id <= 0 || nombre.isBlank()) {
                    errors.add("Usuario #$i tiene ID o nombre inválido.")
                } else {
                    usuarios.add(UsuarioEntity(id, nombre, optNullableString(o, "email"), o.optString("creadoEn", "")))
                }
            }
        }

        val periodos = mutableListOf<PeriodoContableEntity>()
        val periodoKeys = mutableSetOf<String>()
        val periodosArr = dataObj.getJSONArray("periodos")
        for (i in 0 until periodosArr.length()) {
            val o = periodosArr.optJSONObject(i)
            if (o == null) {
                errors.add("Periodo #$i no es un objeto válido.")
                continue
            }
            val uId = o.optLong("usuarioId", 1L)
            val mes = o.optString("mesContable", "")
            val estado = o.optString("estado", "")
            if (!mes.matches(mesRegex)) {
                errors.add("Periodo #$i tiene mesContable inválido ('$mes').")
            }
            if (estado !in validPeriodoStates) {
                errors.add("Periodo '$mes' tiene estado inválido ('$estado').")
            }
            val pk = "$uId:$mes"
            if (!periodoKeys.add(pk)) {
                errors.add("Periodo duplicado para '$mes'.")
            }
            periodos.add(PeriodoContableEntity(uId, mes, estado, optNullableString(o, "fechaCierre")))
        }

        val duenos = mutableListOf<DuenoEntity>()
        val duenoIds = mutableSetOf<Long>()
        val duenoNameKeys = mutableSetOf<String>()
        val duenosArr = dataObj.getJSONArray("duenos")
        for (i in 0 until duenosArr.length()) {
            val o = duenosArr.optJSONObject(i)
            if (o == null) {
                errors.add("Dueño #$i no es un objeto válido.")
                continue
            }
            val id = o.optLong("id", 0L)
            val uId = o.optLong("usuarioId", 1L)
            val nombre = o.optString("nombre", "").trim()
            if (id <= 0L) errors.add("Dueño '$nombre' tiene ID inválido ($id).")
            if (nombre.isBlank()) errors.add("Dueño ID $id tiene nombre vacío.")
            if (!duenoIds.add(id)) errors.add("ID de dueño duplicado: $id.")
            if (!duenoNameKeys.add("$uId:${nombre.lowercase()}")) errors.add("Nombre de dueño duplicado: '$nombre'.")
            duenos.add(
                DuenoEntity(
                    id = id,
                    usuarioId = uId,
                    nombre = nombre,
                    esFondoAhorro = o.optBoolean("esFondoAhorro", false),
                    activo = o.optBoolean("activo", true),
                    colorHex = o.optString("colorHex", "#73CC33")
                )
            )
        }

        val cuentas = mutableListOf<CuentaEntity>()
        val cuentaIds = mutableSetOf<Long>()
        val cuentaNameKeys = mutableSetOf<String>()
        val cuentasArr = dataObj.getJSONArray("cuentas")
        for (i in 0 until cuentasArr.length()) {
            val o = cuentasArr.optJSONObject(i)
            if (o == null) {
                errors.add("Cuenta #$i no es un objeto válido.")
                continue
            }
            val id = o.optLong("id", 0L)
            val uId = o.optLong("usuarioId", 1L)
            val nombre = o.optString("nombre", "").trim()
            val tipo = o.optString("tipo", "")
            val moneda = o.optString("moneda", "")
            val duenoPrincipalId = optNullableLong(o, "duenoPrincipalId")
            if (id <= 0L) errors.add("Cuenta '$nombre' tiene ID inválido ($id).")
            if (nombre.isBlank()) errors.add("Cuenta ID $id tiene nombre vacío.")
            if (tipo !in validAccountTypes) errors.add("Cuenta '$nombre' tiene tipo inválido ('$tipo').")
            if (moneda !in validCurrencies) errors.add("Cuenta '$nombre' tiene moneda no soportada ('$moneda').")
            if (!cuentaIds.add(id)) errors.add("ID de cuenta duplicado: $id.")
            if (!cuentaNameKeys.add("$uId:${nombre.lowercase()}")) errors.add("Nombre de cuenta duplicado: '$nombre'.")
            cuentas.add(
                CuentaEntity(
                    id = id,
                    usuarioId = uId,
                    nombre = nombre,
                    tipo = tipo,
                    moneda = moneda,
                    activa = o.optBoolean("activa", true),
                    visibleEnDashboard = o.optBoolean("visibleEnDashboard", true),
                    habilitada = o.optBoolean("habilitada", true),
                    duenoPrincipalId = duenoPrincipalId
                )
            )
        }

        val destinos = mutableListOf<DestinoEntity>()
        val destinoIds = mutableSetOf<Long>()
        val destinoNameKeys = mutableSetOf<String>()
        val destinosArr = dataObj.getJSONArray("destinos")
        for (i in 0 until destinosArr.length()) {
            val o = destinosArr.optJSONObject(i)
            if (o == null) {
                errors.add("Apartado #$i no es un objeto válido.")
                continue
            }
            val id = o.optLong("id", 0L)
            val uId = o.optLong("usuarioId", 1L)
            val duenoId = o.optLong("duenoId", 0L)
            val nombre = o.optString("nombre", "").trim()
            if (id <= 0L) errors.add("Apartado '$nombre' tiene ID inválido ($id).")
            if (duenoId <= 0L) errors.add("Apartado '$nombre' no tiene duenoId válido.")
            if (nombre.isBlank()) errors.add("Apartado ID $id tiene nombre vacío.")
            if (!destinoIds.add(id)) errors.add("ID de apartado duplicado: $id.")
            if (!destinoNameKeys.add("$duenoId:${nombre.lowercase()}")) {
                errors.add("Apartado duplicado '$nombre' para el mismo dueño ($duenoId).")
            }
            destinos.add(
                DestinoEntity(
                    id = id,
                    usuarioId = uId,
                    duenoId = duenoId,
                    nombre = nombre,
                    icono = o.optString("icono", "folder_open"),
                    activo = o.optBoolean("activo", true)
                )
            )
        }

        val categorias = mutableListOf<CategoriaEntity>()
        val categoriaIds = mutableSetOf<Long>()
        val categoriaNameKeys = mutableSetOf<String>()
        val categoriasArr = dataObj.getJSONArray("categorias")
        for (i in 0 until categoriasArr.length()) {
            val o = categoriasArr.optJSONObject(i)
            if (o == null) {
                errors.add("Categoría #$i no es un objeto válido.")
                continue
            }
            val id = o.optLong("id", 0L)
            val uId = o.optLong("usuarioId", 1L)
            val nombre = o.optString("nombre", "").trim()
            val tipo = o.optString("tipo", "AMBOS")
            if (id <= 0L) errors.add("Categoría '$nombre' tiene ID inválido ($id).")
            if (nombre.isBlank()) errors.add("Categoría ID $id tiene nombre vacío.")
            if (tipo !in validCatTypes) errors.add("Categoría '$nombre' tiene tipo inválido ('$tipo').")
            if (!categoriaIds.add(id)) errors.add("ID de categoría duplicado: $id.")
            if (!categoriaNameKeys.add("$uId:${nombre.lowercase()}")) errors.add("Nombre de categoría duplicado: '$nombre'.")
            categorias.add(
                CategoriaEntity(
                    id = id,
                    usuarioId = uId,
                    nombre = nombre,
                    tipo = tipo,
                    icono = o.optString("icono", "category"),
                    activa = o.optBoolean("activa", true)
                )
            )
        }

        val gastosFijos = mutableListOf<GastoFijoEntity>()
        val gfIds = mutableSetOf<Long>()
        val gfArr = dataObj.getJSONArray("gastosFijos")
        for (i in 0 until gfArr.length()) {
            val o = gfArr.optJSONObject(i)
            if (o == null) {
                errors.add("Gasto fijo #$i no es un objeto válido.")
                continue
            }
            val id = o.optLong("id", 0L)
            val monto = o.optDouble("montoEstimado", Double.NaN)
            val dia = o.optInt("diaVencimiento", 1)
            val cId = o.optLong("cuentaSugeridaId", 0L)
            val dId = o.optLong("duenoId", 0L)
            val destId = o.optLong("destinoId", 0L)
            val catId = o.optLong("categoriaId", 0L)
            val nombre = o.optString("nombre", "").trim()
            if (id <= 0L || !gfIds.add(id)) errors.add("Gasto fijo #$i tiene ID inválido o duplicado ($id).")
            if (nombre.isBlank()) errors.add("Gasto fijo ID $id tiene nombre vacío.")
            if (monto.isNaN() || monto.isInfinite() || monto <= 0.0) errors.add("Gasto fijo '$nombre' tiene monto inválido ($monto).")
            if (dia !in 1..31) errors.add("Gasto fijo '$nombre' tiene día de vencimiento fuera de rango ($dia).")
            val gfFreq = o.optInt("frecuenciaMeses", 1)
            val gfMesInicio = o.optString("mesInicio", "")
            if (gfFreq !in 1..24) errors.add("Gasto fijo '$nombre' tiene frecuencia inválida ($gfFreq meses).")
            gastosFijos.add(
                GastoFijoEntity(
                    id = id,
                    usuarioId = o.optLong("usuarioId", 1L),
                    nombre = nombre,
                    montoEstimado = monto,
                    diaVencimiento = dia,
                    cuentaSugeridaId = cId,
                    duenoId = dId,
                    destinoId = destId,
                    categoriaId = catId,
                    activo = o.optBoolean("activo", true),
                    frecuenciaMeses = gfFreq.coerceIn(1, 24),
                    mesInicio = gfMesInicio
                )
            )
        }

        val compromisos = mutableListOf<CompromisoMesEntity>()
        val compIds = mutableSetOf<Long>()
        val compArr = dataObj.getJSONArray("compromisos")
        for (i in 0 until compArr.length()) {
            val o = compArr.optJSONObject(i)
            if (o == null) {
                errors.add("Compromiso #$i no es un objeto válido.")
                continue
            }
            val id = o.optLong("id", 0L)
            val mes = o.optString("mesContable", "")
            val monto = o.optDouble("montoEsperado", Double.NaN)
            val estado = o.optString("estado", "")
            val nombre = o.optString("nombre", "").trim()
            if (id <= 0L || !compIds.add(id)) errors.add("Compromiso #$i tiene ID inválido o duplicado ($id).")
            if (!mes.matches(mesRegex)) errors.add("Compromiso '$nombre' tiene mesContable inválido ('$mes').")
            if (monto.isNaN() || monto.isInfinite() || monto <= 0.0) errors.add("Compromiso '$nombre' tiene monto inválido ($monto).")
            if (estado !in validCompStates) errors.add("Compromiso '$nombre' tiene estado inválido ('$estado').")
            compromisos.add(
                CompromisoMesEntity(
                    id = id,
                    usuarioId = o.optLong("usuarioId", 1L),
                    gastoFijoId = optNullableLong(o, "gastoFijoId"),
                    mesContable = mes,
                    nombre = nombre,
                    montoEsperado = monto,
                    fechaVencimiento = optNullableString(o, "fechaVencimiento"),
                    diaVencimiento = o.optInt("diaVencimiento", 1),
                    cuentaId = o.optLong("cuentaId", 0L),
                    duenoId = o.optLong("duenoId", 0L),
                    destinoId = o.optLong("destinoId", 0L),
                    categoriaId = o.optLong("categoriaId", 0L),
                    estado = estado,
                    movimientoId = optNullableLong(o, "movimientoId")
                )
            )
        }

        val arqueos = mutableListOf<ArqueoEntity>()
        val arqueoIds = mutableSetOf<Long>()
        val arqueosArr = dataObj.getJSONArray("arqueos")
        for (i in 0 until arqueosArr.length()) {
            val o = arqueosArr.optJSONObject(i)
            if (o == null) {
                errors.add("Arqueo #$i no es un objeto válido.")
                continue
            }
            val id = o.optLong("id", 0L)
            val fecha = o.optString("fechaArqueo", "")
            val mes = o.optString("mesContable", "")
            val teorico = o.optDouble("saldoTeorico", Double.NaN)
            val real = o.optDouble("saldoFisicoReal", Double.NaN)
            val dif = o.optDouble("diferencia", Double.NaN)
            if (id <= 0L || !arqueoIds.add(id)) errors.add("Arqueo #$i tiene ID inválido o duplicado ($id).")
            if (!fecha.matches(fechaRegex)) errors.add("Arqueo ID $id tiene fecha inválida ('$fecha').")
            if (!mes.matches(mesRegex)) errors.add("Arqueo ID $id tiene mes inválido ('$mes').")
            if (teorico.isNaN() || real.isNaN() || dif.isNaN() || abs((real - teorico) - dif) > 0.02) {
                errors.add("Arqueo ID $id no cuadra aritméticamente (real - teórico != diferencia).")
            }
            arqueos.add(
                ArqueoEntity(
                    id = id,
                    usuarioId = o.optLong("usuarioId", 1L),
                    fechaArqueo = fecha,
                    creadoEn = o.optString("creadoEn", ""),
                    mesContable = mes,
                    cuentaId = o.optLong("cuentaId", 0L),
                    saldoTeorico = teorico,
                    saldoFisicoReal = real,
                    diferencia = dif,
                    nota = optNullableString(o, "nota"),
                    resuelto = o.optBoolean("resuelto", true)
                )
            )
        }

        val movimientos = mutableListOf<MovimientoEntity>()
        val movIds = mutableSetOf<Long>()
        val movsArr = dataObj.getJSONArray("movimientos")
        for (i in 0 until movsArr.length()) {
            val o = movsArr.optJSONObject(i)
            if (o == null) {
                errors.add("Movimiento #$i no es un objeto válido.")
                continue
            }
            val id = o.optLong("id", 0L)
            val fecha = o.optString("fechaOperacion", "")
            val mes = o.optString("mesContable", "")
            val tipo = o.optString("tipoMovimiento", "")
            val montoSalida = optNullableDouble(o, "montoSalida")
            val montoEntrada = optNullableDouble(o, "montoEntrada")
            val tc = o.optDouble("tipoCambio", 1.0)

            if (id <= 0L || !movIds.add(id)) errors.add("Movimiento #$i tiene ID inválido o duplicado ($id).")
            if (!fecha.matches(fechaRegex)) errors.add("Movimiento ID $id tiene fechaOperacion inválida ('$fecha').")
            if (!mes.matches(mesRegex)) errors.add("Movimiento ID $id tiene mesContable inválido ('$mes').")
            if (tipo !in validMovTypes) errors.add("Movimiento ID $id tiene tipo desconocido ('$tipo').")
            if (montoSalida != null && (montoSalida.isNaN() || montoSalida.isInfinite() || montoSalida < 0.0)) {
                errors.add("Movimiento ID $id tiene montoSalida inválido ($montoSalida).")
            }
            if (montoEntrada != null && (montoEntrada.isNaN() || montoEntrada.isInfinite() || montoEntrada < 0.0)) {
                errors.add("Movimiento ID $id tiene montoEntrada inválido ($montoEntrada).")
            }
            if (tc.isNaN() || tc.isInfinite() || tc <= 0.0) {
                errors.add("Movimiento ID $id tiene tipoCambio inválido ($tc).")
            }

            movimientos.add(
                MovimientoEntity(
                    id = id,
                    usuarioId = o.optLong("usuarioId", 1L),
                    operacionPadreId = optNullableString(o, "operacionPadreId"),
                    arqueoId = optNullableLong(o, "arqueoId"),
                    fechaOperacion = fecha,
                    creadoEn = o.optString("creadoEn", ""),
                    mesContable = mes,
                    tipoMovimiento = tipo,
                    categoriaId = optNullableLong(o, "categoriaId"),
                    cuentaOrigenId = optNullableLong(o, "cuentaOrigenId"),
                    duenoOrigenId = optNullableLong(o, "duenoOrigenId"),
                    destinoOrigenId = optNullableLong(o, "destinoOrigenId"),
                    mesOrigen = optNullableString(o, "mesOrigen"),
                    montoSalida = montoSalida,
                    cuentaDestinoId = optNullableLong(o, "cuentaDestinoId"),
                    duenoDestinoId = optNullableLong(o, "duenoDestinoId"),
                    destinoDestinoId = optNullableLong(o, "destinoDestinoId"),
                    mesDestino = optNullableString(o, "mesDestino"),
                    montoEntrada = montoEntrada,
                    tipoCambio = tc,
                    pendienteReponer = o.optBoolean("pendienteReponer", false),
                    descripcion = o.optString("descripcion", "")
                )
            )
        }

        val auditLogsToImport = mutableListOf<AuditLogEntity>()
        dataObj.optJSONArray("auditLogs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optLong("id", 0L)
                val accion = o.optString("accion", "").trim()
                val entidadTipo = o.optString("entidadTipo", "").trim()
                val titulo = o.optString("titulo", "").trim()
                if (id <= 0L || accion.isBlank() || entidadTipo.isBlank() || titulo.isBlank()) {
                    errors.add("Registro de auditoría #$i tiene campos inválidos.")
                    continue
                }
                auditLogsToImport.add(
                    AuditLogEntity(
                        id = id,
                        usuarioId = o.optLong("usuarioId", 1L),
                        fechaHora = o.optString("fechaHora", ""),
                        fechaDia = o.optString("fechaDia", ""),
                        mesContable = o.optString("mesContable", ""),
                        accion = accion,
                        entidadTipo = entidadTipo,
                        entidadId = optNullableLong(o, "entidadId"),
                        titulo = titulo,
                        resumenCambio = o.optString("resumenCambio", ""),
                        valorAnterior = optNullableString(o, "valorAnterior"),
                        valorNuevo = optNullableString(o, "valorNuevo"),
                        duenoPrincipalId = optNullableLong(o, "duenoPrincipalId"),
                        duenoSecundarioId = optNullableLong(o, "duenoSecundarioId"),
                        cuentaId = optNullableLong(o, "cuentaId"),
                        destinoId = optNullableLong(o, "destinoId"),
                        huboDobleConfirmacion = o.optBoolean("huboDobleConfirmacion", false)
                    )
                )
            }
        }

        // Etapa 4: Integridad referencial cruzada
        cuentas.forEach { c ->
            if (c.duenoPrincipalId != null && c.duenoPrincipalId !in duenoIds) {
                errors.add("La cuenta '${c.nombre}' apunta a un dueño inexistente (ID ${c.duenoPrincipalId}).")
            }
        }
        destinos.forEach { d ->
            if (d.duenoId !in duenoIds) {
                errors.add("El apartado '${d.nombre}' apunta a un dueño inexistente (ID ${d.duenoId}).")
            }
        }
        gastosFijos.forEach { gf ->
            if (gf.cuentaSugeridaId !in cuentaIds) errors.add("Gasto fijo '${gf.nombre}' apunta a cuenta inexistente (${gf.cuentaSugeridaId}).")
            if (gf.duenoId !in duenoIds) errors.add("Gasto fijo '${gf.nombre}' apunta a dueño inexistente (${gf.duenoId}).")
            if (gf.destinoId !in destinoIds) errors.add("Gasto fijo '${gf.nombre}' apunta a apartado inexistente (${gf.destinoId}).")
            if (gf.categoriaId !in categoriaIds) errors.add("Gasto fijo '${gf.nombre}' apunta a categoría inexistente (${gf.categoriaId}).")
        }
        compromisos.forEach { comp ->
            if (comp.cuentaId !in cuentaIds) errors.add("Compromiso '${comp.nombre}' apunta a cuenta inexistente (${comp.cuentaId}).")
            if (comp.duenoId !in duenoIds) errors.add("Compromiso '${comp.nombre}' apunta a dueño inexistente (${comp.duenoId}).")
            if (comp.destinoId !in destinoIds) errors.add("Compromiso '${comp.nombre}' apunta a apartado inexistente (${comp.destinoId}).")
            if (comp.categoriaId !in categoriaIds) errors.add("Compromiso '${comp.nombre}' apunta a categoría inexistente (${comp.categoriaId}).")
            if (comp.gastoFijoId != null && comp.gastoFijoId !in gfIds) errors.add("Compromiso '${comp.nombre}' referencia gasto fijo inexistente (${comp.gastoFijoId}).")
            if (comp.movimientoId != null && comp.movimientoId !in movIds) errors.add("Compromiso '${comp.nombre}' referencia movimiento inexistente (${comp.movimientoId}).")
        }
        arqueos.forEach { a ->
            if (a.cuentaId !in cuentaIds) errors.add("Arqueo ID ${a.id} apunta a cuenta inexistente (${a.cuentaId}).")
        }
        movimientos.forEach { m ->
            if (m.cuentaOrigenId != null && m.cuentaOrigenId !in cuentaIds) errors.add("Movimiento ID ${m.id} referencia cuenta origen inexistente (${m.cuentaOrigenId}).")
            if (m.cuentaDestinoId != null && m.cuentaDestinoId !in cuentaIds) errors.add("Movimiento ID ${m.id} referencia cuenta destino inexistente (${m.cuentaDestinoId}).")
            if (m.duenoOrigenId != null && m.duenoOrigenId !in duenoIds) errors.add("Movimiento ID ${m.id} referencia dueño origen inexistente (${m.duenoOrigenId}).")
            if (m.duenoDestinoId != null && m.duenoDestinoId !in duenoIds) errors.add("Movimiento ID ${m.id} referencia dueño destino inexistente (${m.duenoDestinoId}).")
            if (m.destinoOrigenId != null && m.destinoOrigenId !in destinoIds) errors.add("Movimiento ID ${m.id} referencia apartado origen inexistente (${m.destinoOrigenId}).")
            if (m.destinoDestinoId != null && m.destinoDestinoId !in destinoIds) errors.add("Movimiento ID ${m.id} referencia apartado destino inexistente (${m.destinoDestinoId}).")
            if (m.categoriaId != null && m.categoriaId !in categoriaIds) errors.add("Movimiento ID ${m.id} referencia categoría inexistente (${m.categoriaId}).")
        }

        // Etapa 5: Coherencia 4D y suma de auditoría
        movimientos.forEach { m ->
            when (m.tipoMovimiento) {
                "INGRESO" -> {
                    if (m.cuentaDestinoId == null || m.duenoDestinoId == null || m.destinoDestinoId == null || (m.montoEntrada ?: 0.0) <= 0.0) {
                        errors.add("Ingreso ID ${m.id} no tiene coordenadas destino 4D completas o monto positivo.")
                    }
                }
                "GASTO" -> {
                    if (m.cuentaOrigenId == null || m.duenoOrigenId == null || m.destinoOrigenId == null || (m.montoSalida ?: 0.0) <= 0.0) {
                        errors.add("Gasto ID ${m.id} no tiene coordenadas origen 4D completas o monto positivo.")
                    }
                }
                "MOVIMIENTO_INTERNO", "CAMBIO_DIVISA", "REASIGNACION", "CIERRE_MES" -> {
                    if (m.cuentaOrigenId == null || m.duenoOrigenId == null || m.destinoOrigenId == null ||
                        m.cuentaDestinoId == null || m.duenoDestinoId == null || m.destinoDestinoId == null ||
                        (m.montoSalida ?: 0.0) <= 0.0 || (m.montoEntrada ?: 0.0) <= 0.0
                    ) {
                        errors.add("${m.tipoMovimiento} ID ${m.id} tiene coordenadas 4D incompletas o montos inválidos.")
                    }
                }
            }
        }

        val resumen = root.optJSONObject("resumenAuditoria")
        if (resumen != null) {
            val expectedMovs = resumen.optInt("totalMovimientos", -1)
            val expectedIn = resumen.optDouble("sumaEntradas", Double.NaN)
            val expectedOut = resumen.optDouble("sumaSalidas", Double.NaN)
            val actualIn = round(movimientos.sumOf { it.montoEntrada ?: 0.0 } * 100.0) / 100.0
            val actualOut = round(movimientos.sumOf { it.montoSalida ?: 0.0 } * 100.0) / 100.0
            if (expectedMovs != movimientos.size) {
                errors.add("El resumen de auditoría declara $expectedMovs movimientos pero el archivo contiene ${movimientos.size}.")
            }
            if (!expectedIn.isNaN() && abs(expectedIn - actualIn) > 0.05) {
                errors.add("Discrepancia en suma de entradas: declarado $expectedIn vs calculado $actualIn.")
            }
            if (!expectedOut.isNaN() && abs(expectedOut - actualOut) > 0.05) {
                errors.add("Discrepancia en suma de salidas: declarado $expectedOut vs calculado $actualOut.")
            }
        }

        if (errors.isNotEmpty()) {
            return@withContext BackupAuditResult(isValid = false, errors = errors.take(10))
        }

        // Etapa 6: Reemplazo atómico en base local preservando credenciales Cloudflare locales
        val currentCfg = dao.getSyncConfig().first() ?: SyncConfigEntity()
        val prefsObj = root.optJSONObject("preferencias")
        val updatedCfg = currentCfg.copy(
            divisaBase = prefsObj?.optString("divisaBase", currentCfg.divisaBase)?.takeIf { it in validCurrencies } ?: currentCfg.divisaBase,
            paridadUsdMxn = prefsObj?.optDouble("paridadUsdMxn", currentCfg.paridadUsdMxn)?.takeIf { !it.isNaN() && it > 0.0 } ?: currentCfg.paridadUsdMxn,
            diaRecordatorioCierre = prefsObj?.optInt("diaRecordatorioCierre", currentCfg.diaRecordatorioCierre)?.coerceIn(1, 31) ?: currentCfg.diaRecordatorioCierre
        )

        dao.replaceAllBackupData(
            usuarios = usuarios,
            periodos = periodos,
            duenos = duenos,
            cuentas = cuentas,
            destinos = destinos,
            categorias = categorias,
            gastosFijos = gastosFijos,
            compromisos = compromisos,
            arqueos = arqueos,
            movimientos = movimientos,
            updatedSyncConfig = updatedCfg,
            auditLogs = auditLogsToImport
        )

        BackupAuditResult(
            isValid = true,
            errors = emptyList(),
            summary = "Respaldo auditado e importado correctamente: ${duenos.size} dueño(s), ${cuentas.size} cuenta(s), ${destinos.size} apartado(s) y ${movimientos.size} movimiento(s)."
        )
    }
}
