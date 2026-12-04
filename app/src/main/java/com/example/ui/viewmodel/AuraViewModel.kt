package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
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
import com.example.data.model.Saldo4D
import com.example.data.model.SyncConfigEntity
import com.example.data.model.isHabilitadaPara
import com.example.data.model.isVisiblePara
import com.example.data.network.CloudflareSyncService
import com.example.data.preferences.OwnerAccountPrefsSnapshot
import com.example.data.preferences.OwnerAccountPrefsStore
import com.example.data.repository.AuraRepository
import com.example.data.repository.BackupAuditResult
import com.example.data.repository.DeleteResolutionMode
import com.example.data.repository.MovementImpactPreview
import com.example.ui.components.getCurrentSystemMonth
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ActiveSheet {
    NONE,
    SPEED_DIAL,
    VISIBLE_ACCOUNTS,
    GASTO_RAPIDO,
    INGRESO,
    MOVER_REASIGNAR,
    CUADRAR,
    EDITAR_MOVIMIENTO,
    NUEVO_DUENO,
    EDITAR_DUENO,
    NUEVA_CUENTA,
    EDITAR_CUENTA,
    NUEVO_PRESUPUESTO,
    EDITAR_PRESUPUESTO,
    NUEVA_CATEGORIA,
    ADMINISTRAR_CATEGORIAS,
    NUEVO_GASTO_FIJO,
    EDITAR_GASTO_FIJO,
    CUENTA_DETALLE,
    PRESUPUESTO_DETALLE,
    GASTOS_FIJOS_LISTA,
    PENDIENTES_LISTA
}

sealed class PendingMovementAction {
    abstract val preview: MovementImpactPreview

    data class Edit(
        val updatedMovimiento: MovimientoEntity,
        override val preview: MovementImpactPreview
    ) : PendingMovementAction()

    data class Cancel(
        val movimientoId: Long,
        val onComplete: ((Boolean) -> Unit)? = null,
        override val preview: MovementImpactPreview
    ) : PendingMovementAction()
}

