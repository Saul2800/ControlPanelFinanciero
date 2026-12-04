package com.example.ui.components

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoriaEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.DeudaRelacionDetalle
import com.example.data.model.DuenoResumen
import com.example.data.model.PeriodoContableEntity
import com.example.data.model.PresupuestoResumen
import com.example.data.model.Saldo4D
import com.example.data.model.belongsToOwner
import com.example.data.model.isHabilitadaPara
import com.example.ui.theme.BaseSurfaceDark
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.round

@Composable
fun MoveOrReassignSheet(
    cuentas: List<CuentaResumen>,
    duenos: List<DuenoResumen>,
    presupuestos: List<PresupuestoResumen>,
    categorias: List<CategoriaEntity>,
    saldos4D: List<Saldo4D>,
    deudasCruzadas: List<DeudaRelacionDetalle>,
    paridadUsdMxn: Double,
    baseCurrency: String = "MXN",
    mesContable: String = getCurrentSystemMonth(),
    periodos: List<PeriodoContableEntity> = emptyList(),
    initialTab: Int = 0,
    initialLoanMode: Int = 0,
    selectedDebtPair: Pair<Long, Long>? = null,
    onDismiss: () -> Unit,
    onConfirmTransfer: (
        cuentaOrigenId: Long,
        cuentaDestinoId: Long,
        duenoId: Long,
        destinoOrigenId: Long,
        destinoDestinoId: Long,
        montoOrigen: Double,
        montoDestino: Double,
        tipoCambio: Double,
        descripcion: String,
        fecha: String
    ) -> Unit,
    onConfirmReassign: (
        cuentaId: Long,
        duenoId: Long,
        destinoOrigenId: Long,
        destinoDestinoId: Long,
        monto: Double,
        descripcion: String,
        fecha: String
    ) -> Unit,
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
    onDirtyChange: (Boolean) -> Unit = {}
) {
    var selectedTab by rememberSaveable(initialTab, initialLoanMode, selectedDebtPair?.first, selectedDebtPair?.second) {
        mutableIntStateOf(initialTab.coerceIn(0, 2))
    } // 0 = Cuentas, 1 = Presupuestos, 2 = Préstamo

    var amountValue by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var concepto by rememberSaveable { mutableStateOf("") }
    var selectedDate by rememberSaveable(mesContable) {
        mutableStateOf(defaultOpenDateForMes(mesContable, periodos))
    }
    var loanDirty by remember { mutableStateOf(false) }

    val enabledCuentas = cuentas.filter { c ->
        val owners = duenos.filter { c.belongsToOwner(it.dueno.id) }
        if (owners.isEmpty()) c.cuenta.habilitada else owners.any { c.isHabilitadaPara(it.dueno.id) }
    }
    var selectedDuenoId by rememberSaveable { mutableStateOf(duenos.firstOrNull()?.dueno?.id ?: 0L) }
    LaunchedEffect(duenos) {
        if (duenos.isNotEmpty() && duenos.none { it.dueno.id == selectedDuenoId }) {
            selectedDuenoId = duenos.first().dueno.id
        }
    }
    val ownerCuentas = cuentas.filter { it.belongsToOwner(selectedDuenoId) }
    val enabledOwnerCuentas = ownerCuentas.filter { it.isHabilitadaPara(selectedDuenoId) }

    var cuentaOrigenId by rememberSaveable(selectedDuenoId) {
        mutableStateOf(enabledOwnerCuentas.firstOrNull()?.cuenta?.id ?: 0L)
    }
    var cuentaDestinoId by rememberSaveable(selectedDuenoId) {
        mutableStateOf(enabledOwnerCuentas.getOrNull(1)?.cuenta?.id ?: enabledOwnerCuentas.firstOrNull()?.cuenta?.id ?: 0L)
    }
    var reassignCuentaId by rememberSaveable(selectedDuenoId) {
        mutableStateOf(enabledOwnerCuentas.firstOrNull()?.cuenta?.id ?: 0L)
    }
    LaunchedEffect(selectedDuenoId, enabledOwnerCuentas) {
        if (enabledOwnerCuentas.isNotEmpty()) {
            if (enabledOwnerCuentas.none { it.cuenta.id == cuentaOrigenId }) {
                cuentaOrigenId = enabledOwnerCuentas.first().cuenta.id
            }
            if (enabledOwnerCuentas.none { it.cuenta.id == cuentaDestinoId }) {
                cuentaDestinoId = enabledOwnerCuentas.getOrNull(1)?.cuenta?.id ?: enabledOwnerCuentas.first().cuenta.id
            }
            if (enabledOwnerCuentas.none { it.cuenta.id == reassignCuentaId }) {
                reassignCuentaId = enabledOwnerCuentas.first().cuenta.id
            }
        }
    }

    val duenoPresupuestos = presupuestos.filter { it.destino.duenoId == selectedDuenoId }
    var destinoOrigenId by rememberSaveable(selectedDuenoId) {
        mutableStateOf(duenoPresupuestos.firstOrNull()?.destino?.id ?: 0L)
    }
    var destinoDestinoId by rememberSaveable(selectedDuenoId) {
        mutableStateOf(duenoPresupuestos.getOrNull(1)?.destino?.id ?: duenoPresupuestos.firstOrNull()?.destino?.id ?: 0L)
    }
    LaunchedEffect(selectedDuenoId, duenoPresupuestos) {
        if (duenoPresupuestos.isNotEmpty()) {
            if (duenoPresupuestos.none { it.destino.id == destinoOrigenId }) {
                destinoOrigenId = duenoPresupuestos.first().destino.id
            }
            if (duenoPresupuestos.none { it.destino.id == destinoDestinoId }) {
                destinoDestinoId = duenoPresupuestos.getOrNull(1)?.destino?.id ?: duenoPresupuestos.first().destino.id
            }
        }
    }

    var showMenuDueno by remember { mutableStateOf(false) }
    var showMenuCuentaOrig by remember { mutableStateOf(false) }
    var showMenuCuentaDest by remember { mutableStateOf(false) }
    var showMenuReassignCuenta by remember { mutableStateOf(false) }
    var showMenuDestinoOrig by remember { mutableStateOf(false) }
    var showMenuDestinoDest by remember { mutableStateOf(false) }

    val amount = amountValue.text.toDoubleOrNull() ?: 0.0
    val cOrig = enabledOwnerCuentas.find { it.cuenta.id == cuentaOrigenId } ?: enabledOwnerCuentas.firstOrNull()
    val cDest = enabledOwnerCuentas.find { it.cuenta.id == cuentaDestinoId } ?: enabledOwnerCuentas.getOrNull(1) ?: enabledOwnerCuentas.firstOrNull()
    val cReassign = enabledOwnerCuentas.find { it.cuenta.id == reassignCuentaId } ?: enabledOwnerCuentas.firstOrNull()
    val pOrig = duenoPresupuestos.find { it.destino.id == destinoOrigenId } ?: duenoPresupuestos.firstOrNull()
    val pDest = duenoPresupuestos.find { it.destino.id == destinoDestinoId } ?: duenoPresupuestos.lastOrNull()
    val activeCurrency = if (selectedTab == 0) (cOrig?.cuenta?.moneda ?: baseCurrency)
    else (cReassign?.cuenta?.moneda ?: baseCurrency)

    val isCrossCurrency = selectedTab == 0 && cOrig != null && cDest != null && cOrig.cuenta.moneda != cDest.cuenta.moneda
    val rate = when {
        cOrig?.cuenta?.moneda == "USD" && cDest?.cuenta?.moneda == "MXN" -> paridadUsdMxn
        cOrig?.cuenta?.moneda == "MXN" && cDest?.cuenta?.moneda == "USD" -> if (paridadUsdMxn > 0) 1.0 / paridadUsdMxn else 1.0
        else -> 1.0
    }
    val convertedDestAmount = amount * rate

    val canRenderAnyOwner = enabledCuentas.isNotEmpty() && duenos.isNotEmpty() && presupuestos.isNotEmpty()
    val ownerHasRequiredSetup = if (selectedTab == 0) {
        enabledOwnerCuentas.size >= 2 && duenoPresupuestos.isNotEmpty()
    } else {
        enabledOwnerCuentas.isNotEmpty() && duenoPresupuestos.size >= 2
    }

    LaunchedEffect(selectedTab, amount, concepto, loanDirty, canRenderAnyOwner, ownerHasRequiredSetup) {
        onDirtyChange(
            if (selectedTab == 2) loanDirty
            else canRenderAnyOwner && ownerHasRequiredSetup && (amount > 0.0 || concepto.isNotBlank())
        )
    }

    val scrollState = rememberScrollState()
    val dismissKeyboard = rememberDismissKeyboard()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("move_reassign_sheet")
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(40.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mover / Préstamo", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = {
                dismissKeyboard()
                onDismiss()
            }) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Segmented Tabs (3 opciones compactas)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(ContainerHigh)
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (selectedTab == 0) PrimaryLime else Color.Transparent)
                    .clickable {
                        dismissKeyboard()
                        selectedTab = 0
                    }
                    .testTag("move_tab_accounts"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = if (selectedTab == 0) OnPrimaryDark else TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Cuentas",
                        color = if (selectedTab == 0) OnPrimaryDark else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (selectedTab == 1) PrimaryLime else Color.Transparent)
                    .clickable {
                        dismissKeyboard()
                        selectedTab = 1
                    }
                    .testTag("move_tab_budgets"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = if (selectedTab == 1) OnPrimaryDark else TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Apartados",
                        color = if (selectedTab == 1) OnPrimaryDark else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (selectedTab == 2) PrimaryLime else Color.Transparent)
                    .clickable {
                        dismissKeyboard()
                        selectedTab = 2
                    }
                    .testTag("move_tab_loans"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.VolunteerActivism,
                        contentDescription = null,
                        tint = if (selectedTab == 2) OnPrimaryDark else TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (deudasCruzadas.isNotEmpty()) "Préstamo (${deudasCruzadas.size})" else "Préstamo",
                        color = if (selectedTab == 2) OnPrimaryDark else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 2) {
            LoanAndDebtSection(
                cuentas = cuentas,
                duenos = duenos,
                presupuestos = presupuestos,
                categorias = categorias,
                saldos4D = saldos4D,
                deudasCruzadas = deudasCruzadas,
                paridadUsdMxn = paridadUsdMxn,
                baseCurrency = baseCurrency,
                mesContable = mesContable,
                periodos = periodos,
                initialLoanMode = initialLoanMode,
                selectedDebtPair = selectedDebtPair,
                modifier = Modifier.weight(1f, fill = false),
                onDirtyChange = { loanDirty = it },
                onDismiss = onDismiss,
                onRegistrarPrestamo = onRegistrarPrestamo,
                onAbonarDeuda = onAbonarDeuda,
                onCondonarDeuda = onCondonarDeuda,
                onCreateCategory = onCreateCategory
            )
            return@Column
        }

        if (!canRenderAnyOwner) {
            EmptyStateCard(
                icon = Icons.Default.SwapHoriz,
                title = "Configura tus catálogos primero",
                subtitle = "Habilita al menos una cuenta activa, un dueño y un apartado para mover fondos.",
                actionLabel = "Entendido",
                onAction = onDismiss
            )
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState)
        ) {
            // Hero Card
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (selectedTab == 0) "MONTO A MOVER" else "MONTO A REASIGNAR",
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
                        accentColor = PrimaryLime,
                        fontSizeSp = 32,
                        autoFocus = canRenderAnyOwner && selectedTab != 2,
                        autoFocusKey = selectedTab,
                        testTag = "move_amount_input"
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
                            text = if (selectedTab == 0)
                                "Transferencia física entre cuentas bancarias o efectivo. Modifica el saldo real."
                            else
                                "Movimiento interno dentro de la misma cuenta. No altera el saldo bancario físico.",
                            color = TextSecondary,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Dueño selector (siempre accesible para cambiar de dueño)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable {
                    dismissKeyboard()
                    showMenuDueno = true
                }
                .padding(12.dp)
                .testTag("move_owner_selector")
        ) {
            val dObj = duenos.find { it.dueno.id == selectedDuenoId } ?: duenos.firstOrNull()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Dueño: ${dObj?.dueno?.nombre ?: "-"}", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Text("▾", color = TextSecondary)
            }
            DropdownMenu(
                expanded = showMenuDueno,
                onDismissRequest = { showMenuDueno = false },
                modifier = Modifier.background(ContainerHigh)
            ) {
                duenos.forEach { d ->
                    DropdownMenuItem(
                        text = { Text(d.dueno.nombre, color = TextPrimary) },
                        onClick = {
                            selectedDuenoId = d.dueno.id
                            showMenuDueno = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!ownerHasRequiredSetup) {
            val ownerName = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.nombre ?: "Este dueño"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardCerulean)
                    .border(1.dp, DebtAlertRed.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
                    .testTag("move_owner_missing_coords_warning")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (selectedTab == 0) {
                            "$ownerName necesita al menos 2 cuentas activas y 1 apartado"
                        } else {
                            "$ownerName necesita al menos 1 cuenta activa y 2 apartados"
                        },
                        color = DebtAlertRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (selectedTab == 0) {
                            "Actualmente tiene ${enabledOwnerCuentas.size} cuenta(s) activa(s) y ${duenoPresupuestos.size} apartado(s). Cambia de dueño arriba o crea sus cuentas primero."
                        } else {
                            "Actualmente tiene ${enabledOwnerCuentas.size} cuenta(s) activa(s) y ${duenoPresupuestos.size} apartado(s). Cambia de dueño arriba o crea un nuevo apartado."
                        },
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            // Fecha de operación & Concepto
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("FECHA DEL MOVIMIENTO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                AuraDatePickerChip(
                    selectedDate = selectedDate,
                    onDateSelected = { selectedDate = it },
                    periodos = periodos,
                    testTag = "move_date_selector"
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Concepto
            OutlinedTextField(
                value = concepto,
                onValueChange = { concepto = it },
                label = { Text("Concepto", color = TextSecondary, fontSize = 11.sp) },
                placeholder = { Text(if (selectedTab == 0) "Ej. Traspaso a inversión..." else "Ej. Ajuste entre apartados...", color = TextMuted) },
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

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Cuenta Origen (solo cuentas del dueño seleccionado)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardCerulean)
                            .clickable(enabled = ownerCuentas.isNotEmpty()) {
                                dismissKeyboard()
                                showMenuCuentaOrig = true
                            }
                            .padding(10.dp)
                            .testTag("move_origin_account_selector")
                    ) {
                        Column {
                            Text("CUENTA ORIGEN", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(
                                cOrig?.cuenta?.nombre ?: "Sin cuentas",
                                color = if (cOrig != null) TextPrimary else DebtAlertRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("Actual: ${maskedCurrency(cOrig?.saldoFisico ?: 0.0)} ${cOrig?.cuenta?.moneda ?: ""}", color = TextMuted, fontSize = 10.sp)
                        }
                        DropdownMenu(
                            expanded = showMenuCuentaOrig,
                            onDismissRequest = { showMenuCuentaOrig = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            ownerCuentas.forEach { c ->
                                val isEnabled = c.isHabilitadaPara(selectedDuenoId)
                                DropdownMenuItem(
                                    enabled = isEnabled,
                                    text = {
                                        Text(
                                            if (isEnabled) "${c.cuenta.nombre} (${c.cuenta.moneda})"
                                            else "${c.cuenta.nombre} (${c.cuenta.moneda}) • Desactivada",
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

                    // Swap Button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .align(Alignment.CenterVertically)
                            .clip(CircleShape)
                            .background(ContainerHigh)
                            .clickable {
                                dismissKeyboard()
                                val temp = cuentaOrigenId
                                cuentaOrigenId = cuentaDestinoId
                                cuentaDestinoId = temp
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Intercambiar", tint = SecondarySky, modifier = Modifier.size(18.dp))
                    }

                    // Cuenta Destino (solo cuentas del dueño seleccionado)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardCerulean)
                            .clickable(enabled = ownerCuentas.isNotEmpty()) {
                                dismissKeyboard()
                                showMenuCuentaDest = true
                            }
                            .padding(10.dp)
                            .testTag("move_dest_account_selector")
                    ) {
                        Column {
                            Text("CUENTA FINAL", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(
                                cDest?.cuenta?.nombre ?: "Sin cuentas",
                                color = if (cDest != null) TextPrimary else DebtAlertRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("Actual: ${maskedCurrency(cDest?.saldoFisico ?: 0.0)} ${cDest?.cuenta?.moneda ?: ""}", color = TextMuted, fontSize = 10.sp)
                        }
                        DropdownMenu(
                            expanded = showMenuCuentaDest,
                            onDismissRequest = { showMenuCuentaDest = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            ownerCuentas.forEach { c ->
                                val isEnabled = c.isHabilitadaPara(selectedDuenoId)
                                DropdownMenuItem(
                                    enabled = isEnabled,
                                    text = {
                                        Text(
                                            if (isEnabled) "${c.cuenta.nombre} (${c.cuenta.moneda})"
                                            else "${c.cuenta.nombre} (${c.cuenta.moneda}) • Desactivada",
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
                }

                // Conversión de Divisa Preview
                if (isCrossCurrency) {
                    Spacer(modifier = Modifier.height(8.dp))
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
                                "Recibe: ${maskedCurrency(convertedDestAmount)} ${cDest?.cuenta?.moneda ?: ""}",
                                color = PrimaryLime,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                // TAB 2: Reasignar Presupuesto (solo cuentas y presupuestos del dueño seleccionado)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardCerulean)
                            .clickable(enabled = ownerCuentas.isNotEmpty()) {
                                dismissKeyboard()
                                showMenuReassignCuenta = true
                            }
                            .padding(12.dp)
                            .testTag("reassign_account_selector")
                    ) {
                        val cObj = cReassign
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("CUENTA CONTENEDORA", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(cObj?.cuenta?.nombre ?: "Sin cuentas", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text("▾", color = TextSecondary)
                        }
                        DropdownMenu(
                            expanded = showMenuReassignCuenta,
                            onDismissRequest = { showMenuReassignCuenta = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            ownerCuentas.forEach { c ->
                                val isEnabled = c.isHabilitadaPara(selectedDuenoId)
                                DropdownMenuItem(
                                    enabled = isEnabled,
                                    text = {
                                        Text(
                                            if (isEnabled) "${c.cuenta.nombre} (${maskedCurrency(c.saldoFisico)} ${c.cuenta.moneda})"
                                            else "${c.cuenta.nombre} (${maskedCurrency(c.saldoFisico)} ${c.cuenta.moneda}) • Desactivada",
                                            color = if (isEnabled) TextPrimary else TextMuted
                                        )
                                    },
                                    onClick = {
                                        reassignCuentaId = c.cuenta.id
                                        showMenuReassignCuenta = false
                                    }
                                )
                            }
                        }
                    }

                    @Composable
                    fun budgetSlotSubtitle(p: PresupuestoResumen?): String {
                        if (p == null) return "Sin disponible"
                        return if (saldos4D.isNotEmpty() && cReassign != null) {
                            val slotBal = round(
                                saldos4D.filter {
                                    it.cuentaId == cReassign.cuenta.id &&
                                        it.duenoId == selectedDuenoId &&
                                        it.destinoId == p.destino.id
                                }.sumOf { it.saldo } * 100.0
                            ) / 100.0
                            "En ${cReassign.cuenta.nombre}: ${maskedCurrency(slotBal)} ${cReassign.cuenta.moneda}"
                        } else {
                            "Disponible: ${maskedCurrency(p.saldoDisponible)} $baseCurrency"
                        }
                    }

                    // Presupuesto Origen
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardCerulean)
                            .clickable(enabled = duenoPresupuestos.isNotEmpty()) {
                                dismissKeyboard()
                                showMenuDestinoOrig = true
                            }
                            .padding(12.dp)
                            .testTag("reassign_orig_budget_selector")
                    ) {
                        Column {
                            Text("APARTADO ORIGEN", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(pOrig?.destino?.nombre ?: "Elegir origen", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(budgetSlotSubtitle(pOrig), color = TextMuted, fontSize = 11.sp)
                        }
                        DropdownMenu(
                            expanded = showMenuDestinoOrig,
                            onDismissRequest = { showMenuDestinoOrig = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            duenoPresupuestos.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.destino.nombre} (${maskedCurrency(p.saldoDisponible)})", color = TextPrimary) },
                                    onClick = {
                                        destinoOrigenId = p.destino.id
                                        showMenuDestinoOrig = false
                                    }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(ContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(16.dp))
                        }
                    }

                    // Presupuesto Destino
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardCerulean)
                            .clickable(enabled = duenoPresupuestos.isNotEmpty()) {
                                dismissKeyboard()
                                showMenuDestinoDest = true
                            }
                            .padding(12.dp)
                            .testTag("reassign_dest_budget_selector")
                    ) {
                        Column {
                            Text("APARTADO FINAL", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Text(pDest?.destino?.nombre ?: "Elegir destino", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(budgetSlotSubtitle(pDest), color = TextMuted, fontSize = 11.sp)
                        }
                        DropdownMenu(
                            expanded = showMenuDestinoDest,
                            onDismissRequest = { showMenuDestinoDest = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            duenoPresupuestos.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.destino.nombre} (${maskedCurrency(p.saldoDisponible)})", color = TextPrimary) },
                                    onClick = {
                                        destinoDestinoId = p.destino.id
                                        showMenuDestinoDest = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))

        val isValidAction = amount > 0.0 && ownerHasRequiredSetup && if (selectedTab == 0) {
            cOrig != null && cDest != null && cOrig.isHabilitadaPara(selectedDuenoId) && cDest.isHabilitadaPara(selectedDuenoId) &&
                cOrig.cuenta.id != cDest.cuenta.id && duenoPresupuestos.isNotEmpty()
        } else {
            pOrig != null && pDest != null && pOrig.destino.id != pDest.destino.id &&
                cReassign != null && cReassign.isHabilitadaPara(selectedDuenoId)
        }

        Button(
            onClick = {
                dismissKeyboard()
                if (selectedTab == 0 && cOrig != null && cDest != null) {
                    val origBudgetId = duenoPresupuestos.firstOrNull { p ->
                        saldos4D.any { s ->
                            s.cuentaId == cOrig.cuenta.id &&
                                s.duenoId == selectedDuenoId &&
                                s.destinoId == p.destino.id &&
                                s.saldo > 0.0
                        }
                    }?.destino?.id ?: duenoPresupuestos.firstOrNull()?.destino?.id ?: return@Button
                    onConfirmTransfer(
                        cOrig.cuenta.id,
                        cDest.cuenta.id,
                        selectedDuenoId,
                        origBudgetId,
                        origBudgetId,
                        amount,
                        convertedDestAmount,
                        rate,
                        concepto.ifBlank { "Transferencia entre cuentas" },
                        selectedDate
                    )
                } else if (cReassign != null && pOrig != null && pDest != null) {
                    onConfirmReassign(
                        cReassign.cuenta.id,
                        selectedDuenoId,
                        pOrig.destino.id,
                        pDest.destino.id,
                        amount,
                        concepto.ifBlank { "Reasignación de apartado" },
                        selectedDate
                    )
                }
            },
            enabled = isValidAction,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("submit_move_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryLime,
                contentColor = OnPrimaryDark
            )
        ) {
            val label = if (selectedTab == 0) "Confirmar Transferencia" else "Confirmar Reasignación"
            Text("$label (${FormatCurrency(amount, activeCurrency)})", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}
