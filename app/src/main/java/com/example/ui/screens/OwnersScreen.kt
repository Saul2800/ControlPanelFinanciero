package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AuditLogEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.MovimientoEntity
import com.example.data.model.belongsToOwner
import com.example.data.model.isHabilitadaPara
import com.example.data.model.isVisiblePara
import com.example.data.repository.DeleteResolutionMode
import com.example.ui.components.DeleteEntityTarget
import com.example.ui.components.DeleteResolutionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LinkOwnerToAccountDialog
import com.example.ui.components.MovementDetailDialog
import com.example.ui.components.PrivacyEyeButton
import com.example.ui.components.TabularMoneyText
import com.example.ui.components.maskedCurrency
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.CardDisabledSlateBlue
import com.example.ui.theme.CardHiddenBlueGray
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.ObsidianBackground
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
fun OwnersScreen(
    uiState: AuraUiState,
    viewModel: AuraViewModel,
    scrollToBudgets: Boolean = false,
    onScrollToBudgetsConsumed: () -> Unit = {}
) {
    var inspectingCuentaId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(scrollToBudgets) {
        if (scrollToBudgets) {
            inspectingCuentaId = null
        }
    }

    if (inspectingCuentaId != null) {
        val cuenta = uiState.cuentas.find { it.cuenta.id == inspectingCuentaId }
        if (cuenta != null) {
            val inspectingOwnerId = uiState.selectedDuenoFilterId?.takeIf { cuenta.belongsToOwner(it) }
                ?: cuenta.cuenta.duenoPrincipalId
            AccountDetailView(
                cuenta = cuenta,
                uiState = uiState,
                contextDuenoId = inspectingOwnerId,
                onBack = { inspectingCuentaId = null },
                onEdit = { viewModel.openSheet(ActiveSheet.EDITAR_CUENTA, cuentaId = cuenta.cuenta.id) },
                onDelete = { viewModel.deleteCuenta(cuenta.cuenta.id) },
                onDeleteWithOption = { mode, targetId ->
                    viewModel.deleteCuentaWithOption(cuenta.cuenta.id, mode, targetId)
                },
                onLinkOwner = { duenoId, monto, cuentaOrigenId, destinoOrigenId, categoriaId, descripcion ->
                    viewModel.vincularDuenoACuenta(
                        cuentaId = cuenta.cuenta.id,
                        duenoId = duenoId,
                        monto = monto,
                        cuentaOrigenId = cuentaOrigenId,
                        destinoOrigenId = destinoOrigenId,
                        categoriaId = categoriaId,
                        descripcion = descripcion
                    )
                },
                onCreateNewOwner = {
                    inspectingCuentaId = null
                    viewModel.openSheet(ActiveSheet.NUEVO_DUENO)
                },
                onTogglePrivacy = { viewModel.toggleOcultarSaldos() },
                onToggleHabilitada = { duenoId, habilitada ->
                    viewModel.toggleCuentaHabilitada(cuenta.cuenta.id, habilitada, duenoId)
                },
                onRefresh = { viewModel.pullToRefresh() },
                onCancelMovement = { id -> viewModel.cancelarMovimiento(id) },
                onEditMovement = { mov -> viewModel.openEditMovimiento(mov) }
            )
            return
        } else {
            inspectingCuentaId = null
        }
    }

    val selectedDuenoId = uiState.selectedDuenoFilterId ?: uiState.duenos.firstOrNull()?.dueno?.id
    val currentDueno = uiState.duenos.find { it.dueno.id == selectedDuenoId } ?: uiState.duenos.firstOrNull()
    val baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN"

    val scrollState = rememberScrollState()
    val ownerRowState = rememberLazyListState()
    var presupuestosSectionY by remember { mutableIntStateOf(0) }
    var showDeleteOwnerConfirm by remember { mutableStateOf(false) }
    var selectedMovementForDetail by remember { mutableStateOf<MovimientoEntity?>(null) }
    var selectedAuditLogForDetail by remember { mutableStateOf<AuditLogEntity?>(null) }
    var ownerHistoryFilter by remember { mutableStateOf("TODO") } // "TODO" | "MOVIMIENTOS" | "CAMBIOS"

    LaunchedEffect(currentDueno?.dueno?.id, uiState.duenos.size) {
        val idx = uiState.duenos.indexOfFirst { it.dueno.id == currentDueno?.dueno?.id }
        if (idx >= 0) {
            ownerRowState.animateScrollToItem(idx)
        }
    }

    LaunchedEffect(scrollToBudgets, currentDueno?.dueno?.id, presupuestosSectionY) {
        if (scrollToBudgets && currentDueno != null && presupuestosSectionY > 0) {
            scrollState.animateScrollTo((presupuestosSectionY - 16).coerceAtLeast(0))
            onScrollToBudgetsConsumed()
        }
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
                .testTag("owners_screen")
        ) {
            // App Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Dueños", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrivacyEyeButton(
                        hideBalances = uiState.ocultarSaldos,
                        onToggle = { viewModel.toggleOcultarSaldos() },
                        testTag = "owners_privacy_eye_btn"
                    )
                    IconButton(onClick = { viewModel.executeCloudflareSync() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sincronizar",
                            tint = if (uiState.isSyncing) PrimaryLime else TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Owner Pills Carousel
            LazyRow(
                state = ownerRowState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.duenos, key = { it.dueno.id }) { d ->
                    val isSel = d.dueno.id == currentDueno?.dueno?.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSel) PrimaryLime else ContainerHigh)
                            .clickable { viewModel.setDuenoFilter(d.dueno.id) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (d.dueno.esFondoAhorro) Icons.Default.Savings else Icons.Default.Person,
                                contentDescription = null,
                                tint = if (isSel) OnPrimaryDark else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                d.dueno.nombre,
                                color = if (isSel) OnPrimaryDark else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(ContainerHigh)
                            .clickable { viewModel.openSheet(ActiveSheet.NUEVO_DUENO) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("new_owner_pill")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nuevo", color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (currentDueno == null) {
                EmptyStateCard(
                    icon = Icons.Default.Person,
                    title = "Sin dueños registrados",
                    subtitle = "Crea un perfil de propietario para asociar tus cuentas bancarias, efectivo y apartados.",
                    actionLabel = "Crear Dueño",
                    onAction = { viewModel.openSheet(ActiveSheet.NUEVO_DUENO) }
                )
                return@Column
            }

            // Hero Card del Dueño
            val pendingCountForOwner = uiState.compromisos.count {
                it.duenoId == currentDueno.dueno.id && it.estado == "PENDIENTE"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PrimaryLime))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "SALDO TOTAL",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(InnerDarkContainer)
                                .clickable {
                                    viewModel.openSheet(
                                        ActiveSheet.VISIBLE_ACCOUNTS,
                                        duenoId = currentDueno.dueno.id
                                    )
                                }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("owners_visible_accounts_pill")
                        ) {
                            Text(
                                "${currentDueno.cuentasActivasSumadasCount}/${currentDueno.cuentasCount} cuentas",
                                color = SecondarySky,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.weight(1f)) {
                            TabularMoneyText(
                                amount = currentDueno.saldoFisicoTotal,
                                color = if (currentDueno.saldoFisicoTotal < 0.0) DebtAlertRed else TextPrimary,
                                fontSize = 30,
                                fontWeight = FontWeight.Bold,
                                showDecimals = true
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                baseCurrency,
                                color = SecondarySky,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.openSheet(ActiveSheet.EDITAR_DUENO, duenoId = currentDueno.dueno.id) },
                                modifier = Modifier.testTag("edit_owner_btn")
                            ) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Editar dueño",
                                    tint = SecondarySky,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { showDeleteOwnerConfirm = true },
                                modifier = Modifier.testTag("delete_owner_btn")
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Eliminar dueño",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Tira de Deuda Cruzada
                    val ownerDebts = uiState.deudasCruzadas.filter {
                        it.duenoDeudorId == currentDueno.dueno.id || it.duenoAcreedorId == currentDueno.dueno.id
                    }
                    if (ownerDebts.isNotEmpty()) {
                        val d = ownerDebts.first()
                        val isSelfDebt = d.duenoDeudorId == d.duenoAcreedorId
                        val isDebtor = d.duenoDeudorId == currentDueno.dueno.id
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(InnerDarkContainer)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    when {
                                        isSelfDebt -> "Deuda propia pendiente: ${maskedCurrency(d.montoPendiente)} $baseCurrency"
                                        isDebtor -> "Debes a ${d.duenoAcreedorNombre}: ${maskedCurrency(d.montoPendiente)} $baseCurrency"
                                        else -> "${d.duenoDeudorNombre} te debe: ${maskedCurrency(d.montoPendiente)} $baseCurrency"
                                    },
                                    color = PrimaryLime,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Button(
                                    onClick = {
                                        viewModel.openMoveOrLoanSheet(
                                            initialTab = 2,
                                            loanMode = 1,
                                            debtPair = d.duenoDeudorId to d.duenoAcreedorId
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime, contentColor = OnPrimaryDark),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Text("Administrar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (showDeleteOwnerConfirm) {
                        val paridad = (uiState.syncConfig?.paridadUsdMxn ?: 20.45).takeIf { it > 0.0 } ?: 20.45
                        val cuentasMap = uiState.cuentas.associateBy { it.cuenta.id }
                        val ownerTotalBase = uiState.saldos4D
                            .filter { it.duenoId == currentDueno.dueno.id }
                            .sumOf { s ->
                                val moneda = cuentasMap[s.cuentaId]?.cuenta?.moneda ?: baseCurrency
                                if (moneda == "USD" && baseCurrency == "MXN") s.saldo * paridad
                                else if (moneda == "MXN" && baseCurrency == "USD") s.saldo / paridad
                                else s.saldo
                            }
                        val ownerAccountsCount = uiState.cuentas.count { it.cuenta.duenoPrincipalId == currentDueno.dueno.id }
                        val ownerBudgetsCount = uiState.presupuestos.count { it.destino.duenoId == currentDueno.dueno.id }
                        val ownerTemplatesCount = uiState.gastosFijos.count { it.duenoId == currentDueno.dueno.id && it.activo }
                        val hasDebt = uiState.deudasCruzadas.any {
                            it.duenoDeudorId == currentDueno.dueno.id || it.duenoAcreedorId == currentDueno.dueno.id
                        }

                        DeleteResolutionDialog(
                            target = DeleteEntityTarget.Owner(
                                dueno = currentDueno,
                                totalSaldoBase = ownerTotalBase,
                                accountsCount = ownerAccountsCount,
                                budgetsCount = ownerBudgetsCount,
                                pendingCount = pendingCountForOwner,
                                templatesCount = ownerTemplatesCount,
                                hasCrossOwnerDebt = hasDebt
                            ),
                            availableOwners = uiState.duenos,
                            availableAccounts = uiState.cuentas,
                            availableBudgets = uiState.presupuestos,
                            baseCurrency = baseCurrency,
                            onDismiss = { showDeleteOwnerConfirm = false },
                            onGoToDebtManager = {
                                viewModel.openMoveOrLoanSheet(initialTab = 2, loanMode = 1)
                            },
                            onConfirm = { mode, targetId ->
                                showDeleteOwnerConfirm = false
                                viewModel.deleteDuenoWithOption(currentDueno.dueno.id, mode, targetId)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Cuentas del Dueño
            val ownerAccounts = uiState.cuentas.filter { c ->
                c.desglosePorDueno.containsKey(currentDueno.dueno.id) ||
                    c.cuenta.duenoPrincipalId == currentDueno.dueno.id ||
                    (c.desglosePorDueno.isEmpty() && c.cuenta.duenoPrincipalId == null)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Cuentas de ${currentDueno.dueno.nombre}",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(PrimaryLime)
                        .clickable { viewModel.openSheet(ActiveSheet.NUEVA_CUENTA) }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("new_account_btn")
                ) {
                    Text(
                        "Nueva Cuenta",
                        color = OnPrimaryDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (ownerAccounts.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalance,
                    title = "Sin cuentas para ${currentDueno.dueno.nombre}",
                    subtitle = "Agrega una cuenta bancaria, efectivo o fondo de ahorro.",
                    actionLabel = "Crear Cuenta",
                    onAction = { viewModel.openSheet(ActiveSheet.NUEVA_CUENTA) }
                )
            } else {
                // Categorizar según tipo de cuenta como en la imagen de referencia: BANCOS, EFECTIVO, AHORRO E INVERSIÓN
                fun mapTipoToHeader(tipo: String): String {
                    return when (tipo.uppercase()) {
                        "BANCO" -> "BANCOS"
                        "EFECTIVO" -> "EFECTIVO"
                        "AHORRO", "CREDITO", "CRÉDITO", "INVERSION", "INVERSIÓN" -> "AHORRO E INVERSIÓN"
                        else -> "OTRAS CUENTAS"
                    }
                }

                val categoryOrder = listOf("BANCOS", "EFECTIVO", "AHORRO E INVERSIÓN", "OTRAS CUENTAS")
                val groupedAccounts = ownerAccounts.groupBy { mapTipoToHeader(it.cuenta.tipo) }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    categoryOrder.forEach { categoryName ->
                        val accountsInCat = groupedAccounts[categoryName]
                        if (!accountsInCat.isNullOrEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    categoryName,
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )

                                accountsInCat.forEach { c ->
                                    val icon = when (c.cuenta.tipo.uppercase()) {
                                        "EFECTIVO" -> Icons.Default.Payments
                                        "AHORRO", "INVERSION", "INVERSIÓN" -> Icons.Default.Savings
                                        else -> Icons.Default.CreditCard
                                    }
                                    val isShared = c.desglosePorDueno.size > 1
                                    val ownerBalance = if (c.desglosePorDueno.containsKey(currentDueno.dueno.id)) {
                                        c.desglosePorDueno[currentDueno.dueno.id] ?: 0.0
                                    } else {
                                        c.saldoFisico
                                    }

                                    val isEnabled = c.isHabilitadaPara(currentDueno.dueno.id)
                                    val isVisible = c.isVisiblePara(currentDueno.dueno.id)
                                    val cardBg = when {
                                        !isEnabled -> CardDisabledSlateBlue
                                        !isVisible -> CardHiddenBlueGray
                                        else -> CardCerulean
                                    }
                                    val cardBorder = when {
                                        !isEnabled -> Color.White.copy(alpha = 0.06f)
                                        !isVisible -> Color.White.copy(alpha = 0.09f)
                                        else -> Color.White.copy(alpha = 0.12f)
                                    }
                                    val titleColor = if (isEnabled) TextPrimary else TextMuted
                                    val balanceColor = when {
                                        !isEnabled -> TextMuted
                                        ownerBalance < 0.0 -> DebtAlertRed
                                        !isVisible -> TextSecondary
                                        else -> TextPrimary
                                    }
                                    val iconTint = when {
                                        !isEnabled -> TextMuted
                                        !isVisible -> SecondarySky.copy(alpha = 0.7f)
                                        else -> SecondarySky
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(cardBg)
                                            .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                            .clickable { inspectingCuentaId = c.cuenta.id }
                                            .padding(14.dp)
                                            .testTag("account_card_${c.cuenta.id}")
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
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(InnerDarkContainer),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(
                                                            c.cuenta.nombre,
                                                            color = titleColor,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (isShared) {
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .background(InnerDarkContainer)
                                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                            ) {
                                                                Text("Compartida", color = SecondarySky, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }
                                                    if (isShared) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text(
                                                            if (isEnabled) {
                                                                "Total cuenta: ${maskedCurrency(c.saldoFisico)} ${c.cuenta.moneda}"
                                                            } else {
                                                                "Total cuenta: ${maskedCurrency(c.saldoFisico)} ${c.cuenta.moneda} • Tu parte desactivada"
                                                            },
                                                            color = if (isEnabled) TextSecondary else TextMuted,
                                                            fontSize = 11.sp
                                                        )
                                                    } else if (!isEnabled) {
                                                        Spacer(modifier = Modifier.height(2.dp))
                                                        Text("Cuenta desactivada", color = TextMuted, fontSize = 11.sp)
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Column(horizontalAlignment = Alignment.End) {
                                                TabularMoneyText(
                                                    amount = ownerBalance,
                                                    color = balanceColor,
                                                    fontSize = 16,
                                                    fontWeight = FontWeight.Bold,
                                                    showDecimals = true
                                                )
                                                Text(c.cuenta.moneda, color = SecondarySky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Apartados del Dueño (Presupuestos)
            val canCreateBudget = uiState.cuentas.isNotEmpty() && ownerAccounts.isNotEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        presupuestosSectionY = coordinates.positionInParent().y.toInt()
                    }
                    .testTag("owners_budgets_section_header"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Apartados de ${currentDueno.dueno.nombre}",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(PrimaryLime)
                        .clickable {
                            if (canCreateBudget) {
                                viewModel.openSheet(ActiveSheet.NUEVO_PRESUPUESTO)
                            } else {
                                viewModel.showToast("Primero crea una cuenta para ${currentDueno.dueno.nombre}")
                                viewModel.openSheet(ActiveSheet.NUEVA_CUENTA)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("new_budget_btn")
                ) {
                    Text(
                        "Nuevo Apartado",
                        color = OnPrimaryDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val duenoPresupuestos = uiState.presupuestos.filter { it.destino.duenoId == currentDueno.dueno.id }
            if (duenoPresupuestos.isEmpty()) {
                if (!canCreateBudget) {
                    EmptyStateCard(
                        icon = Icons.Default.AccountBalance,
                        title = "Primero crea una cuenta",
                        subtitle = "Para asignar un apartado a ${currentDueno.dueno.nombre}, primero debes crear al menos una cuenta.",
                        actionLabel = "Crear Cuenta",
                        onAction = { viewModel.openSheet(ActiveSheet.NUEVA_CUENTA) }
                    )
                } else {
                    EmptyStateCard(
                        icon = Icons.Default.FolderOpen,
                        title = "Sin apartados para ${currentDueno.dueno.nombre}",
                        subtitle = "Crea apartados para organizar los gastos o reservas de este dueño.",
                        actionLabel = "Crear Apartado",
                        onAction = { viewModel.openSheet(ActiveSheet.NUEVO_PRESUPUESTO) }
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    duenoPresupuestos.forEach { p ->
                        val baseLimite = if (p.limite > 0) p.limite else (p.saldoDisponible + p.gastadoMes)
                        val pct = if (baseLimite > 0) (p.gastadoMes / baseLimite).toFloat().coerceIn(0f, 1f) else 0f
                        val isNegative = p.saldoDisponible < 0.0

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(CardCerulean)
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                .clickable { viewModel.openSheet(ActiveSheet.PRESUPUESTO_DETALLE, presupuestoId = p.destino.id) }
                                .padding(14.dp)
                                .testTag("budget_card_${p.destino.id}")
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(SecondarySky))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(p.destino.nombre, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(
                                        "${maskedCurrency(p.gastadoMes)} / ${maskedCurrency(baseLimite)}",
                                        color = TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(InnerDarkContainer)
                                ) {
                                    if (pct > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(pct)
                                                .height(5.dp)
                                                .background(if (isNegative) DebtAlertRed else SecondarySky)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Disponible: ${maskedCurrency(p.saldoDisponible)} $baseCurrency",
                                        color = if (isNegative) DebtAlertRed else SecondarySky,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "${(pct * 100).toInt()}% gastado",
                                        color = SecondarySky,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Historial mixto (Movimientos + Registro Histórico de Auditoría)
            val ownerId = currentDueno.dueno.id
            val ownerMovements = uiState.movimientos.filter {
                (it.duenoOrigenId == ownerId || it.duenoDestinoId == ownerId) &&
                    it.tipoMovimiento != "CAMBIO_NOMBRE"
            }
            val ownerAuditLogs = uiState.auditLogs.filter { log ->
                log.duenoPrincipalId == ownerId ||
                    log.duenoSecundarioId == ownerId ||
                    (log.duenoPrincipalId == null && log.entidadTipo == "CATEGORIA")
            }

            val timelineEntries = remember(ownerMovements, ownerAuditLogs, ownerHistoryFilter) {
                val movEntries = if (ownerHistoryFilter == "CAMBIOS") {
                    emptyList()
                } else {
                    ownerMovements.map { m ->
                        val timePart = if (m.creadoEn.length >= 19) m.creadoEn.substring(10) else " 12:00:00"
                        OwnerTimelineEntry.MovementEntry(
                            movimiento = m,
                            sortTime = "${m.fechaOperacion}$timePart",
                            tieId = m.id
                        )
                    }
                }
                val auditEntries = if (ownerHistoryFilter == "MOVIMIENTOS") {
                    emptyList()
                } else {
                    ownerAuditLogs.map { log ->
                        OwnerTimelineEntry.AuditEntry(
                            audit = log,
                            sortTime = log.fechaHora.ifBlank { "${log.fechaDia} 00:00:00" },
                            tieId = log.id
                        )
                    }
                }
                (movEntries + auditEntries)
                    .sortedWith(
                        compareByDescending<OwnerTimelineEntry> { it.sortTime }
                            .thenByDescending { it.tieId }
                    )
                    .take(25)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.History, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Historial de ${currentDueno.dueno.nombre}",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text("${timelineEntries.size} recientes", color = TextMuted, fontSize = 11.sp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Filter Chips: Todo / Movimientos / Cambios
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val isSel = ownerHistoryFilter == "TODO"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSel) PrimaryLime else ContainerHigh)
                            .clickable { ownerHistoryFilter = "TODO" }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("owner_history_filter_all")
                    ) {
                        Text(
                            "Todo (${ownerMovements.size + ownerAuditLogs.size})",
                            color = if (isSel) OnPrimaryDark else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                item {
                    val isSel = ownerHistoryFilter == "MOVIMIENTOS"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSel) PrimaryLime else ContainerHigh)
                            .clickable { ownerHistoryFilter = "MOVIMIENTOS" }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("owner_history_filter_movements")
                    ) {
                        Text(
                            "Movimientos (${ownerMovements.size})",
                            color = if (isSel) OnPrimaryDark else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                item {
                    val isSel = ownerHistoryFilter == "CAMBIOS"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSel) PrimaryLime else ContainerHigh)
                            .clickable { ownerHistoryFilter = "CAMBIOS" }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("owner_history_filter_changes")
                    ) {
                        Text(
                            "Cambios (${ownerAuditLogs.size})",
                            color = if (isSel) OnPrimaryDark else TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (timelineEntries.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Default.History,
                    title = "Sin historial para ${currentDueno.dueno.nombre}",
                    subtitle = "Los movimientos, ediciones y cambios de auditoría aparecerán aquí."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    timelineEntries.forEach { entry ->
                        when (entry) {
                            is OwnerTimelineEntry.MovementEntry -> {
                                val m = entry.movimiento
                                val isSalida = m.duenoOrigenId == currentDueno.dueno.id && m.duenoDestinoId != currentDueno.dueno.id
                                val amountVal = if (isSalida) -(m.montoSalida ?: 0.0) else (m.montoEntrada ?: m.montoSalida ?: 0.0)

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CardCerulean)
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                        .clickable { selectedMovementForDetail = m }
                                        .padding(12.dp)
                                        .testTag("owner_history_movement_${m.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                m.descripcion.ifBlank { m.tipoMovimiento },
                                                color = TextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                "${m.fechaOperacion} • ${m.tipoMovimiento}",
                                                color = SecondarySky,
                                                fontSize = 11.sp
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                maskedCurrency(amountVal, includeSign = true),
                                                color = if (amountVal < 0) DebtAlertRed else PrimaryLime,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            IconButton(
                                                onClick = { selectedMovementForDetail = m },
                                                modifier = Modifier.size(28.dp).testTag("cancel_movement_icon_${m.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.Undo,
                                                    contentDescription = "Ver detalle o revertir movimiento",
                                                    tint = TextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            is OwnerTimelineEntry.AuditEntry -> {
                                val log = entry.audit
                                val badgeColor = when (log.accion) {
                                    "ELIMINADO", "CANCELADO" -> DebtAlertRed
                                    "EDITADO" -> SecondarySky
                                    else -> PrimaryLime
                                }
                                val entityLabel = when (log.entidadTipo) {
                                    "MOVIMIENTO" -> "Movimiento"
                                    "CUENTA" -> "Cuenta"
                                    "APARTADO" -> "Apartado"
                                    "DUENO" -> "Dueño"
                                    "CATEGORIA" -> "Categoría"
                                    "GASTO_FIJO" -> "Gasto Fijo"
                                    else -> log.entidadTipo
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ContainerHigh)
                                        .border(1.dp, badgeColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                        .clickable { selectedAuditLogForDetail = log }
                                        .padding(12.dp)
                                        .testTag("owner_audit_log_${log.id}")
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(badgeColor.copy(alpha = 0.18f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        log.accion,
                                                        color = badgeColor,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(
                                                    entityLabel,
                                                    color = TextMuted,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (log.huboDobleConfirmacion) {
                                                    Icon(
                                                        Icons.Default.Verified,
                                                        contentDescription = "Autorizado con doble confirmación",
                                                        tint = DebtAlertRed,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                log.fechaHora.take(16),
                                                color = TextMuted,
                                                fontSize = 10.sp
                                            )
                                        }
                                        Text(
                                            log.titulo,
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (log.resumenCambio.isNotBlank()) {
                                            Text(
                                                log.resumenCambio,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMovementForDetail?.let { mov ->
        MovementDetailDialog(
            movimiento = mov,
            duenos = uiState.duenos,
            cuentas = uiState.cuentas,
            presupuestos = uiState.presupuestos,
            categorias = uiState.categorias,
            baseCurrency = baseCurrency,
            periodos = uiState.periodos,
            onDismiss = { selectedMovementForDetail = null },
            onCancelMovement = { id -> viewModel.cancelarMovimiento(id) },
            onEditMovement = { m -> viewModel.openEditMovimiento(m) }
        )
    }

    selectedAuditLogForDetail?.let { log ->
        AuditLogDetailDialog(
            auditLog = log,
            onDismiss = { selectedAuditLogForDetail = null }
        )
    }
}

private sealed interface OwnerTimelineEntry {
    val sortTime: String
    val tieId: Long

    data class MovementEntry(
        val movimiento: MovimientoEntity,
        override val sortTime: String,
        override val tieId: Long
    ) : OwnerTimelineEntry

    data class AuditEntry(
        val audit: AuditLogEntity,
        override val sortTime: String,
        override val tieId: Long
    ) : OwnerTimelineEntry
}

@Composable
private fun AuditLogDetailDialog(
    auditLog: AuditLogEntity,
    onDismiss: () -> Unit
) {
    val badgeColor = when (auditLog.accion) {
        "ELIMINADO", "CANCELADO" -> DebtAlertRed
        "EDITADO" -> SecondarySky
        else -> PrimaryLime
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardCerulean,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        modifier = Modifier.testTag("audit_log_detail_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(badgeColor.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(auditLog.accion, color = badgeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(auditLog.entidadTipo, color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(auditLog.titulo, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Fecha y hora: ${auditLog.fechaHora}", color = TextMuted, fontSize = 11.sp)
                if (auditLog.resumenCambio.isNotBlank()) {
                    Text(auditLog.resumenCambio, color = TextPrimary, fontSize = 13.sp)
                }
                if (!auditLog.valorAnterior.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("VALOR ANTERIOR", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(auditLog.valorAnterior, color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
                if (!auditLog.valorNuevo.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("VALOR NUEVO", color = PrimaryLime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(auditLog.valorNuevo, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                if (auditLog.huboDobleConfirmacion) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DebtAlertRed.copy(alpha = 0.14f))
                            .padding(8.dp)
                    ) {
                        Text(
                            "Autorizado con doble confirmación permitiendo saldo negativo.",
                            color = DebtAlertRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = PrimaryLime, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailView(
    cuenta: CuentaResumen,
    uiState: AuraUiState,
    contextDuenoId: Long? = null,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDeleteWithOption: (DeleteResolutionMode, Long?) -> Unit = { _, _ -> onDelete() },
    onLinkOwner: (
        duenoId: Long,
        monto: Double,
        cuentaOrigenId: Long?,
        destinoOrigenId: Long?,
        categoriaId: Long?,
        descripcion: String
    ) -> Unit = { _, _, _, _, _, _ -> },
    onCreateNewOwner: () -> Unit = {},
    onTogglePrivacy: () -> Unit = {},
    onToggleHabilitada: (Long?, Boolean) -> Unit = { _, _ -> },
    onRefresh: () -> Unit = {},
    onCancelMovement: (Long) -> Unit = {},
    onEditMovement: (MovimientoEntity) -> Unit = {}
) {
    BackHandler { onBack() }

    val scrollState = rememberScrollState()
    var filterType by remember { mutableStateOf("TODOS") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showLinkOwnerDialog by remember { mutableStateOf(false) }
    var selectedMovementForDetail by remember { mutableStateOf<MovimientoEntity?>(null) }

    val ownerEntries = cuenta.desglosePorDueno.entries
        .filter { it.value != 0.0 }
        .sortedByDescending { it.value }
    val totalPositivo = ownerEntries.sumOf { it.value.coerceAtLeast(0.0) }

    val allAccountMovs = uiState.movimientos.filter {
        it.cuentaOrigenId == cuenta.cuenta.id || it.cuentaDestinoId == cuenta.cuenta.id
    }
    val filteredMovs = when (filterType) {
        "GASTOS" -> allAccountMovs.filter { it.tipoMovimiento == "GASTO" || it.tipoMovimiento == "AJUSTE" }
        "INGRESOS" -> allAccountMovs.filter { it.tipoMovimiento == "INGRESO" }
        "TRANSFERENCIAS" -> allAccountMovs.filter { it.tipoMovimiento == "MOVIMIENTO_INTERNO" || it.tipoMovimiento == "CAMBIO_DIVISA" }
        "REASIGNACION" -> allAccountMovs.filter { it.tipoMovimiento == "REASIGNACION" || it.tipoMovimiento == "CIERRE_MES" }
        else -> allAccountMovs
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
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
                .testTag("account_detail_view")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar", tint = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Detalles de Cuenta", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrivacyEyeButton(
                        hideBalances = uiState.ocultarSaldos,
                        onToggle = onTogglePrivacy,
                        testTag = "account_detail_privacy_eye_btn"
                    )
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_account_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Editar cuenta", tint = SecondarySky)
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("delete_account_btn")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar cuenta", tint = DebtAlertRed)
                    }
                }
            }

            if (showDeleteConfirm) {
                val accPendingCount = uiState.compromisos.count { it.cuentaId == cuenta.cuenta.id && it.estado == "PENDIENTE" }
                val accTemplatesCount = uiState.gastosFijos.count { it.cuentaSugeridaId == cuenta.cuenta.id && it.activo }
                DeleteResolutionDialog(
                    target = DeleteEntityTarget.Account(
                        cuenta = cuenta,
                        ownerSharesCount = ownerEntries.size,
                        pendingCount = accPendingCount,
                        templatesCount = accTemplatesCount
                    ),
                    availableOwners = uiState.duenos,
                    availableAccounts = uiState.cuentas,
                    availableBudgets = uiState.presupuestos,
                    baseCurrency = cuenta.cuenta.moneda,
                    onDismiss = { showDeleteConfirm = false },
                    onConfirm = { mode, targetId ->
                        showDeleteConfirm = false
                        onDeleteWithOption(mode, targetId)
                    }
                )
            }

            if (showLinkOwnerDialog) {
                LinkOwnerToAccountDialog(
                    cuenta = cuenta,
                    duenos = uiState.duenos,
                    existingOwnerIds = ownerEntries.map { it.key }.toSet(),
                    allAccounts = uiState.cuentas,
                    allBudgets = uiState.presupuestos,
                    saldos4D = uiState.saldos4D,
                    categorias = uiState.categorias,
                    onDismiss = { showLinkOwnerDialog = false },
                    onCreateNewOwner = {
                        showLinkOwnerDialog = false
                        onCreateNewOwner()
                    },
                    onSubmit = { duenoId, monto, cuentaOrigenId, destinoOrigenId, categoriaId, descripcion ->
                        showLinkOwnerDialog = false
                        onLinkOwner(duenoId, monto, cuentaOrigenId, destinoOrigenId, categoriaId, descripcion)
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val isSharedAccount = ownerEntries.size > 1
            val ownerPalette = remember {
                listOf(
                    PrimaryLime,
                    SecondarySky,
                    Color(0xFFFFB74D),
                    Color(0xFFBA68C8),
                    Color(0xFF4DD0E1)
                )
            }

            // Hero Card de Cuenta (con interruptor de disponibilidad por dueño)
            val activeOwnerId = contextDuenoId?.takeIf { cuenta.belongsToOwner(it) }
                ?: cuenta.cuenta.duenoPrincipalId
                ?: ownerEntries.firstOrNull()?.key
            val activeOwnerName = activeOwnerId?.let { id ->
                uiState.duenos.find { it.dueno.id == id }?.dueno?.nombre
            }
            val isEnabledAccount = cuenta.isHabilitadaPara(activeOwnerId)
            val isVisibleAccount = cuenta.isVisiblePara(activeOwnerId)
            val heroBg = when {
                !isEnabledAccount -> CardDisabledSlateBlue
                !isVisibleAccount -> CardHiddenBlueGray
                else -> CardCerulean
            }
            val heroBorder = when {
                !isEnabledAccount -> Color.White.copy(alpha = 0.08f)
                isSharedAccount -> SecondarySky.copy(alpha = 0.45f)
                !isVisibleAccount -> Color.White.copy(alpha = 0.10f)
                else -> Color.White.copy(alpha = 0.15f)
            }
            val isNegativeAvailable = cuenta.saldoDisponibleReal < 0.0

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(heroBg)
                    .border(
                        width = 1.dp,
                        color = heroBorder,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(16.dp)
                    .testTag("account_detail_hero_card")
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                Icons.Default.CreditCard,
                                contentDescription = null,
                                tint = if (isEnabledAccount) SecondarySky else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                cuenta.cuenta.nombre,
                                color = if (isEnabledAccount) TextPrimary else TextSecondary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(ContainerHigh).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                Text(cuenta.cuenta.tipo, color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    if (isEnabledAccount) "Activa" else "Desactivada",
                                    color = if (isEnabledAccount) PrimaryLime else TextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isSharedAccount && activeOwnerName != null) {
                                    Text(
                                        activeOwnerName,
                                        color = TextSecondary,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                            Switch(
                                checked = isEnabledAccount,
                                onCheckedChange = { onToggleHabilitada(activeOwnerId, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = OnPrimaryDark,
                                    checkedTrackColor = PrimaryLime,
                                    uncheckedThumbColor = TextMuted,
                                    uncheckedTrackColor = ContainerHigh
                                ),
                                modifier = Modifier.testTag("account_enable_switch")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                "SALDO FÍSICO EN CUENTA",
                                color = TextMuted,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                TabularMoneyText(
                                    amount = cuenta.saldoFisico,
                                    color = when {
                                        !isEnabledAccount -> TextSecondary
                                        cuenta.saldoFisico < 0.0 -> DebtAlertRed
                                        else -> TextPrimary
                                    },
                                    fontSize = 28,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    cuenta.cuenta.moneda,
                                    color = SecondarySky,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Disponible real tras compromisos: ${maskedCurrency(cuenta.saldoDisponibleReal)} ${cuenta.cuenta.moneda}",
                        color = if (isNegativeAvailable) DebtAlertRed else SecondarySky,
                        fontSize = 11.sp,
                        fontWeight = if (isNegativeAvailable) FontWeight.Bold else FontWeight.Normal
                    )

                    if (isSharedAccount && totalPositivo > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(ContainerHigh)
                        ) {
                            ownerEntries.forEachIndexed { idx, entry ->
                                val pct = (entry.value.coerceAtLeast(0.0) / totalPositivo).toFloat()
                                if (pct > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .weight(pct)
                                            .fillMaxSize()
                                            .background(ownerPalette.getOrElse(idx) { SecondarySky })
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Desglose de Dueños en la cuenta
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (isSharedAccount) "Dueños participantes (${ownerEntries.size})" else "Dueño titular",
                    color = TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ContainerHigh)
                        .clickable { showLinkOwnerDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("link_owner_btn")
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Vincular Dueño", color = PrimaryLime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            ownerEntries.forEachIndexed { idx, entry ->
                val dueno = uiState.duenos.find { it.dueno.id == entry.key }
                val isPrincipal = cuenta.cuenta.duenoPrincipalId == entry.key
                val pct = if (totalPositivo > 0) ((entry.value / totalPositivo) * 100).toInt() else 0
                val color = ownerPalette.getOrElse(idx) { SecondarySky }
                val isParticipantEnabled = cuenta.isHabilitadaPara(entry.key)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isParticipantEnabled) CardCerulean else CardDisabledSlateBlue)
                        .border(1.dp, Color.White.copy(alpha = if (isParticipantEnabled) 0.08f else 0.04f), RoundedCornerShape(12.dp))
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
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(if (isParticipantEnabled) color else TextMuted))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        dueno?.dueno?.nombre ?: "Dueño #${entry.key}",
                                        color = if (isParticipantEnabled) TextPrimary else TextMuted,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isPrincipal) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(ContainerHigh).padding(horizontal = 4.dp, vertical = 1.dp)) {
                                            Text("Titular", color = SecondarySky, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    if (!isParticipantEnabled) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(ContainerHigh).padding(horizontal = 4.dp, vertical = 1.dp)) {
                                            Text("Desactivada", color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                if (isSharedAccount) {
                                    Text("$pct% del saldo", color = TextMuted, fontSize = 10.sp)
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TabularMoneyText(
                                amount = entry.value,
                                color = if (isParticipantEnabled) TextPrimary else TextMuted,
                                fontSize = 14,
                                fontWeight = FontWeight.Bold
                            )
                            if (isSharedAccount) {
                                Switch(
                                    checked = isParticipantEnabled,
                                    onCheckedChange = { onToggleHabilitada(entry.key, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = OnPrimaryDark,
                                        checkedTrackColor = PrimaryLime,
                                        uncheckedThumbColor = TextMuted,
                                        uncheckedTrackColor = ContainerHigh
                                    ),
                                    modifier = Modifier.testTag("participant_enable_switch_${entry.key}")
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Movimientos en la cuenta
            Text("Movimientos de la cuenta", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("TODOS", "GASTOS", "INGRESOS", "TRANSFERENCIAS", "REASIGNACION").forEach { t ->
                    val isSel = filterType == t
                    item {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSel) PrimaryLime else ContainerHigh)
                                .clickable { filterType = t }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(t, color = if (isSel) OnPrimaryDark else TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredMovs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ContainerHigh)
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Sin movimientos para este filtro", color = TextSecondary, fontSize = 12.sp)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    filteredMovs.take(20).forEach { m ->
                        val isSalida = m.cuentaOrigenId == cuenta.cuenta.id
                        val amt = if (isSalida) -(m.montoSalida ?: 0.0) else (m.montoEntrada ?: 0.0)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardCerulean)
                                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
                                .clickable { selectedMovementForDetail = m }
                                .padding(10.dp)
                                .testTag("account_movement_item_${m.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.descripcion.ifBlank { m.tipoMovimiento }, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${m.fechaOperacion} • ${m.tipoMovimiento}", color = TextMuted, fontSize = 9.sp)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TabularMoneyText(
                                        amount = amt,
                                        includeSign = true,
                                        color = if (amt < 0) DebtAlertRed else PrimaryLime,
                                        fontSize = 12,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { selectedMovementForDetail = m },
                                        modifier = Modifier.size(24.dp).testTag("cancel_acc_movement_icon_${m.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Undo,
                                            contentDescription = "Cancelar movimiento",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMovementForDetail?.let { mov ->
        MovementDetailDialog(
            movimiento = mov,
            duenos = uiState.duenos,
            cuentas = uiState.cuentas,
            presupuestos = uiState.presupuestos,
            categorias = uiState.categorias,
            baseCurrency = uiState.syncConfig?.divisaBase ?: "MXN",
            periodos = uiState.periodos,
            onDismiss = { selectedMovementForDetail = null },
            onCancelMovement = onCancelMovement,
            onEditMovement = onEditMovement
        )
    }
}
