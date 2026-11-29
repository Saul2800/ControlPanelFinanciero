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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CuentaResumen
import com.example.data.model.DuenoEntity
import com.example.data.model.DuenoResumen
import com.example.data.model.PresupuestoResumen
import com.example.ui.theme.BaseSurfaceDark
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun EditOwnerDialog(
    dueno: DuenoEntity,
    hasOtherRegularOwners: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, esFondoAhorro: Boolean, colorHex: String) -> Unit
) {
    var nombre by remember(dueno.id) { mutableStateOf(dueno.nombre) }
    var esFondoAhorro by remember(dueno.id) { mutableStateOf(dueno.esFondoAhorro) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .padding(20.dp)
            .testTag("edit_owner_dialog")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Editar Dueño", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Si cambias el nombre, quedará registrado en el historial de movimientos.",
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

        val canToggleVault = hasOtherRegularOwners || dueno.esFondoAhorro
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardCerulean.copy(alpha = if (canToggleVault) 0.5f else 0.25f))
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
                            if (canToggleVault) "Receptor automático de remanentes en cierres"
                            else "Debe existir al menos otro dueño regular",
                            color = TextMuted,
                            fontSize = 10.sp
                        )
                    }
                }
                Switch(
                    checked = esFondoAhorro,
                    enabled = canToggleVault,
                    onCheckedChange = { if (canToggleVault) esFondoAhorro = it },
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
                    onSubmit(nombre.trim(), esFondoAhorro, dueno.colorHex)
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
            Text("Guardar Cambios", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun EditAccountDialog(
    cuenta: CuentaResumen,
    duenos: List<DuenoResumen>,
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, tipo: String, moneda: String, duenoPrincipalId: Long) -> Unit
) {
    var nombre by remember(cuenta.cuenta.id) { mutableStateOf(cuenta.cuenta.nombre) }
    var tipo by remember(cuenta.cuenta.id) { mutableStateOf(cuenta.cuenta.tipo) }
    var moneda by remember(cuenta.cuenta.id) { mutableStateOf(cuenta.cuenta.moneda) }
    var selectedDuenoId by remember(cuenta.cuenta.id) {
        mutableStateOf(cuenta.cuenta.duenoPrincipalId ?: duenos.firstOrNull()?.dueno?.id ?: 0L)
    }
    var showDuenoMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("edit_account_dialog")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Editar Cuenta", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Saldo actual: ${FormatCurrency(cuenta.saldoFisico)} ${cuenta.cuenta.moneda} (usa Cuadrar para ajustar monto).",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (duenos.isNotEmpty()) {
            Text("DUEÑO PRINCIPAL", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre de la Cuenta *", color = TextSecondary) },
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

        Text("TIPO DE CUENTA", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("BANCO", "EFECTIVO", "AHORRO", "CREDITO").forEach { t ->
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

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                val targetDueno = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.id
                    ?: duenos.firstOrNull()?.dueno?.id ?: 0L
                if (nombre.isNotBlank() && targetDueno > 0L) {
                    onSubmit(nombre.trim(), tipo, moneda, targetDueno)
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
            Text("Guardar Cambios", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun EditBudgetDialog(
    presupuesto: PresupuestoResumen,
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, icono: String) -> Unit
) {
    var nombre by remember(presupuesto.destino.id) { mutableStateOf(presupuesto.destino.nombre) }
    var selectedIcon by remember(presupuesto.destino.id) { mutableStateOf(presupuesto.destino.icono) }
    val icons = listOf("shopping_cart", "home", "directions_car", "local_hospital", "savings", "sports_esports", "folder_open")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .testTag("edit_budget_dialog")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Editar Presupuesto", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Dueño: ${presupuesto.duenoNombre} • Disponible: ${FormatCurrency(presupuesto.saldoDisponible)}",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre del Presupuesto *", color = TextSecondary) },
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
                    "folder_open" -> Icons.Default.FolderOpen
                    else -> Icons.Default.SportsEsports
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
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

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                if (nombre.isNotBlank()) {
                    onSubmit(nombre.trim(), selectedIcon)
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
            Text("Guardar Cambios", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}
