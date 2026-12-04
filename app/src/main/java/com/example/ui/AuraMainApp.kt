package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BudgetDetailSheet
import com.example.ui.components.CategoriesManagerSheet
import com.example.ui.components.EditAccountDialog
import com.example.ui.components.EditBudgetDialog
import com.example.ui.components.EditMovementSheet
import com.example.ui.components.EditOwnerDialog
import com.example.ui.components.GastosFijosSheet
import com.example.ui.components.LocalHideBalances
import com.example.ui.components.MoveOrReassignSheet
import com.example.ui.components.MovementImpactDoubleConfirmDialog
import com.example.ui.components.NewAccountDialog
import com.example.ui.components.NewBudgetDialog
import com.example.ui.components.NewCategoryDialog
import com.example.ui.components.NewFixedExpenseSheet
import com.example.ui.components.NewOwnerDialog
import com.example.ui.components.PendingCommitmentsSheet
import com.example.ui.components.ReconcileSheet
import com.example.ui.components.RegisterExpenseSheet
import com.example.ui.components.RegisterIncomeSheet
import com.example.ui.components.SpeedDialOverlay
import com.example.ui.components.VisibleAccountsSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OwnersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BaseSurfaceDark
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ActiveSheet
import com.example.ui.viewmodel.AuraViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraMainApp(viewModel: AuraViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Inicio, 1 = Dueños, 2 = Gráficas, 3 = Ajustes
    var scrollOwnersToBudgets by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    CompositionLocalProvider(LocalHideBalances provides uiState.ocultarSaldos) {
        Box(modifier = Modifier.fillMaxSize().background(ObsidianBackground)) {
            Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                AuraBottomNavigation(
                    selectedTab = selectedTab,
                    onTabSelected = {
                        scrollOwnersToBudgets = false
                        selectedTab = it
                    },
                    onFabClick = { viewModel.openSheet(ActiveSheet.SPEED_DIAL) }
                )
            },
            containerColor = ObsidianBackground
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    0 -> DashboardScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        onNavigateToOwners = { duenoId ->
                            viewModel.setDuenoFilter(duenoId)
                            scrollOwnersToBudgets = false
                            selectedTab = 1
                        },
                        onNavigateToOwnerBudgets = { duenoId ->
                            viewModel.setDuenoFilter(duenoId)
                            scrollOwnersToBudgets = true
                            selectedTab = 1
                        }
                    )
                    1 -> OwnersScreen(
                        uiState = uiState,
                        viewModel = viewModel,
                        scrollToBudgets = scrollOwnersToBudgets,
                        onScrollToBudgetsConsumed = { scrollOwnersToBudgets = false }
                    )
                    2 -> AnalyticsScreen(uiState = uiState, viewModel = viewModel)
                    3 -> SettingsScreen(uiState = uiState, viewModel = viewModel)
                }
            }
        }

        // SPEED DIAL RADIAL OVERLAY
        SpeedDialOverlay(
            isOpen = uiState.activeSheet == ActiveSheet.SPEED_DIAL,
            onDismiss = { viewModel.closeSheet() },
            onSelectGastoRapido = { viewModel.openSheet(ActiveSheet.GASTO_RAPIDO) },
            onSelectGastoFijo = { viewModel.openSheet(ActiveSheet.GASTOS_FIJOS_LISTA) },
            onSelectIngreso = { viewModel.openSheet(ActiveSheet.INGRESO) },
            onSelectMoverReasignar = { viewModel.openMoveOrLoanSheet(initialTab = 0, loanMode = 0) },
            onSelectCuadrar = { viewModel.openSheet(ActiveSheet.CUADRAR) }
        )

        // GLOBAL BOTTOM SHEET MODALS
        if (uiState.activeSheet != ActiveSheet.NONE && uiState.activeSheet != ActiveSheet.SPEED_DIAL) {
            val isCaptureModal = uiState.activeSheet in setOf(
                ActiveSheet.GASTO_RAPIDO,
                ActiveSheet.INGRESO,
                ActiveSheet.MOVER_REASIGNAR,
                ActiveSheet.CUADRAR,
                ActiveSheet.NUEVO_GASTO_FIJO,
                ActiveSheet.EDITAR_GASTO_FIJO,
                ActiveSheet.EDITAR_MOVIMIENTO
            )
            var hasUnsavedChanges by remember(uiState.activeSheet) { mutableStateOf(false) }
            var pendingDiscardAction by remember(uiState.activeSheet) { mutableStateOf<(() -> Unit)?>(null) }

            val defaultDismissAction: () -> Unit = {
                if (uiState.activeSheet == ActiveSheet.NUEVO_GASTO_FIJO ||
                    uiState.activeSheet == ActiveSheet.EDITAR_GASTO_FIJO
                ) {
                    viewModel.openSheet(ActiveSheet.GASTOS_FIJOS_LISTA)
                } else {
                    viewModel.closeSheet()
                }
            }

            val currentIsCaptureModal by rememberUpdatedState(isCaptureModal)
            val currentHasUnsavedChanges by rememberUpdatedState(hasUnsavedChanges)
            val currentDefaultDismissAction by rememberUpdatedState(defaultDismissAction)

            fun guardedDismiss(action: () -> Unit = defaultDismissAction) {
                if (isCaptureModal && hasUnsavedChanges) {
                    pendingDiscardAction = action
                } else {
                    action()
                }
            }

            val sheetState = rememberModalBottomSheetState(
                skipPartiallyExpanded = true,
                confirmValueChange = { targetValue ->
                    if (targetValue == SheetValue.Hidden && currentIsCaptureModal && currentHasUnsavedChanges) {
                        pendingDiscardAction = currentDefaultDismissAction
                        false
                    } else {
                        true
                    }
                }
            )

            ModalBottomSheet(
                onDismissRequest = { guardedDismiss() },
                sheetState = sheetState,
                containerColor = BaseSurfaceDark,
                contentColor = TextPrimary,
                scrimColor = Color.Black.copy(alpha = 0.7f),
                dragHandle = null
            ) {
                when (uiState.activeSheet) {
                    ActiveSheet.VISIBLE_ACCOUNTS -> {
                        val targetDuenoId = uiState.selectedDuenoIdForVisibleAccounts
                        val targetDuenoNombre = uiState.duenos.find { it.dueno.id == targetDuenoId }?.dueno?.nombre
                        val ownerCuentas = if (targetDuenoId != null) {
                            uiState.cuentas.filter { c ->
                                c.desglosePorDueno.containsKey(targetDuenoId) ||
                                    c.cuenta.duenoPrincipalId == targetDuenoId ||
                                    (c.desglosePorDueno.isEmpty() && c.cuenta.duenoPrincipalId == null)
                            }
                        } else {
                            uiState.cuentas
                        }
                        VisibleAccountsSheet(
                            cuentas = ownerCuentas,
                            duenoId = targetDuenoId,
                            duenoNombre = targetDuenoNombre,
                            paridadUsdMxn = uiState.syncConfig?.paridadUsdMxn ?: 20.45,
                            baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN",
                            onDismiss = { viewModel.closeSheet() },
                            onApply = { selection ->
                                viewModel.updateCuentasVisibility(selection, duenoId = targetDuenoId)
                            }
                        )
                    }

                    ActiveSheet.GASTO_RAPIDO -> {
                        RegisterExpenseSheet(
                            cuentas = uiState.cuentas,
                            duenos = uiState.duenos,
                            presupuestos = uiState.presupuestos,
                            categorias = uiState.categorias,
                            mesContable = uiState.mesContable,
                            periodos = uiState.periodos,
                            onDismiss = { guardedDismiss { viewModel.closeSheet() } },
                            onSubmit = { cuentaId, duenoId, destinoId, catId, monto, desc, usarPrestamo, dResp, destResp, fecha ->
                                viewModel.registrarGasto(
                                    cuentaOrigenId = cuentaId,
                                    duenoOrigenId = duenoId,
                                    destinoOrigenId = destinoId,
                                    categoriaId = catId,
                                    monto = monto,
                                    descripcion = desc,
                                    usarPrestamo = usarPrestamo,
                                    duenoRespaldoId = dResp,
                                    destinoRespaldoId = destResp,
                                    fecha = fecha
                                )
                            },
                            onOpenNewCategory = { viewModel.openSheet(ActiveSheet.NUEVA_CATEGORIA) },
                            onCreateCategory = { nombre, tipo, icono, onCreated ->
                                viewModel.createCategoriaInline(nombre, tipo, icono, onCreated)
                            },
                            onDirtyChange = { hasUnsavedChanges = it }
                        )
                    }

                    ActiveSheet.INGRESO -> {
                        RegisterIncomeSheet(
                            cuentas = uiState.cuentas,
                            duenos = uiState.duenos,
                            presupuestos = uiState.presupuestos,
                            categorias = uiState.categorias,
                            mesContable = uiState.mesContable,
                            periodos = uiState.periodos,
                            onDismiss = { guardedDismiss { viewModel.closeSheet() } },
                            onOpenNewBudget = { viewModel.openSheet(ActiveSheet.NUEVO_PRESUPUESTO) },
                            onSubmit = { cuentaId, duenoId, catId, desc, asignaciones, fecha ->
                                viewModel.registrarIngresoDividido(cuentaId, duenoId, catId, desc, asignaciones, fecha)
                            },
                            onCreateCategory = { nombre, tipo, icono, onCreated ->
                                viewModel.createCategoriaInline(nombre, tipo, icono, onCreated)
                            },
                            onDirtyChange = { hasUnsavedChanges = it }
                        )
                    }

                    ActiveSheet.MOVER_REASIGNAR -> {
                        MoveOrReassignSheet(
                            cuentas = uiState.cuentas,
                            duenos = uiState.duenos,
                            presupuestos = uiState.presupuestos,
                            categorias = uiState.categorias,
                            saldos4D = uiState.saldos4D,
                            deudasCruzadas = uiState.deudasCruzadas,
                            paridadUsdMxn = uiState.syncConfig?.paridadUsdMxn ?: 20.45,
                            baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN",
                            mesContable = uiState.mesContable,
                            periodos = uiState.periodos,
                            initialTab = uiState.moveSheetInitialTab,
                            initialLoanMode = uiState.moveSheetInitialLoanMode,
                            selectedDebtPair = uiState.selectedDebtPair,
                            onDismiss = { guardedDismiss { viewModel.closeSheet() } },
                            onConfirmTransfer = { cOrig, cDest, dId, pOrig, pDest, mOrig, mDest, tc, desc, fecha ->
                                viewModel.moverEntreCuentas(cOrig, cDest, dId, pOrig, pDest, mOrig, mDest, tc, desc, fecha)
                            },
                            onConfirmReassign = { cId, dId, pOrig, pDest, m, desc, fecha ->
                                viewModel.reasignarPresupuesto(cId, dId, pOrig, pDest, m, desc, fecha)
                            },
                            onRegistrarPrestamo = { dAcr, cAcr, pAcr, dDeu, monto, gastoDir, cDeu, pDeu, catId, desc, fecha ->
                                viewModel.registrarPrestamoEntreDuenos(
                                    duenoAcreedorId = dAcr,
                                    cuentaAcreedorId = cAcr,
                                    destinoAcreedorId = pAcr,
                                    duenoDeudorId = dDeu,
                                    monto = monto,
                                    gastoDirecto = gastoDir,
                                    cuentaDeudorId = cDeu,
                                    destinoDeudorId = pDeu,
                                    categoriaId = catId,
                                    descripcion = desc,
                                    fecha = fecha
                                )
                            },
                            onAbonarDeuda = { dDeu, cOrig, pOrig, dAcr, cDest, pDest, montoSalida, desc, fecha ->
                                viewModel.abonarDeudaCruzada(
                                    duenoDeudorId = dDeu,
                                    cuentaOrigenId = cOrig,
                                    destinoOrigenId = pOrig,
                                    duenoAcreedorId = dAcr,
                                    cuentaDestinoId = cDest,
                                    destinoDestinoId = pDest,
                                    montoSalida = montoSalida,
                                    descripcion = desc,
                                    fecha = fecha
                                )
                            },
                            onCondonarDeuda = { dDeu, dAcr, monto, desc, fecha ->
                                viewModel.condonarDeudaCruzada(
                                    duenoDeudorId = dDeu,
                                    duenoAcreedorId = dAcr,
                                    monto = monto,
                                    descripcion = desc,
                                    fecha = fecha
                                )
                            },
                            onCreateCategory = { nombre, tipo, icono, onCreated ->
                                viewModel.createCategoriaInline(nombre, tipo, icono, onCreated)
                            },
                            onDirtyChange = { hasUnsavedChanges = it }
                        )
                    }

                    ActiveSheet.CUADRAR -> {
                        ReconcileSheet(
                            cuentas = uiState.cuentas,
                            duenos = uiState.duenos,
                            presupuestos = uiState.presupuestos,
                            mesContable = uiState.mesContable,
                            periodos = uiState.periodos,
                            onDismiss = { guardedDismiss { viewModel.closeSheet() } },
                            onConfirm = { cId, teorico, realCash, dAbs, pAbs, nota, fecha ->
                                viewModel.cuadrarCuenta(cId, teorico, realCash, dAbs, pAbs, nota, fecha)
                            },
                            onDirtyChange = { hasUnsavedChanges = it }
                        )
                    }

                    ActiveSheet.NUEVO_DUENO -> {
                        NewOwnerDialog(
                            hasRegularOwners = uiState.duenos.any { !it.dueno.esFondoAhorro },
                            onDismiss = { viewModel.closeSheet() },
                            onSubmit = { nombre, esAhorro, color ->
                                viewModel.createDueno(nombre, esAhorro, color)
                            }
                        )
                    }

                    ActiveSheet.NUEVA_CUENTA -> {
                        NewAccountDialog(
                            duenos = uiState.duenos,
                            cuentas = uiState.cuentas,
                            presupuestos = uiState.presupuestos,
                            initialDuenoId = uiState.selectedDuenoFilterId,
                            onDismiss = { viewModel.closeSheet() },
                            onSubmit = { nombre, tipo, moneda, saldo, dId, acrDueno, acrCuenta, acrDestino ->
                                viewModel.createCuenta(
                                    nombre = nombre,
                                    tipo = tipo,
                                    moneda = moneda,
                                    saldoInicial = saldo,
                                    duenoId = dId,
                                    acreedorDuenoId = acrDueno,
                                    acreedorCuentaId = acrCuenta,
                                    acreedorDestinoId = acrDestino
                                )
                            },
                            onSubmitShared = { nombre, tipo, moneda, aportes, principalId ->
                                viewModel.createCuentaCompartida(nombre, tipo, moneda, aportes, principalId)
                            }
                        )
                    }

                    ActiveSheet.NUEVO_PRESUPUESTO -> {
                        NewBudgetDialog(
                            duenos = uiState.duenos,
                            cuentas = uiState.cuentas,
                            initialDuenoId = uiState.selectedDuenoFilterId,
                            paridadUsdMxn = uiState.syncConfig?.paridadUsdMxn ?: 20.45,
                            baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN",
                            onDismiss = { viewModel.closeSheet() },
                            onSubmit = { dId, nombre, icono, asignaciones, totalBase ->
                                viewModel.createDestinoMultifuente(dId, nombre, icono, asignaciones, totalBase)
                            }
                        )
                    }

                    ActiveSheet.NUEVA_CATEGORIA -> {
                        NewCategoryDialog(
                            onDismiss = { viewModel.closeSheet() },
                            onSubmit = { nombre, tipo, icono ->
                                viewModel.createCategoria(nombre, tipo, icono)
                            }
                        )
                    }

                    ActiveSheet.GASTOS_FIJOS_LISTA -> {
                        GastosFijosSheet(
                            gastosFijos = uiState.gastosFijos,
                            duenos = uiState.duenos,
                            cuentas = uiState.cuentas,
                            presupuestos = uiState.presupuestos,
                            categorias = uiState.categorias,
                            onDismiss = { viewModel.closeSheet() },
                            onAddNew = { viewModel.openSheet(ActiveSheet.NUEVO_GASTO_FIJO) },
                            onEdit = { gf -> viewModel.openEditGastoFijo(gf) },
                            onToggleActivo = { gf -> viewModel.toggleGastoFijoActivo(gf) },
                            onDelete = { id -> viewModel.deleteGastoFijo(id) },
                            onSyncMonth = { viewModel.generarCompromisosMesActual() }
                        )
                    }

                    ActiveSheet.PENDIENTES_LISTA -> {
                        PendingCommitmentsSheet(
                            mesContable = uiState.mesContable,
                            compromisos = uiState.compromisos,
                            overdueCompromisos = uiState.overdueCompromisos,
                            duenos = uiState.duenos,
                            cuentas = uiState.cuentas,
                            presupuestos = uiState.presupuestos,
                            baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN",
                            paridadUsdMxn = uiState.syncConfig?.paridadUsdMxn ?: 20.45,
                            onDismiss = { viewModel.closeSheet() },
                            onPayCommitment = { compId -> viewModel.pagarCompromiso(compId) },
                            onOpenTemplates = { viewModel.openSheet(ActiveSheet.GASTOS_FIJOS_LISTA) }
                        )
                    }

                    ActiveSheet.NUEVO_GASTO_FIJO -> {
                        NewFixedExpenseSheet(
                            cuentas = uiState.cuentas,
                            duenos = uiState.duenos,
                            presupuestos = uiState.presupuestos,
                            categorias = uiState.categorias,
                            onDismiss = { guardedDismiss { viewModel.openSheet(ActiveSheet.GASTOS_FIJOS_LISTA) } },
                            onSubmit = { nombre, monto, dia, cuentaId, duenoId, destinoId, catId, frecuenciaMeses ->
                                viewModel.createGastoFijo(nombre, monto, dia, cuentaId, duenoId, destinoId, catId, frecuenciaMeses)
                            },
                            onCreateCategory = { nombre, tipo, icono, onCreated ->
                                viewModel.createCategoriaInline(nombre, tipo, icono, onCreated)
                            },
                            onDirtyChange = { hasUnsavedChanges = it }
                        )
                    }

                    ActiveSheet.EDITAR_GASTO_FIJO -> {
                        val gf = uiState.selectedGastoFijoForEdit
                        if (gf != null) {
                            NewFixedExpenseSheet(
                                cuentas = uiState.cuentas,
                                duenos = uiState.duenos,
                                presupuestos = uiState.presupuestos,
                                categorias = uiState.categorias,
                                editingGastoFijo = gf,
                                onDismiss = { guardedDismiss { viewModel.openSheet(ActiveSheet.GASTOS_FIJOS_LISTA) } },
                                onSubmit = { nombre, monto, dia, cuentaId, duenoId, destinoId, catId, frecuenciaMeses ->
                                    viewModel.updateGastoFijo(
                                        gastoFijoId = gf.id,
                                        nombre = nombre,
                                        monto = monto,
                                        diaVencimiento = dia,
                                        cuentaSugeridaId = cuentaId,
                                        duenoId = duenoId,
                                        destinoId = destinoId,
                                        categoriaId = catId,
                                        frecuenciaMeses = frecuenciaMeses
                                    )
                                },
                                onCreateCategory = { nombre, tipo, icono, onCreated ->
                                    viewModel.createCategoriaInline(nombre, tipo, icono, onCreated)
                                },
                                onDirtyChange = { hasUnsavedChanges = it }
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.openSheet(ActiveSheet.GASTOS_FIJOS_LISTA) }
                        }
                    }

                    ActiveSheet.PRESUPUESTO_DETALLE -> {
                        val pres = uiState.presupuestos.find { it.destino.id == uiState.selectedPresupuestoId }
                        if (pres != null) {
                            BudgetDetailSheet(
                                presupuesto = pres,
                                mesContable = uiState.mesContable,
                                movimientos = uiState.movimientos,
                                cuentas = uiState.cuentas,
                                allPresupuestos = uiState.presupuestos,
                                gastosFijos = uiState.gastosFijos,
                                compromisos = uiState.compromisos,
                                baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN",
                                duenos = uiState.duenos,
                                categorias = uiState.categorias,
                                periodos = uiState.periodos,
                                onDismiss = { viewModel.closeSheet() },
                                onEdit = {
                                    viewModel.openSheet(
                                        ActiveSheet.EDITAR_PRESUPUESTO,
                                        presupuestoId = pres.destino.id
                                    )
                                },
                                onDeleteWithOption = { mode, targetId ->
                                    viewModel.deleteDestinoWithOption(pres.destino.id, mode, targetId)
                                },
                                onCancelMovement = { id -> viewModel.cancelarMovimiento(id) },
                                onEditMovement = { mov -> viewModel.openEditMovimiento(mov) }
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.closeSheet() }
                        }
                    }

                    ActiveSheet.EDITAR_DUENO -> {
                        val duenoRes = uiState.duenos.find { it.dueno.id == uiState.selectedDuenoIdForEdit }
                        if (duenoRes != null) {
                            EditOwnerDialog(
                                dueno = duenoRes.dueno,
                                hasOtherRegularOwners = uiState.duenos.any {
                                    it.dueno.id != duenoRes.dueno.id && !it.dueno.esFondoAhorro
                                },
                                onDismiss = { viewModel.closeSheet() },
                                onSubmit = { nombre, esAhorro, color ->
                                    viewModel.updateDueno(duenoRes.dueno.id, nombre, esAhorro, color)
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.closeSheet() }
                        }
                    }

                    ActiveSheet.EDITAR_CUENTA -> {
                        val cuentaRes = uiState.cuentas.find { it.cuenta.id == uiState.selectedCuentaId }
                        if (cuentaRes != null) {
                            EditAccountDialog(
                                cuenta = cuentaRes,
                                duenos = uiState.duenos,
                                onDismiss = { viewModel.closeSheet() },
                                onSubmit = { nombre, tipo, moneda, duenoId ->
                                    viewModel.updateCuenta(cuentaRes.cuenta.id, nombre, tipo, moneda, duenoId)
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.closeSheet() }
                        }
                    }

                    ActiveSheet.EDITAR_PRESUPUESTO -> {
                        val pres = uiState.presupuestos.find { it.destino.id == uiState.selectedPresupuestoId }
                        if (pres != null) {
                            EditBudgetDialog(
                                presupuesto = pres,
                                onDismiss = { viewModel.closeSheet() },
                                onSubmit = { nombre, icono ->
                                    viewModel.updateDestino(pres.destino.id, nombre, icono)
                                }
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.closeSheet() }
                        }
                    }

                    ActiveSheet.EDITAR_MOVIMIENTO -> {
                        val mov = uiState.selectedMovimientoForEdit
                        if (mov != null) {
                            EditMovementSheet(
                                movimiento = mov,
                                cuentas = uiState.cuentas,
                                duenos = uiState.duenos,
                                presupuestos = uiState.presupuestos,
                                categorias = uiState.categorias,
                                baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN",
                                paridadUsdMxn = uiState.syncConfig?.paridadUsdMxn ?: 20.45,
                                periodos = uiState.periodos,
                                onDismiss = { guardedDismiss { viewModel.closeSheet() } },
                                onSave = { updatedMov ->
                                    viewModel.requestUpdateMovimiento(updatedMov)
                                },
                                onCreateCategory = { nombre, tipo, icono, onCreated ->
                                    viewModel.createCategoriaInline(nombre, tipo, icono, onCreated)
                                },
                                onDirtyChange = { hasUnsavedChanges = it }
                            )
                        } else {
                            LaunchedEffect(Unit) { viewModel.closeSheet() }
                        }
                    }

                    ActiveSheet.ADMINISTRAR_CATEGORIAS -> {
                        CategoriesManagerSheet(
                            categorias = uiState.categorias,
                            movimientos = uiState.movimientos,
                            gastosFijos = uiState.gastosFijos,
                            compromisos = uiState.compromisos,
                            onDismiss = { viewModel.closeSheet() },
                            onCreateCategory = { nombre, tipo, icono ->
                                viewModel.createCategoriaInline(nombre, tipo, icono)
                            },
                            onUpdateCategory = { id, nombre, tipo, icono ->
                                viewModel.updateCategoria(id, nombre, tipo, icono)
                            },
                            onDeleteCategory = { catId, replacementId ->
                                viewModel.deleteCategoria(catId, replacementId)
                            }
                        )
                    }

                    else -> {}
                }
            }

            if (pendingDiscardAction != null) {
                AlertDialog(
                    onDismissRequest = { pendingDiscardAction = null },
                    containerColor = CardCerulean,
                    titleContentColor = TextPrimary,
                    textContentColor = TextSecondary,
                    title = { Text("¿Descartar cambios?", fontWeight = FontWeight.Bold) },
                    text = {
                        Text(
                            "Tienes datos capturados sin guardar. Si cierras ahora, se perderán.",
                            fontSize = 13.sp,
                            color = TextSecondary
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val action = pendingDiscardAction
                                pendingDiscardAction = null
                                hasUnsavedChanges = false
                                action?.invoke()
                            },
                            modifier = Modifier.testTag("discard_confirm_button")
                        ) {
                            Text("Descartar", color = DebtAlertRed, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = { pendingDiscardAction = null },
                            modifier = Modifier.testTag("discard_cancel_button")
                        ) {
                            Text("Seguir editando", color = PrimaryLime, fontWeight = FontWeight.SemiBold)
                        }
                    },
                    modifier = Modifier.testTag("discard_changes_dialog")
                )
            }
        }

        uiState.pendingMovementAction?.let { pending ->
            MovementImpactDoubleConfirmDialog(
                pendingAction = pending,
                onDismiss = { viewModel.dismissPendingMovementAction() },
                onConfirmForce = { viewModel.confirmPendingMovementActionForce() }
            )
        }
    }
    }
}

