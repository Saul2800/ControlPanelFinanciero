package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DuenoResumen
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PrivacyEyeButton
import com.example.ui.components.TabularMoneyText
import com.example.ui.components.formatDiaMesCorto
import com.example.ui.components.formatMesNombre
import com.example.ui.components.getCurrentSystemMonth
import com.example.ui.components.getSelectableMonths
import com.example.ui.components.maskedCurrency
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertContainer
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnDebtAlert
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ActiveSheet
import com.example.ui.viewmodel.AuraUiState
import com.example.ui.viewmodel.AuraViewModel

private data class OwnerBudgetSummary(
    val dueno: DuenoResumen,
    val budgetCount: Int,
    val gastado: Double,
    val limite: Double,
    val disponible: Double,
    val pct: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: AuraUiState,
    viewModel: AuraViewModel,
    onNavigateToOwners: (Long) -> Unit = {},
    onNavigateToOwnerBudgets: (Long) -> Unit = onNavigateToOwners
) {
    val scrollState = rememberScrollState()
    var showMonthPicker by remember { mutableStateOf(false) }

    val regularDuenos = uiState.duenos.filter { !it.dueno.esFondoAhorro }
    val heroDuenos = if (regularDuenos.isNotEmpty()) regularDuenos else uiState.duenos
    val pendingCommitments = uiState.compromisos.filter { it.estado == "PENDIENTE" }
    val baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN"
    val selectableMonths = remember(uiState.periodos, uiState.movimientos) {
        getSelectableMonths(getCurrentSystemMonth(), uiState.periodos, uiState.movimientos)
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
                .testTag("dashboard_screen")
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
                    Text("INICIO", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrivacyEyeButton(
                        hideBalances = uiState.ocultarSaldos,
                        onToggle = { viewModel.toggleOcultarSaldos() },
                        testTag = "dashboard_privacy_eye_btn"
                    )
                    IconButton(
                        onClick = { viewModel.executeCloudflareSync() },
                        modifier = Modifier.testTag("dashboard_sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sincronizar",
                            tint = if (uiState.isSyncing) PrimaryLime else TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Month Selector & Sync status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(CardCerulean)
                            .clickable { showMonthPicker = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("dashboard_month_selector")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(formatMesNombre(uiState.mesContable), color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(" ▾", color = TextSecondary, fontSize = 12.sp)
                        }
                    }

                    DropdownMenu(
                        expanded = showMonthPicker,
                        onDismissRequest = { showMonthPicker = false },
                        modifier = Modifier.background(ContainerHigh)
                    ) {
                        selectableMonths.forEach { mes ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        formatMesNombre(mes),
                                        color = if (mes == uiState.mesContable) PrimaryLime else TextPrimary,
                                        fontWeight = if (mes == uiState.mesContable) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    viewModel.setMesContable(mes)
                                    showMonthPicker = false
                                }
                            )
                        }
                    }
                }

            val statusLabel = when {
                uiState.isSyncing -> "SINCRONIZANDO"
                uiState.deudaCruzada != null -> "REVISAR DEUDA"
                pendingCommitments.isNotEmpty() -> "${pendingCommitments.size} PENDIENTES"
                else -> "AL DÍA"
            }
            val statusColor = when {
                uiState.deudaCruzada != null -> DebtAlertRed
                else -> PrimaryLime
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(ContainerHigh)
                    .clickable {
                        when {
                            uiState.deudasCruzadas.isNotEmpty() -> {
                                val top = uiState.deudasCruzadas.first()
                                viewModel.openMoveOrLoanSheet(
                                    initialTab = 2,
                                    loanMode = 1,
                                    debtPair = top.duenoDeudorId to top.duenoAcreedorId
                                )
                            }
                            pendingCommitments.isNotEmpty() -> {
                                viewModel.openSheet(ActiveSheet.PENDIENTES_LISTA)
                            }
                            else -> {
                                viewModel.openSheet(ActiveSheet.VISIBLE_ACCOUNTS)
                            }
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("dashboard_status_pill")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(statusColor))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(statusLabel, color = statusColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // DUEÑOS HERO CARDS
        if (heroDuenos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.AccountBalanceWallet,
                title = "Libro Mayor en Cero",
                subtitle = "Comienza creando un Dueño y tu primera cuenta para administrar ingresos, gastos y presupuestos.",
                actionLabel = "Crear Primer Dueño",
                onAction = { viewModel.openSheet(ActiveSheet.NUEVO_DUENO) }
            )
        } else {
            if (heroDuenos.size > 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Dueños (${heroDuenos.size})",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Desliza para ver todos →",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val cardWidth = when (heroDuenos.size) {
                    1 -> maxWidth
                    2 -> (maxWidth - 10.dp) / 2
                    else -> ((maxWidth - 28.dp) / 2).coerceAtLeast(156.dp)
                }

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_owners_carousel"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(heroDuenos, key = { _, d -> d.dueno.id }) { idx, dueno ->
                        val accentColor = if (idx % 2 == 0) PrimaryLime else SecondarySky

                        Box(
                            modifier = Modifier
                                .width(cardWidth)
                                .clip(RoundedCornerShape(16.dp))
                                .background(CardCerulean)
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                .clickable { onNavigateToOwners(dueno.dueno.id) }
                                .padding(14.dp)
                                .testTag("dashboard_owner_card_${dueno.dueno.id}")
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accentColor))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            dueno.dueno.nombre,
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(ContainerHigh)
                                            .clickable { viewModel.openSheet(ActiveSheet.VISIBLE_ACCOUNTS) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                            .testTag("dashboard_visible_accounts_pill_$idx")
                                    ) {
                                        Text(
                                            "${uiState.cuentasActivasSumadasCount}/${uiState.cuentasTotalCount} cuentas",
                                            color = SecondarySky,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                TabularMoneyText(
                                    amount = dueno.saldoFisicoTotal,
                                    fontSize = 24,
                                    showDecimals = false,
                                    color = TextPrimary
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(ContainerHigh)
                                ) {
                                    val pct = if (dueno.porcentajePatrimonio > 0f) {
                                        (dueno.porcentajePatrimonio / 100f).coerceIn(0.05f, 1f)
                                    } else 0f
                                    if (pct > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct)
                                                .height(5.dp)
                                                .background(accentColor)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Ingreso", color = TextSecondary, fontSize = 10.sp)
                                    Spacer(modifier = Modifier.weight(1f))
                                    TabularMoneyText(
                                        amount = dueno.ingresoMes,
                                        fontSize = 11,
                                        showDecimals = false,
                                        color = TextPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Egreso", color = TextSecondary, fontSize = 10.sp)
                                    Spacer(modifier = Modifier.weight(1f))
                                    TabularMoneyText(
                                        amount = -dueno.gastoMes,
                                        includeSign = dueno.gastoMes > 0,
                                        fontSize = 11,
                                        showDecimals = false,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // DEUDA ENTRE DUEÑOS BANNER
        if (uiState.deudasCruzadas.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DebtAlertContainer)
                    .border(1.dp, DebtAlertRed.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
                    .testTag("cross_debt_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "DEUDA ENTRE DUEÑOS",
                                color = OnDebtAlert,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                        if (uiState.deudasCruzadas.size > 1) {
                            Text(
                                "${uiState.deudasCruzadas.size} activas",
                                color = OnDebtAlert,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    uiState.deudasCruzadas.forEachIndexed { idx, deuda ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${deuda.duenoDeudorNombre} debe a ${deuda.duenoAcreedorNombre}",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Monto: ", color = TextSecondary, fontSize = 11.sp)
                                    Text(
                                        "${maskedCurrency(deuda.montoPendiente)} $baseCurrency",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Button(
                                onClick = {
                                    viewModel.openMoveOrLoanSheet(
                                        initialTab = 2,
                                        loanMode = 1,
                                        debtPair = deuda.duenoDeudorId to deuda.duenoAcreedorId
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DebtAlertRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = if (idx == 0) Modifier.testTag("liquidar_deuda_btn") else Modifier
                            ) {
                                Text("Administrar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // PRESUPUESTOS DEL MES (100% dinámicos)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PieChart, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Presupuestos del Mes", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        formatMesNombre(uiState.mesContable, uppercaseMonthOnly = true),
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                val activeBudgets = uiState.presupuestos.filter { it.limite > 0 || it.gastadoMes > 0 || it.saldoDisponible > 0 }
                val ownerBudgetSummaries = uiState.duenos.mapNotNull { duenoRes ->
                    val list = activeBudgets.filter { it.destino.duenoId == duenoRes.dueno.id }
                    if (list.isEmpty()) {
                        null
                    } else {
                        val totalGastado = list.sumOf { it.gastadoMes }
                        val totalLimite = list.sumOf { if (it.limite > 0) it.limite else (it.saldoDisponible + it.gastadoMes) }
                        val totalDisponible = list.sumOf { it.saldoDisponible }
                        val pct = if (totalLimite > 0) (totalGastado / totalLimite).toFloat().coerceIn(0f, 1f) else 0f
                        OwnerBudgetSummary(
                            dueno = duenoRes,
                            budgetCount = list.size,
                            gastado = totalGastado,
                            limite = totalLimite,
                            disponible = totalDisponible,
                            pct = pct
                        )
                    }
                }

                if (ownerBudgetSummaries.isEmpty()) {
                    val emptyMessage = when {
                        uiState.duenos.isEmpty() -> "Primero crea un dueño y una cuenta en la pestaña Dueños para poder asignar presupuestos."
                        uiState.cuentas.isEmpty() -> "Primero crea cuentas en un dueño para poder asignar un presupuesto. Toca para crear una cuenta."
                        else -> "Sin presupuestos activos en este periodo. Toca para crear uno."
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ContainerHigh)
                            .clickable {
                                when {
                                    uiState.duenos.isEmpty() -> viewModel.openSheet(ActiveSheet.NUEVO_DUENO)
                                    uiState.cuentas.isEmpty() -> viewModel.openSheet(ActiveSheet.NUEVA_CUENTA)
                                    else -> viewModel.openSheet(ActiveSheet.NUEVO_PRESUPUESTO)
                                }
                            }
                            .padding(14.dp)
                            .testTag("empty_budgets_card"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emptyMessage,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                } else {
                    ownerBudgetSummaries.forEachIndexed { idx, summary ->
                        val accentColor = if (idx % 2 == 0) PrimaryLime else SecondarySky

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ContainerHigh)
                                .clickable { onNavigateToOwnerBudgets(summary.dueno.dueno.id) }
                                .padding(12.dp)
                                .testTag("dashboard_owner_budget_${summary.dueno.dueno.id}")
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accentColor))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            summary.dueno.dueno.nombre,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(CardCerulean)
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                "${summary.budgetCount} ${if (summary.budgetCount == 1) "presupuesto" else "presupuestos"}",
                                                color = TextSecondary,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${(summary.pct * 100).toInt()}% gastado", color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(CardCerulean)
                                ) {
                                    if (summary.pct > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(summary.pct)
                                                .height(5.dp)
                                                .background(accentColor)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Gastado: ${maskedCurrency(summary.gastado, showDecimals = false)}", color = TextSecondary, fontSize = 11.sp)
                                    Text("Límite: ${maskedCurrency(summary.limite, showDecimals = false)}", color = TextSecondary, fontSize = 11.sp)
                                }
                                Text("${maskedCurrency(summary.disponible, showDecimals = false)} disp.", color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // GASTOS PENDIENTES
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Gastos Pendientes", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CardCerulean)
                        .clickable { viewModel.openSheet(ActiveSheet.PENDIENTES_LISTA) }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("${pendingCommitments.size} próximos", color = TextSecondary, fontSize = 10.sp)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(CardCerulean)
                    .clickable { viewModel.openSheet(ActiveSheet.GASTOS_FIJOS_LISTA) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("open_fixed_expenses_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Repeat, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(12.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Plantillas", color = PrimaryLime, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (pendingCommitments.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Repeat,
                title = "Sin gastos pendientes este mes",
                subtitle = "Administra tus plantillas recurrentes para generar compromisos automáticamente.",
                actionLabel = "Ver Gastos Fijos",
                onAction = { viewModel.openSheet(ActiveSheet.GASTOS_FIJOS_LISTA) }
            )
        } else {
            pendingCommitments.forEach { comp ->
                val icon = when {
                    comp.nombre.contains("CFE", ignoreCase = true) -> Icons.Default.Bolt
                    comp.nombre.contains("Internet", ignoreCase = true) -> Icons.Default.Wifi
                    else -> Icons.Default.CreditCard
                }
                val dueno = uiState.duenos.find { it.dueno.id == comp.duenoId }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardCerulean)
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(comp.nombre, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(ContainerHigh)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            formatDiaMesCorto(comp.mesContable, comp.diaVencimiento),
                                            color = TextSecondary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${maskedCurrency(comp.montoEsperado)} $baseCurrency", color = PrimaryLime, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    if (dueno != null) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("• ${dueno.dueno.nombre}", color = TextMuted, fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { viewModel.pagarCompromiso(comp.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryLime,
                                contentColor = OnPrimaryDark
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("pay_commitment_${comp.id}")
                        ) {
                            Text("Pagar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        }
    }
}
