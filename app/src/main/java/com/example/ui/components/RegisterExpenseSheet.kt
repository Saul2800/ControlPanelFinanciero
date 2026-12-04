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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Warning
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
import com.example.data.model.DuenoResumen
import com.example.data.model.PeriodoContableEntity
import com.example.data.model.PresupuestoResumen
import com.example.data.model.belongsToOwner
import com.example.data.model.isHabilitadaPara
import com.example.ui.theme.BaseSurfaceDark
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertContainer
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.OnDebtAlert
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun RegisterExpenseSheet(
    cuentas: List<CuentaResumen>,
    duenos: List<DuenoResumen>,
    presupuestos: List<PresupuestoResumen>,
    categorias: List<CategoriaEntity>,
    mesContable: String = getCurrentSystemMonth(),
    periodos: List<PeriodoContableEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSubmit: (
        cuentaId: Long,
        duenoId: Long,
        destinoId: Long,
        categoriaId: Long,
        monto: Double,
        descripcion: String,
        usarPrestamo: Boolean,
        duenoRespaldoId: Long?,
        destinoRespaldoId: Long?,
        fecha: String
    ) -> Unit,
    onOpenNewCategory: () -> Unit = {},
    onCreateCategory: ((nombre: String, tipo: String, icono: String, onCreated: (Long) -> Unit) -> Unit)? = null,
    onDirtyChange: (Boolean) -> Unit = {}
) {
    var amountValue by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var concepto by rememberSaveable { mutableStateOf("") }
    var nota by rememberSaveable { mutableStateOf("") }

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
    var selectedCuentaId by rememberSaveable(selectedDuenoId) {
        mutableStateOf(enabledOwnerCuentas.firstOrNull()?.cuenta?.id ?: 0L)
    }
    LaunchedEffect(selectedDuenoId, enabledOwnerCuentas) {
        if (enabledOwnerCuentas.isNotEmpty() && enabledOwnerCuentas.none { it.cuenta.id == selectedCuentaId }) {
            selectedCuentaId = enabledOwnerCuentas.first().cuenta.id
        }
    }
    val duenoPresupuestos = presupuestos.filter { it.destino.duenoId == selectedDuenoId }
    var selectedDestinoId by rememberSaveable(selectedDuenoId) {
        mutableStateOf(duenoPresupuestos.firstOrNull()?.destino?.id ?: 0L)
    }
    LaunchedEffect(selectedDuenoId, duenoPresupuestos) {
        if (duenoPresupuestos.isNotEmpty() && duenoPresupuestos.none { it.destino.id == selectedDestinoId }) {
            selectedDestinoId = duenoPresupuestos.first().destino.id
        }
    }
    val expenseCats = categorias.filter { it.tipo == "GASTO" || it.tipo == "AMBOS" }.ifEmpty { categorias }
    var selectedCategoriaId by rememberSaveable { mutableStateOf(expenseCats.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(expenseCats) {
        if (selectedCategoriaId == 0L && expenseCats.isNotEmpty()) {
            selectedCategoriaId = expenseCats.first().id
        }
    }

    var selectedDate by rememberSaveable(mesContable) {
        mutableStateOf(defaultOpenDateForMes(mesContable, periodos))
    }
    var showInlineNewCategory by rememberSaveable { mutableStateOf(false) }

    var showCuentaMenu by remember { mutableStateOf(false) }
    var showDuenoMenu by remember { mutableStateOf(false) }
    var showDestinoMenu by remember { mutableStateOf(false) }

    val amount = amountValue.text.toDoubleOrNull() ?: 0.0
    val canRegister = enabledCuentas.isNotEmpty() && duenos.isNotEmpty() && presupuestos.isNotEmpty()

    LaunchedEffect(amount, concepto, nota, canRegister) {
        onDirtyChange(canRegister && (amount > 0.0 || concepto.isNotBlank() || nota.isNotBlank()))
    }

    val selectedCuentaRes = enabledOwnerCuentas.find { it.cuenta.id == selectedCuentaId } ?: enabledOwnerCuentas.firstOrNull()
    val selectedDestinoRes = duenoPresupuestos.find { it.destino.id == selectedDestinoId } ?: duenoPresupuestos.firstOrNull()
    val currency = selectedCuentaRes?.cuenta?.moneda ?: "MXN"
    val cuentaBalance = when {
        selectedCuentaRes == null -> 0.0
        selectedCuentaRes.desglosePorDueno.containsKey(selectedDuenoId) ->
            selectedCuentaRes.desglosePorDueno[selectedDuenoId] ?: 0.0
        selectedCuentaRes.desglosePorDueno.isEmpty() -> selectedCuentaRes.saldoFisico
        else -> 0.0
    }
    val remaining = cuentaBalance - amount
    val isInsufficient = selectedCuentaRes != null && remaining < 0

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
            .testTag("register_expense_sheet")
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    dismissKeyboard()
                    onDismiss()
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("Registrar Gasto", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!canRegister) {
            val allDisabled = cuentas.isNotEmpty() && enabledCuentas.isEmpty()
            EmptyStateCard(
                icon = Icons.Default.TrendingDown,
                title = if (allDisabled) "No hay cuentas activas" else "Configura tus catálogos primero",
                subtitle = if (allDisabled) {
                    "Todas tus cuentas están desactivadas. Activa al menos una en Dueños para registrar un gasto."
                } else {
                    "Para registrar un gasto necesitas al menos 1 Dueño, 1 Cuenta activa y 1 Apartado."
                },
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
            // ZONA 1: Monto Hero Tabular con teclado nativo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "MONTO A REGISTRAR",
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
                            Text("$currency ($)", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    HeroAmountField(
                        value = amountValue,
                        onValueChange = { amountValue = it },
                        currency = currency,
                        prefix = "$",
                        accentColor = PrimaryLime,
                        fontSizeSp = 36,
                        autoFocus = canRegister,
                        testTag = "expense_amount_input"
                    )

                Spacer(modifier = Modifier.height(8.dp))

                if (!isInsufficient) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(ContainerHigh)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Saldo en cuenta: ${FormatCurrency(remaining, currency)} $currency",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(DebtAlertContainer)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Faltante: ${FormatCurrency(kotlin.math.abs(remaining))} (Préstamo cruzado)",
                                color = OnDebtAlert,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Concepto
        OutlinedTextField(
            value = concepto,
            onValueChange = { concepto = it },
            label = { Text("Concepto", color = TextSecondary, fontSize = 11.sp) },
            placeholder = { Text("Ej. Supermercado, Café, Gasolina...", color = TextMuted) },
            leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = PrimaryLime) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_concept_input"),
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

        // ZONA 2: Coordenadas de Sistema (Dueño -> Cuenta -> Presupuesto)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Dueño
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .clickable {
                        dismissKeyboard()
                        showDuenoMenu = true
                    }
                    .padding(8.dp)
                    .testTag("expense_owner_selector")
            ) {
                Column {
                    Box(
                        modifier = Modifier.size(22.dp).clip(CircleShape).background(ContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(13.dp))
                    }
                    Text("DUEÑO", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    val dName = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.nombre ?: "Elegir"
                    Text(dName, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                DropdownMenu(
                    expanded = showDuenoMenu,
                    onDismissRequest = { showDuenoMenu = false },
                    modifier = Modifier.background(ContainerHigh)
                ) {
                    duenos.forEach { d ->
                        DropdownMenuItem(
                            text = { Text(d.dueno.nombre, color = TextPrimary) },
                            onClick = {
                                selectedDuenoId = d.dueno.id
                                showDuenoMenu = false
                            }
                        )
                    }
                }
            }

            // Cuenta (solo cuentas del dueño seleccionado)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .clickable(enabled = ownerCuentas.isNotEmpty()) {
                        dismissKeyboard()
                        showCuentaMenu = true
                    }
                    .padding(8.dp)
                    .testTag("expense_account_selector")
            ) {
                Column {
                    Box(
                        modifier = Modifier.size(22.dp).clip(CircleShape).background(ContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(13.dp))
                    }
                    Text("CUENTA", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = when {
                            selectedCuentaRes != null -> selectedCuentaRes.cuenta.nombre
                            ownerCuentas.isNotEmpty() -> "Desactivada"
                            else -> "Sin cuentas"
                        },
                        color = if (selectedCuentaRes != null) TextPrimary else DebtAlertRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DropdownMenu(
                    expanded = showCuentaMenu,
                    onDismissRequest = { showCuentaMenu = false },
                    modifier = Modifier.background(ContainerHigh)
                ) {
                    ownerCuentas.forEach { c ->
                        val isEnabled = c.isHabilitadaPara(selectedDuenoId)
                        DropdownMenuItem(
                            enabled = isEnabled,
                            text = {
                                Text(
                                    if (isEnabled) "${c.cuenta.nombre} (${c.cuenta.moneda})" else "${c.cuenta.nombre} (${c.cuenta.moneda}) • Desactivada",
                                    color = if (isEnabled) TextPrimary else TextMuted
                                )
                            },
                            onClick = {
                                selectedCuentaId = c.cuenta.id
                                showCuentaMenu = false
                            }
                        )
                    }
                }
            }

            // Presupuesto (solo presupuestos del dueño seleccionado)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .clickable(enabled = duenoPresupuestos.isNotEmpty()) {
                        dismissKeyboard()
                        showDestinoMenu = true
                    }
                    .padding(8.dp)
                    .testTag("expense_budget_selector")
            ) {
                Column {
                    Box(
                        modifier = Modifier.size(22.dp).clip(CircleShape).background(ContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(13.dp))
                    }
                    Text("APARTADO", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    val pName = selectedDestinoRes?.destino?.nombre ?: "Sin apart."
                    Text(
                        pName,
                        color = if (selectedDestinoRes != null) TextPrimary else DebtAlertRed,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                DropdownMenu(
                    expanded = showDestinoMenu,
                    onDismissRequest = { showDestinoMenu = false },
                    modifier = Modifier.background(ContainerHigh)
                ) {
                    duenoPresupuestos.forEach { p ->
                        DropdownMenuItem(
                            text = { Text("${p.destino.nombre} (${p.duenoNombre})", color = TextPrimary) },
                            onClick = {
                                selectedDestinoId = p.destino.id
                                showDestinoMenu = false
                            }
                        )
                    }
                }
            }
        }

        if (selectedCuentaRes == null || selectedDestinoRes == null) {
            Spacer(modifier = Modifier.height(6.dp))
            val ownerName = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.nombre ?: "Este dueño"
            Text(
                text = "$ownerName necesita al menos 1 cuenta activa y 1 apartado asignado para registrar un gasto.",
                color = DebtAlertRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Categorías & Fecha
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("CATEGORÍA", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
            AuraDatePickerChip(
                selectedDate = selectedDate,
                onDateSelected = { selectedDate = it },
                periodos = periodos,
                testTag = "expense_date_selector"
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("expense_categories_row")
        ) {
            item {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(CardCerulean)
                        .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                        .clickable {
                            dismissKeyboard()
                            if (onCreateCategory != null) {
                                showInlineNewCategory = true
                            } else {
                                onOpenNewCategory()
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("expense_new_category_btn")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Nueva", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            items(expenseCats, key = { it.id }) { cat ->
                val isSelected = cat.id == selectedCategoriaId
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) PrimaryLime else CardCerulean)
                        .border(
                            1.dp,
                            if (isSelected) PrimaryLime else Color.White.copy(alpha = 0.15f),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable {
                            dismissKeyboard()
                            selectedCategoriaId = cat.id
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("expense_category_chip_${cat.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = getAuraIcon(cat.icono),
                            contentDescription = null,
                            tint = if (isSelected) OnPrimaryDark else SecondarySky,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = cat.nombre,
                            color = if (isSelected) OnPrimaryDark else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = nota,
            onValueChange = { nota = it },
            placeholder = { Text("Nota o descripción opcional...", color = TextMuted) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardCerulean,
                unfocusedContainerColor = CardCerulean,
                focusedBorderColor = Color.White.copy(alpha = 0.2f),
                unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            )
        )

        Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                dismissKeyboard()
                val targetCuentaId = selectedCuentaRes?.cuenta?.id ?: return@Button
                val targetDestId = selectedDestinoRes?.destino?.id ?: return@Button
                val respaldo = duenos.find { it.dueno.id != selectedDuenoId }
                val respaldoDest = presupuestos.find { it.destino.duenoId == respaldo?.dueno?.id }
                onSubmit(
                    targetCuentaId,
                    selectedDuenoId,
                    targetDestId,
                    selectedCategoriaId,
                    amount,
                    concepto.ifBlank { "Gasto registrado" } + if (nota.isNotBlank()) " - $nota" else "",
                    isInsufficient && respaldo != null && respaldoDest != null,
                    respaldo?.dueno?.id,
                    respaldoDest?.destino?.id,
                    selectedDate
                )
            },
            enabled = amount > 0.0 && selectedCuentaRes != null && selectedCuentaRes.isHabilitadaPara(selectedDuenoId) && selectedDestinoRes != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("submit_expense_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryLime,
                contentColor = OnPrimaryDark
            )
        ) {
            Text("Guardar Gasto (${FormatCurrency(amount, currency)})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }

    InlineNewCategoryOverlay(
        visible = showInlineNewCategory && onCreateCategory != null,
        initialTipo = "GASTO",
        onDismiss = { showInlineNewCategory = false },
        onCreateCategory = { nombreCat, tipoCat, iconoCat ->
            onCreateCategory?.invoke(nombreCat, tipoCat, iconoCat) { newId ->
                selectedCategoriaId = newId
                showInlineNewCategory = false
            }
        }
    )
}