@Composable
fun AuraBottomNavigation(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onFabClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(ContainerHigh)
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                icon = Icons.Default.Dashboard,
                label = "Inicio",
                isSelected = selectedTab == 0,
                onClick = { onTabSelected(0) },
                testTag = "nav_inicio"
            )

            NavItem(
                icon = Icons.Default.AccountBalanceWallet,
                label = "Dueños",
                isSelected = selectedTab == 1,
                onClick = { onTabSelected(1) },
                testTag = "nav_duenos"
            )

            Spacer(modifier = Modifier.width(56.dp))

            NavItem(
                icon = Icons.Default.ShowChart,
                label = "Gráficas",
                isSelected = selectedTab == 2,
                onClick = { onTabSelected(2) },
                testTag = "nav_graficas"
            )

            NavItem(
                icon = Icons.Default.Settings,
                label = "Ajustes",
                isSelected = selectedTab == 3,
                onClick = { onTabSelected(3) },
                testTag = "nav_ajustes"
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-18).dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(12.dp, CircleShape, spotColor = PrimaryLime)
                    .clip(CircleShape)
                    .background(PrimaryLime)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = Color.White)
                    ) { onFabClick() }
                    .testTag("main_radial_fab"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Acciones Rápidas",
                    tint = OnPrimaryDark,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun NavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = PrimaryLime)
            ) { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) PrimaryLime else TextMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = if (isSelected) PrimaryLime else TextMuted,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
