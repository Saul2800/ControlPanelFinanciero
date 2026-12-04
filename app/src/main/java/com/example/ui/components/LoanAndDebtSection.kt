package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import com.example.data.model.CategoriaEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.DeudaRelacionDetalle
import com.example.data.model.DuenoResumen
import com.example.data.model.PeriodoContableEntity
import com.example.data.model.PresupuestoResumen
import com.example.data.model.Saldo4D
import com.example.data.model.belongsToOwner
import com.example.data.model.isHabilitadaPara
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertContainer
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.round

@Composable
fun LoanAndDebtSection(
    cuentas: List<CuentaResumen>,
    duenos: List<DuenoResumen>,
    presupuestos: List<PresupuestoResumen>,
    categorias: List<CategoriaEntity>,
    saldos4D: List<Saldo4D>,
    deudasCruzadas: List<DeudaRelacionDetalle>,
    paridadUsdMxn: Double,
    baseCurrency: String,
    mesContable: String = getCurrentSystemMonth(),
    periodos: List<PeriodoContableEntity> = emptyList(),
    initialLoanMode: Int,
    selectedDebtPair: Pair<Long, Long>?,
    onDismiss: () -> Unit,
    onRegistrarPrestamo: (
        duenoAcreedorId: Long,
        cuentaAcreedorId: Long,
        destinoAcreedorId: Long,
        duenoDeudorId: Long,
        monto: Double,
        gastoDirecto: Boolean,
        cuentaDeudorId: Long?,
        destinoDeudorId: Long?,
        categoriaId: Long?,
        descripcion: String,
        fecha: String
    ) -> Unit,
    onAbonarDeuda: (
        duenoDeudorId: Long,
        cuentaOrigenId: Long,
        destinoOrigenId: Long,
        duenoAcreedorId: Long,
        cuentaDestinoId: Long,
        destinoDestinoId: Long,
        montoSalida: Double,
        descripcion: String,
        fecha: String
    ) -> Unit,
    onCondonarDeuda: (
        duenoDeudorId: Long,
        duenoAcreedorId: Long,
        monto: Double,
        descripcion: String,
        fecha: String
    ) -> Unit,
    onCreateCategory: ((nombre: String, tipo: String, icono: String, onCreated: (Long) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier,
    onDirtyChange: (Boolean) -> Unit = {}
) {
    val regularDuenos = remember(duenos) {
        duenos.filter { !it.dueno.esFondoAhorro }.ifEmpty { duenos }
    }

    val dismissKeyboard = rememberDismissKeyboard()

    Column(modifier = modifier.fillMaxWidth()) {
        val canUseLoanSection = regularDuenos.isNotEmpty() &&
            cuentas.isNotEmpty() &&
            presupuestos.isNotEmpty() &&
            (regularDuenos.size >= 2 || cuentas.size >= 2 || deudasCruzadas.isNotEmpty())
        if (!canUseLoanSection) {
            LaunchedEffect(Unit) { onDirtyChange(false) }
            EmptyStateCard(
                icon = Icons.Default.SwapHoriz,
                title = "Se requieren más cuentas o dueños",
                subtitle = "Para prestar o administrar deudas necesitas al menos 2 dueños o 2 cuentas propias con apartados.",
                actionLabel = "Entendido",
                onAction = onDismiss
            )
            return@Column
        }

        var loanMode by rememberSaveable(initialLoanMode, selectedDebtPair?.first, selectedDebtPair?.second) {
            mutableIntStateOf(
                if (initialLoanMode == 1 && deudasCruzadas.isNotEmpty()) 1 else initialLoanMode.coerceIn(0, 1)
            )
        }

        // Sub-mode switcher: Tomar Prestado (0) vs Devolver / Administrar (1)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ContainerHigh)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val borrowActive = loanMode == 0
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (borrowActive) SecondarySky else Color.Transparent)
                    .clickable {
                        dismissKeyboard()
                        loanMode = 0
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("loan_mode_borrow_tab"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Tomar Prestado",
                    color = if (borrowActive) OnPrimaryDark else TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val repayActive = loanMode == 1
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (repayActive) PrimaryLime else Color.Transparent)
                    .clickable {
                        dismissKeyboard()
                        loanMode = 1
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("loan_mode_repay_tab"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Devolver",
                        color = if (repayActive) OnPrimaryDark else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (deudasCruzadas.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (repayActive) OnPrimaryDark.copy(alpha = 0.2f) else DebtAlertRed)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                "${deudasCruzadas.size}",
                                color = if (repayActive) OnPrimaryDark else Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (loanMode == 0) {
            BorrowMoneyContent(
                regularDuenos = regularDuenos,
                cuentas = cuentas,
                presupuestos = presupuestos,
                categorias = categorias,
                saldos4D = saldos4D,
                paridadUsdMxn = paridadUsdMxn,
                mesContable = mesContable,
                periodos = periodos,
                onRegistrarPrestamo = onRegistrarPrestamo,
                onCreateCategory = onCreateCategory,
                modifier = Modifier.weight(1f, fill = false),
                onDirtyChange = onDirtyChange
            )
        } else {
            RepayOrManageDebtContent(
                cuentas = cuentas,
                presupuestos = presupuestos,
                saldos4D = saldos4D,
                deudasCruzadas = deudasCruzadas,
                paridadUsdMxn = paridadUsdMxn,
                baseCurrency = baseCurrency,
                mesContable = mesContable,
                periodos = periodos,
                selectedDebtPair = selectedDebtPair,
                onSwitchToBorrow = { loanMode = 0 },
                onAbonarDeuda = onAbonarDeuda,
                onCondonarDeuda = onCondonarDeuda,
                modifier = Modifier.weight(1f, fill = false),
                onDirtyChange = onDirtyChange
            )
        }
    }
}

private fun slotBalance(
    saldos4D: List<Saldo4D>,
    cuentaId: Long,
    duenoId: Long,
    destinoId: Long
): Double {
    return round(
        saldos4D
            .filter { it.cuentaId == cuentaId && it.duenoId == duenoId && it.destinoId == destinoId }
            .sumOf { it.saldo } * 100.0
    ) / 100.0
}

private fun pickBestSlotForOwner(
    duenoId: Long,
    cuentas: List<CuentaResumen>,
    presupuestos: List<PresupuestoResumen>,
    saldos4D: List<Saldo4D>
): Pair<Long, Long>? {
    val ownerAccounts = cuentas.filter { it.isHabilitadaPara(duenoId) && it.belongsToOwner(duenoId) }
    val ownerBudgets = presupuestos.filter { it.destino.duenoId == duenoId }
    if (ownerAccounts.isEmpty() || ownerBudgets.isEmpty()) return null
    val positiveSlot = saldos4D
        .filter { it.duenoId == duenoId && it.saldo > 0.0 }
        .groupBy { it.cuentaId to it.destinoId }
        .maxByOrNull { (_, list) -> list.sumOf { it.saldo } }
        ?.key
    if (positiveSlot != null &&
        ownerAccounts.any { it.cuenta.id == positiveSlot.first } &&
        ownerBudgets.any { it.destino.id == positiveSlot.second }
    ) {
        return positiveSlot
    }
    val preferredAccount = ownerAccounts.firstOrNull { it.cuenta.duenoPrincipalId == duenoId } ?: ownerAccounts.first()
    val preferredBudget = ownerBudgets.first()
    return preferredAccount.cuenta.id to preferredBudget.destino.id
}

@Composable
private fun BorrowMoneyContent(
    regularDuenos: List<DuenoResumen>,
    cuentas: List<CuentaResumen>,
    presupuestos: List<PresupuestoResumen>,
    categorias: List<CategoriaEntity>,
    saldos4D: List<Saldo4D>,
    paridadUsdMxn: Double,
    mesContable: String,
    periodos: List<PeriodoContableEntity>,
    onRegistrarPrestamo: (
        duenoAcreedorId: Long,
        cuentaAcreedorId: Long,
        destinoAcreedorId: Long,
        duenoDeudorId: Long,
        monto: Double,
        gastoDirecto: Boolean,
        cuentaDeudorId: Long?,
        destinoDeudorId: Long?,
        categoriaId: Long?,
        descripcion: String,
        fecha: String
    ) -> Unit,
    onCreateCategory: ((nombre: String, tipo: String, icono: String, onCreated: (Long) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier,
    onDirtyChange: (Boolean) -> Unit = {}
) {
    val enabledCuentas = cuentas.filter { c ->
        val owners = regularDuenos.filter { c.belongsToOwner(it.dueno.id) }
        if (owners.isEmpty()) c.cuenta.habilitada else owners.any { c.isHabilitadaPara(it.dueno.id) }
    }
    Column(modifier = modifier.fillMaxWidth()) {
        if (enabledCuentas.isEmpty()) {
            LaunchedEffect(Unit) { onDirtyChange(false) }
            EmptyStateCard(
                icon = Icons.Default.AccountBalance,
                title = "Sin cuentas activas",
                subtitle = "Todas tus cuentas están desactivadas. Habilita al menos una cuenta en Dueños para registrar préstamos.",
                actionLabel = "Entendido",
                onAction = {}
            )
            return@Column
        }

        var amountValue by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
        var nota by rememberSaveable { mutableStateOf("") }
        var gastoDirecto by rememberSaveable { mutableStateOf(false) }
        var selectedDate by rememberSaveable(mesContable) {
            mutableStateOf(defaultOpenDateForMes(mesContable, periodos))
        }
        var showInlineNewCategory by rememberSaveable { mutableStateOf(false) }

    val defaultAcreedor = remember(regularDuenos, enabledCuentas, presupuestos) {
        regularDuenos.firstOrNull { d ->
            enabledCuentas.any { it.belongsToOwner(d.dueno.id) && it.isHabilitadaPara(d.dueno.id) } &&
                presupuestos.any { it.destino.duenoId == d.dueno.id }
        }?.dueno?.id ?: regularDuenos.getOrNull(1)?.dueno?.id ?: regularDuenos.first().dueno.id
    }
    var acreedorId by rememberSaveable { mutableStateOf(defaultAcreedor) }
    var deudorId by rememberSaveable {
        mutableStateOf(
            regularDuenos.firstOrNull { it.dueno.id != acreedorId }?.dueno?.id ?: regularDuenos.first().dueno.id
        )
    }

    val isSameOwner = acreedorId == deudorId
    androidx.compose.runtime.LaunchedEffect(isSameOwner) {
        if (isSameOwner) {
            gastoDirecto = false
        }
    }

    val acreedorSlotInit = remember(acreedorId, saldos4D, enabledCuentas, presupuestos) {
        pickBestSlotForOwner(acreedorId, enabledCuentas, presupuestos, saldos4D)
    }
    var cuentaAcreedorId by rememberSaveable(acreedorId) {
        mutableStateOf(acreedorSlotInit?.first ?: 0L)
    }
    var destinoAcreedorId by rememberSaveable(acreedorId) {
        mutableStateOf(acreedorSlotInit?.second ?: 0L)
    }
    LaunchedEffect(acreedorId, acreedorSlotInit) {
        if (cuentaAcreedorId == 0L && acreedorSlotInit != null) {
            cuentaAcreedorId = acreedorSlotInit.first
        }
        if (destinoAcreedorId == 0L && acreedorSlotInit != null) {
            destinoAcreedorId = acreedorSlotInit.second
        }
    }

    val deudorSlotInit = remember(deudorId, acreedorId, cuentaAcreedorId, saldos4D, enabledCuentas, presupuestos) {
        val ownerAccounts = enabledCuentas.filter { it.belongsToOwner(deudorId) && it.isHabilitadaPara(deudorId) }
        val ownerBudgets = presupuestos.filter { it.destino.duenoId == deudorId }
        if (acreedorId == deudorId && ownerAccounts.size >= 2 && ownerBudgets.isNotEmpty()) {
            val diffAccounts = ownerAccounts.filter { it.cuenta.id != cuentaAcreedorId }
            val negAcc = diffAccounts.firstOrNull { it.saldoFisico < 0.0 } ?: diffAccounts.firstOrNull()
            if (negAcc != null) negAcc.cuenta.id to ownerBudgets.first().destino.id
            else pickBestSlotForOwner(deudorId, enabledCuentas, presupuestos, saldos4D)
        } else {
            pickBestSlotForOwner(deudorId, enabledCuentas, presupuestos, saldos4D)
        }
    }
    var cuentaDeudorId by rememberSaveable(deudorId, acreedorId) {
        mutableStateOf(deudorSlotInit?.first ?: 0L)
    }
    var destinoDeudorId by rememberSaveable(deudorId, acreedorId) {
        mutableStateOf(deudorSlotInit?.second ?: 0L)
    }
    LaunchedEffect(deudorId, acreedorId, deudorSlotInit) {
        if (cuentaDeudorId == 0L && deudorSlotInit != null) {
            cuentaDeudorId = deudorSlotInit.first
        }
        if (destinoDeudorId == 0L && deudorSlotInit != null) {
            destinoDeudorId = deudorSlotInit.second
        }
    }

    val expenseCats = remember(categorias) {
        categorias.filter { it.tipo == "GASTO" || it.tipo == "AMBOS" }.ifEmpty { categorias }
    }
    var selectedCatId by rememberSaveable { mutableStateOf(expenseCats.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(expenseCats) {
        if (selectedCatId == 0L && expenseCats.isNotEmpty()) {
            selectedCatId = expenseCats.first().id
        }
    }

    var showMenuAcreedor by remember { mutableStateOf(false) }
    var showMenuDeudor by remember { mutableStateOf(false) }
    var showMenuCuentaOrig by remember { mutableStateOf(false) }
    var showMenuPresOrig by remember { mutableStateOf(false) }
    var showMenuCuentaDest by remember { mutableStateOf(false) }
    var showMenuPresDest by remember { mutableStateOf(false) }
    var showMenuCat by remember { mutableStateOf(false) }

    val acreedorCuentas = cuentas.filter { it.belongsToOwner(acreedorId) }
    val enabledAcreedorCuentas = acreedorCuentas.filter { it.isHabilitadaPara(acreedorId) }
    val acreedorPresupuestos = presupuestos.filter { it.destino.duenoId == acreedorId }

    val deudorCuentas = cuentas.filter { it.belongsToOwner(deudorId) }
    val enabledDeudorCuentas = deudorCuentas.filter { it.isHabilitadaPara(deudorId) }
    val deudorPresupuestos = presupuestos.filter { it.destino.duenoId == deudorId }

    val cOrig = enabledAcreedorCuentas.find { it.cuenta.id == cuentaAcreedorId } ?: enabledAcreedorCuentas.firstOrNull()
    val candidateDestAccounts = if (isSameOwner && cOrig != null) {
        enabledDeudorCuentas.filter { it.cuenta.id != cOrig.cuenta.id }
    } else {
        enabledDeudorCuentas
    }
    val cDest = candidateDestAccounts.find { it.cuenta.id == cuentaDeudorId } ?: candidateDestAccounts.firstOrNull()
    val pOrig = acreedorPresupuestos.find { it.destino.id == destinoAcreedorId } ?: acreedorPresupuestos.firstOrNull()
    val pDest = deudorPresupuestos.find { it.destino.id == destinoDeudorId } ?: deudorPresupuestos.firstOrNull()

    val slotDispAcreedor = if (cOrig != null && pOrig != null) {
        slotBalance(saldos4D, cOrig.cuenta.id, acreedorId, pOrig.destino.id)
    } else 0.0
    val amount = amountValue.text.toDoubleOrNull() ?: 0.0
    val activeCurrency = cOrig?.cuenta?.moneda ?: "MXN"

    LaunchedEffect(amount, nota) {
        onDirtyChange(amount > 0.0 || nota.isNotBlank())
    }

    val isCrossCurrency = !gastoDirecto && cOrig != null && cDest != null && cOrig.cuenta.moneda != cDest.cuenta.moneda
    val rate = when {
        cOrig?.cuenta?.moneda == "USD" && cDest?.cuenta?.moneda == "MXN" -> paridadUsdMxn
        cOrig?.cuenta?.moneda == "MXN" && cDest?.cuenta?.moneda == "USD" -> if (paridadUsdMxn > 0) 1.0 / paridadUsdMxn else 1.0
        else -> 1.0
    }
    val convertedDestAmount = amount * rate
    val scrollState = rememberScrollState()
    val dismissKeyboard = rememberDismissKeyboard()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(scrollState)
    ) {
    // Hero Amount Box
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardCerulean)
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Column {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "MONTO QUE SE TOMA PRESTADO",
                    color = TextSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("$activeCurrency ($)", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            HeroAmountField(
                value = amountValue,
                onValueChange = { amountValue = it },
                currency = activeCurrency,
                prefix = "$",
                accentColor = SecondarySky,
                fontSizeSp = 32,
                autoFocus = true,
                testTag = "loan_borrow_amount_input"
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ContainerHigh)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Actualiza el saldo de inmediato y crea un recordatorio pendiente para devolverlo.",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // ¿Quién presta? -> ¿Quién recibe?
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable {
                    dismissKeyboard()
                    showMenuAcreedor = true
                }
                .padding(10.dp)
                .testTag("loan_acreedor_selector")
        ) {
            val dObj = regularDuenos.find { it.dueno.id == acreedorId } ?: regularDuenos.first()
            Column {
                Text("PRESTA (ACREEDOR)", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(dObj.dueno.nombre, color = PrimaryLime, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            DropdownMenu(expanded = showMenuAcreedor, onDismissRequest = { showMenuAcreedor = false }, modifier = Modifier.background(ContainerHigh)) {
                regularDuenos.forEach { d ->
                    DropdownMenuItem(
                        text = { Text(d.dueno.nombre, color = TextPrimary) },
                        onClick = {
                            acreedorId = d.dueno.id
                            showMenuAcreedor = false
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable {
                    dismissKeyboard()
                    showMenuDeudor = true
                }
                .padding(10.dp)
                .testTag("loan_deudor_selector")
        ) {
            val dObj = regularDuenos.find { it.dueno.id == deudorId } ?: regularDuenos.last()
            Column {
                Text("RECIBE (DEUDOR)", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (isSameOwner) "${dObj.dueno.nombre} (Mismo)" else dObj.dueno.nombre,
                    color = SecondarySky,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DropdownMenu(expanded = showMenuDeudor, onDismissRequest = { showMenuDeudor = false }, modifier = Modifier.background(ContainerHigh)) {
                regularDuenos.forEach { d ->
                    val label = if (d.dueno.id == acreedorId) "${d.dueno.nombre} (Mismo dueño • entre cuentas)" else d.dueno.nombre
                    DropdownMenuItem(
                        text = { Text(label, color = TextPrimary) },
                        onClick = {
                            deudorId = d.dueno.id
                            showMenuDeudor = false
                        }
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // ¿Qué pasó con el dinero?
    Text("¿A DÓNDE FUE EL DINERO?", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (!gastoDirecto) PrimaryLime.copy(alpha = 0.18f) else CardCerulean)
                .border(1.dp, if (!gastoDirecto) PrimaryLime else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                .clickable {
                    dismissKeyboard()
                    gastoDirecto = false
                }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("loan_mode_account"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                if (isSameOwner) "Traspasar a otra cuenta propia" else "Pasar a cuenta / apartado",
                color = if (!gastoDirecto) PrimaryLime else TextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (!isSameOwner) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (gastoDirecto) SecondarySky.copy(alpha = 0.18f) else CardCerulean)
                    .border(1.dp, if (gastoDirecto) SecondarySky else Color.White.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                    .clickable {
                        dismissKeyboard()
                        gastoDirecto = true
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("loan_mode_direct"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Lo gasté directo",
                    color = if (gastoDirecto) SecondarySky else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Cuenta y Presupuesto de donde SALE (solo del Acreedor)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable(enabled = acreedorCuentas.isNotEmpty()) {
                    dismissKeyboard()
                    showMenuCuentaOrig = true
                }
                .padding(10.dp)
                .testTag("loan_orig_account_selector")
        ) {
            Column {
                Text("SALE DE CUENTA", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = when {
                        cOrig != null -> cOrig.cuenta.nombre
                        acreedorCuentas.isNotEmpty() -> "Desactivada"
                        else -> "Sin cuentas"
                    },
                    color = if (cOrig != null) TextPrimary else DebtAlertRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Disponible slot: ${maskedCurrency(slotDispAcreedor)} ${cOrig?.cuenta?.moneda ?: activeCurrency}",
                    color = if (slotDispAcreedor < amount && amount > 0) DebtAlertRed else PrimaryLime,
                    fontSize = 10.sp
                )
            }
            DropdownMenu(expanded = showMenuCuentaOrig, onDismissRequest = { showMenuCuentaOrig = false }, modifier = Modifier.background(ContainerHigh)) {
                acreedorCuentas.forEach { c ->
                    val slotBal = if (pOrig != null) slotBalance(saldos4D, c.cuenta.id, acreedorId, pOrig.destino.id) else 0.0
                    val isEnabled = c.isHabilitadaPara(acreedorId)
                    DropdownMenuItem(
                        enabled = isEnabled,
                        text = {
                            Text(
                                if (isEnabled) "${c.cuenta.nombre} (${maskedCurrency(slotBal)} ${c.cuenta.moneda})"
                                else "${c.cuenta.nombre} (${maskedCurrency(slotBal)} ${c.cuenta.moneda}) • Desactivada",
                                color = if (isEnabled) TextPrimary else TextMuted
                            )
                        },
                        onClick = {
                            cuentaAcreedorId = c.cuenta.id
                            showMenuCuentaOrig = false
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable(enabled = acreedorPresupuestos.isNotEmpty()) {
                    dismissKeyboard()
                    showMenuPresOrig = true
                }
                .padding(10.dp)
                .testTag("loan_orig_budget_selector")
        ) {
            Column {
                Text("APARTADO ORIGEN", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    pOrig?.destino?.nombre ?: "Sin apartados",
                    color = if (pOrig != null) TextPrimary else DebtAlertRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("De: ${regularDuenos.find { it.dueno.id == acreedorId }?.dueno?.nombre ?: ""}", color = TextMuted, fontSize = 10.sp)
            }
            DropdownMenu(expanded = showMenuPresOrig, onDismissRequest = { showMenuPresOrig = false }, modifier = Modifier.background(ContainerHigh)) {
                acreedorPresupuestos.forEach { p ->
                    val slotBal = if (cOrig != null) slotBalance(saldos4D, cOrig.cuenta.id, acreedorId, p.destino.id) else 0.0
                    DropdownMenuItem(
                        text = { Text("${p.destino.nombre} (${maskedCurrency(slotBal)})", color = TextPrimary) },
                        onClick = {
                            destinoAcreedorId = p.destino.id
                            showMenuPresOrig = false
                        }
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    if (!gastoDirecto) {
        // Destino del dinero prestado (solo Cuenta + Presupuesto del Deudor)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardCerulean)
                    .clickable(enabled = deudorCuentas.isNotEmpty()) {
                        dismissKeyboard()
                        showMenuCuentaDest = true
                    }
                    .padding(10.dp)
                    .testTag("loan_dest_account_selector")
            ) {
                Column {
                    Text("ENTRA A CUENTA", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = when {
                            cDest != null -> cDest.cuenta.nombre
                            deudorCuentas.isNotEmpty() -> "Desactivada"
                            else -> "Sin cuentas"
                        },
                        color = if (cDest != null) TextPrimary else DebtAlertRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("Actual: ${maskedCurrency(cDest?.saldoFisico ?: 0.0)} ${cDest?.cuenta?.moneda ?: ""}", color = TextMuted, fontSize = 10.sp)
                }
                DropdownMenu(expanded = showMenuCuentaDest, onDismissRequest = { showMenuCuentaDest = false }, modifier = Modifier.background(ContainerHigh)) {
                    deudorCuentas.forEach { c ->
                        val isSameAccount = isSameOwner && c.cuenta.id == cOrig?.cuenta?.id
                        val isCuentaHabilitada = c.isHabilitadaPara(deudorId)
                        val isEnabled = isCuentaHabilitada && !isSameAccount
                        DropdownMenuItem(
                            enabled = isEnabled,
                            text = {
                                Text(
                                    when {
                                        !isCuentaHabilitada -> "${c.cuenta.nombre} (${c.cuenta.moneda}) • Desactivada"
                                        isSameAccount -> "${c.cuenta.nombre} (${c.cuenta.moneda}) • Cuenta origen"
                                        c.saldoFisico < 0.0 -> "${c.cuenta.nombre} (${maskedCurrency(c.saldoFisico)} ${c.cuenta.moneda})"
                                        else -> "${c.cuenta.nombre} (${c.cuenta.moneda})"
                                    },
                                    color = if (isEnabled) TextPrimary else TextMuted
                                )
                            },
                            onClick = {
                                cuentaDeudorId = c.cuenta.id
                                showMenuCuentaDest = false
                            }
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardCerulean)
                    .clickable(enabled = deudorPresupuestos.isNotEmpty()) {
                        dismissKeyboard()
                        showMenuPresDest = true
                    }
                    .padding(10.dp)
                    .testTag("loan_dest_budget_selector")
            ) {
                Column {
                    Text("APARTADO DESTINO", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        pDest?.destino?.nombre ?: "Sin apartados",
                        color = if (pDest != null) TextPrimary else DebtAlertRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("Para: ${regularDuenos.find { it.dueno.id == deudorId }?.dueno?.nombre ?: ""}", color = TextMuted, fontSize = 10.sp)
                }
                DropdownMenu(expanded = showMenuPresDest, onDismissRequest = { showMenuPresDest = false }, modifier = Modifier.background(ContainerHigh)) {
                    deudorPresupuestos.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.destino.nombre} (${maskedCurrency(p.saldoDisponible)})", color = TextPrimary) },
                            onClick = {
                                destinoDeudorId = p.destino.id
                                showMenuPresDest = false
                            }
                        )
                    }
                }
            }
        }

        if (cDest == null || pDest == null) {
            Spacer(modifier = Modifier.height(6.dp))
            val deudorName = regularDuenos.find { it.dueno.id == deudorId }?.dueno?.nombre ?: "Este dueño"
            Text(
                text = if (isSameOwner) {
                    "$deudorName necesita al menos otra cuenta activa distinta para recibir el traspaso."
                } else {
                    "$deudorName aún no tiene cuentas o apartados. Usa 'Lo gasté directo' o créale una cuenta primero."
                },
                color = DebtAlertRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (isCrossCurrency && cDest != null) {
            Spacer(modifier = Modifier.height(8.dp))
            CrossCurrencyBanner(paridadUsdMxn = paridadUsdMxn, convertedAmount = convertedDestAmount, destCurrency = cDest.cuenta.moneda)
        }
    } else {
        // Categoría del gasto directo
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardCerulean)
                    .clickable {
                        dismissKeyboard()
                        showMenuCat = true
                    }
                    .padding(12.dp)
            ) {
                val catObj = expenseCats.find { it.id == selectedCatId } ?: expenseCats.firstOrNull()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(getAuraIcon(catObj?.icono ?: "tag"), contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Categoría: ${catObj?.nombre ?: "General"}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("▾", color = TextSecondary)
                }
                DropdownMenu(expanded = showMenuCat, onDismissRequest = { showMenuCat = false }, modifier = Modifier.background(ContainerHigh)) {
                    expenseCats.forEach { cat ->
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(getAuraIcon(cat.icono), contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(cat.nombre, color = TextPrimary)
                                }
                            },
                            onClick = {
                                selectedCatId = cat.id
                                showMenuCat = false
                            }
                        )
                    }
                }
            }

            if (onCreateCategory != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ContainerHigh)
                        .border(1.dp, PrimaryLime.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .clickable {
                            dismissKeyboard()
                            showInlineNewCategory = true
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag("loan_new_category_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = "Nueva categoría", tint = PrimaryLime, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nueva", color = PrimaryLime, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (cOrig == null || pOrig == null) {
        Spacer(modifier = Modifier.height(6.dp))
        val acreedorName = regularDuenos.find { it.dueno.id == acreedorId }?.dueno?.nombre ?: "El acreedor"
        Text(
            text = "$acreedorName necesita al menos 1 cuenta activa y 1 apartado para prestar dinero.",
            color = DebtAlertRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("FECHA DEL PRÉSTAMO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        AuraDatePickerChip(
            selectedDate = selectedDate,
            onDateSelected = { selectedDate = it },
            periodos = periodos,
            testTag = "loan_date_selector"
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedTextField(
        value = nota,
        onValueChange = { nota = it },
        label = { Text("Motivo o recordatorio", color = TextSecondary, fontSize = 11.sp) },
        placeholder = { Text("Ej. Gasolina, súper, pasaje...", color = TextMuted) },
        leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = SecondarySky) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CardCerulean,
            unfocusedContainerColor = CardCerulean,
            focusedBorderColor = SecondarySky,
            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        )
    )

    Spacer(modifier = Modifier.height(6.dp))
    }

    Spacer(modifier = Modifier.height(10.dp))

    val hasValidOrigin = cOrig != null && pOrig != null
    val hasValidDest = gastoDirecto || (cDest != null && pDest != null && (!isSameOwner || cDest.cuenta.id != cOrig?.cuenta?.id))
    val canSubmit = amount > 0.0 && hasValidOrigin && hasValidDest && slotDispAcreedor >= amount - 0.009
    Button(
        onClick = {
            dismissKeyboard()
            val origAccount = cOrig ?: return@Button
            val origBudget = pOrig ?: return@Button
            onRegistrarPrestamo(
                acreedorId,
                origAccount.cuenta.id,
                origBudget.destino.id,
                deudorId,
                amount,
                gastoDirecto,
                if (gastoDirecto) null else cDest?.cuenta?.id,
                if (gastoDirecto) null else pDest?.destino?.id,
                if (gastoDirecto) selectedCatId.takeIf { it > 0L } else null,
                nota,
                selectedDate
            )
        },
        enabled = canSubmit,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("submit_loan_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = SecondarySky, contentColor = OnPrimaryDark)
    ) {
        Text("Registrar Préstamo (${FormatCurrency(amount, activeCurrency)})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }

    InlineNewCategoryOverlay(
        visible = showInlineNewCategory && onCreateCategory != null,
        initialTipo = "GASTO",
        onDismiss = { showInlineNewCategory = false },
        onCreateCategory = { nombreCat, tipoCat, iconoCat ->
            onCreateCategory?.invoke(nombreCat, tipoCat, iconoCat) { newId ->
                selectedCatId = newId
                showInlineNewCategory = false
            }
        }
    )
    }
}

@Composable
private fun RepayOrManageDebtContent(
    cuentas: List<CuentaResumen>,
    presupuestos: List<PresupuestoResumen>,
    saldos4D: List<Saldo4D>,
    deudasCruzadas: List<DeudaRelacionDetalle>,
    paridadUsdMxn: Double,
    baseCurrency: String,
    mesContable: String,
    periodos: List<PeriodoContableEntity>,
    selectedDebtPair: Pair<Long, Long>?,
    onSwitchToBorrow: () -> Unit,
    onAbonarDeuda: (
        duenoDeudorId: Long,
        cuentaOrigenId: Long,
        destinoOrigenId: Long,
        duenoAcreedorId: Long,
        cuentaDestinoId: Long,
        destinoDestinoId: Long,
        montoSalida: Double,
        descripcion: String,
        fecha: String
    ) -> Unit,
    onCondonarDeuda: (
        duenoDeudorId: Long,
        duenoAcreedorId: Long,
        monto: Double,
        descripcion: String,
        fecha: String
    ) -> Unit,
    modifier: Modifier = Modifier,
    onDirtyChange: (Boolean) -> Unit = {}
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (deudasCruzadas.isEmpty()) {
            LaunchedEffect(Unit) { onDirtyChange(false) }
            EmptyStateCard(
                icon = Icons.Default.Check,
                title = "Sin deudas pendientes",
                subtitle = "Todos los dueños están al día. Si alguien toma dinero prestado de otra cuenta, aparecerá aquí.",
                actionLabel = "Registrar un préstamo",
                onAction = onSwitchToBorrow
            )
            return@Column
        }

        val pairSaver = remember {
            listSaver<Pair<Long, Long>, Long>(
                save = { listOf(it.first, it.second) },
                restore = { it[0] to it[1] }
            )
        }
        var activePair by rememberSaveable(selectedDebtPair?.first, selectedDebtPair?.second, stateSaver = pairSaver) {
            val initial = selectedDebtPair?.let { pair ->
                deudasCruzadas.find { it.duenoDeudorId == pair.first && it.duenoAcreedorId == pair.second }
            } ?: deudasCruzadas.first()
            mutableStateOf(initial.duenoDeudorId to initial.duenoAcreedorId)
        }

        val activeDebt = deudasCruzadas.find {
            it.duenoDeudorId == activePair.first && it.duenoAcreedorId == activePair.second
        } ?: deudasCruzadas.first()

        val isSelfDebt = activeDebt.duenoDeudorId == activeDebt.duenoAcreedorId
        val enabledCuentas = cuentas.filter {
            it.isHabilitadaPara(activeDebt.duenoDeudorId) || it.isHabilitadaPara(activeDebt.duenoAcreedorId)
        }
        val deudorCuentas = cuentas.filter { it.belongsToOwner(activeDebt.duenoDeudorId) }
        val enabledDeudorCuentas = deudorCuentas.filter { it.isHabilitadaPara(activeDebt.duenoDeudorId) }
        val deudorBudgets = presupuestos.filter { it.destino.duenoId == activeDebt.duenoDeudorId }

        val acreedorCuentas = cuentas.filter { it.belongsToOwner(activeDebt.duenoAcreedorId) }
        val enabledAcreedorCuentas = acreedorCuentas.filter { it.isHabilitadaPara(activeDebt.duenoAcreedorId) }
        val acreedorBudgets = presupuestos.filter { it.destino.duenoId == activeDebt.duenoAcreedorId }

        val deudorSlotInit = remember(activeDebt.duenoDeudorId, saldos4D, enabledCuentas, presupuestos) {
            pickBestSlotForOwner(activeDebt.duenoDeudorId, enabledCuentas, presupuestos, saldos4D)
        }
        var cuentaOrigenId by rememberSaveable(activeDebt.duenoDeudorId) { mutableStateOf(deudorSlotInit?.first ?: 0L) }
        var destinoOrigenId by rememberSaveable(activeDebt.duenoDeudorId) { mutableStateOf(deudorSlotInit?.second ?: 0L) }
        LaunchedEffect(activeDebt.duenoDeudorId, deudorSlotInit) {
            if (cuentaOrigenId == 0L && deudorSlotInit != null) cuentaOrigenId = deudorSlotInit.first
            if (destinoOrigenId == 0L && deudorSlotInit != null) destinoOrigenId = deudorSlotInit.second
        }

        val acreedorSlotInit = remember(
            activeDebt.duenoDeudorId,
            activeDebt.duenoAcreedorId,
            activeDebt.historial,
            saldos4D,
            enabledCuentas,
            presupuestos
        ) {
            if (isSelfDebt) {
                val originId = deudorSlotInit?.first
                val negativeTargetId = activeDebt.historial
                    .firstOrNull { it.tipoMovimiento == "PRESTAMO_FAMILIAR" && it.cuentaDestinoId != null }
                    ?.cuentaDestinoId
                    ?.takeIf { id -> id != originId && enabledAcreedorCuentas.any { it.cuenta.id == id } }
                    ?: enabledAcreedorCuentas.firstOrNull { it.cuenta.id != originId && it.saldoFisico < 0.0 }?.cuenta?.id
                    ?: enabledAcreedorCuentas.firstOrNull { it.cuenta.id != originId }?.cuenta?.id
                val targetBudgetId = acreedorBudgets.firstOrNull()?.destino?.id
                if (negativeTargetId != null && targetBudgetId != null) {
                    negativeTargetId to targetBudgetId
                } else {
                    pickBestSlotForOwner(activeDebt.duenoAcreedorId, enabledCuentas, presupuestos, saldos4D)
                }
            } else {
                // Intentar preseleccionar cuenta/apartado si proviene de deuda inicial ("→ Cuenta / Apartado")
                val initialDesc = activeDebt.historial
                    .firstOrNull { it.tipoMovimiento == "PRESTAMO_FAMILIAR" && it.descripcion.contains("→") }
                    ?.descripcion
                val arrowPart = initialDesc?.substringAfter("→", "")?.trim().orEmpty()
                val accHint = arrowPart.substringBefore("/", "").trim()
                val budHint = arrowPart.substringAfter("/", "").trim()
                val matchedAcc = enabledAcreedorCuentas.find { it.cuenta.nombre.equals(accHint, ignoreCase = true) }?.cuenta?.id
                val matchedBud = acreedorBudgets.find { it.destino.nombre.equals(budHint, ignoreCase = true) }?.destino?.id
                if (matchedAcc != null && matchedBud != null) {
                    matchedAcc to matchedBud
                } else {
                    pickBestSlotForOwner(activeDebt.duenoAcreedorId, enabledCuentas, presupuestos, saldos4D)
                }
            }
        }
        var cuentaDestinoId by rememberSaveable(activeDebt.duenoAcreedorId) { mutableStateOf(acreedorSlotInit?.first ?: 0L) }
        var destinoDestinoId by rememberSaveable(activeDebt.duenoAcreedorId) { mutableStateOf(acreedorSlotInit?.second ?: 0L) }
        LaunchedEffect(activeDebt.duenoAcreedorId, acreedorSlotInit) {
            if (cuentaDestinoId == 0L && acreedorSlotInit != null) cuentaDestinoId = acreedorSlotInit.first
            if (destinoDestinoId == 0L && acreedorSlotInit != null) destinoDestinoId = acreedorSlotInit.second
        }

        val cOrig = enabledDeudorCuentas.find { it.cuenta.id == cuentaOrigenId } ?: enabledDeudorCuentas.firstOrNull()
        val candidateDestCuentas = if (isSelfDebt && cOrig != null) {
            enabledAcreedorCuentas.filter { it.cuenta.id != cOrig.cuenta.id }
        } else {
            enabledAcreedorCuentas
        }
        val cDest = candidateDestCuentas.find { it.cuenta.id == cuentaDestinoId } ?: candidateDestCuentas.firstOrNull()
        val pOrig = deudorBudgets.find { it.destino.id == destinoOrigenId } ?: deudorBudgets.firstOrNull()
        val pDest = acreedorBudgets.find { it.destino.id == destinoDestinoId } ?: acreedorBudgets.firstOrNull()
        val originCurrency = cOrig?.cuenta?.moneda ?: baseCurrency

        fun pendingInOriginCurrency(): Double {
            return when {
                baseCurrency == "MXN" && originCurrency == "USD" && paridadUsdMxn > 0 ->
                    round((activeDebt.montoPendiente / paridadUsdMxn) * 100.0) / 100.0
                baseCurrency == "USD" && originCurrency == "MXN" ->
                    round((activeDebt.montoPendiente * paridadUsdMxn) * 100.0) / 100.0
                else -> activeDebt.montoPendiente
            }
        }

        val suggestedStr = remember(
            activeDebt.duenoDeudorId,
            activeDebt.duenoAcreedorId,
            activeDebt.montoPendiente,
            originCurrency
        ) {
            val s = pendingInOriginCurrency()
            if (s % 1.0 == 0.0) s.toLong().toString() else String.format(Locale.US, "%.2f", s)
        }
        var amountValue by rememberSaveable(activeDebt.duenoDeudorId, activeDebt.duenoAcreedorId, suggestedStr, stateSaver = TextFieldValue.Saver) {
            mutableStateOf(TextFieldValue(suggestedStr, TextRange(0, suggestedStr.length)))
        }

        var nota by rememberSaveable { mutableStateOf("") }
        var selectedDate by rememberSaveable(mesContable) {
            mutableStateOf(defaultOpenDateForMes(mesContable, periodos))
        }
        var showHistory by rememberSaveable { mutableStateOf(false) }
        var showCondonarConfirm by remember { mutableStateOf(false) }

        var showMenuCuentaOrig by remember { mutableStateOf(false) }
        var showMenuPresOrig by remember { mutableStateOf(false) }
        var showMenuCuentaDest by remember { mutableStateOf(false) }
        var showMenuPresDest by remember { mutableStateOf(false) }

        val amount = amountValue.text.toDoubleOrNull() ?: 0.0
        val slotDispDeudor = if (cOrig != null && pOrig != null) {
            slotBalance(saldos4D, cOrig.cuenta.id, activeDebt.duenoDeudorId, pOrig.destino.id)
        } else 0.0
        val isCrossCurrency = cOrig != null && cDest != null && cOrig.cuenta.moneda != cDest.cuenta.moneda
        val rate = when {
            cOrig?.cuenta?.moneda == "USD" && cDest?.cuenta?.moneda == "MXN" -> paridadUsdMxn
            cOrig?.cuenta?.moneda == "MXN" && cDest?.cuenta?.moneda == "USD" -> if (paridadUsdMxn > 0) 1.0 / paridadUsdMxn else 1.0
            else -> 1.0
        }
        val convertedDestAmount = amount * rate

        LaunchedEffect(amountValue.text, suggestedStr, nota) {
            onDirtyChange(amountValue.text != suggestedStr || nota.isNotBlank())
        }

        val scrollState = rememberScrollState()
        val dismissKeyboard = rememberDismissKeyboard()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
        ) {
        // Monto a Devolver + Quick Pills arriba para quedar en los 2/3 superiores con teclado nativo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MONTO A DEVOLVER", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val totalOrig = pendingInOriginCurrency()
                        val halfOrig = round((totalOrig / 2.0) * 100.0) / 100.0
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ContainerHigh)
                                .clickable {
                                    dismissKeyboard()
                                    val txt = if (halfOrig % 1.0 == 0.0) halfOrig.toLong().toString() else String.format(Locale.US, "%.2f", halfOrig)
                                    amountValue = TextFieldValue(txt, TextRange(txt.length))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("repay_half_pill")
                        ) {
                            Text("50%", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PrimaryLime.copy(alpha = 0.2f))
                                .clickable {
                                    dismissKeyboard()
                                    val txt = if (totalOrig % 1.0 == 0.0) totalOrig.toLong().toString() else String.format(Locale.US, "%.2f", totalOrig)
                                    amountValue = TextFieldValue(txt, TextRange(txt.length))
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("repay_full_pill")
                        ) {
                            Text("Total pendiente", color = PrimaryLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                HeroAmountField(
                    value = amountValue,
                    onValueChange = { amountValue = it },
                    currency = originCurrency,
                    prefix = "$",
                    accentColor = PrimaryLime,
                    fontSizeSp = 32,
                    autoFocus = true,
                    autoFocusKey = activeDebt.duenoDeudorId to activeDebt.duenoAcreedorId,
                    testTag = "loan_repay_amount_input"
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Deudas activas seleccionables
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        deudasCruzadas.forEach { d ->
            val isSelected = d.duenoDeudorId == activeDebt.duenoDeudorId && d.duenoAcreedorId == activeDebt.duenoAcreedorId
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) DebtAlertContainer else CardCerulean)
                    .border(
                        width = 1.dp,
                        color = if (isSelected) DebtAlertRed.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        dismissKeyboard()
                        activePair = d.duenoDeudorId to d.duenoAcreedorId
                    }
                    .padding(12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    if (d.duenoDeudorId == d.duenoAcreedorId)
                                        "${d.duenoDeudorNombre} (Deuda propia entre cuentas)"
                                    else
                                        "${d.duenoDeudorNombre} debe a ${d.duenoAcreedorNombre}",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    d.descripcionReciente,
                                    color = TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Text(
                            "${maskedCurrency(d.montoPendiente)} $baseCurrency",
                            color = PrimaryLime,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (isSelected && d.historial.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    dismissKeyboard()
                                    showHistory = !showHistory
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (showHistory) "Ocultar historial (${d.historial.size})" else "Ver historial (${d.historial.size})",
                                color = SecondarySky,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                if (showHistory) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = SecondarySky,
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        AnimatedVisibility(visible = showHistory) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ContainerHigh)
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                d.historial.take(6).forEach { h ->
                                    val isLoan = h.tipoMovimiento == "PRESTAMO_FAMILIAR"
                                    val hAmt = h.montoEntrada ?: h.montoSalida ?: 0.0
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                h.descripcion.ifBlank { if (isLoan) "Préstamo" else "Abono / Liquidación" },
                                                color = TextPrimary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(h.fechaOperacion, color = TextMuted, fontSize = 9.sp)
                                        }
                                        Text(
                                            text = if (isLoan) "+${maskedCurrency(hAmt)}" else "-${maskedCurrency(hAmt)}",
                                            color = if (isLoan) DebtAlertRed else PrimaryLime,
                                            fontSize = 11.sp,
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
    }

    Spacer(modifier = Modifier.height(10.dp))

    // Origen: Deudor paga desde (solo cuentas y presupuestos del deudor)
    Text("PAGA ${activeDebt.duenoDeudorNombre.uppercase()} DESDE:", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable(enabled = deudorCuentas.isNotEmpty()) {
                    dismissKeyboard()
                    showMenuCuentaOrig = true
                }
                .padding(10.dp)
                .testTag("repay_orig_account_selector")
        ) {
            Column {
                Text("CUENTA ORIGEN", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = when {
                        cOrig != null -> cOrig.cuenta.nombre
                        deudorCuentas.isNotEmpty() -> "Desactivada"
                        else -> "Sin cuentas"
                    },
                    color = if (cOrig != null) TextPrimary else DebtAlertRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Disponible slot: ${maskedCurrency(slotDispDeudor)} $originCurrency",
                    color = if (slotDispDeudor < amount && amount > 0) DebtAlertRed else PrimaryLime,
                    fontSize = 10.sp
                )
            }
            DropdownMenu(expanded = showMenuCuentaOrig, onDismissRequest = { showMenuCuentaOrig = false }, modifier = Modifier.background(ContainerHigh)) {
                deudorCuentas.forEach { c ->
                    val slotBal = if (pOrig != null) slotBalance(saldos4D, c.cuenta.id, activeDebt.duenoDeudorId, pOrig.destino.id) else 0.0
                    val isEnabled = c.isHabilitadaPara(activeDebt.duenoDeudorId)
                    DropdownMenuItem(
                        enabled = isEnabled,
                        text = {
                            Text(
                                if (isEnabled) "${c.cuenta.nombre} (${maskedCurrency(slotBal)} ${c.cuenta.moneda})"
                                else "${c.cuenta.nombre} (${maskedCurrency(slotBal)} ${c.cuenta.moneda}) • Desactivada",
                                color = if (isEnabled) TextPrimary else TextMuted
                            )
                        },
                        onClick = {
                            cuentaOrigenId = c.cuenta.id
                            showMenuCuentaOrig = false
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable(enabled = deudorBudgets.isNotEmpty()) {
                    dismissKeyboard()
                    showMenuPresOrig = true
                }
                .padding(10.dp)
                .testTag("repay_orig_budget_selector")
        ) {
            Column {
                Text("APARTADO ORIGEN", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    pOrig?.destino?.nombre ?: "Sin apartados",
                    color = if (pOrig != null) TextPrimary else DebtAlertRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("De: ${activeDebt.duenoDeudorNombre}", color = TextMuted, fontSize = 10.sp)
            }
            DropdownMenu(expanded = showMenuPresOrig, onDismissRequest = { showMenuPresOrig = false }, modifier = Modifier.background(ContainerHigh)) {
                deudorBudgets.forEach { p ->
                    val slotBal = if (cOrig != null) slotBalance(saldos4D, cOrig.cuenta.id, activeDebt.duenoDeudorId, p.destino.id) else 0.0
                    DropdownMenuItem(
                        text = { Text("${p.destino.nombre} (${maskedCurrency(slotBal)})", color = TextPrimary) },
                        onClick = {
                            destinoOrigenId = p.destino.id
                            showMenuPresOrig = false
                        }
                    )
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(16.dp))
    }

    // Destino: Acreedor recibe en (u otra cuenta propia para reponer saldo negativo)
    Text(
        if (isSelfDebt) "ABONA / REPONE EN CUENTA:" else "RECIBE ${activeDebt.duenoAcreedorNombre.uppercase()} EN:",
        color = TextMuted,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable(enabled = acreedorCuentas.isNotEmpty()) {
                    dismissKeyboard()
                    showMenuCuentaDest = true
                }
                .padding(10.dp)
                .testTag("repay_dest_account_selector")
        ) {
            Column {
                Text("CUENTA DESTINO", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = when {
                        cDest != null -> cDest.cuenta.nombre
                        acreedorCuentas.isNotEmpty() -> "Desactivada"
                        else -> "Sin cuentas"
                    },
                    color = if (cDest != null) TextPrimary else DebtAlertRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("Actual: ${maskedCurrency(cDest?.saldoFisico ?: 0.0)} ${cDest?.cuenta?.moneda ?: ""}", color = TextMuted, fontSize = 10.sp)
            }
            DropdownMenu(expanded = showMenuCuentaDest, onDismissRequest = { showMenuCuentaDest = false }, modifier = Modifier.background(ContainerHigh)) {
                acreedorCuentas.forEach { c ->
                    val isSameAcc = isSelfDebt && c.cuenta.id == cOrig?.cuenta?.id
                    val isCuentaHabilitada = c.isHabilitadaPara(activeDebt.duenoAcreedorId)
                    val isEnabled = isCuentaHabilitada && !isSameAcc
                    DropdownMenuItem(
                        enabled = isEnabled,
                        text = {
                            Text(
                                when {
                                    !isCuentaHabilitada -> "${c.cuenta.nombre} (${c.cuenta.moneda}) • Desactivada"
                                    isSameAcc -> "${c.cuenta.nombre} (${c.cuenta.moneda}) • Cuenta origen"
                                    c.saldoFisico < 0.0 -> "${c.cuenta.nombre} (${maskedCurrency(c.saldoFisico)} ${c.cuenta.moneda})"
                                    else -> "${c.cuenta.nombre} (${c.cuenta.moneda})"
                                },
                                color = if (isEnabled) TextPrimary else TextMuted
                            )
                        },
                        onClick = {
                            cuentaDestinoId = c.cuenta.id
                            showMenuCuentaDest = false
                        }
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable(enabled = acreedorBudgets.isNotEmpty()) {
                    dismissKeyboard()
                    showMenuPresDest = true
                }
                .padding(10.dp)
                .testTag("repay_dest_budget_selector")
        ) {
            Column {
                Text("APARTADO DESTINO", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text(
                    pDest?.destino?.nombre ?: "Sin apartados",
                    color = if (pDest != null) TextPrimary else DebtAlertRed,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("Para: ${activeDebt.duenoAcreedorNombre}", color = TextMuted, fontSize = 10.sp)
            }
            DropdownMenu(expanded = showMenuPresDest, onDismissRequest = { showMenuPresDest = false }, modifier = Modifier.background(ContainerHigh)) {
                acreedorBudgets.forEach { p ->
                    DropdownMenuItem(
                        text = { Text("${p.destino.nombre} (${maskedCurrency(p.saldoDisponible)})", color = TextPrimary) },
                        onClick = {
                            destinoDestinoId = p.destino.id
                            showMenuPresDest = false
                        }
                    )
                }
            }
        }
    }

    if (cOrig == null || pOrig == null || cDest == null || pDest == null || (isSelfDebt && cOrig.cuenta.id == cDest.cuenta.id)) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (isSelfDebt) {
                "Necesitas otra cuenta activa distinta con apartado para transferir el pago, o salda la deuda abajo sin mover efectivo."
            } else {
                "Ambos dueños requieren cuenta activa y apartado para devolver con dinero real, o condona la deuda abajo."
            },
            color = DebtAlertRed,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }

    if (isCrossCurrency && cDest != null) {
        Spacer(modifier = Modifier.height(8.dp))
        CrossCurrencyBanner(paridadUsdMxn = paridadUsdMxn, convertedAmount = convertedDestAmount, destCurrency = cDest.cuenta.moneda)
    }

    Spacer(modifier = Modifier.height(10.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("FECHA DE DEVOLUCIÓN", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
        AuraDatePickerChip(
            selectedDate = selectedDate,
            onDateSelected = { selectedDate = it },
            periodos = periodos,
            testTag = "repay_date_selector"
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    OutlinedTextField(
        value = nota,
        onValueChange = { nota = it },
        label = { Text("Nota de devolución", color = TextSecondary, fontSize = 11.sp) },
        placeholder = { Text("Ej. Transferencia SPEI, efectivo...", color = TextMuted) },
        leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = PrimaryLime) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = CardCerulean,
            unfocusedContainerColor = CardCerulean,
            focusedBorderColor = PrimaryLime,
            unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        )
    )

    Spacer(modifier = Modifier.height(6.dp))
    }

    Spacer(modifier = Modifier.height(10.dp))

    val hasValidRepayAccounts = cOrig != null && pOrig != null && cDest != null && pDest != null && (!isSelfDebt || cOrig.cuenta.id != cDest.cuenta.id)
    val canRepay = amount > 0.0 && hasValidRepayAccounts && slotDispDeudor >= amount - 0.009
    Button(
        onClick = {
            dismissKeyboard()
            val origAccount = cOrig ?: return@Button
            val origBudget = pOrig ?: return@Button
            val destAccount = cDest ?: return@Button
            val destBudget = pDest ?: return@Button
            onAbonarDeuda(
                activeDebt.duenoDeudorId,
                origAccount.cuenta.id,
                origBudget.destino.id,
                activeDebt.duenoAcreedorId,
                destAccount.cuenta.id,
                destBudget.destino.id,
                amount,
                nota,
                selectedDate
            )
        },
        enabled = canRepay,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("submit_repayment_button"),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime, contentColor = OnPrimaryDark)
    ) {
        Text("Registrar Devolución (${FormatCurrency(amount, originCurrency)})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }

    Spacer(modifier = Modifier.height(4.dp))

    TextButton(
        onClick = {
            dismissKeyboard()
            showCondonarConfirm = true
        },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .testTag("condone_debt_button")
    ) {
        Text(
            "Condonar deuda por acuerdo (sin mover efectivo)",
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }

    if (showCondonarConfirm) {
        AlertDialog(
            onDismissRequest = { showCondonarConfirm = false },
            containerColor = CardCerulean,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Condonar deuda pendiente", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Se marcarán como liquidados ${FormatCurrency(activeDebt.montoPendiente, baseCurrency)} $baseCurrency entre ${activeDebt.duenoDeudorNombre} y ${activeDebt.duenoAcreedorNombre} por acuerdo mutuo, sin modificar el saldo físico de las cuentas."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCondonarConfirm = false
                        onCondonarDeuda(
                            activeDebt.duenoDeudorId,
                            activeDebt.duenoAcreedorId,
                            activeDebt.montoPendiente,
                            nota.ifBlank { "Condonación y compensación por acuerdo" },
                            selectedDate
                        )
                    }
                ) {
                    Text("Confirmar condonación", color = PrimaryLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCondonarConfirm = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
    }
}

@Composable
private fun CrossCurrencyBanner(
    paridadUsdMxn: Double,
    convertedAmount: Double,
    destCurrency: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ContainerHigh)
            .border(1.dp, SecondarySky.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CurrencyExchange, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Conversión Automática", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("1 USD ≈ ${"%.2f".format(paridadUsdMxn)} MXN", color = TextMuted, fontSize = 10.sp)
                }
            }
            Text(
                "Recibe: ${maskedCurrency(convertedAmount)} $destCurrency",
                color = PrimaryLime,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