data class AuraUiState(
    val mesContable: String = getCurrentSystemMonth(),
    val cuentas: List<CuentaResumen> = emptyList(),
    val duenos: List<DuenoResumen> = emptyList(),
    val presupuestos: List<PresupuestoResumen> = emptyList(),
    val categorias: List<CategoriaEntity> = emptyList(),
    val compromisos: List<CompromisoMesEntity> = emptyList(),
    val overdueCompromisos: List<CompromisoMesEntity> = emptyList(),
    val allCompromisos: List<CompromisoMesEntity> = emptyList(),
    val oldestOpenMonth: String? = null,
    val movimientos: List<MovimientoEntity> = emptyList(),
    val gastosFijos: List<GastoFijoEntity> = emptyList(),
    val arqueos: List<ArqueoEntity> = emptyList(),
    val periodos: List<PeriodoContableEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val saldos4D: List<Saldo4D> = emptyList(),
    val deudaCruzada: DeudaCruzada? = null,
    val deudasCruzadas: List<DeudaRelacionDetalle> = emptyList(),
    val patrimonioGlobal: Double = 0.0,
    val saldoCuentasSumadas: Double = 0.0,
    val cuentasActivasSumadasCount: Int = 0,
    val cuentasTotalCount: Int = 0,
    val syncConfig: SyncConfigEntity? = null,
    val isSyncing: Boolean = false,
    val isRefreshing: Boolean = false,
    val ocultarSaldos: Boolean = false,
    val syncStatusMessage: String? = null,
    val syncConnected: Boolean? = null,
    val backupAuditResult: BackupAuditResult? = null,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val moveSheetInitialTab: Int = 0,
    val moveSheetInitialLoanMode: Int = 0,
    val selectedDebtPair: Pair<Long, Long>? = null,
    val selectedCuentaId: Long? = null,
    val selectedPresupuestoId: Long? = null,
    val selectedDuenoIdForEdit: Long? = null,
    val selectedDuenoFilterId: Long? = null,
    val selectedDuenoIdForVisibleAccounts: Long? = null,
    val selectedMovimientoForEdit: MovimientoEntity? = null,
    val selectedGastoFijoForEdit: GastoFijoEntity? = null,
    val pendingMovementAction: PendingMovementAction? = null,
    val toastMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AuraViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("aurafinance_prefs", Context.MODE_PRIVATE)
    private val ownerAccountPrefs = OwnerAccountPrefsStore(prefs)
    private val db = AppDatabase.getDatabase(application)
    val repository = AuraRepository(db.auraDao(), ownerAccountPrefs)
    private val syncService = CloudflareSyncService()

    private val mesFlow = MutableStateFlow(getCurrentSystemMonth())
    private val _uiState = MutableStateFlow(
        AuraUiState(
            mesContable = getCurrentSystemMonth(),
            ocultarSaldos = prefs.getBoolean("ocultar_saldos", false)
        )
    )
    val uiState: StateFlow<AuraUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val demoPurged = prefs.getBoolean("demo_data_purged_v2", false)
            if (!demoPurged) {
                val wasSeeded = prefs.getBoolean("seeded_once", false)
                val purged = repository.purgeDemoDataIfPresent(forceIfSeeded = wasSeeded)
                if (purged) {
                    _uiState.update {
                        it.copy(
                            selectedDuenoFilterId = null,
                            selectedCuentaId = null,
                            selectedPresupuestoId = null,
                            syncStatusMessage = null,
                            syncConnected = null,
                            activeSheet = ActiveSheet.NONE
                        )
                    }
                }
                prefs.edit().putBoolean("demo_data_purged_v2", true).remove("seeded_once").apply()
            }
            repository.ensureInitialized()
        }

        viewModelScope.launch {
            val catalogFlow = combine(
                repository.cuentas,
                repository.duenos,
                repository.destinos,
                repository.categorias,
                repository.gastosFijos
            ) { cuentas, duenos, destinos, categorias, gastosFijos ->
                CatalogSnapshot(cuentas, duenos, destinos, categorias, gastosFijos)
            }

            val ledgerFlow = combine(
                mesFlow,
                repository.getAllMovimientos(),
                repository.allCompromisos,
                repository.arqueos,
                repository.periodos
            ) { mes, movs, allComps, arqueos, periodos ->
                LedgerSnapshot(mes, movs, allComps, arqueos, periodos)
            }

            combine(
                catalogFlow,
                ledgerFlow,
                repository.syncConfig,
                repository.auditLogs,
                ownerAccountPrefs.flow
            ) { cat, ledger, config, auditLogs, prefsSnapshot ->
                FullSnapshot(cat, ledger, config, auditLogs, prefsSnapshot)
            }.collect { (cat, ledger, config, auditLogs, prefsSnapshot) ->
                val paridad = config?.paridadUsdMxn ?: 20.45
                val baseCurrency = config?.divisaBase ?: "MXN"
                val monthComps = ledger.allCompromisos.filter { it.mesContable == ledger.mes }
                val overdueComps = ledger.allCompromisos
                    .filter { it.estado == "PENDIENTE" && it.mesContable < ledger.mes }
                    .sortedWith(compareBy({ it.mesContable }, { it.diaVencimiento }))

                val monthRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
                val closedSet = ledger.periodos.filter { it.estado == "CERRADO" }.map { it.mesContable }.toSet()
                val oldestOpen = buildSet {
                    ledger.periodos.forEach { if (it.mesContable.matches(monthRegex)) add(it.mesContable) }
                    ledger.movimientos.forEach { if (it.mesContable.matches(monthRegex)) add(it.mesContable) }
                    ledger.allCompromisos.forEach { if (it.mesContable.matches(monthRegex)) add(it.mesContable) }
                }.filter { it <= ledger.mes && it !in closedSet }.minOrNull()

                val saldos4D = repository.calculateSaldos4D(ledger.movimientos)
                val cuentasRes = repository.calculateCuentasResumen(
                    cuentas = cat.cuentas,
                    saldos4D = saldos4D,
                    compromisos = monthComps,
                    duenos = cat.duenos,
                    prefsSnapshot = prefsSnapshot
                )
                val presupuestosRes = repository.calculatePresupuestosResumen(
                    cat.destinos,
                    cat.duenos,
                    cat.cuentas,
                    saldos4D,
                    ledger.movimientos,
                    ledger.mes,
                    paridadUsdMxn = paridad,
                    baseCurrency = baseCurrency,
                    prefsSnapshot = prefsSnapshot
                )
                val duenosRes = repository.calculateDuenosResumen(
                    cat.duenos,
                    cat.cuentas,
                    saldos4D,
                    monthComps,
                    ledger.movimientos,
                    presupuestosRes,
                    ledger.mes,
                    paridadUsdMxn = paridad,
                    baseCurrency = baseCurrency,
                    prefsSnapshot = prefsSnapshot
                )
                val cuentasEntityMap = cat.cuentas.associateBy { it.id }
                val deudasCruzadas = repository.calculateDeudasCruzadasDetalle(
                    movimientos = ledger.movimientos,
                    duenos = cat.duenos,
                    cuentasMap = cuentasEntityMap,
                    paridadUsdMxn = paridad,
                    baseCurrency = baseCurrency
                )
                val deuda = deudasCruzadas.firstOrNull()?.let { top ->
                    DeudaCruzada(
                        duenoDeudorId = top.duenoDeudorId,
                        duenoDeudorNombre = top.duenoDeudorNombre,
                        duenoAcreedorId = top.duenoAcreedorId,
                        duenoAcreedorNombre = top.duenoAcreedorNombre,
                        montoTotal = top.montoPendiente,
                        descripcion = top.descripcionReciente
                    )
                }

                val saldoSumadas = repository.calculatePatrimonioGlobal(
                    cuentas = cat.cuentas,
                    saldos4D = saldos4D,
                    paridadUsdMxn = paridad,
                    baseCurrency = baseCurrency,
                    prefsSnapshot = prefsSnapshot
                )
                val patrimonioGlobal = saldoSumadas

                _uiState.update { current ->
                    val regularOwners = duenosRes.filter { !it.dueno.esFondoAhorro }
                    val validFilterId = if (current.selectedDuenoFilterId != null &&
                        duenosRes.any { it.dueno.id == current.selectedDuenoFilterId }
                    ) {
                        current.selectedDuenoFilterId
                    } else {
                        regularOwners.firstOrNull()?.dueno?.id ?: duenosRes.firstOrNull()?.dueno?.id
                    }
                    val activeFilterOwner = duenosRes.find { it.dueno.id == validFilterId } ?: duenosRes.firstOrNull()

                    current.copy(
                        mesContable = ledger.mes,
                        cuentas = cuentasRes,
                        duenos = duenosRes,
                        presupuestos = presupuestosRes,
                        categorias = cat.categorias,
                        compromisos = monthComps,
                        overdueCompromisos = overdueComps,
                        allCompromisos = ledger.allCompromisos,
                        oldestOpenMonth = oldestOpen,
                        movimientos = ledger.movimientos,
                        gastosFijos = cat.gastosFijos,
                        arqueos = ledger.arqueos,
                        periodos = ledger.periodos,
                        auditLogs = auditLogs,
                        saldos4D = saldos4D,
                        deudaCruzada = deuda,
                        deudasCruzadas = deudasCruzadas,
                        patrimonioGlobal = patrimonioGlobal,
                        saldoCuentasSumadas = saldoSumadas,
                        cuentasActivasSumadasCount = activeFilterOwner?.cuentasActivasSumadasCount
                            ?: cuentasRes.count { it.isVisiblePara(validFilterId) && it.isHabilitadaPara(validFilterId) },
                        cuentasTotalCount = activeFilterOwner?.cuentasCount ?: cuentasRes.size,
                        syncConfig = config,
                        selectedDuenoFilterId = validFilterId
                    )
                }
            }
        }
    }

    private data class CatalogSnapshot(
        val cuentas: List<CuentaEntity>,
        val duenos: List<DuenoEntity>,
        val destinos: List<DestinoEntity>,
        val categorias: List<CategoriaEntity>,
        val gastosFijos: List<GastoFijoEntity>
    )

    private data class FullSnapshot(
        val cat: CatalogSnapshot,
        val ledger: LedgerSnapshot,
        val config: SyncConfigEntity?,
        val auditLogs: List<AuditLogEntity>,
        val prefsSnapshot: OwnerAccountPrefsSnapshot
    )

    private data class LedgerSnapshot(
        val mes: String,
        val movimientos: List<MovimientoEntity>,
        val allCompromisos: List<CompromisoMesEntity>,
        val arqueos: List<ArqueoEntity>,
        val periodos: List<PeriodoContableEntity>
    )

    fun openSheet(
        sheet: ActiveSheet,
        cuentaId: Long? = null,
        presupuestoId: Long? = null,
        duenoId: Long? = null
    ) {
        _uiState.update {
            it.copy(
                activeSheet = sheet,
                selectedCuentaId = cuentaId ?: it.selectedCuentaId,
                selectedPresupuestoId = presupuestoId ?: it.selectedPresupuestoId,
                selectedDuenoIdForEdit = duenoId ?: it.selectedDuenoIdForEdit,
                selectedDuenoIdForVisibleAccounts = if (sheet == ActiveSheet.VISIBLE_ACCOUNTS) {
                    duenoId
                        ?: it.selectedDuenoFilterId
                        ?: it.duenos.firstOrNull { d -> !d.dueno.esFondoAhorro }?.dueno?.id
                        ?: it.duenos.firstOrNull()?.dueno?.id
                } else {
                    it.selectedDuenoIdForVisibleAccounts
                }
            )
        }
    }

    fun openEditMovimiento(movimiento: MovimientoEntity) {
        _uiState.update {
            it.copy(
                selectedMovimientoForEdit = movimiento,
                activeSheet = ActiveSheet.EDITAR_MOVIMIENTO
            )
        }
    }

    fun openEditGastoFijo(gastoFijo: GastoFijoEntity) {
        _uiState.update {
            it.copy(
                selectedGastoFijoForEdit = gastoFijo,
                activeSheet = ActiveSheet.EDITAR_GASTO_FIJO
            )
        }
    }

    fun openMoveOrLoanSheet(
        initialTab: Int = 0,
        loanMode: Int = 0,
        debtPair: Pair<Long, Long>? = null
    ) {
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.MOVER_REASIGNAR,
                moveSheetInitialTab = initialTab,
                moveSheetInitialLoanMode = loanMode,
                selectedDebtPair = debtPair
            )
        }
    }

    fun closeSheet() {
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.NONE,
                selectedMovimientoForEdit = null,
                selectedGastoFijoForEdit = null
            )
        }
    }

    fun setDuenoFilter(duenoId: Long?) {
        _uiState.update { it.copy(selectedDuenoFilterId = duenoId) }
    }

    fun setMesContable(mes: String) {
        val currentSystem = getCurrentSystemMonth()
        val bounded = if (mes > currentSystem) currentSystem else mes
        mesFlow.value = bounded
        _uiState.update { it.copy(mesContable = bounded) }
    }

    fun toggleOcultarSaldos() {
        setOcultarSaldos(!_uiState.value.ocultarSaldos)
    }

    fun setOcultarSaldos(hidden: Boolean) {
        prefs.edit().putBoolean("ocultar_saldos", hidden).apply()
        _uiState.update { it.copy(ocultarSaldos = hidden) }
    }

    fun toggleCuentaVisibility(cuentaId: Long, visible: Boolean, duenoId: Long? = null) {
        viewModelScope.launch {
            repository.updateCuentaVisibility(cuentaId, visible, duenoId)
        }
    }

    fun toggleCuentaHabilitada(cuentaId: Long, habilitada: Boolean, duenoId: Long? = null) {
        viewModelScope.launch {
            repository.updateCuentaHabilitada(cuentaId, habilitada, duenoId)
            val duenoNombre = duenoId?.let { id ->
                _uiState.value.duenos.find { it.dueno.id == id }?.dueno?.nombre
            }
            val msg = if (duenoNombre != null) {
                if (habilitada) "Cuenta habilitada para $duenoNombre" else "Cuenta desactivada para $duenoNombre"
            } else {
                if (habilitada) "Cuenta habilitada" else "Cuenta desactivada"
            }
            showToast(msg)
            triggerAutoSyncIfEnabled()
        }
    }

    fun updateCuentasVisibility(visibilityMap: Map<Long, Boolean>, duenoId: Long? = null) {
        viewModelScope.launch {
            repository.updateCuentasVisibility(visibilityMap, duenoId)
            closeSheet()
            showToast("Cuentas visibles actualizadas")
            triggerAutoSyncIfEnabled()
        }
    }

    private fun todayDateStr(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun resolveMesContableForFecha(fecha: String): String {
        val trimmed = fecha.trim()
        return if (trimmed.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
            trimmed.substring(0, 7)
        } else {
            _uiState.value.mesContable
        }
    }

    fun registrarGasto(
        cuentaOrigenId: Long,
        duenoOrigenId: Long,
        destinoOrigenId: Long,
        categoriaId: Long,
        monto: Double,
        descripcion: String,
        usarPrestamo: Boolean = false,
        duenoRespaldoId: Long? = null,
        destinoRespaldoId: Long? = null,
        fecha: String = todayDateStr()
    ) {
        viewModelScope.launch {
            val res = repository.registrarGasto(
                fecha = fecha,
                mesContable = resolveMesContableForFecha(fecha),
                cuentaOrigenId = cuentaOrigenId,
                duenoOrigenId = duenoOrigenId,
                destinoOrigenId = destinoOrigenId,
                categoriaId = categoriaId,
                monto = monto,
                descripcion = descripcion,
                usarPrestamoSiNoAlcanza = usarPrestamo,
                duenoRespaldoId = duenoRespaldoId,
                destinoRespaldoId = destinoRespaldoId
            )
            res.onSuccess {
                closeSheet()
                showToast("Gasto registrado con éxito")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo registrar el gasto")
            }
        }
    }

    fun registrarIngresoDividido(
        cuentaDestinoId: Long,
        duenoDestinoId: Long,
        categoriaId: Long,
        descripcion: String,
        asignaciones: List<Pair<Long, Double>>,
        fecha: String = todayDateStr()
    ) {
        viewModelScope.launch {
            val res = repository.registrarIngresoDividido(
                fecha = fecha,
                mesContable = resolveMesContableForFecha(fecha),
                cuentaDestinoId = cuentaDestinoId,
                duenoDestinoId = duenoDestinoId,
                categoriaId = categoriaId,
                descripcion = descripcion,
                asignaciones = asignaciones
            )
            res.onSuccess {
                closeSheet()
                showToast("Ingreso distribuido con éxito")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo registrar el ingreso")
            }
        }
    }

    fun moverEntreCuentas(
        cuentaOrigenId: Long,
        cuentaDestinoId: Long,
        duenoId: Long,
        destinoOrigenId: Long,
        destinoDestinoId: Long,
        montoOrigen: Double,
        montoDestino: Double,
        tipoCambio: Double = 1.0,
        descripcion: String,
        fecha: String = todayDateStr()
    ) {
        viewModelScope.launch {
            val res = repository.moverEntreCuentas(
                fecha = fecha,
                mesContable = resolveMesContableForFecha(fecha),
                cuentaOrigenId = cuentaOrigenId,
                cuentaDestinoId = cuentaDestinoId,
                duenoId = duenoId,
                destinoOrigenId = destinoOrigenId,
                destinoDestinoId = destinoDestinoId,
                montoOrigen = montoOrigen,
                montoDestino = montoDestino,
                tipoCambio = tipoCambio,
                descripcion = descripcion
            )
            res.onSuccess {
                closeSheet()
                showToast("Transferencia registrada con éxito")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo registrar la transferencia")
            }
        }
    }

    fun reasignarPresupuesto(
        cuentaId: Long,
        duenoId: Long,
        destinoOrigenId: Long,
        destinoDestinoId: Long,
        monto: Double,
        descripcion: String,
        fecha: String = todayDateStr()
    ) {
        viewModelScope.launch {
            val res = repository.reasignarPresupuesto(
                fecha = fecha,
                mesContable = resolveMesContableForFecha(fecha),
                cuentaId = cuentaId,
                duenoId = duenoId,
                destinoOrigenId = destinoOrigenId,
                destinoDestinoId = destinoDestinoId,
                monto = monto,
                descripcion = descripcion
            )
            res.onSuccess {
                closeSheet()
                showToast("Reasignación completada")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo reasignar el apartado")
            }
        }
    }

    fun cuadrarCuenta(
        cuentaId: Long,
        saldoTeorico: Double,
        saldoFisicoReal: Double,
        duenoAbsorbeId: Long,
        destinoAbsorbeId: Long,
        nota: String?,
        fecha: String = todayDateStr()
    ) {
        viewModelScope.launch {
            val res = repository.cuadrarCuenta(
                cuentaId = cuentaId,
                mesContable = resolveMesContableForFecha(fecha),
                saldoTeorico = saldoTeorico,
                saldoFisicoReal = saldoFisicoReal,
                duenoAbsorbeId = duenoAbsorbeId,
                destinoAbsorbeId = destinoAbsorbeId,
                nota = nota,
                fecha = fecha
            )
            res.onSuccess {
                closeSheet()
                showToast("Cuenta cuadrada con éxito")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo cuadrar la cuenta")
            }
        }
    }

    fun pagarCompromiso(compromisoId: Long) {
        viewModelScope.launch {
            val state = _uiState.value
            val comp = state.allCompromisos.find { it.id == compromisoId }
                ?: state.compromisos.find { it.id == compromisoId }
            val today = todayDateStr()
            val todayMes = today.substring(0, 7)
            val isOriginClosed = comp != null && com.example.ui.components.isMesCerrado(comp.mesContable, state.periodos)
            val isDifferentMonth = comp != null && comp.mesContable != state.mesContable
            val targetMes = if (isOriginClosed || isDifferentMonth || com.example.ui.components.isMesCerrado(state.mesContable, state.periodos)) {
                todayMes
            } else {
                state.mesContable
            }
            val targetFecha = if (targetMes == todayMes) {
                today
            } else {
                com.example.ui.components.defaultDateForMes(targetMes)
            }
            val res = repository.pagarCompromiso(compromisoId, targetMes, fecha = targetFecha)
            res.onSuccess {
                showToast("Compromiso liquidado exitosamente")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo pagar el compromiso")
            }
        }
    }

    fun registrarPrestamoEntreDuenos(
        duenoAcreedorId: Long,
        cuentaAcreedorId: Long,
        destinoAcreedorId: Long,
        duenoDeudorId: Long,
        monto: Double,
        gastoDirecto: Boolean,
        cuentaDeudorId: Long? = null,
        destinoDeudorId: Long? = null,
        categoriaId: Long? = null,
        descripcion: String = "",
        fecha: String = todayDateStr()
    ) {
        viewModelScope.launch {
            val res = repository.registrarPrestamoEntreDuenos(
                fecha = fecha,
                mesContable = resolveMesContableForFecha(fecha),
                duenoAcreedorId = duenoAcreedorId,
                cuentaAcreedorId = cuentaAcreedorId,
                destinoAcreedorId = destinoAcreedorId,
                duenoDeudorId = duenoDeudorId,
                monto = monto,
                gastoDirecto = gastoDirecto,
                cuentaDeudorId = cuentaDeudorId,
                destinoDeudorId = destinoDeudorId,
                categoriaId = categoriaId,
                descripcion = descripcion
            )
            res.onSuccess {
                closeSheet()
                showToast("Préstamo y recordatorio registrados")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo registrar el préstamo")
            }
        }
    }

    fun abonarDeudaCruzada(
        duenoDeudorId: Long,
        cuentaOrigenId: Long,
        destinoOrigenId: Long,
        duenoAcreedorId: Long,
        cuentaDestinoId: Long,
        destinoDestinoId: Long,
        montoSalida: Double,
        descripcion: String = "",
        fecha: String = todayDateStr()
    ) {
        viewModelScope.launch {
            val res = repository.abonarDeudaCruzada(
                fecha = fecha,
                mesContable = resolveMesContableForFecha(fecha),
                duenoDeudorId = duenoDeudorId,
                cuentaOrigenId = cuentaOrigenId,
                destinoOrigenId = destinoOrigenId,
                duenoAcreedorId = duenoAcreedorId,
                cuentaDestinoId = cuentaDestinoId,
                destinoDestinoId = destinoDestinoId,
                montoSalida = montoSalida,
                descripcion = descripcion
            )
            res.onSuccess {
                closeSheet()
                showToast("Devolución registrada con éxito")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo registrar la devolución")
            }
        }
    }

    fun condonarDeudaCruzada(
        duenoDeudorId: Long,
        duenoAcreedorId: Long,
        monto: Double,
        descripcion: String = "Condonación y compensación por acuerdo",
        fecha: String = todayDateStr()
    ) {
        viewModelScope.launch {
            val res = repository.condonarDeudaCruzada(
                duenoDeudorId = duenoDeudorId,
                duenoAcreedorId = duenoAcreedorId,
                monto = monto,
                mesContable = resolveMesContableForFecha(fecha),
                descripcion = descripcion,
                fecha = fecha
            )
            res.onSuccess {
                closeSheet()
                showToast("Deuda condonada por acuerdo")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo condonar la deuda")
            }
        }
    }

    fun liquidarDeudaCruzada() {
        val deuda = _uiState.value.deudaCruzada ?: return
        condonarDeudaCruzada(
            duenoDeudorId = deuda.duenoDeudorId,
            duenoAcreedorId = deuda.duenoAcreedorId,
            monto = deuda.montoTotal,
            descripcion = "Liquidación y compensación de deuda cruzada"
        )
    }

    fun requestUpdateMovimiento(updated: MovimientoEntity) {
        viewModelScope.launch {
            val previewRes = repository.previewUpdateMovimiento(updated)
            previewRes.onSuccess { preview ->
                if (preview.isBlocked) {
                    showToast(preview.blockReason ?: "No se puede editar este movimiento")
                } else if (preview.requiresDoubleConfirm) {
                    _uiState.update {
                        it.copy(pendingMovementAction = PendingMovementAction.Edit(updated, preview))
                    }
                } else {
                    repository.updateMovimiento(updated, forceAllowNegative = false)
                        .onSuccess {
                            closeSheet()
                            showToast("Movimiento actualizado con éxito")
                            triggerAutoSyncIfEnabled()
                        }
                        .onFailure { err ->
                            showToast(err.message ?: "No se pudo actualizar el movimiento")
                        }
                }
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo validar el movimiento")
            }
        }
    }

    fun requestCancelMovement(movimientoId: Long, onComplete: ((Boolean) -> Unit)? = null) {
        viewModelScope.launch {
            val previewRes = repository.previewCancelarMovimiento(movimientoId)
            previewRes.onSuccess { preview ->
                if (preview.isBlocked) {
                    showToast(preview.blockReason ?: "No se puede cancelar este movimiento")
                    onComplete?.invoke(false)
                } else if (preview.requiresDoubleConfirm) {
                    _uiState.update {
                        it.copy(
                            pendingMovementAction = PendingMovementAction.Cancel(movimientoId, onComplete, preview)
                        )
                    }
                } else {
                    repository.cancelarMovimiento(movimientoId, forceAllowNegative = false)
                        .onSuccess {
                            showToast("Movimiento cancelado y fondos revertidos")
                            triggerAutoSyncIfEnabled()
                            onComplete?.invoke(true)
                        }
                        .onFailure { err ->
                            showToast(err.message ?: "No se pudo cancelar el movimiento")
                            onComplete?.invoke(false)
                        }
                }
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo validar la cancelación")
                onComplete?.invoke(false)
            }
        }
    }

    fun confirmPendingMovementActionForce() {
        val pending = _uiState.value.pendingMovementAction ?: return
        _uiState.update { it.copy(pendingMovementAction = null) }
        viewModelScope.launch {
            when (pending) {
                is PendingMovementAction.Edit -> {
                    repository.updateMovimiento(pending.updatedMovimiento, forceAllowNegative = true)
                        .onSuccess {
                            closeSheet()
                            showToast("Movimiento actualizado (saldo negativo aceptado)")
                            triggerAutoSyncIfEnabled()
                        }
                        .onFailure { err ->
                            showToast(err.message ?: "No se pudo actualizar el movimiento")
                        }
                }
                is PendingMovementAction.Cancel -> {
                    repository.cancelarMovimiento(pending.movimientoId, forceAllowNegative = true)
                        .onSuccess {
                            showToast("Movimiento cancelado (saldo negativo aceptado)")
                            triggerAutoSyncIfEnabled()
                            pending.onComplete?.invoke(true)
                        }
                        .onFailure { err ->
                            showToast(err.message ?: "No se pudo cancelar el movimiento")
                            pending.onComplete?.invoke(false)
                        }
                }
            }
        }
    }

    fun dismissPendingMovementAction() {
        val pending = _uiState.value.pendingMovementAction
        if (pending is PendingMovementAction.Cancel) {
            pending.onComplete?.invoke(false)
        }
        _uiState.update { it.copy(pendingMovementAction = null) }
    }

    fun cancelarMovimiento(movimientoId: Long, onComplete: ((Boolean) -> Unit)? = null) {
        requestCancelMovement(movimientoId, onComplete)
    }

    fun cerrarMesContable(targetMes: String = _uiState.value.mesContable) {
        viewModelScope.launch {
            val res = repository.cerrarMesContable(targetMes)
            res.onSuccess { msg ->
                showToast(msg)
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo cerrar el mes")
            }
        }
    }

    fun testCloudflareConnection(overrideUrl: String? = null, overrideToken: String? = null) {
        viewModelScope.launch {
            val cfg = _uiState.value.syncConfig
            val url = overrideUrl ?: cfg?.workerUrl.orEmpty()
            val token = overrideToken ?: cfg?.apiSecretToken.orEmpty()
            _uiState.update { it.copy(isSyncing = true, syncStatusMessage = "Conectando al Worker D1...") }

            val result = syncService.testConnection(url, token)
            _uiState.update {
                it.copy(
                    isSyncing = false,
                    syncConnected = result.success,
                    syncStatusMessage = result.message
                )
            }
            showToast(result.message)
        }
    }

    fun executeCloudflareSync(silent: Boolean = false) {
        viewModelScope.launch {
            val cfg = _uiState.value.syncConfig
            val url = cfg?.workerUrl.orEmpty()
            val dbId = cfg?.databaseId.orEmpty()
            val token = cfg?.apiSecretToken.orEmpty()

            if (!silent) {
                _uiState.update { it.copy(isSyncing = true, syncStatusMessage = "Sincronizando libro mayor...") }
            }

            val result = syncService.syncLedger(
                workerUrl = url,
                databaseId = dbId,
                apiToken = token,
                periodos = repository.periodos.first(),
                cuentas = repository.cuentas.first(),
                duenos = repository.duenos.first(),
                destinos = repository.destinos.first(),
                categorias = repository.categorias.first(),
                movimientos = repository.getAllMovimientos().first(),
                gastosFijos = repository.gastosFijos.first(),
                compromisos = repository.allCompromisos.first(),
                arqueos = repository.arqueos.first()
            )

            if (result.success) {
                val nowTime = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
                val updated = (cfg ?: SyncConfigEntity()).copy(ultimaSincronizacion = nowTime)
                repository.saveSyncConfig(updated)
            }

            _uiState.update {
                it.copy(
                    isSyncing = false,
                    syncConnected = result.success,
                    syncStatusMessage = result.message
                )
            }
            if (!silent) {
                showToast(result.message)
            }
        }
    }

    fun pullToRefresh() {
        viewModelScope.launch {
            val cfg = _uiState.value.syncConfig
            val url = cfg?.workerUrl.orEmpty()
            val dbId = cfg?.databaseId.orEmpty()
            val token = cfg?.apiSecretToken.orEmpty()

            _uiState.update { it.copy(isRefreshing = true) }

            if (url.isNotBlank() && token.isNotBlank()) {
                val result = syncService.syncLedger(
                    workerUrl = url,
                    databaseId = dbId,
                    apiToken = token,
                    periodos = repository.periodos.first(),
                    cuentas = repository.cuentas.first(),
                    duenos = repository.duenos.first(),
                    destinos = repository.destinos.first(),
                    categorias = repository.categorias.first(),
                    movimientos = repository.getAllMovimientos().first(),
                    gastosFijos = repository.gastosFijos.first(),
                    compromisos = repository.allCompromisos.first(),
                    arqueos = repository.arqueos.first()
                )
                if (result.success) {
                    val nowTime = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
                    val updated = (cfg ?: SyncConfigEntity()).copy(ultimaSincronizacion = nowTime)
                    repository.saveSyncConfig(updated)
                }
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        syncConnected = result.success,
                        syncStatusMessage = result.message
                    )
                }
                showToast(result.message)
            } else {
                delay(350)
                _uiState.update { it.copy(isRefreshing = false) }
                showToast("Saldos locales actualizados")
            }
        }
    }

    private fun triggerAutoSyncIfEnabled() {
        val cfg = _uiState.value.syncConfig ?: return
        if (cfg.syncAutomatica && cfg.workerUrl.isNotBlank() && cfg.apiSecretToken.isNotBlank()) {
            executeCloudflareSync(silent = true)
        }
    }

    fun saveSyncConfig(
        workerUrl: String,
        dbId: String,
        token: String,
        usdMxn: Double,
        syncAutomatica: Boolean? = null
    ) {
        viewModelScope.launch {
            val current = _uiState.value.syncConfig ?: SyncConfigEntity()
            val newConfig = current.copy(
                workerUrl = workerUrl.trim(),
                databaseId = dbId.trim(),
                apiSecretToken = token.trim(),
                paridadUsdMxn = usdMxn,
                syncAutomatica = syncAutomatica ?: current.syncAutomatica
            )
            repository.saveSyncConfig(newConfig)
            showToast("Configuración de Cloudflare guardada")
        }
    }

    fun updatePreferences(
        divisaBase: String? = null,
        paridadUsdMxn: Double? = null,
        temaOscuro: Boolean? = null,
        bloqueoBiometrico: Boolean? = null,
        diaRecordatorioCierre: Int? = null,
        syncAutomatica: Boolean? = null
    ) {
        viewModelScope.launch {
            val current = _uiState.value.syncConfig ?: SyncConfigEntity()
            val updated = current.copy(
                divisaBase = divisaBase ?: current.divisaBase,
                paridadUsdMxn = paridadUsdMxn ?: current.paridadUsdMxn,
                temaOscuro = temaOscuro ?: current.temaOscuro,
                bloqueoBiometrico = bloqueoBiometrico ?: current.bloqueoBiometrico,
                diaRecordatorioCierre = diaRecordatorioCierre ?: current.diaRecordatorioCierre,
                syncAutomatica = syncAutomatica ?: current.syncAutomatica
            )
            repository.saveSyncConfig(updated)
        }
    }

    fun createDueno(nombre: String, esFondoAhorro: Boolean, colorHex: String) {
        viewModelScope.launch {
            val res = repository.insertDueno(nombre, esFondoAhorro, colorHex)
            res.onSuccess { newId ->
                _uiState.update { it.copy(selectedDuenoFilterId = if (!esFondoAhorro) newId else it.selectedDuenoFilterId) }
                closeSheet()
                showToast("Dueño '$nombre' creado")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo crear el dueño")
            }
        }
    }

    fun updateDueno(duenoId: Long, nombre: String, esFondoAhorro: Boolean, colorHex: String) {
        viewModelScope.launch {
            val res = repository.updateDueno(duenoId, nombre, esFondoAhorro, colorHex, _uiState.value.mesContable)
            res.onSuccess {
                closeSheet()
                showToast("Dueño actualizado")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo actualizar el dueño")
            }
        }
    }

    fun deleteDueno(duenoId: Long) = deleteDuenoWithOption(duenoId, DeleteResolutionMode.ONLY_IF_EMPTY, null)

    fun deleteDuenoWithOption(
        duenoId: Long,
        mode: DeleteResolutionMode,
        targetDuenoId: Long?
    ) {
        viewModelScope.launch {
            val res = repository.deleteDuenoWithOption(
                duenoId = duenoId,
                mode = mode,
                targetDuenoId = targetDuenoId,
                mesContable = _uiState.value.mesContable
            )
            res.onSuccess {
                _uiState.update { current ->
                    val nextFilter = if (current.selectedDuenoFilterId == duenoId) {
                        targetDuenoId ?: current.duenos.firstOrNull { it.dueno.id != duenoId }?.dueno?.id
                    } else current.selectedDuenoFilterId
                    current.copy(selectedDuenoFilterId = nextFilter)
                }
                closeSheet()
                val msg = when (mode) {
                    DeleteResolutionMode.TRANSFER -> "Dueño eliminado y recursos traspasados"
                    DeleteResolutionMode.WRITE_OFF -> "Dueño eliminado con baja definitiva"
                    DeleteResolutionMode.ONLY_IF_EMPTY -> "Dueño eliminado"
                }
                showToast(msg)
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo eliminar el dueño")
            }
        }
    }

    fun createCuenta(
        nombre: String,
        tipo: String,
        moneda: String,
        saldoInicial: Double,
        duenoId: Long,
        acreedorDuenoId: Long? = null,
        acreedorCuentaId: Long? = null,
        acreedorDestinoId: Long? = null
    ) {
        viewModelScope.launch {
            val res = repository.insertCuenta(
                nombre = nombre,
                tipo = tipo,
                moneda = moneda,
                saldoInicial = saldoInicial,
                duenoId = duenoId,
                mesContable = _uiState.value.mesContable,
                acreedorDuenoId = acreedorDuenoId,
                acreedorCuentaId = acreedorCuentaId,
                acreedorDestinoId = acreedorDestinoId
            )
            res.onSuccess {
                closeSheet()
                val msg = if (saldoInicial < 0.0) {
                    "Cuenta '$nombre' creada con deuda registrada en Mover / Préstamo"
                } else {
                    "Cuenta '$nombre' creada"
                }
                showToast(msg)
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo crear la cuenta")
            }
        }
    }

    fun createCuentaCompartida(
        nombre: String,
        tipo: String,
        moneda: String,
        aportes: List<Pair<Long, Double>>,
        duenoPrincipalId: Long? = null
    ) {
        viewModelScope.launch {
            val res = repository.insertCuentaCompartida(
                nombre = nombre,
                tipo = tipo,
                moneda = moneda,
                aportes = aportes,
                duenoPrincipalId = duenoPrincipalId,
                mesContable = _uiState.value.mesContable
            )
            res.onSuccess {
                closeSheet()
                showToast("Cuenta compartida '$nombre' creada")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo crear la cuenta compartida")
            }
        }
    }

    fun vincularDuenoACuenta(
        cuentaId: Long,
        duenoId: Long,
        monto: Double,
        cuentaOrigenId: Long? = null,
        destinoOrigenId: Long? = null,
        categoriaId: Long? = null,
        descripcion: String = ""
    ) {
        viewModelScope.launch {
            val res = repository.vincularDuenoACuenta(
                cuentaId = cuentaId,
                duenoId = duenoId,
                monto = monto,
                mesContable = _uiState.value.mesContable,
                cuentaOrigenId = cuentaOrigenId,
                destinoOrigenId = destinoOrigenId,
                categoriaId = categoriaId,
                descripcion = descripcion
            )
            res.onSuccess {
                showToast("Dueño vinculado a la cuenta")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo vincular el dueño")
            }
        }
    }

    fun updateCuenta(cuentaId: Long, nombre: String, tipo: String, moneda: String, duenoPrincipalId: Long) {
        viewModelScope.launch {
            val res = repository.updateCuenta(cuentaId, nombre, tipo, moneda, duenoPrincipalId, _uiState.value.mesContable)
            res.onSuccess {
                closeSheet()
                showToast("Cuenta actualizada")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo actualizar la cuenta")
            }
        }
    }

    fun deleteCuenta(cuentaId: Long) = deleteCuentaWithOption(cuentaId, DeleteResolutionMode.ONLY_IF_EMPTY, null)

    fun deleteCuentaWithOption(
        cuentaId: Long,
        mode: DeleteResolutionMode,
        targetCuentaId: Long?
    ) {
        viewModelScope.launch {
            val res = repository.deleteCuentaWithOption(
                cuentaId = cuentaId,
                mode = mode,
                targetCuentaId = targetCuentaId,
                mesContable = _uiState.value.mesContable
            )
            res.onSuccess {
                _uiState.update { current ->
                    current.copy(selectedCuentaId = if (current.selectedCuentaId == cuentaId) null else current.selectedCuentaId)
                }
                closeSheet()
                val msg = when (mode) {
                    DeleteResolutionMode.TRANSFER -> "Cuenta eliminada y fondos transferidos"
                    DeleteResolutionMode.WRITE_OFF -> "Cuenta eliminada con baja definitiva"
                    DeleteResolutionMode.ONLY_IF_EMPTY -> "Cuenta eliminada"
                }
                showToast(msg)
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo eliminar la cuenta")
            }
        }
    }

    fun createDestino(duenoId: Long, nombre: String, icono: String, cuentaOrigenId: Long?, montoApartar: Double) {
        viewModelScope.launch {
            val res = repository.insertDestino(duenoId, nombre, icono, cuentaOrigenId, montoApartar, _uiState.value.mesContable)
            res.onSuccess {
                closeSheet()
                showToast("Apartado '$nombre' creado")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo crear el apartado")
            }
        }
    }

    fun createDestinoMultifuente(
        duenoId: Long,
        nombre: String,
        icono: String,
        asignacionesPorCuenta: List<Pair<Long, Double>>,
        montoTotalEsperadoBase: Double?
    ) {
        viewModelScope.launch {
            val res = repository.insertDestinoMultifuente(
                duenoId = duenoId,
                nombre = nombre,
                icono = icono,
                asignacionesPorCuenta = asignacionesPorCuenta,
                mesContable = _uiState.value.mesContable,
                montoTotalEsperadoBase = montoTotalEsperadoBase
            )
            res.onSuccess {
                closeSheet()
                val sourceMsg = if (asignacionesPorCuenta.size > 1) " desde ${asignacionesPorCuenta.size} cuentas" else ""
                showToast("Apartado '$nombre' creado$sourceMsg")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo crear el apartado")
            }
        }
    }

    fun updateDestino(destinoId: Long, nombre: String, icono: String) {
        viewModelScope.launch {
            val res = repository.updateDestino(destinoId, nombre, icono, _uiState.value.mesContable)
            res.onSuccess {
                openSheet(ActiveSheet.PRESUPUESTO_DETALLE, presupuestoId = destinoId)
                showToast("Apartado actualizado")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo actualizar el apartado")
            }
        }
    }

    fun deleteDestino(destinoId: Long) = deleteDestinoWithOption(destinoId, DeleteResolutionMode.ONLY_IF_EMPTY, null)

    fun deleteDestinoWithOption(
        destinoId: Long,
        mode: DeleteResolutionMode,
        targetDestinoId: Long?
    ) {
        viewModelScope.launch {
            val res = repository.deleteDestinoWithOption(
                destinoId = destinoId,
                mode = mode,
                targetDestinoId = targetDestinoId,
                mesContable = _uiState.value.mesContable
            )
            res.onSuccess {
                _uiState.update { current ->
                    current.copy(
                        selectedPresupuestoId = if (current.selectedPresupuestoId == destinoId) null else current.selectedPresupuestoId
                    )
                }
                closeSheet()
                val msg = when (mode) {
                    DeleteResolutionMode.TRANSFER -> "Apartado eliminado y saldo traspasado"
                    DeleteResolutionMode.WRITE_OFF -> "Apartado eliminado con baja definitiva"
                    DeleteResolutionMode.ONLY_IF_EMPTY -> "Apartado eliminado"
                }
                showToast(msg)
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo eliminar el apartado")
            }
        }
    }

    fun createCategoria(nombre: String, tipo: String, icono: String) {
        viewModelScope.launch {
            val res = repository.insertCategoriaSafe(nombre, tipo, icono)
            res.onSuccess {
                closeSheet()
                showToast("Categoría '${nombre.trim()}' creada")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo crear la categoría")
            }
        }
    }

    fun createCategoriaInline(
        nombre: String,
        tipo: String,
        icono: String,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.insertCategoriaSafe(nombre, tipo, icono)
            res.onSuccess { newId ->
                showToast("Categoría '${nombre.trim()}' creada")
                triggerAutoSyncIfEnabled()
                onCreated(newId)
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo crear la categoría")
            }
        }
    }

    fun updateCategoria(categoriaId: Long, nombre: String, tipo: String, icono: String) {
        viewModelScope.launch {
            val res = repository.updateCategoria(categoriaId, nombre, tipo, icono)
            res.onSuccess {
                showToast("Categoría '${nombre.trim()}' actualizada")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo actualizar la categoría")
            }
        }
    }

    fun deleteCategoria(categoriaId: Long, replacementCategoriaId: Long? = null) {
        viewModelScope.launch {
            val res = repository.deleteCategoria(categoriaId, replacementCategoriaId)
            res.onSuccess {
                showToast("Categoría eliminada del catálogo")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo eliminar la categoría")
            }
        }
    }

    fun createGastoFijo(
        nombre: String,
        monto: Double,
        diaVencimiento: Int,
        cuentaSugeridaId: Long,
        duenoId: Long,
        destinoId: Long,
        categoriaId: Long,
        frecuenciaMeses: Int = 1
    ) {
        val mes = _uiState.value.mesContable
        if (_uiState.value.periodos.any { it.mesContable == mes && it.estado == "CERRADO" }) {
            showToast("El periodo $mes está cerrado y no permite modificaciones.")
            return
        }
        viewModelScope.launch {
            repository.insertGastoFijo(
                nombre = nombre,
                monto = monto,
                diaVencimiento = diaVencimiento,
                cuentaSugeridaId = cuentaSugeridaId,
                duenoId = duenoId,
                destinoId = destinoId,
                categoriaId = categoriaId,
                mesContable = mes,
                frecuenciaMeses = frecuenciaMeses,
                mesInicio = mes
            )
            openSheet(ActiveSheet.GASTOS_FIJOS_LISTA)
            showToast("Plantilla '$nombre' creada y programada")
            triggerAutoSyncIfEnabled()
        }
    }

    fun updateGastoFijo(
        gastoFijoId: Long,
        nombre: String,
        monto: Double,
        diaVencimiento: Int,
        cuentaSugeridaId: Long,
        duenoId: Long,
        destinoId: Long,
        categoriaId: Long,
        frecuenciaMeses: Int = 1
    ) {
        val mes = _uiState.value.mesContable
        viewModelScope.launch {
            val res = repository.updateGastoFijo(
                gastoFijoId = gastoFijoId,
                nombre = nombre,
                monto = monto,
                diaVencimiento = diaVencimiento,
                cuentaSugeridaId = cuentaSugeridaId,
                duenoId = duenoId,
                destinoId = destinoId,
                categoriaId = categoriaId,
                frecuenciaMeses = frecuenciaMeses,
                mesContable = mes
            )
            res.onSuccess {
                _uiState.update { it.copy(selectedGastoFijoForEdit = null) }
                openSheet(ActiveSheet.GASTOS_FIJOS_LISTA)
                showToast("Plantilla '$nombre' actualizada")
                triggerAutoSyncIfEnabled()
            }.onFailure { err ->
                showToast(err.message ?: "No se pudo actualizar la plantilla")
            }
        }
    }

    fun toggleGastoFijoActivo(gastoFijo: GastoFijoEntity) {
        viewModelScope.launch {
            repository.toggleGastoFijoActivo(gastoFijo)
            triggerAutoSyncIfEnabled()
        }
    }

    fun deleteGastoFijo(id: Long) {
        viewModelScope.launch {
            repository.deleteGastoFijo(id)
            showToast("Plantilla eliminada (historial de pagos conservado)")
            triggerAutoSyncIfEnabled()
        }
    }

    fun generarCompromisosMesActual() {
        val mes = _uiState.value.mesContable
        if (_uiState.value.periodos.any { it.mesContable == mes && it.estado == "CERRADO" }) {
            showToast("El periodo $mes está cerrado y no admite cambios.")
            return
        }
        viewModelScope.launch {
            repository.generarCompromisosDelMes(mes)
            showToast("Compromisos sincronizados para $mes")
        }
    }

    fun getExportCsv(): String {
        val s = _uiState.value
        val rawCuentas = s.cuentas.map { it.cuenta }
        val rawDuenos = s.duenos.map { it.dueno }
        val rawDestinos = s.presupuestos.map { it.destino }
        return repository.exportLibroMayorCsv(
            movimientos = s.movimientos,
            cuentas = rawCuentas,
            duenos = rawDuenos,
            destinos = rawDestinos,
            categorias = s.categorias
        )
    }

    suspend fun exportFullBackupJson(): String {
        return repository.exportFullBackupJson()
    }

    fun importFullBackupJson(rawJson: String) {
        viewModelScope.launch {
            val result = repository.auditAndImportFullBackupJson(rawJson)
            if (result.isValid) {
                val restoredPeriodos = repository.periodos.first()
                val currentSys = getCurrentSystemMonth()
                val latestRestored = restoredPeriodos.map { it.mesContable }
                    .filter { it <= currentSys }
                    .maxOrNull() ?: currentSys
                mesFlow.value = latestRestored
                _uiState.update {
                    it.copy(
                        mesContable = latestRestored,
                        selectedDuenoFilterId = null,
                        selectedCuentaId = null,
                        selectedPresupuestoId = null,
                        backupAuditResult = result
                    )
                }
            } else {
                _uiState.update { it.copy(backupAuditResult = result) }
            }
        }
    }

    fun dismissBackupAuditResult() {
        _uiState.update { it.copy(backupAuditResult = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
        viewModelScope.launch {
            delay(3000)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }
}
