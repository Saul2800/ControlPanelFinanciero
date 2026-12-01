package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MovimientoEntity
import com.example.data.model.belongsToOwner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FormatCurrency
import com.example.ui.components.PrivacyEyeButton
import com.example.ui.components.TabularMoneyText
import com.example.ui.components.formatMesNombre
import com.example.ui.components.getAuraIcon
import com.example.ui.components.getCurrentSystemMonth
import com.example.ui.components.getSelectableMonths
import com.example.ui.components.maskedCurrency
import com.example.ui.components.shiftMesContable
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AuraUiState
import com.example.ui.viewmodel.AuraViewModel
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    uiState: AuraUiState,
    viewModel: AuraViewModel
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var distTab by remember { mutableIntStateOf(0) } // 0 = Presupuestos, 1 = Categorías

    var selectedDuenoIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedCuentaIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedPresupuestoIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    var showMonthMenu by remember { mutableStateOf(false) }
    var showDuenoMenu by remember { mutableStateOf(false) }
    var showCuentaMenu by remember { mutableStateOf(false) }
    var showPresMenu by remember { mutableStateOf(false) }

    val baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN"
    val paridad = uiState.syncConfig?.paridadUsdMxn ?: 20.45
    val cuentasMap = remember(uiState.cuentas) { uiState.cuentas.associateBy { it.cuenta.id } }
    val cuentasEntityMap = remember(uiState.cuentas) { uiState.cuentas.associate { it.cuenta.id to it.cuenta } }
    val duenosMap = remember(uiState.duenos) { uiState.duenos.associateBy { it.dueno.id } }
    val presupuestosMap = remember(uiState.presupuestos) { uiState.presupuestos.associateBy { it.destino.id } }
    val categoriasMap = remember(uiState.categorias) { uiState.categorias.associateBy { it.id } }

    // 1. Dueños: all available from uiState
    val availableDuenos = remember(uiState.duenos) { uiState.duenos }
    val activeSelectedDuenoIds = remember(selectedDuenoIds, duenosMap) {
        selectedDuenoIds.filter { duenosMap.containsKey(it) }.toSet()
    }

    // 2. Cuentas: responsive to activeSelectedDuenoIds
    val availableCuentas = remember(uiState.cuentas, activeSelectedDuenoIds) {
        if (activeSelectedDuenoIds.isEmpty()) {
            uiState.cuentas
        } else {
            uiState.cuentas.filter { c ->
                activeSelectedDuenoIds.any { dId -> c.belongsToOwner(dId) }
            }
        }
    }
    // Auto-prune cuentas if no longer available in the active owner selection
    LaunchedEffect(availableCuentas) {
        val validCuentaIds = availableCuentas.map { it.cuenta.id }.toSet()
        val pruned = selectedCuentaIds.filter { it in validCuentaIds }.toSet()
        if (pruned != selectedCuentaIds) {
            selectedCuentaIds = pruned
        }
    }
    val activeSelectedCuentaIds = remember(selectedCuentaIds, availableCuentas) {
        val validCuentaIds = availableCuentas.map { it.cuenta.id }.toSet()
        selectedCuentaIds.filter { it in validCuentaIds }.toSet()
    }

    // 3. Apartados: responsive to activeSelectedDuenoIds, or to owners of activeSelectedCuentaIds
    val availablePresupuestos = remember(uiState.presupuestos, uiState.cuentas, activeSelectedDuenoIds, activeSelectedCuentaIds) {
        if (activeSelectedDuenoIds.isNotEmpty()) {
            uiState.presupuestos.filter { it.destino.duenoId in activeSelectedDuenoIds }
        } else if (activeSelectedCuentaIds.isNotEmpty()) {
            val accountOwnerIds = uiState.cuentas
                .filter { it.cuenta.id in activeSelectedCuentaIds }
                .flatMap { it.desglosePorDueno.keys + listOfNotNull(it.cuenta.duenoPrincipalId) }
                .toSet()
            if (accountOwnerIds.isNotEmpty()) {
                uiState.presupuestos.filter { it.destino.duenoId in accountOwnerIds }
            } else {
                uiState.presupuestos
            }
        } else {
            uiState.presupuestos
        }
    }
    // Auto-prune apartados if no longer available in the active hierarchy
    LaunchedEffect(availablePresupuestos) {
        val validPresIds = availablePresupuestos.map { it.destino.id }.toSet()
        val pruned = selectedPresupuestoIds.filter { it in validPresIds }.toSet()
        if (pruned != selectedPresupuestoIds) {
            selectedPresupuestoIds = pruned
        }
    }
    val activeSelectedPresupuestoIds = remember(selectedPresupuestoIds, availablePresupuestos) {
        val validPresIds = availablePresupuestos.map { it.destino.id }.toSet()
        selectedPresupuestoIds.filter { it in validPresIds }.toSet()
    }

    val currentSysMonth = getCurrentSystemMonth()
    val selectableMonthsDesc = remember(uiState.periodos, uiState.movimientos, currentSysMonth) {
        getSelectableMonths(currentSysMonth, uiState.periodos, uiState.movimientos)
    }
    val selectableMonthsAsc = remember(selectableMonthsDesc) { selectableMonthsDesc.sorted() }
    val prevExistingMonth = selectableMonthsAsc.lastOrNull { it < uiState.mesContable }
    val nextExistingMonth = selectableMonthsAsc.firstOrNull { it > uiState.mesContable }

    fun toMxn(amount: Double, cuentaId: Long?): Double {
        val moneda = cuentasMap[cuentaId]?.cuenta?.moneda ?: "MXN"
        return if (moneda == "USD") amount * paridad else amount
    }

    fun matchesFilter(m: MovimientoEntity): Boolean {
        val ownerMatch = activeSelectedDuenoIds.isEmpty() ||
            (m.duenoOrigenId != null && m.duenoOrigenId in activeSelectedDuenoIds) ||
            (m.duenoDestinoId != null && m.duenoDestinoId in activeSelectedDuenoIds)
        val accountMatch = activeSelectedCuentaIds.isEmpty() ||
            (m.cuentaOrigenId != null && m.cuentaOrigenId in activeSelectedCuentaIds) ||
            (m.cuentaDestinoId != null && m.cuentaDestinoId in activeSelectedCuentaIds)
        val budgetMatch = activeSelectedPresupuestoIds.isEmpty() ||
            (m.destinoOrigenId != null && m.destinoOrigenId in activeSelectedPresupuestoIds) ||
            (m.destinoDestinoId != null && m.destinoDestinoId in activeSelectedPresupuestoIds)
        return ownerMatch && accountMatch && budgetMatch
    }

    val movsMes = remember(uiState.movimientos, uiState.mesContable, activeSelectedDuenoIds, activeSelectedCuentaIds, activeSelectedPresupuestoIds) {
        uiState.movimientos.filter { it.mesContable == uiState.mesContable && matchesFilter(it) }
    }

    val prevMes = remember(uiState.mesContable) { shiftMesContable(uiState.mesContable, -1) }
    val movsPrevMes = remember(uiState.movimientos, prevMes, activeSelectedDuenoIds, activeSelectedCuentaIds, activeSelectedPresupuestoIds) {
        uiState.movimientos.filter { it.mesContable == prevMes && matchesFilter(it) }
    }

    val ingresosMesList = remember(movsMes) {
        movsMes.filter { it.tipoMovimiento == "INGRESO" }
    }
    val gastosMesList = remember(movsMes) {
        movsMes.filter { it.tipoMovimiento == "GASTO" }
    }

    val ingresoNeto = remember(ingresosMesList, cuentasMap, paridad) {
        ingresosMesList.sumOf { toMxn(it.montoEntrada ?: 0.0, it.cuentaDestinoId) }
    }
    val gastoReal = remember(gastosMesList, cuentasMap, paridad) {
        gastosMesList.sumOf { toMxn(it.montoSalida ?: 0.0, it.cuentaOrigenId) }
    }
    val prevIngresoNeto = remember(movsPrevMes, cuentasMap, paridad) {
        movsPrevMes.filter { it.tipoMovimiento == "INGRESO" }
            .sumOf { toMxn(it.montoEntrada ?: 0.0, it.cuentaDestinoId) }
    }

    val deltaIncomePct = if (prevIngresoNeto > 0.0) {
        ((ingresoNeto - prevIngresoNeto) / prevIngresoNeto) * 100.0
    } else null

    val ahorros = ingresoNeto - gastoReal
    val tasaAhorro = if (ingresoNeto > 0.0) ((ahorros / ingresoNeto) * 100.0).coerceIn(-100.0, 100.0) else 0.0
    val consumoPct = if (ingresoNeto > 0.0) ((gastoReal / ingresoNeto) * 100.0).coerceAtLeast(0.0) else 0.0

    val cumulativeSavings = remember(
        uiState.movimientos,
        cuentasEntityMap,
        uiState.mesContable,
        activeSelectedDuenoIds,
        activeSelectedCuentaIds,
        activeSelectedPresupuestoIds,
        paridad,
        baseCurrency
    ) {
        viewModel.repository.calculateAhorrosAcumuladosHastaMes(
            movimientos = uiState.movimientos,
            cuentasMap = cuentasEntityMap,
            hastaMes = uiState.mesContable,
            filterDuenoIds = activeSelectedDuenoIds.ifEmpty { null },
            filterCuentaIds = activeSelectedCuentaIds.ifEmpty { null },
            filterPresupuestoIds = activeSelectedPresupuestoIds.ifEmpty { null },
            paridadUsdMxn = paridad,
            baseCurrency = baseCurrency
        )
    }

    val cashFlowSeries = remember(
        uiState.movimientos,
        cuentasEntityMap,
        uiState.mesContable,
        activeSelectedDuenoIds,
        activeSelectedCuentaIds,
        activeSelectedPresupuestoIds,
        paridad,
        baseCurrency
    ) {
        viewModel.repository.calculateCumulativeCashFlowSeries(
            movimientos = uiState.movimientos,
            cuentasMap = cuentasEntityMap,
            mesContable = uiState.mesContable,
            filterDuenoIds = activeSelectedDuenoIds.ifEmpty { null },
            filterCuentaIds = activeSelectedCuentaIds.ifEmpty { null },
            filterPresupuestoIds = activeSelectedPresupuestoIds.ifEmpty { null },
            paridadUsdMxn = paridad,
            baseCurrency = baseCurrency
        )
    }

    // Expense distribution items (Presupuestos vs Categorías)
    val distItems = remember(gastosMesList, distTab, presupuestosMap, categoriasMap, cuentasMap, gastoReal, paridad) {
        if (gastoReal <= 0.0) emptyList()
        else if (distTab == 0) {
            gastosMesList.groupBy { it.destinoOrigenId }
                .map { (destId, list) ->
                    val pres = presupuestosMap[destId]
                    val title = if (pres != null) "${pres.destino.nombre} (${pres.duenoNombre})" else "Sin apartado"
                    val sum = list.sumOf { toMxn(it.montoSalida ?: 0.0, it.cuentaOrigenId) }
                    val pct = (sum / gastoReal).toFloat().coerceIn(0f, 1f)
                    Triple(title, sum, pct)
                }
                .sortedByDescending { it.second }
        } else {
            gastosMesList.groupBy { it.categoriaId }
                .map { (catId, list) ->
                    val title = categoriasMap[catId]?.nombre ?: "Sin categoría"
                    val sum = list.sumOf { toMxn(it.montoSalida ?: 0.0, it.cuentaOrigenId) }
                    val pct = (sum / gastoReal).toFloat().coerceIn(0f, 1f)
                    Triple(title, sum, pct)
                }
                .sortedByDescending { it.second }
        }
    }

    val regularDuenos = remember(uiState.duenos, activeSelectedDuenoIds) {
        val base = uiState.duenos.filter { !it.dueno.esFondoAhorro }.ifEmpty { uiState.duenos }
        if (activeSelectedDuenoIds.isNotEmpty()) base.filter { it.dueno.id in activeSelectedDuenoIds } else base
    }

    val liquidacionesMes = remember(uiState.movimientos, uiState.mesContable, paridad) {
        uiState.movimientos
            .filter { it.mesContable == uiState.mesContable && it.tipoMovimiento == "LIQUIDACION_PRESTAMO" }
            .sumOf { it.montoEntrada ?: 0.0 }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { viewModel.pullToRefresh() },
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 80.dp)
                .testTag("analytics_screen")
        ) {
            // App Bar Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Aura", color = PrimaryLime, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Finance", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("GRÁFICAS & REPORTES", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrivacyEyeButton(
                        hideBalances = uiState.ocultarSaldos,
                        onToggle = { viewModel.toggleOcultarSaldos() },
                        testTag = "analytics_privacy_eye_btn"
                    )
                    IconButton(onClick = { viewModel.executeCloudflareSync() }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Sincronizar",
                            tint = if (uiState.isSyncing) PrimaryLime else TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Month Selector Bar with upper-bounded arrows & existing months dropdown
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardCerulean)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { prevExistingMonth?.let { viewModel.setMesContable(it) } },
                        enabled = prevExistingMonth != null,
                        modifier = Modifier.size(48.dp).testTag("analytics_prev_month_btn")
                    ) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = "Mes anterior",
                            tint = if (prevExistingMonth != null) TextSecondary else TextMuted.copy(alpha = 0.35f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showMonthMenu = true }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("analytics_month_dropdown")
                    ) {
                        Text(
                            "${formatMesNombre(uiState.mesContable)} ▾",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        DropdownMenu(
                            expanded = showMonthMenu,
                            onDismissRequest = { showMonthMenu = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            selectableMonthsDesc.forEach { mesKey ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            formatMesNombre(mesKey),
                                            color = if (mesKey == uiState.mesContable) PrimaryLime else TextPrimary,
                                            fontWeight = if (mesKey == uiState.mesContable) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    onClick = {
                                        viewModel.setMesContable(mesKey)
                                        showMonthMenu = false
                                    }
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { nextExistingMonth?.let { viewModel.setMesContable(it) } },
                        enabled = nextExistingMonth != null,
                        modifier = Modifier.size(48.dp).testTag("analytics_next_month_btn")
                    ) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = "Mes siguiente",
                            tint = if (nextExistingMonth != null) TextSecondary else TextMuted.copy(alpha = 0.35f)
                        )
                    }
                }
            }

        Spacer(modifier = Modifier.height(10.dp))

        // Interactive Filters Row (Dueño, Cuenta, Presupuesto)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Filtro Dueño
            val isDueñoFiltered = activeSelectedDuenoIds.isNotEmpty()
            val dueñoLabel = when {
                activeSelectedDuenoIds.isEmpty() -> "Todos"
                activeSelectedDuenoIds.size == 1 -> duenosMap[activeSelectedDuenoIds.first()]?.dueno?.nombre ?: "1 dueño"
                else -> "${activeSelectedDuenoIds.size} dueños"
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isDueñoFiltered) PrimaryLime.copy(alpha = 0.2f) else CardCerulean)
                    .then(if (isDueñoFiltered) Modifier.border(1.dp, PrimaryLime.copy(alpha = 0.5f), RoundedCornerShape(8.dp)) else Modifier)
                    .clickable { showDuenoMenu = true }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .testTag("analytics_filter_dueno"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "DUEÑO: $dueñoLabel ▾",
                    color = if (isDueñoFiltered) PrimaryLime else SecondarySky,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                DropdownMenu(
                    expanded = showDuenoMenu,
                    onDismissRequest = { showDuenoMenu = false },
                    modifier = Modifier
                        .background(ContainerHigh)
                        .widthIn(min = 220.dp, max = 300.dp)
                ) {
                    val isAllDuenos = activeSelectedDuenoIds.isEmpty() || activeSelectedDuenoIds.size == availableDuenos.size
                    // "Todos los dueños" item
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = isAllDuenos,
                                    onCheckedChange = {
                                        selectedDuenoIds = emptySet()
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = PrimaryLime,
                                        checkmarkColor = OnPrimaryDark,
                                        uncheckedColor = TextMuted
                                    )
                                )
                                Column {
                                    Text(
                                        "Todos los dueños",
                                        color = if (isAllDuenos) PrimaryLime else TextPrimary,
                                        fontWeight = if (isAllDuenos) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        "${availableDuenos.size} dueños",
                                        color = TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        },
                        onClick = {
                            selectedDuenoIds = emptySet()
                        }
                    )
                    // Individual Dueños
                    availableDuenos.forEach { d ->
                        val isChecked = !isAllDuenos && d.dueno.id in activeSelectedDuenoIds
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (isAllDuenos) {
                                                selectedDuenoIds = setOf(d.dueno.id)
                                            } else if (checked) {
                                                val next = activeSelectedDuenoIds + d.dueno.id
                                                selectedDuenoIds = if (next.size == availableDuenos.size) emptySet() else next
                                            } else {
                                                val next = activeSelectedDuenoIds - d.dueno.id
                                                selectedDuenoIds = if (next.isEmpty() || next.size == availableDuenos.size) emptySet() else next
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = PrimaryLime,
                                            checkmarkColor = OnPrimaryDark,
                                            uncheckedColor = TextMuted
                                        )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                try {
                                                    Color(android.graphics.Color.parseColor(d.dueno.colorHex))
                                                } catch (_: Exception) {
                                                    PrimaryLime
                                                }
                                            )
                                    )
                                    Text(
                                        d.dueno.nombre,
                                        color = if (isChecked) PrimaryLime else TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            onClick = {
                                if (isAllDuenos) {
                                    selectedDuenoIds = setOf(d.dueno.id)
                                } else if (isChecked) {
                                    val next = activeSelectedDuenoIds - d.dueno.id
                                    selectedDuenoIds = if (next.isEmpty() || next.size == availableDuenos.size) emptySet() else next
                                } else {
                                    val next = activeSelectedDuenoIds + d.dueno.id
                                    selectedDuenoIds = if (next.size == availableDuenos.size) emptySet() else next
                                }
                            }
                        )
                    }
                    // Bottom actions: Restablecer / Listo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isAllDuenos) {
                            TextButton(
                                onClick = { selectedDuenoIds = emptySet() }
                            ) {
                                Text("Restablecer", color = TextSecondary, fontSize = 11.sp)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        Button(
                            onClick = { showDuenoMenu = false },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Listo", color = OnPrimaryDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Filtro Cuenta
            val isCuentaFiltered = activeSelectedCuentaIds.isNotEmpty()
            val cuentaLabel = when {
                activeSelectedCuentaIds.isEmpty() -> "Todas"
                activeSelectedCuentaIds.size == 1 -> cuentasMap[activeSelectedCuentaIds.first()]?.cuenta?.nombre ?: "1 cta"
                else -> "${activeSelectedCuentaIds.size} ctas"
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isCuentaFiltered) PrimaryLime.copy(alpha = 0.2f) else CardCerulean)
                    .then(if (isCuentaFiltered) Modifier.border(1.dp, PrimaryLime.copy(alpha = 0.5f), RoundedCornerShape(8.dp)) else Modifier)
                    .clickable { showCuentaMenu = true }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .testTag("analytics_filter_cuenta"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "CTA: $cuentaLabel ▾",
                    color = if (isCuentaFiltered) PrimaryLime else SecondarySky,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                DropdownMenu(
                    expanded = showCuentaMenu,
                    onDismissRequest = { showCuentaMenu = false },
                    modifier = Modifier
                        .background(ContainerHigh)
                        .widthIn(min = 220.dp, max = 300.dp)
                ) {
                    val isAllCuentas = activeSelectedCuentaIds.isEmpty() || (availableCuentas.isNotEmpty() && activeSelectedCuentaIds.size == availableCuentas.size)
                    // "Todas las cuentas" item
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = isAllCuentas,
                                    onCheckedChange = {
                                        selectedCuentaIds = emptySet()
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = PrimaryLime,
                                        checkmarkColor = OnPrimaryDark,
                                        uncheckedColor = TextMuted
                                    )
                                )
                                Column {
                                    Text(
                                        "Todas las cuentas",
                                        color = if (isAllCuentas) PrimaryLime else TextPrimary,
                                        fontWeight = if (isAllCuentas) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        "${availableCuentas.size} disponibles",
                                        color = TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        },
                        onClick = {
                            selectedCuentaIds = emptySet()
                        }
                    )
                    if (availableCuentas.isEmpty()) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "No hay cuentas para los dueños seleccionados",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            },
                            onClick = { }
                        )
                    } else {
                        availableCuentas.forEach { c ->
                            val isChecked = !isAllCuentas && c.cuenta.id in activeSelectedCuentaIds
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                if (isAllCuentas) {
                                                    selectedCuentaIds = setOf(c.cuenta.id)
                                                } else if (checked) {
                                                    val next = activeSelectedCuentaIds + c.cuenta.id
                                                    selectedCuentaIds = if (next.size == availableCuentas.size) emptySet() else next
                                                } else {
                                                    val next = activeSelectedCuentaIds - c.cuenta.id
                                                    selectedCuentaIds = if (next.isEmpty() || next.size == availableCuentas.size) emptySet() else next
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = PrimaryLime,
                                                checkmarkColor = OnPrimaryDark,
                                                uncheckedColor = TextMuted
                                            )
                                        )
                                        Column {
                                            Text(
                                                c.cuenta.nombre,
                                                color = if (isChecked) PrimaryLime else TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                "${c.cuenta.moneda} • ${c.cuenta.tipo}",
                                                color = TextMuted,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    if (isAllCuentas) {
                                        selectedCuentaIds = setOf(c.cuenta.id)
                                    } else if (isChecked) {
                                        val next = activeSelectedCuentaIds - c.cuenta.id
                                        selectedCuentaIds = if (next.isEmpty() || next.size == availableCuentas.size) emptySet() else next
                                    } else {
                                        val next = activeSelectedCuentaIds + c.cuenta.id
                                        selectedCuentaIds = if (next.size == availableCuentas.size) emptySet() else next
                                    }
                                }
                            )
                        }
                    }
                    // Bottom actions: Restablecer / Listo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isAllCuentas) {
                            TextButton(
                                onClick = { selectedCuentaIds = emptySet() }
                            ) {
                                Text("Restablecer", color = TextSecondary, fontSize = 11.sp)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        Button(
                            onClick = { showCuentaMenu = false },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Listo", color = OnPrimaryDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Filtro Presupuesto
            val isPresFiltered = activeSelectedPresupuestoIds.isNotEmpty()
            val presLabel = when {
                activeSelectedPresupuestoIds.isEmpty() -> "Todos"
                activeSelectedPresupuestoIds.size == 1 -> presupuestosMap[activeSelectedPresupuestoIds.first()]?.destino?.nombre ?: "1 apar"
                else -> "${activeSelectedPresupuestoIds.size} apars"
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isPresFiltered) PrimaryLime.copy(alpha = 0.2f) else CardCerulean)
                    .then(if (isPresFiltered) Modifier.border(1.dp, PrimaryLime.copy(alpha = 0.5f), RoundedCornerShape(8.dp)) else Modifier)
                    .clickable { showPresMenu = true }
                    .padding(horizontal = 6.dp, vertical = 8.dp)
                    .testTag("analytics_filter_apartado"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "APAR: $presLabel ▾",
                    color = if (isPresFiltered) PrimaryLime else SecondarySky,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                DropdownMenu(
                    expanded = showPresMenu,
                    onDismissRequest = { showPresMenu = false },
                    modifier = Modifier
                        .background(ContainerHigh)
                        .widthIn(min = 220.dp, max = 300.dp)
                ) {
                    val isAllPres = activeSelectedPresupuestoIds.isEmpty() || (availablePresupuestos.isNotEmpty() && activeSelectedPresupuestoIds.size == availablePresupuestos.size)
                    // "Todos los apartados" item
                    DropdownMenuItem(
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = isAllPres,
                                    onCheckedChange = {
                                        selectedPresupuestoIds = emptySet()
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = PrimaryLime,
                                        checkmarkColor = OnPrimaryDark,
                                        uncheckedColor = TextMuted
                                    )
                                )
                                Column {
                                    Text(
                                        "Todos los apartados",
                                        color = if (isAllPres) PrimaryLime else TextPrimary,
                                        fontWeight = if (isAllPres) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        "${availablePresupuestos.size} disponibles",
                                        color = TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        },
                        onClick = {
                            selectedPresupuestoIds = emptySet()
                        }
                    )
                    if (availablePresupuestos.isEmpty()) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    "No hay apartados para la selección actual",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            },
                            onClick = { }
                        )
                    } else {
                        availablePresupuestos.forEach { p ->
                            val isChecked = !isAllPres && p.destino.id in activeSelectedPresupuestoIds
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                if (isAllPres) {
                                                    selectedPresupuestoIds = setOf(p.destino.id)
                                                } else if (checked) {
                                                    val next = activeSelectedPresupuestoIds + p.destino.id
                                                    selectedPresupuestoIds = if (next.size == availablePresupuestos.size) emptySet() else next
                                                } else {
                                                    val next = activeSelectedPresupuestoIds - p.destino.id
                                                    selectedPresupuestoIds = if (next.isEmpty() || next.size == availablePresupuestos.size) emptySet() else next
                                                }
                                            },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = PrimaryLime,
                                                checkmarkColor = OnPrimaryDark,
                                                uncheckedColor = TextMuted
                                            )
                                        )
                                        Column {
                                            Text(
                                                p.destino.nombre,
                                                color = if (isChecked) PrimaryLime else TextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                p.duenoNombre,
                                                color = TextMuted,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    if (isAllPres) {
                                        selectedPresupuestoIds = setOf(p.destino.id)
                                    } else if (isChecked) {
                                        val next = activeSelectedPresupuestoIds - p.destino.id
                                        selectedPresupuestoIds = if (next.isEmpty() || next.size == availablePresupuestos.size) emptySet() else next
                                    } else {
                                        val next = activeSelectedPresupuestoIds + p.destino.id
                                        selectedPresupuestoIds = if (next.size == availablePresupuestos.size) emptySet() else next
                                    }
                                }
                            )
                        }
                    }
                    // Bottom actions: Restablecer / Listo
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isAllPres) {
                            TextButton(
                                onClick = { selectedPresupuestoIds = emptySet() }
                            ) {
                                Text("Restablecer", color = TextSecondary, fontSize = 11.sp)
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }
                        Button(
                            onClick = { showPresMenu = false },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Listo", color = OnPrimaryDark, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2 Metric Cards: Ingreso vs Gasto
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Ingreso Neto
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardCerulean)
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("INGRESO NETO", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                        Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(14.dp))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TabularMoneyText(amount = ingresoNeto, fontSize = 19, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    val deltaText = when {
                        deltaIncomePct == null -> if (ingresoNeto > 0) "Periodo inicial" else "Sin movimientos"
                        deltaIncomePct >= 0 -> "↗ +${"%.1f".format(deltaIncomePct)}% vs ant."
                        else -> "↘ ${"%.1f".format(deltaIncomePct)}% vs ant."
                    }
                    Text(
                        deltaText,
                        color = if ((deltaIncomePct ?: 0.0) >= 0.0) PrimaryLime else SecondarySky,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Gasto Real
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardCerulean)
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("GASTO REAL", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                        Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(14.dp))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    TabularMoneyText(amount = gastoReal, fontSize = 19, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Consumo: ${"%.1f".format(consumoPct)}% total", color = TextMuted, fontSize = 10.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Ahorros Totales Acumulados Card
        val ownerFilterLabel = when {
            activeSelectedDuenoIds.isEmpty() -> "Todos"
            activeSelectedDuenoIds.size == 1 -> duenosMap[activeSelectedDuenoIds.first()]?.dueno?.nombre ?: "Todos"
            else -> "${activeSelectedDuenoIds.size} dueños"
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                .padding(14.dp)
                .testTag("cumulative_savings_card")
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(ContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Savings, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("AHORROS TOTALES ACUMULADOS", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Hasta ${formatMesNombre(uiState.mesContable)} • $ownerFilterLabel",
                                color = TextMuted,
                                fontSize = 9.sp
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                TabularMoneyText(
                                    amount = cumulativeSavings.ahorrosTotales,
                                    fontSize = 19,
                                    color = if (cumulativeSavings.ahorrosTotales >= 0) PrimaryLime else Color(0xFFFF8080)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(baseCurrency, color = TextSecondary, fontSize = 11.sp, modifier = Modifier.padding(bottom = 2.dp))
                            }
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("TASA ACUM.", color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${"%.1f".format(cumulativeSavings.tasaAhorroPct)}%",
                            color = if (cumulativeSavings.tasaAhorroPct >= 0) PrimaryLime else Color(0xFFFF8080),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val barFill = (cumulativeSavings.tasaAhorroPct.toFloat() / 100f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(ContainerHigh)
                ) {
                    if (barFill > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barFill)
                                .height(6.dp)
                                .background(PrimaryLime)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    "✔ Acumulado histórico hasta ${formatMesNombre(uiState.mesContable)} • Sin traspasos internos",
                    color = TextMuted,
                    fontSize = 10.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // FLUJO DE CAJA ACUMULADO (Gráfico de Línea / Escalera)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .padding(16.dp)
                .testTag("cumulative_cash_flow_card")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Flujo de Caja Acumulado", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Saldo acumulado día a día en ${formatMesNombre(uiState.mesContable)}", color = TextSecondary, fontSize = 10.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ContainerHigh)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(baseCurrency, color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PrimaryLime))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Salto de ingreso", color = TextSecondary, fontSize = 10.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(SecondarySky))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Consumo diario", color = TextSecondary, fontSize = 10.sp)
                    }
                }

                // Summary bar: Arranque / Pico / Cierre
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Arranque: ${maskedCurrency(cashFlowSeries.startingBalance, showDecimals = false)}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    Text(
                        "Pico: ${maskedCurrency(cashFlowSeries.maxBalance, showDecimals = false)}",
                        color = PrimaryLime,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Final: ${maskedCurrency(cashFlowSeries.closingBalance, showDecimals = false)}",
                        color = if (cashFlowSeries.closingBalance >= 0) SecondarySky else DebtAlertRed,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Máx ${maskedCurrency(cashFlowSeries.maxBalance, showDecimals = false)}",
                            color = TextMuted,
                            fontSize = 9.sp
                        )
                        Text(
                            "Mín ${maskedCurrency(cashFlowSeries.minBalance, showDecimals = false)}",
                            color = TextMuted,
                            fontSize = 9.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(135.dp)
                            .testTag("cumulative_cash_flow_canvas")
                    ) {
                        val pts = cashFlowSeries.points
                        if (pts.isEmpty()) return@Canvas

                        val padTop = 8.dp.toPx()
                        val padBottom = 8.dp.toPx()
                        val plotHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
                        val minVal = cashFlowSeries.minBalance
                        val maxVal = cashFlowSeries.maxBalance
                        val rawRange = maxVal - minVal
                        val displayMin = if (rawRange < 1.0) minVal - 100.0 else minVal - rawRange * 0.08
                        val displayMax = if (rawRange < 1.0) maxVal + 100.0 else maxVal + rawRange * 0.08
                        val span = (displayMax - displayMin).coerceAtLeast(1.0)

                        fun yFor(value: Double): Float {
                            val norm = ((value - displayMin) / span).toFloat().coerceIn(0f, 1f)
                            return padTop + plotHeight * (1f - norm)
                        }

                        val totalDays = cashFlowSeries.daysInMonth.coerceAtLeast(1)
                        fun xForDay(day: Int): Float {
                            return (day.toFloat() / totalDays.toFloat()) * size.width
                        }

                        // Grid lines
                        val gridColor = Color.White.copy(alpha = 0.08f)
                        for (g in 0..2) {
                            val gy = padTop + plotHeight * (g / 2f)
                            drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
                        }

                        // Zero baseline if range spans negative & positive
                        if (displayMin < 0.0 && displayMax > 0.0) {
                            val yZero = yFor(0.0)
                            drawLine(
                                color = DebtAlertRed.copy(alpha = 0.55f),
                                start = Offset(0f, yZero),
                                end = Offset(size.width, yZero),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                        }

                        val startY = yFor(cashFlowSeries.startingBalance)
                        val linePath = Path().apply {
                            moveTo(0f, startY)
                            var prevY = startY
                            pts.forEach { pt ->
                                val px = xForDay(pt.day)
                                val py = yFor(pt.balance)
                                lineTo(px, prevY)
                                if (py != prevY) {
                                    lineTo(px, py)
                                }
                                prevY = py
                            }
                        }

                        val fillBaseY = if (displayMin < 0.0 && displayMax > 0.0) yFor(0.0) else (padTop + plotHeight)
                        val fillPath = Path().apply {
                            addPath(linePath)
                            lineTo(size.width, fillBaseY)
                            lineTo(0f, fillBaseY)
                            close()
                        }

                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(PrimaryLime.copy(alpha = 0.28f), Color.Transparent),
                                startY = padTop,
                                endY = padTop + plotHeight
                            )
                        )

                        drawPath(
                            path = linePath,
                            color = PrimaryLime,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // Event markers (jumps for income, dots for expense days)
                        pts.forEach { pt ->
                            val cx = xForDay(pt.day)
                            val cy = yFor(pt.balance)
                            if (pt.dayIncome > 0.0) {
                                drawCircle(PrimaryLime, radius = 4.dp.toPx(), center = Offset(cx, cy))
                            } else if (pt.dayExpense > 0.0) {
                                drawCircle(SecondarySky, radius = 2.6.dp.toPx(), center = Offset(cx, cy))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val lastDay = cashFlowSeries.daysInMonth
                        listOf("D1", "D8", "D15", "D22", "D$lastDay").forEach { dLabel ->
                            Text(dLabel, color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (movsMes.isEmpty()) "Sin movimientos en este mes" else "${movsMes.size} movimientos en ${formatMesNombre(uiState.mesContable)}",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    Text(
                        if (ahorros >= 0) "+${"%.1f".format(tasaAhorro)}% mes" else "${"%.1f".format(tasaAhorro)}% mes",
                        color = if (ahorros >= 0) PrimaryLime else Color(0xFFFF8080),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // DISTRIBUCIÓN DEL GASTO
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Distribución del Gasto", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(ContainerHigh)
                            .padding(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (distTab == 0) CardCerulean else Color.Transparent)
                                .clickable { distTab = 0 }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Apartados", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (distTab == 1) CardCerulean else Color.Transparent)
                                .clickable { distTab = 1 }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Categorías", color = TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (distItems.isEmpty()) {
                    Text(
                        "No hay gastos registrados en ${formatMesNombre(uiState.mesContable)} con los filtros actuales.",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                } else {
                    Text("Gasto Total: ${maskedCurrency(gastoReal)} $baseCurrency", color = TextSecondary, fontSize = 11.sp)
                    distItems.forEach { (cat, monto, pct) ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("${maskedCurrency(monto)} (${(pct * 100).roundToInt()}%)", color = SecondarySky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(ContainerHigh)
                            ) {
                                Box(modifier = Modifier.fillMaxWidth(pct).height(5.dp).background(SecondarySky))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // AHORROS DEL MES POR DUEÑO
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ahorros del mes por dueño", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Icon(Icons.Default.Group, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(18.dp))
                }

                if (regularDuenos.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Default.ShowChart,
                        title = "Sin dueños configurados",
                        subtitle = "Crea un dueño para analizar el flujo individual y compartido del periodo."
                    )
                } else {
                    regularDuenos.forEachIndexed { idx, d ->
                        val ingD = ingresosMesList
                            .filter { it.duenoDestinoId == d.dueno.id }
                            .sumOf { toMxn(it.montoEntrada ?: 0.0, it.cuentaDestinoId) }
                        val gasD = gastosMesList
                            .filter { it.duenoOrigenId == d.dueno.id }
                            .sumOf { toMxn(it.montoSalida ?: 0.0, it.cuentaOrigenId) }
                        val netD = ingD - gasD
                        val accentColor = if (idx % 2 == 0) PrimaryLime else SecondarySky

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ContainerHigh)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(d.dueno.nombre, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "Ing: ${maskedCurrency(ingD, showDecimals = false)} | Gas: ${maskedCurrency(gasD, showDecimals = false)}",
                                        color = TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("AHORRO DEL MES", color = TextSecondary, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    TabularMoneyText(
                                        amount = netD,
                                        includeSign = true,
                                        showDecimals = false,
                                        fontSize = 15,
                                        color = if (netD >= 0) accentColor else Color(0xFFFF8080)
                                    )
                                }
                            }
                        }
                    }
                }

                if (liquidacionesMes > 0.0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("Deuda Cruzada Liquidada", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("Compensación entre dueños en el periodo", color = TextMuted, fontSize = 10.sp)
                                }
                            }
                            Text(
                                "${maskedCurrency(liquidacionesMes)} $baseCurrency",
                                color = PrimaryLime,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // GENERAR REPORTES OFICIALES
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Generar Reportes Oficiales", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Exportación contable desde el Ledger local", color = TextSecondary, fontSize = 11.sp)

                // Resumen Ejecutivo compartible
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ContainerHigh)
                        .padding(12.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Resumen Ejecutivo", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Resumen formal con balance patrimonial por dueño para ${formatMesNombre(uiState.mesContable)}.",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val ownerLines = regularDuenos.joinToString("\n") { d ->
                                    val ingD = ingresosMesList.filter { it.duenoDestinoId == d.dueno.id }.sumOf { toMxn(it.montoEntrada ?: 0.0, it.cuentaDestinoId) }
                                    val gasD = gastosMesList.filter { it.duenoOrigenId == d.dueno.id }.sumOf { toMxn(it.montoSalida ?: 0.0, it.cuentaOrigenId) }
                                    "${d.dueno.nombre}: Saldo ${FormatCurrency(d.saldoFisicoTotal)} | Neto Mes ${FormatCurrency(ingD - gasD, includeSign = true)}"
                                }
                                val reportBody = buildString {
                                    appendLine("--- RESUMEN CONTABLE AURAFINANCE ---")
                                    appendLine("Mes: ${formatMesNombre(uiState.mesContable)}")
                                    appendLine("Patrimonio Global: ${FormatCurrency(uiState.patrimonioGlobal)} ${uiState.syncConfig?.divisaBase ?: "MXN"}")
                                    appendLine("Ingreso Neto Mes: ${FormatCurrency(ingresoNeto)}")
                                    appendLine("Gasto Real Mes: ${FormatCurrency(gastoReal)}")
                                    appendLine("Ahorro del Mes: ${FormatCurrency(ahorros, includeSign = true)} (${"%.1f".format(tasaAhorro)}%)")
                                    if (ownerLines.isNotBlank()) {
                                        appendLine()
                                        appendLine("Desglose por Dueño:")
                                        appendLine(ownerLines)
                                    }
                                }
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, reportBody)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Compartir Resumen Ejecutivo"))
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CardCerulean, contentColor = TextPrimary)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compartir Resumen Ejecutivo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Libro Mayor Excel / CSV
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ContainerHigh)
                        .padding(12.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Libro Mayor Excel / CSV", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(CardCerulean).padding(horizontal = 4.dp, vertical = 1.dp)) {
                                Text("UTF-8 BOM", color = PrimaryLime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Archivo universal compatible con Google Sheets y Excel. Coordenadas completas de asientos.",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val csv = viewModel.getExportCsv()
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                    type = "text/csv"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Exportar Libro Mayor CSV"))
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp).testTag("export_csv_btn"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime, contentColor = OnPrimaryDark)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exportar Libro Mayor CSV", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        }
    }
}
