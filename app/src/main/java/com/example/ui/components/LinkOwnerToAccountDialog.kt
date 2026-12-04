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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonAdd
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
import com.example.data.model.CategoriaEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.DuenoResumen
import com.example.data.model.PresupuestoResumen
import com.example.data.model.Saldo4D
import com.example.data.model.isHabilitadaPara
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
fun LinkOwnerToAccountDialog(
    cuenta: CuentaResumen,
    duenos: List<DuenoResumen>,
    existingOwnerIds: Set<Long>,
    allAccounts: List<CuentaResumen>,
    allBudgets: List<PresupuestoResumen>,
    saldos4D: List<Saldo4D>,
    categorias: List<CategoriaEntity>,
    onDismiss: () -> Unit,
    onCreateNewOwner: () -> Unit,
    onSubmit: (
        duenoId: Long,
        monto: Double,
        cuentaOrigenId: Long?,
        destinoOrigenId: Long?,
        categoriaId: Long?,
        descripcion: String
    ) -> Unit
) {
    val sortedOwners = remember(duenos, existingOwnerIds) {
        duenos.sortedBy { it.dueno.id in existingOwnerIds }
    }
    val initialOwnerId = sortedOwners.firstOrNull()?.dueno?.id ?: 0L
    var selectedOwnerId by remember(initialOwnerId) { mutableStateOf(initialOwnerId) }
    var showOwnerMenu by remember { mutableStateOf(false) }

    val sourceAccountsForOwner = remember(selectedOwnerId, allAccounts, cuenta.cuenta.id) {
        allAccounts.filter { acc ->
            acc.cuenta.id != cuenta.cuenta.id &&
                (acc.desglosePorDueno[selectedOwnerId] ?: 0.0) > 0.01
        }
    }
    val enabledSourceAccountsForOwner = remember(sourceAccountsForOwner, selectedOwnerId) {
        sourceAccountsForOwner.filter { it.isHabilitadaPara(selectedOwnerId) }
    }

    // 0 = Aporte / Ingreso directo, 1 = Traspaso desde otra cuenta
    var mode by remember(selectedOwnerId) {
        mutableIntStateOf(if (enabledSourceAccountsForOwner.isNotEmpty()) 1 else 0)
    }
    var selectedSourceCuentaId by remember(selectedOwnerId, enabledSourceAccountsForOwner) {
        mutableStateOf(enabledSourceAccountsForOwner.firstOrNull()?.cuenta?.id)
    }
    var showSourceCuentaMenu by remember { mutableStateOf(false) }

    val ownerBudgetsInSource = remember(selectedOwnerId, selectedSourceCuentaId, saldos4D, allBudgets) {
        val srcId = selectedSourceCuentaId ?: return@remember emptyList()
        val totalsByDest = saldos4D
            .filter { it.cuentaId == srcId && it.duenoId == selectedOwnerId && it.saldo > 0.01 }
            .groupBy { it.destinoId }
            .mapValues { (_, rows) -> rows.sumOf { it.saldo } }
        totalsByDest.entries.mapNotNull { (destId, saldo) ->
            val nombre = allBudgets.find { it.destino.id == destId }?.destino?.nombre ?: "General"
            Triple(destId, nombre, saldo)
        }
    }
    var selectedSourceDestinoId by remember(selectedSourceCuentaId, selectedOwnerId) {
        mutableStateOf<Long?>(null) // null = automático entre sus presupuestos en esa cuenta
    }
    var showSourceDestinoMenu by remember { mutableStateOf(false) }

    val incomeCategories = remember(categorias) {
        categorias.filter { it.tipo == "INGRESO" && it.activa }
    }
    var selectedCatId by remember(incomeCategories) {
        mutableStateOf(incomeCategories.firstOrNull()?.id)
    }
    var showCatMenu by remember { mutableStateOf(false) }

    var montoStr by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }

    LaunchedEffect(enabledSourceAccountsForOwner.size) {
        if (enabledSourceAccountsForOwner.isEmpty() && mode == 1) {
            mode = 0
        }
        if (selectedSourceCuentaId != null && enabledSourceAccountsForOwner.none { it.cuenta.id == selectedSourceCuentaId }) {
            selectedSourceCuentaId = enabledSourceAccountsForOwner.firstOrNull()?.cuenta?.id
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardCerulean,
        modifier = Modifier.testTag("link_owner_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.GroupAdd, contentDescription = null, tint = PrimaryLime)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        "Vincular dueño",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        cuenta.cuenta.nombre,
                        color = SecondarySky,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (duenos.size < 2) {
                    Text(
                        "Actualmente solo existe 1 dueño registrado en AuraFinance. Para convertir '${cuenta.cuenta.nombre}' en una cuenta compartida, crea primero un segundo dueño.",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Button(
                        onClick = onCreateNewOwner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("link_owner_create_owner_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryLime,
                            contentColor = OnPrimaryDark
                        )
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Crear Nuevo Dueño", fontWeight = FontWeight.Bold)
                    }
                    return@Column
                }

                Text(
                    "Registra un aporte o traspaso de fondos a nombre del dueño para que aparezca su participación en esta cuenta.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )

                // Selector de dueño
                Text("DUEÑO A VINCULAR", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .clickable { showOwnerMenu = true }
                        .padding(12.dp)
                ) {
                    val selDueno = duenos.find { it.dueno.id == selectedOwnerId }
                    val isAlreadyIn = selectedOwnerId in existingOwnerIds
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                selDueno?.dueno?.nombre ?: "Seleccionar",
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            if (!isAlreadyIn) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(PrimaryLime.copy(alpha = 0.2f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text("Nuevo", color = PrimaryLime, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("▾", color = TextSecondary)
                    }

                    DropdownMenu(
                        expanded = showOwnerMenu,
                        onDismissRequest = { showOwnerMenu = false },
                        modifier = Modifier.background(ContainerHigh)
                    ) {
                        sortedOwners.forEach { d ->
                            val already = d.dueno.id in existingOwnerIds
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (already) "${d.dueno.nombre} (ya participa)" else "${d.dueno.nombre} • Nuevo en cuenta",
                                        color = TextPrimary,
                                        fontSize = 13.sp
                                    )
                                },
                                onClick = {
                                    selectedOwnerId = d.dueno.id
                                    showOwnerMenu = false
                                }
                            )
                        }
                    }
                }

                // Selector de método: Aporte vs Traspaso
                Text("ORIGEN DE LOS FONDOS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hasSourceAccounts = enabledSourceAccountsForOwner.isNotEmpty()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (mode == 0) PrimaryLime else ContainerHigh)
                            .clickable { mode = 0 }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Aporte nuevo",
                            color = if (mode == 0) OnPrimaryDark else TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    mode == 1 -> SecondarySky
                                    !hasSourceAccounts -> ContainerHigh.copy(alpha = 0.45f)
                                    else -> ContainerHigh
                                }
                            )
                            .clickable(enabled = hasSourceAccounts) { mode = 1 }
                            .padding(vertical = 10.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (hasSourceAccounts) "Desde otra cuenta" else "Sin otras cuentas",
                            color = when {
                                mode == 1 -> OnPrimaryDark
                                !hasSourceAccounts -> TextMuted
                                else -> TextPrimary
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val selectedSourceAccount = enabledSourceAccountsForOwner.find { it.cuenta.id == selectedSourceCuentaId }
                val sourceCurrency = selectedSourceAccount?.cuenta?.moneda ?: cuenta.cuenta.moneda
                val maxDisponible = if (mode == 1 && selectedSourceAccount != null) {
                    if (selectedSourceDestinoId == null) {
                        selectedSourceAccount.desglosePorDueno[selectedOwnerId] ?: 0.0
                    } else {
                        ownerBudgetsInSource.find { it.first == selectedSourceDestinoId }?.third ?: 0.0
                    }
                } else {
                    Double.MAX_VALUE
                }

                if (mode == 1 && selectedSourceAccount != null) {
                    Text("CUENTA ORIGEN", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .clickable { showSourceCuentaMenu = true }
                            .padding(12.dp)
                    ) {
                        val ownerBal = selectedSourceAccount.desglosePorDueno[selectedOwnerId] ?: 0.0
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${selectedSourceAccount.cuenta.nombre} (${FormatCurrency(ownerBal)} ${selectedSourceAccount.cuenta.moneda})",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text("▾", color = TextSecondary)
                        }
                        DropdownMenu(
                            expanded = showSourceCuentaMenu,
                            onDismissRequest = { showSourceCuentaMenu = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            sourceAccountsForOwner.forEach { acc ->
                                val bal = acc.desglosePorDueno[selectedOwnerId] ?: 0.0
                                val isEnabled = acc.isHabilitadaPara(selectedOwnerId)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isEnabled) {
                                                "${acc.cuenta.nombre} (${FormatCurrency(bal)} ${acc.cuenta.moneda})"
                                            } else {
                                                "${acc.cuenta.nombre} • Desactivada"
                                            },
                                            color = if (isEnabled) TextPrimary else TextMuted,
                                            fontSize = 12.sp
                                        )
                                    },
                                    enabled = isEnabled,
                                    onClick = {
                                        selectedSourceCuentaId = acc.cuenta.id
                                        selectedSourceDestinoId = null
                                        showSourceCuentaMenu = false
                                    }
                                )
                            }
                        }
                    }

                    if (ownerBudgetsInSource.size > 1) {
                        Text("APARTADO ORIGEN", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ContainerHigh)
                                .clickable { showSourceDestinoMenu = true }
                                .padding(12.dp)
                        ) {
                            val label = if (selectedSourceDestinoId == null) {
                                "Automático (General primero)"
                            } else {
                                val b = ownerBudgetsInSource.find { it.first == selectedSourceDestinoId }
                                "${b?.second ?: "Apartado"} (${FormatCurrency(b?.third ?: 0.0)})"
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, color = TextPrimary, fontSize = 12.sp)
                                Text("▾", color = TextSecondary)
                            }
                            DropdownMenu(
                                expanded = showSourceDestinoMenu,
                                onDismissRequest = { showSourceDestinoMenu = false },
                                modifier = Modifier.background(ContainerHigh)
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Automático (General primero)", color = TextPrimary, fontSize = 12.sp) },
                                    onClick = {
                                        selectedSourceDestinoId = null
                                        showSourceDestinoMenu = false
                                    }
                                )
                                ownerBudgetsInSource.forEach { (dId, dName, dBal) ->
                                    DropdownMenuItem(
                                        text = { Text("$dName (${FormatCurrency(dBal)})", color = TextPrimary, fontSize = 12.sp) },
                                        onClick = {
                                            selectedSourceDestinoId = dId
                                            showSourceDestinoMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else if (mode == 0 && incomeCategories.isNotEmpty()) {
                    Text("CATEGORÍA", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .clickable { showCatMenu = true }
                            .padding(12.dp)
                    ) {
                        val cat = incomeCategories.find { it.id == selectedCatId } ?: incomeCategories.first()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat.nombre, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("▾", color = TextSecondary)
                        }
                        DropdownMenu(
                            expanded = showCatMenu,
                            onDismissRequest = { showCatMenu = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            incomeCategories.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c.nombre, color = TextPrimary, fontSize = 12.sp) },
                                    onClick = {
                                        selectedCatId = c.id
                                        showCatMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                val montoVal = montoStr.toDoubleOrNull() ?: 0.0
                val exceedsAvailable = mode == 1 && montoVal > maxDisponible + 0.009
                val inputCurrency = if (mode == 1) sourceCurrency else cuenta.cuenta.moneda

                OutlinedTextField(
                    value = montoStr,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            montoStr = input
                        }
                    },
                    label = { Text("Monto ($inputCurrency) *", color = TextSecondary) },
                    placeholder = { Text("Ej. 1500.00", color = TextMuted) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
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

                if (exceedsAvailable) {
                    Text(
                        "Supera el disponible en la cuenta origen (${FormatCurrency(maxDisponible)} $sourceCurrency).",
                        color = DebtAlertRed,
                        fontSize = 11.sp
                    )
                } else if (mode == 1 && sourceCurrency != cuenta.cuenta.moneda) {
                    Text(
                        "Se convertirá automáticamente de $sourceCurrency a ${cuenta.cuenta.moneda} con el tipo de cambio configurado.",
                        color = SecondarySky,
                        fontSize = 11.sp
                    )
                }

                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { descripcion = it },
                    label = { Text("Nota (opcional)", color = TextSecondary) },
                    placeholder = { Text("Ej. Aporte inicial a cuenta compartida", color = TextMuted) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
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
        },
        confirmButton = {
            if (duenos.size >= 2) {
                val montoVal = montoStr.toDoubleOrNull() ?: 0.0
                val maxDisp = if (mode == 1 && selectedSourceCuentaId != null) {
                    val srcAcc = sourceAccountsForOwner.find { it.cuenta.id == selectedSourceCuentaId }
                    if (selectedSourceDestinoId == null) {
                        srcAcc?.desglosePorDueno?.get(selectedOwnerId) ?: 0.0
                    } else {
                        ownerBudgetsInSource.find { it.first == selectedSourceDestinoId }?.third ?: 0.0
                    }
                } else {
                    Double.MAX_VALUE
                }
                val valid = selectedOwnerId != 0L &&
                    montoVal > 0.0 &&
                    (mode == 0 || (selectedSourceCuentaId != null && montoVal <= maxDisp + 0.009))

                Button(
                    onClick = {
                        if (valid) {
                            onSubmit(
                                selectedOwnerId,
                                montoVal,
                                if (mode == 1) selectedSourceCuentaId else null,
                                if (mode == 1) selectedSourceDestinoId else null,
                                if (mode == 0) selectedCatId else null,
                                descripcion
                            )
                        }
                    },
                    enabled = valid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryLime,
                        contentColor = OnPrimaryDark
                    ),
                    modifier = Modifier.testTag("confirm_link_owner_btn")
                ) {
                    Text("Vincular", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
