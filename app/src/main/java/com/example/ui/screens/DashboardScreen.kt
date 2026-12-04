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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TrendingUp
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

private val InnerDarkContainer = Color(0xFF023C50)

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
    val pendingCommitments = (
        uiState.overdueCompromisos.filter { it.estado == "PENDIENTE" } +
            uiState.compromisos.filter { it.estado == "PENDIENTE" }
        ).distinctBy { it.id }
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

            // Month Selector & Status pill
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
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                            .testTag("dashboard_month_selector")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(formatMesNombre(uiState.mesContable), color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(" ▾", color = SecondarySky, fontSize = 12.sp)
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

                val hasCrossDebt = uiState.deudasCruzadas.isNotEmpty() || uiState.deudaCruzada != null
                val statusLabel = when {
                    uiState.isSyncing -> "SINCRONIZANDO"
                    hasCrossDebt -> "REVISAR DEUDA"
                    pendingCommitments.isNotEmpty() -> "${pendingCommitments.size} PENDIENTES"
                    else -> "AL DÍA"
                }
                val statusColor = when {
                    hasCrossDebt -> DebtAlertRed
                    else -> PrimaryLime
                }
                val statusContainer = when {
                    hasCrossDebt -> DebtAlertContainer
                    else -> ContainerHigh
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(statusContainer)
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
                                    val ownerId = uiState.selectedDuenoFilterId ?: heroDuenos.firstOrNull()?.dueno?.id
                                    if (ownerId != null) {
                                        viewModel.openSheet(ActiveSheet.VISIBLE_ACCOUNTS, duenoId = ownerId)
                                    } else {
                                        viewModel.openSheet(ActiveSheet.NUEVO_DUENO)
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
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
                    subtitle = "Comienza creando un Dueño y tu primera cuenta para administrar ingresos, gastos y apartados.",
                    actionLabel = "Crear Primer Dueño",
                    onAction = { viewModel.openSheet(ActiveSheet.NUEVO_DUENO) }
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val cardWidth = when (heroDuenos.size) {
                        1 -> maxWidth
                        2 -> (maxWidth - 10.dp) / 2
                        else -> ((maxWidth - 28.dp) / 2).coerceAtLeast(160.dp)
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
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(InnerDarkContainer)
                                                .clickable {
                                                    viewModel.openSheet(
                                                        ActiveSheet.VISIBLE_ACCOUNTS,
                                                        duenoId = dueno.dueno.id
                                                    )
                                                }
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                                .testTag("dashboard_visible_accounts_pill_$idx")
                                        ) {
                                            Text(
                                                "${dueno.cuentasActivasSumadasCount}/${dueno.cuentasCount} cuentas",
                                                color = SecondarySky,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    TabularMoneyText(
                                        amount = dueno.saldoFisicoTotal,
                                        fontSize = 26,
                                        showDecimals = false,
                                        color = if (dueno.saldoFisicoTotal < 0.0) DebtAlertRed else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // DEUDA ENTRE DUEÑOS BANNER
            if (uiState.deudasCruzadas.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(DebtAlertContainer)
                        .border(1.dp, DebtAlertRed.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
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
                                val hasSelfDebt = uiState.deudasCruzadas.any { it.duenoDeudorId == it.duenoAcreedorId }
                                val hasCrossOwnerDebt = uiState.deudasCruzadas.any { it.duenoDeudorId != it.duenoAcreedorId }
                                val debtHeaderLabel = when {
                                    hasSelfDebt && !hasCrossOwnerDebt -> "DEUDA PROPIA PENDIENTE"
                                    hasSelfDebt && hasCrossOwnerDebt -> "DEUDAS PENDIENTES"
                                    else -> "DEUDA ENTRE DUEÑOS"
                                }
                                Text(
                                    debtHeaderLabel,
                                    color = OnDebtAlert,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }

                        uiState.deudasCruzadas.forEachIndexed { idx, deuda ->
                            val isSelfDebt = deuda.duenoDeudorId == deuda.duenoAcreedorId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isSelfDebt) {
                                            "${deuda.duenoDeudorNombre} (entre sus cuentas)"
                                        } else {
                                            "${deuda.duenoDeudorNombre} debe a ${deuda.duenoAcreedorNombre}"
                                        },
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Monto: ", color = TextSecondary, fontSize = 12.sp)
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

            Spacer(modifier = Modifier.height(14.dp))

            // INGRESOS DEL MES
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
                            Icon(Icons.Default.TrendingUp, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ingresos del mes", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            formatMesNombre(uiState.mesContable, uppercaseMonthOnly = true),
                            color = SecondarySky,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    if (heroDuenos.isEmpty()) {
                        Text("Sin dueños registrados", color = TextSecondary, fontSize = 12.sp)
                    } else {
                        heroDuenos.forEachIndexed { idx, dueno ->
                            val accentColor = if (idx % 2 == 0) PrimaryLime else SecondarySky
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(InnerDarkContainer)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accentColor))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(dueno.dueno.nombre, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        maskedCurrency(dueno.ingresoMes, showDecimals = false, includeSign = true),
                                        color = PrimaryLime,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // GASTOS DEL MES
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
                            Text("Gastos del mes", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            formatMesNombre(uiState.mesContable, uppercaseMonthOnly = true),
                            color = SecondarySky,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    if (heroDuenos.isEmpty()) {
                        Text("Sin dueños registrados", color = TextSecondary, fontSize = 12.sp)
                    } else {
                        heroDuenos.forEachIndexed { idx, dueno ->
                            val accentColor = if (idx % 2 == 0) PrimaryLime else SecondarySky
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(InnerDarkContainer)
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accentColor))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(dueno.dueno.nombre, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        maskedCurrency(-dueno.gastoMes, showDecimals = false, includeSign = true),
                                        color = DebtAlertRed,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // GASTOS PENDIENTES
            Text("Gastos Pendientes", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)

            Spacer(modifier = Modifier.height(10.dp))

            if (pendingCommitments.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.CreditCard,
                    title = "Sin gastos pendientes este mes",
                    subtitle = "Administra tus plantillas recurrentes para generar compromisos automáticamente.",
                    actionLabel = "Ver Gastos Fijos",
                    onAction = { viewModel.openSheet(ActiveSheet.GASTOS_FIJOS_LISTA) }
                )
            } else {
                // Group commitments by owner
                val groupedPending = heroDuenos.mapNotNull { d ->
                    val comps = pendingCommitments.filter { it.duenoId == d.dueno.id }
                    if (comps.isNotEmpty()) d to comps else null
                }
                val otherPending = pendingCommitments.filter { c -> heroDuenos.none { it.dueno.id == c.duenoId } }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    groupedPending.forEachIndexed { ownerIdx, (dueno, comps) ->
                        val accentColor = if (ownerIdx % 2 == 0) PrimaryLime else SecondarySky
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(accentColor))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(dueno.dueno.nombre, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }

                            comps.forEach { comp ->
                                CommitmentItemCard(
                                    comp = comp,
                                    currentMesContable = uiState.mesContable,
                                    duenoNombre = dueno.dueno.nombre,
                                    baseCurrency = baseCurrency,
                                    onPagar = { viewModel.pagarCompromiso(comp.id) }
                                )
                            }
                        }
                    }

                    if (otherPending.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Otros", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            otherPending.forEach { comp ->
                                val duenoNombre = uiState.duenos.find { it.dueno.id == comp.duenoId }?.dueno?.nombre ?: ""
                                CommitmentItemCard(
                                    comp = comp,
                                    currentMesContable = uiState.mesContable,
                                    duenoNombre = duenoNombre,
                                    baseCurrency = baseCurrency,
                                    onPagar = { viewModel.pagarCompromiso(comp.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CommitmentItemCard(
    comp: com.example.data.model.CompromisoMesEntity,
    currentMesContable: String,
    duenoNombre: String,
    baseCurrency: String,
    onPagar: () -> Unit
) {
    val isOverdue = comp.mesContable < currentMesContable
    val icon = when {
        comp.nombre.contains("CFE", ignoreCase = true) || comp.nombre.contains("Luz", ignoreCase = true) || comp.nombre.contains("Electricidad", ignoreCase = true) -> Icons.Default.Bolt
        comp.nombre.contains("Internet", ignoreCase = true) || comp.nombre.contains("Fibra", ignoreCase = true) || comp.nombre.contains("Wifi", ignoreCase = true) -> Icons.Default.Wifi
        comp.nombre.contains("Tarjeta", ignoreCase = true) || comp.nombre.contains("Banorte", ignoreCase = true) || comp.nombre.contains("Credito", ignoreCase = true) || comp.nombre.contains("BBVA", ignoreCase = true) -> Icons.Default.CreditCard
        comp.nombre.contains("Renta", ignoreCase = true) || comp.nombre.contains("Casa", ignoreCase = true) -> Icons.Default.Home
        else -> Icons.Default.CreditCard
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isOverdue) DebtAlertContainer else CardCerulean)
            .border(
                1.dp,
                if (isOverdue) DebtAlertRed.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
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
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(InnerDarkContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = if (isOverdue) DebtAlertRed else PrimaryLime, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(comp.nombre, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isOverdue) DebtAlertRed.copy(alpha = 0.22f) else InnerDarkContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                if (isOverdue) "Rezagado • ${formatMesNombre(comp.mesContable)}"
                                else formatDiaMesCorto(comp.mesContable, comp.diaVencimiento),
                                color = if (isOverdue) DebtAlertRed else TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${maskedCurrency(comp.montoEsperado)} $baseCurrency",
                            color = PrimaryLime,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (duenoNombre.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("• $duenoNombre", color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onPagar,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryLime,
                    contentColor = OnPrimaryDark
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("pay_commitment_${comp.id}")
            ) {
                Text(if (isOverdue) "Pagar hoy" else "Pagar", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}
