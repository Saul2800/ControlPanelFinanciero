package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.example.data.model.CuentaResumen
import com.example.data.repository.DeleteResolutionMode
import com.example.ui.components.DeleteEntityTarget
import com.example.ui.components.DeleteResolutionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LinkOwnerToAccountDialog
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
            AccountDetailView(
                cuenta = cuenta,
                uiState = uiState,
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
                onToggleHabilitada = { habilitada ->
                    viewModel.toggleCuentaHabilitada(cuenta.cuenta.id, habilitada)
                },
                onRefresh = { viewModel.pullToRefresh() }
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
                Text("Dueños", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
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
                subtitle = "Crea un perfil de propietario para asociar tus cuentas bancarias, efectivo y presupuestos.",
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
                            "DINERO TOTAL • ${currentDueno.dueno.nombre.uppercase()}",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .clickable { viewModel.openSheet(ActiveSheet.VISIBLE_ACCOUNTS) }
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("owners_visible_accounts_pill")
                    ) {
                        Text(
                            "${uiState.cuentasActivasSumadasCount}/${uiState.cuentasTotalCount} cuentas",
                            color = SecondarySky,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.weight(1f)) {
                        TabularMoneyText(
                            amount = currentDueno.saldoFisicoTotal,
                            color = TextPrimary,
                            fontSize = 32,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(baseCurrency, color = SecondarySky, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 5.dp))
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

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ContainerHigh)
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Disponible Real", color = TextSecondary, fontSize = 10.sp)
                            TabularMoneyText(amount = currentDueno.dineroLibre, color = PrimaryLime, fontSize = 15)
                            Text("Deducidos fijos", color = TextMuted, fontSize = 9.sp)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ContainerHigh)
                            .padding(10.dp)
                    ) {
                        Column {
                            Text("Compromisos Fijos", color = TextSecondary, fontSize = 10.sp)
                            TabularMoneyText(amount = currentDueno.compromisosFijos, color = TextPrimary, fontSize = 15)
                            Text("$pendingCountForOwner pendientes", color = TextMuted, fontSize = 9.sp)
                        }
                    }
                }

                val ownerDebts = uiState.deudasCruzadas.filter {
                    it.duenoDeudorId == currentDueno.dueno.id || it.duenoAcreedorId == currentDueno.dueno.id
                }
                ownerDebts.forEach { d ->
                    Spacer(modifier = Modifier.height(10.dp))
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (d.duenoDeudorId == currentDueno.dueno.id)
                                        "Debes a ${d.duenoAcreedorNombre}: ${maskedCurrency(d.montoPendiente)} $baseCurrency"
                                    else
                                        "${d.duenoDeudorNombre} te debe: ${maskedCurrency(d.montoPendiente)} $baseCurrency",
                                    color = PrimaryLime,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(d.descripcionReciente, color = TextMuted, fontSize = 10.sp)
                            }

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
                                modifier = Modifier.height(36.dp)
                            ) {
                                Text("Administrar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Cuentas de ${currentDueno.dueno.nombre}", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(ContainerHigh)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("${ownerAccounts.size} cuentas", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.openSheet(ActiveSheet.NUEVA_CUENTA) }
                        .padding(4.dp)
                        .testTag("new_account_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Nueva", color = PrimaryLime, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.openSheet(ActiveSheet.MOVER_REASIGNAR) }
                        .padding(4.dp)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(2.dp))
                    Text("Mover", color = SecondarySky, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (ownerAccounts.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.AccountBalance,
                title = "Sin cuentas para ${currentDueno.dueno.nombre}",
                subtitle = "Agrega una cuenta bancaria, efectivo o fondo de ahorro.",
                actionLabel = "Crear Cuenta",
                onAction = { viewModel.openSheet(ActiveSheet.NUEVA_CUENTA) }
            )
        } else {
            ownerAccounts.forEach { c ->
                val icon = when (c.cuenta.tipo) {
                    "EFECTIVO" -> Icons.Default.Payments
                    "AHORRO" -> Icons.Default.Savings
                    else -> Icons.Default.CreditCard
                }
                val isShared = c.desglosePorDueno.size > 1
                val ownerBalance = if (c.desglosePorDueno.containsKey(currentDueno.dueno.id)) {
                    c.desglosePorDueno[currentDueno.dueno.id] ?: 0.0
                } else {
                    c.saldoFisico
                }

                val isEnabled = c.cuenta.habilitada
                val isVisible = c.cuenta.visibleEnDashboard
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
                        .padding(vertical = 4.dp)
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
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        c.cuenta.nombre,
                                        color = titleColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(ContainerHigh).padding(horizontal = 4.dp, vertical = 1.dp)) {
                                        Text(c.cuenta.tipo, color = TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (isShared) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(ContainerHigh).padding(horizontal = 4.dp, vertical = 1.dp)) {
                                            Text("Compartida", color = if (isEnabled) SecondarySky else TextMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                if (isShared) {
                                    Text(
                                        "Total cuenta: ${maskedCurrency(c.saldoFisico)} ${c.cuenta.moneda}",
                                        color = TextMuted,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            TabularMoneyText(
                                amount = ownerBalance,
                                color = balanceColor,
                                fontSize = 15,
                                fontWeight = FontWeight.Bold
                            )
                            Text(c.cuenta.moneda, color = TextMuted, fontSize = 9.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Presupuestos del Dueño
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
            Text("Presupuestos de ${currentDueno.dueno.nombre}", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        if (canCreateBudget) {
                            viewModel.openSheet(ActiveSheet.NUEVO_PRESUPUESTO)
                        } else {
                            viewModel.showToast("Primero crea una cuenta para ${currentDueno.dueno.nombre}")
                            viewModel.openSheet(ActiveSheet.NUEVA_CUENTA)
                        }
                    }
                    .padding(4.dp)
                    .testTag("new_budget_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Nuevo", color = PrimaryLime, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        val duenoPresupuestos = uiState.presupuestos.filter { it.destino.duenoId == currentDueno.dueno.id }
        if (duenoPresupuestos.isEmpty()) {
            if (!canCreateBudget) {
                EmptyStateCard(
                    icon = Icons.Default.AccountBalance,
                    title = "Primero crea una cuenta",
                    subtitle = "Para asignar un presupuesto a ${currentDueno.dueno.nombre}, primero debes crear al menos una cuenta.",
                    actionLabel = "Crear Cuenta",
                    onAction = { viewModel.openSheet(ActiveSheet.NUEVA_CUENTA) }
                )
            } else {
                EmptyStateCard(
                    icon = Icons.Default.FolderOpen,
                    title = "Sin presupuestos para ${currentDueno.dueno.nombre}",
                    subtitle = "Crea presupuestos para organizar los gastos o reservas de este dueño.",
                    actionLabel = "Crear Presupuesto",
                    onAction = { viewModel.openSheet(ActiveSheet.NUEVO_PRESUPUESTO) }
                )
            }
        } else {
            duenoPresupuestos.forEach { p ->
                val baseLimite = if (p.limite > 0) p.limite else (p.saldoDisponible + p.gastadoMes)
                val pct = if (baseLimite > 0) (p.gastadoMes / baseLimite).toFloat().coerceIn(0f, 1f) else 0f

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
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
                                Text(p.destino.nombre, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${maskedCurrency(p.gastadoMes)} / ${maskedCurrency(baseLimite)}",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(ContainerHigh)
                        ) {
                            if (pct > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(pct)
                                        .height(5.dp)
                                        .background(SecondarySky)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Disponible: ${maskedCurrency(p.saldoDisponible)} $baseCurrency", color = TextSecondary, fontSize = 11.sp)
                            Text("${(pct * 100).toInt()}% gastado", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Historial reciente del Dueño (incluye auditoría de cambios de nombre)
        val ownerHistory = uiState.movimientos.filter {
            it.duenoOrigenId == currentDueno.dueno.id || it.duenoDestinoId == currentDueno.dueno.id
        }.take(15)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.History, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Historial de ${currentDueno.dueno.nombre}", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Text("${ownerHistory.size} recientes", color = TextMuted, fontSize = 11.sp)
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (ownerHistory.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.History,
                title = "Sin historial para ${currentDueno.dueno.nombre}",
                subtitle = "Los movimientos y cambios de nombre registrados aparecerán aquí."
            )
        } else {
            ownerHistory.forEach { m ->
                val isAudit = m.tipoMovimiento == "CAMBIO_NOMBRE"
                val isSalida = m.duenoOrigenId == currentDueno.dueno.id && m.duenoDestinoId != currentDueno.dueno.id
                val amountVal = if (isSalida) -(m.montoSalida ?: 0.0) else (m.montoEntrada ?: m.montoSalida ?: 0.0)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardCerulean)
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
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
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("${m.fechaOperacion} • ${m.tipoMovimiento}", color = TextMuted, fontSize = 10.sp)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (isAudit) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ContainerHigh)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("Auditoría", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            TabularMoneyText(
                                amount = amountVal,
                                includeSign = true,
                                color = if (isSalida) DebtAlertRed else PrimaryLime,
                                fontSize = 13,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountDetailView(
    cuenta: CuentaResumen,
    uiState: AuraUiState,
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
    onToggleHabilitada: (Boolean) -> Unit = {},
    onRefresh: () -> Unit = {}
) {
    BackHandler { onBack() }

    val scrollState = rememberScrollState()
    var filterType by remember { mutableStateOf("TODOS") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showLinkOwnerDialog by remember { mutableStateOf(false) }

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

        // Hero Card de Cuenta (con interruptor de disponibilidad)
        val isEnabledAccount = cuenta.cuenta.habilitada
        val isVisibleAccount = cuenta.cuenta.visibleEnDashboard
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
                        Text(
                            if (isEnabledAccount) "Activa" else "Desactivada",
                            color = if (isEnabledAccount) PrimaryLime else TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Switch(
                            checked = isEnabledAccount,
                            onCheckedChange = onToggleHabilitada,
                            modifier = Modifier.testTag("account_enabled_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnPrimaryDark,
                                checkedTrackColor = PrimaryLime,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = ContainerHigh,
                                uncheckedBorderColor = Color.White.copy(alpha = 0.2f)
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text("SALDO FÍSICO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Row(verticalAlignment = Alignment.Bottom) {
                    TabularMoneyText(
                        amount = cuenta.saldoFisico,
                        color = if (isEnabledAccount) TextPrimary else TextSecondary,
                        fontSize = 32,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        cuenta.cuenta.moneda,
                        color = if (isEnabledAccount) SecondarySky else TextMuted,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Disponible real tras compromisos: ${maskedCurrency(cuenta.saldoDisponibleReal)} ${cuenta.cuenta.moneda}",
                    color = if (isNegativeAvailable) DebtAlertRed else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = if (isNegativeAvailable) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.testTag("account_real_available_text")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Distribución por Dueño (carrusel horizontal igual que en Inicio)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Distribución por Dueño", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (ownerEntries.size > 2) {
                                "${ownerEntries.size} dueños • Desliza para ver todos →"
                            } else {
                                "${ownerEntries.size} dueño(s)"
                            },
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .border(
                                1.dp,
                                if (isEnabledAccount) PrimaryLime.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.1f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable(enabled = isEnabledAccount) { showLinkOwnerDialog = true }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("link_owner_to_account_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.GroupAdd,
                                contentDescription = "Vincular dueño",
                                tint = if (isEnabledAccount) PrimaryLime else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                "Vincular",
                                color = if (isEnabledAccount) PrimaryLime else TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (ownerEntries.isEmpty()) {
                    Text("Sin saldo asignado actualmente en esta cuenta.", color = TextSecondary, fontSize = 12.sp)
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(ContainerHigh)
                    ) {
                        ownerEntries.forEachIndexed { idx, (_, monto) ->
                            val w = if (totalPositivo > 0.0) (monto.coerceAtLeast(0.0) / totalPositivo).toFloat() else 0f
                            if (w > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(w)
                                        .height(6.dp)
                                        .background(ownerPalette[idx % ownerPalette.size])
                                )
                            }
                        }
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val cardWidth = when (ownerEntries.size) {
                            1 -> maxWidth
                            2 -> (maxWidth - 8.dp) / 2
                            else -> ((maxWidth - 24.dp) / 2).coerceAtLeast(156.dp)
                        }

                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_owners_distribution_carousel"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(ownerEntries, key = { _, e -> e.key }) { idx, (duenoId, ownerAmount) ->
                                val duenoName = uiState.duenos.find { it.dueno.id == duenoId }?.dueno?.nombre ?: "Dueño"
                                val pct = if (totalPositivo > 0.0) ((ownerAmount / totalPositivo) * 100).toInt() else 0
                                val accentColor = ownerPalette[idx % ownerPalette.size]
                                val isCurrent = duenoId == uiState.selectedDuenoFilterId

                                Box(
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ContainerHigh)
                                        .border(
                                            width = if (isCurrent) 1.5.dp else 1.dp,
                                            color = if (isCurrent) accentColor else Color.White.copy(alpha = 0.08f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .padding(12.dp)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                duenoName,
                                                color = accentColor,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(accentColor.copy(alpha = 0.16f))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    "$pct%",
                                                    color = accentColor,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.Bottom) {
                                            TabularMoneyText(
                                                amount = ownerAmount,
                                                color = TextPrimary,
                                                fontSize = 18,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                cuenta.cuenta.moneda,
                                                color = TextSecondary,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(bottom = 2.dp)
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

        if (ownerEntries.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))

            // Presupuestos dentro de esta cuenta (desglose vertical por dueño participante)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .padding(16.dp)
                    .testTag("account_budgets_by_owner_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text(
                            "Presupuestos en esta Cuenta",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Solo saldos asignados dentro de ${cuenta.cuenta.nombre}",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    ownerEntries.forEachIndexed { idx, (duenoId, ownerAmount) ->
                        val duenoName = uiState.duenos.find { it.dueno.id == duenoId }?.dueno?.nombre ?: "Dueño"
                        val accentColor = ownerPalette[idx % ownerPalette.size]
                        val budgetRows = uiState.saldos4D
                            .filter { it.cuentaId == cuenta.cuenta.id && it.duenoId == duenoId && it.saldo != 0.0 }
                            .groupBy { it.destinoId }
                            .map { (destId, rows) ->
                                val destName = uiState.presupuestos.find { it.destino.id == destId }?.destino?.nombre ?: "General"
                                val isGeneral = destName.equals("General", ignoreCase = true)
                                Triple(destId, destName, isGeneral to rows.sumOf { it.saldo })
                            }
                            .sortedWith(
                                compareByDescending<Triple<Long, String, Pair<Boolean, Double>>> { it.third.first }
                                    .thenByDescending { it.third.second }
                            )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ContainerHigh)
                                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(accentColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            duenoName,
                                            color = accentColor,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        "${maskedCurrency(ownerAmount)} ${cuenta.cuenta.moneda}",
                                        color = TextPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (budgetRows.isEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("• General", color = TextSecondary, fontSize = 12.sp)
                                        Text(
                                            "${maskedCurrency(ownerAmount)} ${cuenta.cuenta.moneda}",
                                            color = TextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    budgetRows.forEach { (_, destName, meta) ->
                                        val (isGeneral, destSum) = meta
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    "• $destName",
                                                    color = if (isGeneral) TextSecondary else TextPrimary,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (isGeneral) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(CardCerulean)
                                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                                    ) {
                                                        Text(
                                                            "Sin asignar",
                                                            color = TextMuted,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                "${maskedCurrency(destSum)} ${cuenta.cuenta.moneda}",
                                                color = if (isGeneral) TextSecondary else TextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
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

        Spacer(modifier = Modifier.height(14.dp))

        val chips = listOf(
            "TODOS" to "Todos (${allAccountMovs.size})",
            "GASTOS" to "Gastos",
            "INGRESOS" to "Ingresos",
            "TRANSFERENCIAS" to "Transferencias",
            "REASIGNACION" to "Reasignación"
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(chips) { (key, label) ->
                val isSel = filterType == key
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { filterType = key }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        label,
                        color = if (isSel) OnPrimaryDark else TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (filteredMovs.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.CreditCard,
                title = "Sin movimientos en este filtro",
                subtitle = "Los movimientos registrados en ${cuenta.cuenta.nombre} aparecerán aquí."
            )
        } else {
            filteredMovs.forEach { m ->
                val isAudit = m.tipoMovimiento == "CAMBIO_NOMBRE"
                val isSalida = m.cuentaOrigenId == cuenta.cuenta.id
                val dueno = uiState.duenos.find { it.dueno.id == (if (isSalida) m.duenoOrigenId else m.duenoDestinoId) }
                val amountVal = if (isSalida) (m.montoSalida ?: 0.0) else (m.montoEntrada ?: 0.0)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardCerulean)
                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.descripcion.ifBlank { m.tipoMovimiento }, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("${m.fechaOperacion} • ${cuenta.cuenta.nombre}", color = TextMuted, fontSize = 11.sp)
                            if (dueno != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Box(modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(ContainerHigh).padding(horizontal = 5.dp, vertical = 1.dp)) {
                                    Text("Dueño: ${dueno.dueno.nombre}", color = SecondarySky, fontSize = 9.sp)
                                }
                            }
                        }

                        if (isAudit) {
                            Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(ContainerHigh).padding(horizontal = 8.dp, vertical = 4.dp)) {
                                Text("Auditoría", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            TabularMoneyText(
                                amount = if (isSalida) -amountVal else amountVal,
                                includeSign = true,
                                color = if (isSalida) DebtAlertRed else PrimaryLime,
                                fontSize = 14,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        }
    }
}
