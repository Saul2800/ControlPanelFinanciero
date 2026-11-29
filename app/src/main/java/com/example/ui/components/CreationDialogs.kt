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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CuentaResumen
import com.example.data.model.DuenoResumen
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

@Composable
fun NewOwnerDialog(
    hasRegularOwners: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, esFondoAhorro: Boolean, colorHex: String) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var esFondoAhorro by remember { mutableStateOf(false) }
    val selectedColor by remember { mutableStateOf("#73CC33") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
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
                    "Crea un propietario de capital para asociarle cuentas y presupuestos.",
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
            placeholder = { Text("Ej. Carlos, Familiar, Negocio...", color = TextMuted) },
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
                            if (hasRegularOwners) "Receptor automático de remanentes en cierres"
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
    initialDuenoId: Long? = null,
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, tipo: String, moneda: String, saldoInicial: Double, duenoId: Long) -> Unit,
    onSubmitShared: ((nombre: String, tipo: String, moneda: String, aportes: List<Pair<Long, Double>>, duenoPrincipalId: Long?) -> Unit)? = null
) {
    var nombre by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("BANCO") }
    var moneda by remember { mutableStateOf("MXN") }
    var saldoStr by remember { mutableStateOf("") }
    val defaultDuenoId = initialDuenoId?.takeIf { id -> duenos.any { it.dueno.id == id } }
        ?: duenos.firstOrNull()?.dueno?.id
        ?: 0L
    var selectedDuenoId by remember(defaultDuenoId) { mutableStateOf(defaultDuenoId) }
    var showDuenoMenu by remember { mutableStateOf(false) }

    val canShare = duenos.size >= 2 && onSubmitShared != null
    var isSharedMode by remember { mutableStateOf(false) }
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
            val saldoInicialVal = saldoStr.toDoubleOrNull() ?: 0.0
            val hasValidFunds = saldoInicialVal > 0.0

            // Saldo Inicial obligatorio
            OutlinedTextField(
                value = saldoStr,
                onValueChange = { input ->
                    if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                        saldoStr = input
                    }
                },
                label = { Text("Saldo Inicial Disponible ($moneda) *", color = TextSecondary) },
                placeholder = { Text("Ej. 5000.00", color = TextMuted) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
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
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (saldoStr.isNotBlank() && !hasValidFunds) {
                    "El saldo inicial debe ser mayor a $0.00 para respaldar presupuestos."
                } else {
                    "Obligatorio: una cuenta nueva requiere fondos iniciales (> $0.00)."
                },
                color = if (saldoStr.isNotBlank() && !hasValidFunds) DebtAlertRed else TextMuted,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val targetDuenoId = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.id ?: duenos.first().dueno.id
                    if (nombre.isNotBlank() && hasValidFunds) {
                        onSubmit(nombre.trim(), tipo, moneda, saldoInicialVal, targetDuenoId)
                    }
                },
                enabled = nombre.isNotBlank() && hasValidFunds,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryLime,
                    contentColor = OnPrimaryDark
                )
            ) {
                Text("Guardar Cuenta", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        } else {
            val sharedAportesList = duenos
                .filter { it.dueno.id in selectedSharedOwners }
                .map { it.dueno.id to (sharedAmounts[it.dueno.id]?.toDoubleOrNull() ?: 0.0) }
            val hasAtLeastTwo = selectedSharedOwners.size >= 2
            val allSelectedPositive = sharedAportesList.isNotEmpty() && sharedAportesList.all { it.second > 0.0 }
            val totalShared = sharedAportesList.sumOf { it.second }
            val canSubmitShared = nombre.isNotBlank() && hasAtLeastTwo && allSelectedPositive && totalShared > 0.0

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
                                placeholder = { Text("Ej. 2500.00", color = TextMuted) },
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
    onDismiss: () -> Unit,
    onSubmit: (duenoId: Long, nombre: String, icono: String, cuentaOrigenId: Long?, montoApartar: Double) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf("shopping_cart") }
    val defaultDuenoId = initialDuenoId?.takeIf { id -> duenos.any { it.dueno.id == id } }
        ?: duenos.firstOrNull()?.dueno?.id
        ?: 0L
    var selectedDuenoId by remember(defaultDuenoId) { mutableStateOf(defaultDuenoId) }
    val ownerAccountsWithFunds = remember(cuentas, selectedDuenoId) {
        cuentas.filter { (it.desglosePorDueno[selectedDuenoId] ?: 0.0) > 0.0 }
    }
    val enabledOwnerAccountsWithFunds = remember(ownerAccountsWithFunds) {
        ownerAccountsWithFunds.filter { it.cuenta.habilitada }
    }
    var selectedCuentaId by remember(selectedDuenoId, enabledOwnerAccountsWithFunds) {
        mutableStateOf(enabledOwnerAccountsWithFunds.firstOrNull()?.cuenta?.id)
    }
    var montoStr by remember { mutableStateOf("") }
    var showDuenoMenu by remember { mutableStateOf(false) }
    var showCuentaMenu by remember { mutableStateOf(false) }

    val icons = listOf("shopping_cart", "home", "directions_car", "local_hospital", "savings", "sports_esports")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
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
                Text("Nuevo Presupuesto", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Asigna saldo de una cuenta para crear un nuevo presupuesto.",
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
                    "Cada presupuesto pertenece a un dueño de capital. Crea un dueño y una cuenta antes de continuar."
                } else {
                    "Para crear un presupuesto primero debes registrar al menos una cuenta en un dueño."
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

        // Nombre
        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre del Presupuesto *", color = TextSecondary) },
            placeholder = { Text("Ej. Supermercado, Vacaciones, Ahorro...", color = TextMuted) },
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

        Spacer(modifier = Modifier.height(12.dp))

        val selectedAccount = enabledOwnerAccountsWithFunds.find { it.cuenta.id == selectedCuentaId }
        val ownerAvailableInCuenta = selectedAccount?.desglosePorDueno?.get(selectedDuenoId) ?: 0.0
        val accountCurrency = selectedAccount?.cuenta?.moneda ?: "MXN"

        // Cuenta origen con fondos obligatoria
        Text("CUENTA ORIGEN CON FONDOS *", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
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

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .clickable { showCuentaMenu = true }
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (selectedAccount != null) {
                            "${selectedAccount.cuenta.nombre} (Disp: ${FormatCurrency(ownerAvailableInCuenta)} $accountCurrency)"
                        } else {
                            "Seleccionar cuenta con fondos"
                        },
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text("▾", color = TextSecondary)
            }
            DropdownMenu(
                expanded = showCuentaMenu,
                onDismissRequest = { showCuentaMenu = false },
                modifier = Modifier.background(ContainerHigh)
            ) {
                ownerAccountsWithFunds.forEach { item ->
                    val disp = item.desglosePorDueno[selectedDuenoId] ?: 0.0
                    val isEnabled = item.cuenta.habilitada
                    DropdownMenuItem(
                        enabled = isEnabled,
                        text = {
                            Text(
                                if (isEnabled) "${item.cuenta.nombre} (Disp: ${FormatCurrency(disp)} ${item.cuenta.moneda})"
                                else "${item.cuenta.nombre} (Disp: ${FormatCurrency(disp)} ${item.cuenta.moneda}) • Desactivada",
                                color = if (isEnabled) TextPrimary else TextMuted
                            )
                        },
                        onClick = {
                            selectedCuentaId = item.cuenta.id
                            showCuentaMenu = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Iconos
        Text("ÍCONO DEL PRESUPUESTO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icons.forEach { ic ->
                val isSel = selectedIcon == ic
                val iconVector = when (ic) {
                    "shopping_cart" -> Icons.Default.ShoppingCart
                    "home" -> Icons.Default.Home
                    "directions_car" -> Icons.Default.DirectionsCar
                    "local_hospital" -> Icons.Default.LocalHospital
                    "savings" -> Icons.Default.Savings
                    else -> Icons.Default.SportsEsports
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { selectedIcon = ic },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        iconVector,
                        contentDescription = null,
                        tint = if (isSel) OnPrimaryDark else TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val montoVal = montoStr.toDoubleOrNull() ?: 0.0
        val hasValidBudgetFunds = selectedAccount != null && selectedAccount.cuenta.habilitada && montoVal > 0.0 && montoVal <= ownerAvailableInCuenta + 0.009

        // Monto inicial obligatorio a apartar
        OutlinedTextField(
            value = montoStr,
            onValueChange = { input ->
                if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                    montoStr = input
                }
            },
            label = { Text("Monto a Apartar ($accountCurrency) *", color = TextSecondary) },
            placeholder = { Text("Ej. 1500.00", color = TextMuted) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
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
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = when {
                montoStr.isNotBlank() && montoVal <= 0.0 -> "El monto inicial debe ser mayor a $0.00."
                montoVal > ownerAvailableInCuenta + 0.009 -> "Excede el disponible del dueño en esta cuenta (${FormatCurrency(ownerAvailableInCuenta)} $accountCurrency)."
                else -> "Se descontará de General/disponible en ${selectedAccount?.cuenta?.nombre ?: "la cuenta"}."
            },
            color = if ((montoStr.isNotBlank() && montoVal <= 0.0) || montoVal > ownerAvailableInCuenta + 0.009) DebtAlertRed else TextMuted,
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(18.dp))

        Button(
            onClick = {
                val targetDuenoId = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.id ?: duenos.first().dueno.id
                if (nombre.isNotBlank() && hasValidBudgetFunds && selectedCuentaId != null) {
                    onSubmit(targetDuenoId, nombre.trim(), selectedIcon, selectedCuentaId, montoVal)
                }
            },
            enabled = nombre.isNotBlank() && hasValidBudgetFunds,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryLime,
                contentColor = OnPrimaryDark
            )
        ) {
            Text("Crear Presupuesto", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun NewCategoryDialog(
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, tipo: String, icono: String) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("GASTO") }
    var selectedIcon by remember { mutableStateOf("pets") }

    val iconList = listOf(
        Pair("pets", Icons.Default.Pets),
        Pair("coffee", Icons.Default.Coffee),
        Pair("shopping_cart", Icons.Default.ShoppingCart),
        Pair("movie", Icons.Default.Movie),
        Pair("medication", Icons.Default.Medication),
        Pair("school", Icons.Default.School),
        Pair("flight", Icons.Default.Flight),
        Pair("handyman", Icons.Default.Handyman),
        Pair("gift", Icons.Default.CardGiftcard),
        Pair("more", Icons.Default.MoreHoriz)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .padding(20.dp)
            .testTag("new_category_dialog")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Nueva Categoría", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Crea una etiqueta analítica para clasificar tus movimientos.", color = TextSecondary, fontSize = 11.sp)
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tipo
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("GASTO" to "Gasto", "INGRESO" to "Ingreso", "AMBOS" to "Ambos").forEach { (key, label) ->
                val isSel = tipo == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { tipo = key }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre de la Categoría *", color = TextSecondary) },
            placeholder = { Text("Ej. Veterinaria, Gimnasio, Libros...", color = TextMuted) },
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

        Text("ÍCONO TÁCTIL", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            iconList.take(5).forEach { (name, icon) ->
                val isSel = selectedIcon == name
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { selectedIcon = name },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = if (isSel) OnPrimaryDark else TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            iconList.drop(5).forEach { (name, icon) ->
                val isSel = selectedIcon == name
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { selectedIcon = name },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = if (isSel) OnPrimaryDark else TextSecondary, modifier = Modifier.size(20.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                if (nombre.isNotBlank()) {
                    onSubmit(nombre.trim(), tipo, selectedIcon)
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
            Text("Guardar Categoría", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}
