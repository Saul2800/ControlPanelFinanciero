package com.example.ui.components

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.data.model.CuentaResumen
import com.example.data.model.DuenoResumen
import com.example.data.model.PresupuestoResumen
import com.example.data.model.belongsToOwner
import com.example.data.model.isHabilitadaPara
import com.example.ui.theme.BaseSurfaceDark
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
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

@Composable
fun NewOwnerDialog(
    hasRegularOwners: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, esFondoAhorro: Boolean, colorHex: String) -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var esFondoAhorro by rememberSaveable { mutableStateOf(false) }
    val selectedColor by rememberSaveable { mutableStateOf("#73CC33") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("new_owner_dialog")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Nuevo Dueño", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Crea un propietario de capital para asociarle cuentas y apartados.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre del Dueño *", color = TextSecondary) },
            placeholder = { Text("Ej. Personal, Familia, Negocio...", color = TextMuted) },
            leadingIcon = { Icon(Icons.Default.AccountCircle, contentDescription = null, tint = SecondarySky) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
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

        Spacer(modifier = Modifier.height(14.dp))

        // Switch Fondo de Ahorro (deshabilitado si aún no existen dueños regulares)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardCerulean.copy(alpha = if (hasRegularOwners) 0.5f else 0.25f))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("¿Bóveda de Ahorro?", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (hasRegularOwners) "Apartado manual para ahorros (no mueve dinero al cerrar mes)"
                            else "Crea al menos 1 dueño regular antes de habilitar bóveda",
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                    }
                }
                Switch(
                    checked = if (hasRegularOwners) esFondoAhorro else false,
                    enabled = hasRegularOwners,
                    onCheckedChange = { if (hasRegularOwners) esFondoAhorro = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnPrimaryDark,
                        checkedTrackColor = PrimaryLime,
                        uncheckedThumbColor = TextMuted,
                        uncheckedTrackColor = ContainerHigh
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                if (nombre.isNotBlank()) {
                    onSubmit(nombre.trim(), if (hasRegularOwners) esFondoAhorro else false, selectedColor)
                }
            },
            enabled = nombre.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryLime,
                contentColor = OnPrimaryDark
            )
        ) {
            Text("Guardar Dueño", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun NewAccountDialog(
    duenos: List<DuenoResumen>,
    cuentas: List<CuentaResumen> = emptyList(),
    presupuestos: List<PresupuestoResumen> = emptyList(),
    initialDuenoId: Long? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        nombre: String,
        tipo: String,
        moneda: String,
        saldoInicial: Double,
        duenoId: Long,
        acreedorDuenoId: Long?,
        acreedorCuentaId: Long?,
        acreedorDestinoId: Long?
    ) -> Unit,
    onSubmitShared: ((nombre: String, tipo: String, moneda: String, aportes: List<Pair<Long, Double>>, duenoPrincipalId: Long?) -> Unit)? = null
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable { mutableStateOf("BANCO") }
    var moneda by rememberSaveable { mutableStateOf("MXN") }
    var saldoStr by rememberSaveable { mutableStateOf("") }
    val defaultDuenoId = initialDuenoId?.takeIf { id -> duenos.any { it.dueno.id == id } }
        ?: duenos.firstOrNull()?.dueno?.id
        ?: 0L
    var selectedDuenoId by rememberSaveable(defaultDuenoId) { mutableStateOf(defaultDuenoId) }
    var showDuenoMenu by remember { mutableStateOf(false) }

    val defaultCreditorDuenoId = remember(duenos, cuentas, presupuestos, selectedDuenoId) {
        duenos.firstOrNull { d ->
            d.dueno.id != selectedDuenoId &&
                cuentas.any { it.isHabilitadaPara(d.dueno.id) && it.belongsToOwner(d.dueno.id) } &&
                presupuestos.any { it.destino.duenoId == d.dueno.id }
        }?.dueno?.id
            ?: duenos.firstOrNull { d ->
                cuentas.any { it.isHabilitadaPara(d.dueno.id) && it.belongsToOwner(d.dueno.id) } &&
                    presupuestos.any { it.destino.duenoId == d.dueno.id }
            }?.dueno?.id
            ?: selectedDuenoId
    }
    var creditorDuenoId by rememberSaveable(defaultCreditorDuenoId) { mutableStateOf(defaultCreditorDuenoId) }
    var showCreditorDuenoMenu by remember { mutableStateOf(false) }
    var showCreditorCuentaMenu by remember { mutableStateOf(false) }
    var showCreditorApartadoMenu by remember { mutableStateOf(false) }

    val canShare = duenos.size >= 2 && onSubmitShared != null
    var isSharedMode by rememberSaveable { mutableStateOf(false) }
    var selectedSharedOwners by remember(defaultDuenoId, duenos.size) {
        val initialSet = buildSet {
            if (defaultDuenoId != 0L) add(defaultDuenoId)
            duenos.firstOrNull { it.dueno.id != defaultDuenoId }?.dueno?.id?.let { add(it) }
        }
        mutableStateOf(initialSet)
    }
    var sharedAmounts by remember { mutableStateOf<Map<Long, String>>(emptyMap()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("new_account_dialog")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Nueva Cuenta", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Registra dónde reside físicamente el capital.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (duenos.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.AccountCircle,
                title = "Crea un dueño primero",
                subtitle = "Toda cuenta necesita asociarse al menos a un dueño para registrar su saldo inicial.",
                actionLabel = "Entendido",
                onAction = onDismiss
            )
            return@Column
        }

        if (canShare) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardCerulean)
                    .border(
                        width = 1.dp,
                        color = if (isSharedMode) SecondarySky.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { isSharedMode = !isSharedMode }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("shared_account_mode_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Group,
                        contentDescription = null,
                        tint = if (isSharedMode) SecondarySky else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            "Cuenta compartida (varios dueños)",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Define el saldo inicial que aporta cada dueño",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
                Switch(
                    checked = isSharedMode,
                    onCheckedChange = { isSharedMode = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = OnPrimaryDark,
                        checkedTrackColor = SecondarySky
                    )
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (!isSharedMode) {
            // Dueño selector (individual)
            Text("DUEÑO ASIGNADO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardCerulean)
                    .clickable { showDuenoMenu = true }
                    .padding(12.dp)
            ) {
                val d = duenos.find { it.dueno.id == selectedDuenoId } ?: duenos.firstOrNull()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(d?.dueno?.nombre ?: "Seleccionar Dueño", color = TextPrimary, fontWeight = FontWeight.Bold)
                    Text("▾", color = TextSecondary)
                }

                DropdownMenu(
                    expanded = showDuenoMenu,
                    onDismissRequest = { showDuenoMenu = false },
                    modifier = Modifier.background(ContainerHigh)
                ) {
                    duenos.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.dueno.nombre, color = TextPrimary) },
                            onClick = {
                                selectedDuenoId = item.dueno.id
                                showDuenoMenu = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Nombre de la cuenta
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre de la Cuenta *", color = TextSecondary) },
            placeholder = { Text(if (isSharedMode) "Ej. Cuenta Casa Compartida, BBVA..." else "Ej. BBVA Nómina, Santander Débito...", color = TextMuted) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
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

        Spacer(modifier = Modifier.height(12.dp))

        // Tipo de cuenta
        Text("TIPO DE CUENTA", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        val tipos = listOf("BANCO", "EFECTIVO", "AHORRO", "CREDITO")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tipos.forEach { t ->
                val isSel = tipo == t
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { tipo = t }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(t, color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Moneda
        Text("MONEDA", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("MXN", "USD", "EUR").forEach { m ->
                val isSel = moneda == m
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { moneda = m }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(m, color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (!isSharedMode) {
            val trimmedSaldo = saldoStr.trim()
            val parsedSaldo = trimmedSaldo.toDoubleOrNull()
            val isValidNumeric = trimmedSaldo.isNotEmpty() &&
                trimmedSaldo != "-" &&
                trimmedSaldo != "." &&
                trimmedSaldo != "-." &&
                parsedSaldo != null &&
                !parsedSaldo.isNaN() &&
                parsedSaldo.isFinite()
            val isNegative = isValidNumeric && parsedSaldo!! < 0.0
            val isZero = isValidNumeric && parsedSaldo == 0.0

            val creditorOwnerObj = duenos.find { it.dueno.id == creditorDuenoId } ?: duenos.firstOrNull()
            val effectiveCreditorOwnerId = creditorOwnerObj?.dueno?.id ?: 0L
            val creditorAccounts = cuentas.filter { it.isHabilitadaPara(effectiveCreditorOwnerId) && it.belongsToOwner(effectiveCreditorOwnerId) }
            val creditorApartados = presupuestos.filter { it.destino.duenoId == effectiveCreditorOwnerId }

            var selectedCreditorCuentaId by remember(effectiveCreditorOwnerId, creditorAccounts) {
                mutableStateOf(creditorAccounts.firstOrNull()?.cuenta?.id ?: 0L)
            }
            var selectedCreditorApartadoId by remember(effectiveCreditorOwnerId, creditorApartados) {
                mutableStateOf(creditorApartados.firstOrNull()?.destino?.id ?: 0L)
            }
            val selectedCreditorCuenta = creditorAccounts.find { it.cuenta.id == selectedCreditorCuentaId }
                ?: creditorAccounts.firstOrNull()
            val selectedCreditorApartado = creditorApartados.find { it.destino.id == selectedCreditorApartadoId }
                ?: creditorApartados.firstOrNull()

            val hasValidCreditor = !isNegative || (
                effectiveCreditorOwnerId > 0L &&
                    selectedCreditorCuenta != null &&
                    selectedCreditorApartado != null
                )

            // Signo rápido (+ / -) para facilitar captura de deuda en teclados numéricos sin tecla "-"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isNegInput = saldoStr.trimStart().startsWith("-")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (!isNegInput) PrimaryLime else CardCerulean)
                        .clickable {
                            if (isNegInput) {
                                saldoStr = saldoStr.trimStart().removePrefix("-")
                            }
                        }
                        .padding(vertical = 8.dp)
                        .testTag("account_sign_positive_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Saldo normal (≥ $0)",
                        color = if (!isNegInput) OnPrimaryDark else TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isNegInput) DebtAlertRed else CardCerulean)
                        .clickable {
                            if (!isNegInput) {
                                saldoStr = "-${saldoStr.trimStart()}"
                            }
                        }
                        .padding(vertical = 8.dp)
                        .testTag("account_sign_negative_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Saldo negativo / Deuda (-)",
                        color = if (isNegInput) Color.White else TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Saldo Inicial obligatorio (acepta < 0, 0, o > 0)
            OutlinedTextField(
                value = saldoStr,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^-?\\d*\\.?\\d{0,2}$"))) {
                        saldoStr = input
                    }
                },
                label = { Text("Saldo Inicial ($moneda) *", color = TextSecondary) },
                placeholder = { Text("Ej. 5000.00, 0.00 o -500.00", color = TextMuted) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("account_balance_input"),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardCerulean,
                    unfocusedContainerColor = CardCerulean,
                    focusedBorderColor = if (isNegative) DebtAlertRed else PrimaryLime,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    trimmedSaldo.isNotEmpty() && !isValidNumeric -> "Ingresa un monto numérico válido."
                    isNegative -> "Saldo negativo: se registrará automáticamente como deuda previa en Mover / Préstamo."
                    isZero -> "Iniciará en $0.00. Podrás apartar saldo cuando reciba ingresos."
                    else -> "Ingresa saldo a favor (> 0), en ceros (0.00) o deuda inicial (< 0)."
                },
                color = when {
                    trimmedSaldo.isNotEmpty() && !isValidNumeric -> DebtAlertRed
                    isNegative -> DebtAlertRed
                    else -> TextMuted
                },
                fontSize = 11.sp
            )

            if (isNegative) {
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(DebtAlertContainer)
                        .border(1.dp, DebtAlertRed.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "DEUDA INICIAL AUTOMÁTICA",
                            color = DebtAlertRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        "No modifica el saldo actual del acreedor; solo deja la deuda pendiente en Mover / Préstamo para liquidarla después.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    // 1. Dueño acreedor (otro dueño o el mismo dueño)
                    Text("DUEÑO ACREEDOR (A QUIEN SE LE DEBE) *", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(CardCerulean)
                            .clickable { showCreditorDuenoMenu = true }
                            .padding(12.dp)
                            .testTag("neg_account_creditor_owner_selector")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val labelSuffix = if (effectiveCreditorOwnerId == selectedDuenoId) " (Mismo dueño)" else ""
                            Text(
                                "${creditorOwnerObj?.dueno?.nombre ?: "Seleccionar Dueño"}$labelSuffix",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text("▾", color = TextSecondary)
                        }
                        DropdownMenu(
                            expanded = showCreditorDuenoMenu,
                            onDismissRequest = { showCreditorDuenoMenu = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            duenos.forEach { d ->
                                val suffix = if (d.dueno.id == selectedDuenoId) " (Mismo dueño)" else ""
                                DropdownMenuItem(
                                    text = { Text("${d.dueno.nombre}$suffix", color = TextPrimary) },
                                    onClick = {
                                        creditorDuenoId = d.dueno.id
                                        showCreditorDuenoMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // 2. Cuenta acreedora + 3. Apartado acreedor
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardCerulean)
                                .clickable(enabled = creditorAccounts.isNotEmpty()) { showCreditorCuentaMenu = true }
                                .padding(10.dp)
                                .testTag("neg_account_creditor_account_selector")
                        ) {
                            Column {
                                Text("CUENTA ACREEDORA *", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    selectedCreditorCuenta?.cuenta?.nombre ?: "Sin cuentas activas",
                                    color = if (selectedCreditorCuenta != null) TextPrimary else DebtAlertRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            DropdownMenu(
                                expanded = showCreditorCuentaMenu,
                                onDismissRequest = { showCreditorCuentaMenu = false },
                                modifier = Modifier.background(ContainerHigh)
                            ) {
                                creditorAccounts.forEach { c ->
                                    DropdownMenuItem(
                                        text = { Text("${c.cuenta.nombre} (${c.cuenta.moneda})", color = TextPrimary) },
                                        onClick = {
                                            selectedCreditorCuentaId = c.cuenta.id
                                            showCreditorCuentaMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardCerulean)
                                .clickable(enabled = creditorApartados.isNotEmpty()) { showCreditorApartadoMenu = true }
                                .padding(10.dp)
                                .testTag("neg_account_creditor_budget_selector")
                        ) {
                            Column {
                                Text("APARTADO ACREEDOR *", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    selectedCreditorApartado?.destino?.nombre ?: "Sin apartados",
                                    color = if (selectedCreditorApartado != null) TextPrimary else DebtAlertRed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            DropdownMenu(
                                expanded = showCreditorApartadoMenu,
                                onDismissRequest = { showCreditorApartadoMenu = false },
                                modifier = Modifier.background(ContainerHigh)
                            ) {
                                creditorApartados.forEach { p ->
                                    DropdownMenuItem(
                                        text = { Text(p.destino.nombre, color = TextPrimary) },
                                        onClick = {
                                            selectedCreditorApartadoId = p.destino.id
                                            showCreditorApartadoMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    if (!hasValidCreditor) {
                        val cName = creditorOwnerObj?.dueno?.nombre ?: "El dueño acreedor"
                        Text(
                            "$cName necesita al menos 1 cuenta activa y 1 apartado para registrarse como acreedor.",
                            color = DebtAlertRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            val canSubmitSingle = nombre.isNotBlank() && isValidNumeric && hasValidCreditor
            Button(
                onClick = {
                    val targetDuenoId = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.id ?: duenos.first().dueno.id
                    if (canSubmitSingle && parsedSaldo != null) {
                        onSubmit(
                            nombre.trim(),
                            tipo,
                            moneda,
                            parsedSaldo,
                            targetDuenoId,
                            if (isNegative) effectiveCreditorOwnerId else null,
                            if (isNegative) selectedCreditorCuenta?.cuenta?.id else null,
                            if (isNegative) selectedCreditorApartado?.destino?.id else null
                        )
                    }
                },
                enabled = canSubmitSingle,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_account_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryLime,
                    contentColor = OnPrimaryDark
                )
            ) {
                Text("Guardar Cuenta", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        } else {
            val sharedEntries = duenos.filter { it.dueno.id in selectedSharedOwners }
            val parsedAportes = sharedEntries.map { d ->
                val raw = sharedAmounts[d.dueno.id]?.trim().orEmpty()
                val v = raw.toDoubleOrNull()
                val valid = raw.isNotEmpty() && raw != "." && v != null && !v.isNaN() && v.isFinite() && v >= 0.0
                Triple(d.dueno.id, v ?: 0.0, valid)
            }
            val sharedAportesList = parsedAportes.map { it.first to it.second }
            val hasAtLeastTwo = selectedSharedOwners.size >= 2
            val allSelectedValid = parsedAportes.isNotEmpty() && parsedAportes.all { it.third }
            val totalShared = sharedAportesList.sumOf { it.second }
            val canSubmitShared = nombre.isNotBlank() && hasAtLeastTwo && allSelectedValid

            Text("DUEÑOS Y APORTE INICIAL ($moneda)", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(6.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                duenos.forEach { d ->
                    val dId = d.dueno.id
                    val isChecked = dId in selectedSharedOwners
                    val amountText = sharedAmounts[dId].orEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardCerulean)
                            .border(
                                width = 1.dp,
                                color = if (isChecked) PrimaryLime.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedSharedOwners = if (isChecked) {
                                        selectedSharedOwners - dId
                                    } else {
                                        selectedSharedOwners + dId
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    selectedSharedOwners = if (checked) {
                                        selectedSharedOwners + dId
                                    } else {
                                        selectedSharedOwners - dId
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = PrimaryLime,
                                    checkmarkColor = OnPrimaryDark
                                )
                            )
                            Text(
                                d.dueno.nombre,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            if (isChecked && (amountText.toDoubleOrNull() ?: 0.0) > 0.0 && totalShared > 0.0) {
                                val pct = (((amountText.toDoubleOrNull() ?: 0.0) / totalShared) * 100).toInt()
                                Text(
                                    "$pct%",
                                    color = SecondarySky,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (isChecked) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { input ->
                                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                        sharedAmounts = sharedAmounts + (dId to input)
                                    }
                                },
                                label = { Text("Aporte de ${d.dueno.nombre} ($moneda) *", color = TextSecondary) },
                                placeholder = { Text("Ej. 2500.00 o 0.00", color = TextMuted) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ContainerHigh,
                                    unfocusedContainerColor = ContainerHigh,
                                    focusedBorderColor = PrimaryLime,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ContainerHigh)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (!hasAtLeastTwo) "Selecciona al menos 2 dueños" else "Saldo inicial total (${selectedSharedOwners.size} dueños)",
                    color = if (!hasAtLeastTwo) DebtAlertRed else TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${FormatCurrency(totalShared)} $moneda",
                    color = PrimaryLime,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    if (canSubmitShared) {
                        val principalId = selectedSharedOwners.firstOrNull { it == defaultDuenoId }
                            ?: selectedSharedOwners.firstOrNull()
                        onSubmitShared?.invoke(nombre.trim(), tipo, moneda, sharedAportesList, principalId)
                    }
                },
                enabled = canSubmitShared,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_shared_account_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryLime,
                    contentColor = OnPrimaryDark
                )
            ) {
                Text("Crear Cuenta Compartida", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun NewBudgetDialog(
    duenos: List<DuenoResumen>,
    cuentas: List<CuentaResumen>,
    initialDuenoId: Long? = null,
    paridadUsdMxn: Double = 20.45,
    baseCurrency: String = "MXN",
    onDismiss: () -> Unit,
    onSubmit: (
        duenoId: Long,
        nombre: String,
        icono: String,
        asignacionesPorCuenta: List<Pair<Long, Double>>,
        montoTotalEsperadoBase: Double
    ) -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var selectedIcon by rememberSaveable { mutableStateOf("shopping_cart") }
    val defaultDuenoId = initialDuenoId?.takeIf { id -> duenos.any { it.dueno.id == id } }
        ?: duenos.firstOrNull()?.dueno?.id
        ?: 0L
    var selectedDuenoId by rememberSaveable(defaultDuenoId) { mutableStateOf(defaultDuenoId) }
    val ownerAccountsWithFunds = remember(cuentas, selectedDuenoId) {
        cuentas.filter {
            (it.desglosePorDueno[selectedDuenoId] ?: 0.0) > 0.0 && it.saldoFisico > 0.0
        }
    }
    val enabledOwnerAccountsWithFunds = remember(ownerAccountsWithFunds, selectedDuenoId) {
        ownerAccountsWithFunds.filter { it.isHabilitadaPara(selectedDuenoId) }
    }

    var selectedCuentaIds by remember(selectedDuenoId) {
        mutableStateOf(
            enabledOwnerAccountsWithFunds.firstOrNull()?.cuenta?.id?.let { setOf(it) } ?: emptySet()
        )
    }
    var accountAmounts by remember(selectedDuenoId) {
        mutableStateOf<Map<Long, String>>(emptyMap())
    }
    var totalStr by rememberSaveable { mutableStateOf("") }
    var showDuenoMenu by remember { mutableStateOf(false) }

    val effectiveRate = if (paridadUsdMxn > 0.0) paridadUsdMxn else 20.45
    fun toBase(amount: Double, moneda: String): Double {
        if (moneda == baseCurrency) return amount
        return when {
            moneda == "USD" && baseCurrency == "MXN" -> amount * effectiveRate
            moneda == "MXN" && baseCurrency == "USD" -> amount / effectiveRate
            moneda == "EUR" && baseCurrency == "MXN" -> amount * effectiveRate
            moneda == "MXN" && baseCurrency == "EUR" -> amount / effectiveRate
            else -> amount
        }
    }
    fun fromBase(baseAmount: Double, moneda: String): Double {
        if (moneda == baseCurrency) return baseAmount
        return when {
            moneda == "USD" && baseCurrency == "MXN" -> baseAmount / effectiveRate
            moneda == "MXN" && baseCurrency == "USD" -> baseAmount * effectiveRate
            moneda == "EUR" && baseCurrency == "MXN" -> baseAmount / effectiveRate
            moneda == "MXN" && baseCurrency == "EUR" -> baseAmount * effectiveRate
            else -> baseAmount
        }
    }

    val dismissKeyboard = rememberDismissKeyboard()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("new_budget_dialog")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Nuevo Apartado", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Fondea el apartado desde una o varias cuentas del dueño en un solo paso.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (duenos.isEmpty() || cuentas.isEmpty()) {
            EmptyStateCard(
                icon = if (duenos.isEmpty()) Icons.Default.FolderOpen else Icons.Default.AccountBalance,
                title = if (duenos.isEmpty()) "Crea un dueño primero" else "Crea una cuenta primero",
                subtitle = if (duenos.isEmpty()) {
                    "Cada apartado pertenece a un dueño de capital. Crea un dueño y una cuenta antes de continuar."
                } else {
                    "Para crear un apartado primero debes registrar al menos una cuenta en un dueño."
                },
                actionLabel = "Entendido",
                onAction = onDismiss
            )
            return@Column
        }

        // Dueño selector
        Text("DUEÑO ASIGNADO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable {
                    dismissKeyboard()
                    showDuenoMenu = true
                }
                .padding(12.dp)
                .testTag("budget_owner_selector")
        ) {
            val d = duenos.find { it.dueno.id == selectedDuenoId } ?: duenos.firstOrNull()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(d?.dueno?.nombre ?: "Seleccionar Dueño", color = TextPrimary, fontWeight = FontWeight.Bold)
                Text("▾", color = TextSecondary)
            }

            DropdownMenu(
                expanded = showDuenoMenu,
                onDismissRequest = { showDuenoMenu = false },
                modifier = Modifier.background(ContainerHigh)
            ) {
                duenos.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.dueno.nombre, color = TextPrimary) },
                        onClick = {
                            selectedDuenoId = item.dueno.id
                            showDuenoMenu = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Nombre
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre del Apartado *", color = TextSecondary) },
            placeholder = { Text("Ej. Supermercado, Vacaciones, Ahorro...", color = TextMuted) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("budget_name_input"),
            singleLine = true,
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

        Spacer(modifier = Modifier.height(12.dp))

        // Iconos
        AuraIconPicker(
            selectedIcon = selectedIcon,
            onSelectIcon = { selectedIcon = it },
            title = "ÍCONO DEL APARTADO"
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (enabledOwnerAccountsWithFunds.isEmpty()) {
            val ownerName = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.nombre ?: "este dueño"
            EmptyStateCard(
                icon = Icons.Default.AccountBalance,
                title = if (ownerAccountsWithFunds.isEmpty()) "Sin cuentas con fondos" else "Sin cuentas activas con fondos",
                subtitle = if (ownerAccountsWithFunds.isEmpty())
                    "$ownerName no tiene cuentas con saldo disponible (> $0.00). Crea una cuenta con fondos o registra un ingreso primero."
                else
                    "Las cuentas con fondos de $ownerName están desactivadas. Habilita una en Detalles de Cuenta.",
                actionLabel = "Entendido",
                onAction = onDismiss
            )
            return@Column
        }

        val enabledIdsSet = remember(enabledOwnerAccountsWithFunds) {
            enabledOwnerAccountsWithFunds.map { it.cuenta.id }.toSet()
        }
        val effectiveSelectedIds = remember(selectedCuentaIds, enabledIdsSet) {
            selectedCuentaIds.filter { it in enabledIdsSet }.toSet()
        }
        val accountsById = remember(enabledOwnerAccountsWithFunds) {
            enabledOwnerAccountsWithFunds.associateBy { it.cuenta.id }
        }

        val totalOwnerAvailableBase = remember(enabledOwnerAccountsWithFunds, selectedDuenoId, paridadUsdMxn, baseCurrency) {
            round(
                enabledOwnerAccountsWithFunds.sumOf { item ->
                    val disp = item.desglosePorDueno[selectedDuenoId] ?: 0.0
                    toBase(disp, item.cuenta.moneda)
                } * 100.0
            ) / 100.0
        }

        val totalVal = totalStr.toDoubleOrNull()?.takeIf { it.isFinite() } ?: 0.0
        val hasForeignCurrency = effectiveSelectedIds.any { id ->
            val moneda = accountsById[id]?.cuenta?.moneda ?: baseCurrency
            moneda != baseCurrency
        }
        val tolerance = if (hasForeignCurrency) {
            maxOf(0.02, round((effectiveRate * 0.0055) * 100.0) / 100.0)
        } else {
            0.01
        }

        val parsedAllocations = enabledOwnerAccountsWithFunds
            .filter { it.cuenta.id in effectiveSelectedIds }
            .map { item ->
                val cId = item.cuenta.id
                val disp = item.desglosePorDueno[selectedDuenoId] ?: 0.0
                val raw = accountAmounts[cId]?.trim().orEmpty()
                val parsed = raw.toDoubleOrNull()
                val isPositive = raw.isNotEmpty() && raw != "." && parsed != null && !parsed.isNaN() && parsed.isFinite() && parsed > 0.0
                val amt = parsed ?: 0.0
                val hasFunds = isPositive && amt <= disp + 0.009
                Triple(item, amt, hasFunds)
            }

        val sumaAsignadaBase = round(
            parsedAllocations.sumOf { (item, amt, _) ->
                if (amt > 0.0) toBase(amt, item.cuenta.moneda) else 0.0
            } * 100.0
        ) / 100.0

        val diffBase = round((totalVal - sumaAsignadaBase) * 100.0) / 100.0
        val matchesTotal = totalVal > 0.0 && abs(diffBase) <= tolerance
        val allSelectedValid = parsedAllocations.isNotEmpty() && parsedAllocations.all { it.third }

        // Monto total objetivo del apartado en divisa base
        OutlinedTextField(
            value = totalStr,
            onValueChange = { input ->
                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                    totalStr = input
                }
            },
            label = { Text("Total del Apartado ($baseCurrency) *", color = TextSecondary) },
            placeholder = { Text("Ej. 3000.00", color = TextMuted) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("budget_total_amount_input"),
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Disponible total: ${FormatCurrency(totalOwnerAvailableBase)} $baseCurrency",
                color = if (totalVal > totalOwnerAvailableBase + tolerance) DebtAlertRed else TextMuted,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f)
            )
            if (sumaAsignadaBase > 0.0 && abs(sumaAsignadaBase - totalVal) > tolerance) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(ContainerHigh)
                        .clickable {
                            dismissKeyboard()
                            totalStr = String.format(Locale.US, "%.2f", sumaAsignadaBase)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("budget_match_sum_btn")
                ) {
                    Text(
                        "Usar suma (${FormatCurrency(sumaAsignadaBase)})",
                        color = SecondarySky,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "FUENTES DE FONDEO (${effectiveSelectedIds.size} CUENTA${if (effectiveSelectedIds.size == 1) "" else "S"})",
                color = TextSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            if (hasForeignCurrency) {
                Text(
                    "1 USD ≈ ${"%.2f".format(effectiveRate)} $baseCurrency",
                    color = SecondarySky,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ownerAccountsWithFunds.forEach { item ->
                val cId = item.cuenta.id
                val isEnabled = item.isHabilitadaPara(selectedDuenoId)
                val isChecked = isEnabled && cId in effectiveSelectedIds
                val disp = item.desglosePorDueno[selectedDuenoId] ?: 0.0
                val dispBase = toBase(disp, item.cuenta.moneda)
                val rawAmt = accountAmounts[cId].orEmpty()
                val parsedAmt = rawAmt.toDoubleOrNull()
                val isAmtPositive = rawAmt.isNotEmpty() && rawAmt != "." && parsedAmt != null && !parsedAmt.isNaN() && parsedAmt.isFinite() && parsedAmt > 0.0
                val exceedsAccount = (parsedAmt ?: 0.0) > disp + 0.009

                val otherBase = parsedAllocations
                    .filter { it.first.cuenta.id != cId && it.second > 0.0 }
                    .sumOf { (otherItem, otherAmt, _) -> toBase(otherAmt, otherItem.cuenta.moneda) }
                val remainingNeededBase = (totalVal - otherBase).coerceAtLeast(0.0)
                val fillCandidate = round(minOf(disp, fromBase(remainingNeededBase, item.cuenta.moneda)) * 100.0) / 100.0

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardCerulean)
                        .border(
                            width = 1.dp,
                            color = when {
                                isChecked && exceedsAccount -> DebtAlertRed
                                isChecked -> PrimaryLime.copy(alpha = 0.55f)
                                else -> Color.White.copy(alpha = 0.08f)
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("budget_source_card_$cId")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = isEnabled) {
                                dismissKeyboard()
                                selectedCuentaIds = if (isChecked) {
                                    effectiveSelectedIds - cId
                                } else {
                                    effectiveSelectedIds + cId
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            enabled = isEnabled,
                            onCheckedChange = { checked ->
                                dismissKeyboard()
                                selectedCuentaIds = if (checked) {
                                    effectiveSelectedIds + cId
                                } else {
                                    effectiveSelectedIds - cId
                                }
                            },
                            modifier = Modifier.testTag("budget_source_checkbox_$cId"),
                            colors = CheckboxDefaults.colors(
                                checkedColor = PrimaryLime,
                                checkmarkColor = OnPrimaryDark
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    item.cuenta.nombre,
                                    color = if (isEnabled) TextPrimary else TextMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(ContainerHigh)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        if (isEnabled) item.cuenta.moneda else "Desactivada",
                                        color = if (isEnabled) SecondarySky else TextMuted,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            val dispText = if (item.cuenta.moneda != baseCurrency) {
                                "Disp: ${FormatCurrency(disp)} ${item.cuenta.moneda} (≈ ${FormatCurrency(dispBase)} $baseCurrency)"
                            } else {
                                "Disp: ${FormatCurrency(disp)} ${item.cuenta.moneda}"
                            }
                            Text(dispText, color = TextSecondary, fontSize = 11.sp)
                        }

                        if (isChecked && isAmtPositive && item.cuenta.moneda != baseCurrency) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "≈ ${FormatCurrency(toBase(parsedAmt!!, item.cuenta.moneda))}",
                                color = PrimaryLime,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isChecked) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = rawAmt,
                                onValueChange = { input ->
                                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                                        accountAmounts = accountAmounts + (cId to input)
                                    }
                                },
                                label = { Text("Monto (${item.cuenta.moneda})", color = TextSecondary, fontSize = 11.sp) },
                                placeholder = { Text("0.00", color = TextMuted) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("budget_source_amount_input_$cId"),
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = ContainerHigh,
                                    unfocusedContainerColor = ContainerHigh,
                                    focusedBorderColor = if (exceedsAccount) DebtAlertRed else PrimaryLime,
                                    unfocusedBorderColor = if (exceedsAccount) DebtAlertRed else Color.White.copy(alpha = 0.12f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )

                            if (totalVal > 0.0 && fillCandidate > 0.0 && abs((parsedAmt ?: 0.0) - fillCandidate) > 0.009) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ContainerHigh)
                                        .clickable {
                                            dismissKeyboard()
                                            accountAmounts = accountAmounts + (cId to String.format(Locale.US, "%.2f", fillCandidate))
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                        .testTag("budget_source_fill_$cId")
                                ) {
                                    Text(
                                        "Completar\n${FormatCurrency(fillCandidate)} ${item.cuenta.moneda}",
                                        color = PrimaryLime,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (exceedsAccount) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Excede el disponible en ${item.cuenta.nombre} (${FormatCurrency(disp)} ${item.cuenta.moneda}).",
                                color = DebtAlertRed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else if (rawAmt.isNotBlank() && !isAmtPositive) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Ingresa un monto mayor a $0.00.",
                                color = DebtAlertRed,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Resumen de validación en tiempo real
        val isReadyToSubmit = nombre.isNotBlank() && effectiveSelectedIds.isNotEmpty() && allSelectedValid && matchesTotal
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (matchesTotal && allSelectedValid) ContainerHigh else DebtAlertContainer)
                .border(
                    width = 1.dp,
                    color = if (matchesTotal && allSelectedValid) PrimaryLime.copy(alpha = 0.45f) else DebtAlertRed.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(12.dp)
                .testTag("budget_allocation_summary")
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Suma asignada: ${FormatCurrency(sumaAsignadaBase)} $baseCurrency",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Total: ${FormatCurrency(totalVal)} $baseCurrency",
                        color = SecondarySky,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                val summaryStatusText = when {
                    effectiveSelectedIds.isEmpty() -> "Selecciona al menos una cuenta con fondos."
                    totalVal <= 0.0 -> "Ingresa el monto total del apartado en $baseCurrency."
                    !allSelectedValid -> "Verifica que cada cuenta elegida tenga monto > $0.00 y saldo suficiente."
                    diffBase > tolerance -> "Falta asignar: ${FormatCurrency(diffBase)} $baseCurrency para igualar el total."
                    diffBase < -tolerance -> "Excede el total por: ${FormatCurrency(-diffBase)} $baseCurrency."
                    else -> "✔ Distribución cuadrada desde ${effectiveSelectedIds.size} cuenta${if (effectiveSelectedIds.size > 1) "s" else ""}."
                }
                Text(
                    summaryStatusText,
                    color = if (matchesTotal && allSelectedValid) PrimaryLime else DebtAlertRed,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                val targetDuenoId = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.id ?: duenos.first().dueno.id
                if (isReadyToSubmit) {
                    val asignaciones = parsedAllocations.map { (item, amt, _) ->
                        item.cuenta.id to (round(amt * 100.0) / 100.0)
                    }
                    onSubmit(
                        targetDuenoId,
                        nombre.trim(),
                        selectedIcon,
                        asignaciones,
                        round(totalVal * 100.0) / 100.0
                    )
                }
            },
            enabled = isReadyToSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("create_budget_submit_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryLime,
                contentColor = OnPrimaryDark
            )
        ) {
            Text(
                if (totalVal > 0.0) "Crear Apartado (${FormatCurrency(totalVal)} $baseCurrency)" else "Crear Apartado",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun NewCategoryDialog(
    initialTipo: String = "GASTO",
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, tipo: String, icono: String) -> Unit
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable(initialTipo) { mutableStateOf(initialTipo) }
    var selectedIcon by rememberSaveable(initialTipo) {
        mutableStateOf(if (initialTipo == "INGRESO") "work" else "shopping_cart")
    }
    NewCategoryDialogContent(
        nombre = nombre,
        onNombreChange = { nombre = it },
        tipo = tipo,
        onTipoChange = { tipo = it },
        selectedIcon = selectedIcon,
        onSelectedIconChange = { selectedIcon = it },
        onDismiss = onDismiss,
        onSubmit = onSubmit
    )
}

@Composable
private fun NewCategoryDialogContent(
    nombre: String,
    onNombreChange: (String) -> Unit,
    tipo: String,
    onTipoChange: (String) -> Unit,
    selectedIcon: String,
    onSelectedIconChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, tipo: String, icono: String) -> Unit
) {
    val dismissKeyboard = rememberDismissKeyboard()

    @Composable
    fun HeaderSection() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Nueva Categoría", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Crea una etiqueta analítica para clasificar tus movimientos.", color = TextSecondary, fontSize = 11.sp)
            }
            IconButton(onClick = {
                dismissKeyboard()
                onDismiss()
            }) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }
    }

    @Composable
    fun FormFieldsSection() {
        // Tipo
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("GASTO" to "Gasto", "INGRESO" to "Ingreso", "AMBOS" to "Ambos").forEach { (key, label) ->
                val isSel = tipo == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable {
                            dismissKeyboard()
                            onTipoChange(key)
                        }
                        .padding(vertical = 10.dp)
                        .testTag("new_category_type_$key"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = nombre,
            onValueChange = onNombreChange,
            label = { Text("Nombre de la Categoría *", color = TextSecondary) },
            placeholder = { Text("Ej. Veterinaria, Gimnasio, Libros...", color = TextMuted) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_category_name_input"),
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

        Spacer(modifier = Modifier.height(14.dp))

        AuraIconPicker(
            selectedIcon = selectedIcon,
            onSelectIcon = onSelectedIconChange,
            title = "ÍCONO TÁCTIL"
        )
    }

    @Composable
    fun SubmitButton() {
        Button(
            onClick = {
                if (nombre.isNotBlank()) {
                    dismissKeyboard()
                    onSubmit(nombre.trim(), tipo, selectedIcon)
                }
            },
            enabled = nombre.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("new_category_submit_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryLime,
                contentColor = OnPrimaryDark
            )
        ) {
            Text("Guardar Categoría", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("new_category_dialog")
    ) {
        if (maxHeight >= 260.dp) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HeaderSection()
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    FormFieldsSection()
                    Spacer(modifier = Modifier.height(8.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                SubmitButton()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                HeaderSection()
                Spacer(modifier = Modifier.height(12.dp))
                FormFieldsSection()
                Spacer(modifier = Modifier.height(16.dp))
                SubmitButton()
            }
        }
    }
}

@Composable
fun InlineNewCategoryOverlay(
    visible: Boolean,
    initialTipo: String = "GASTO",
    onDismiss: () -> Unit,
    onCreateCategory: (nombre: String, tipo: String, icono: String) -> Unit
) {
    if (!visible) return
    var nombre by rememberSaveable { mutableStateOf("") }
    var tipo by rememberSaveable(initialTipo) { mutableStateOf(initialTipo) }
    var selectedIcon by rememberSaveable(initialTipo) {
        mutableStateOf(if (initialTipo == "INGRESO") "work" else "shopping_cart")
    }
    val dismissKeyboard = rememberDismissKeyboard()
    Dialog(
        onDismissRequest = {
            dismissKeyboard()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { win ->
                WindowCompat.setDecorFitsSystemWindows(win, false)
                @Suppress("DEPRECATION")
                win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            dismissKeyboard()
                            onDismiss()
                        }
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
                NewCategoryDialogContent(
                    nombre = nombre,
                    onNombreChange = { nombre = it },
                    tipo = tipo,
                    onTipoChange = { tipo = it },
                    selectedIcon = selectedIcon,
                    onSelectedIconChange = { selectedIcon = it },
                    onDismiss = onDismiss,
                    onSubmit = onCreateCategory
                )
            }
        }
    }
}
