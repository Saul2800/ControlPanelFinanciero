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
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.runtime.saveable.listSaver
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
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.round

data class PresupuestoAsignacion(
    val destinoId: Long,
    val nombre: String,
    val porcentaje: Int,
    val monto: Double
)

@Composable
fun RegisterIncomeSheet(
    cuentas: List<CuentaResumen>,
    duenos: List<DuenoResumen>,
    presupuestos: List<PresupuestoResumen>,
    categorias: List<CategoriaEntity>,
    mesContable: String = getCurrentSystemMonth(),
    periodos: List<PeriodoContableEntity> = emptyList(),
    onDismiss: () -> Unit,
    onOpenNewBudget: () -> Unit,
    onSubmit: (
        cuentaId: Long,
        duenoId: Long,
        categoriaId: Long,
        descripcion: String,
        asignaciones: List<Pair<Long, Double>>,
        fecha: String
    ) -> Unit,
    onCreateCategory: ((nombre: String, tipo: String, icono: String, onCreated: (Long) -> Unit) -> Unit)? = null,
    onDirtyChange: (Boolean) -> Unit = {}
) {
    var amountValue by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue("")) }
    var concepto by rememberSaveable { mutableStateOf("") }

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
    val incomeCats = categorias.filter { it.tipo == "INGRESO" || it.tipo == "AMBOS" }.ifEmpty { categorias }
    var selectedCategoriaId by rememberSaveable {
        mutableStateOf(incomeCats.firstOrNull()?.id ?: 0L)
    }
    LaunchedEffect(incomeCats) {
        if (selectedCategoriaId == 0L && incomeCats.isNotEmpty()) {
            selectedCategoriaId = incomeCats.first().id
        }
    }

    var selectedDate by rememberSaveable(mesContable) {
        mutableStateOf(defaultOpenDateForMes(mesContable, periodos))
    }
    var showInlineNewCategory by rememberSaveable { mutableStateOf(false) }

    var showCuentaMenu by remember { mutableStateOf(false) }
    var showDuenoMenu by remember { mutableStateOf(false) }

    val amount = amountValue.text.toDoubleOrNull() ?: 0.0
    val ownerBudgets = presupuestos.filter { it.destino.duenoId == selectedDuenoId }

    val splitPctSaver = remember {
        listSaver<Map<Long, Int>, Long>(
            save = { map -> map.flatMap { listOf(it.key, it.value.toLong()) } },
            restore = { flat -> flat.chunked(2).associate { it[0] to it[1].toInt() } }
        )
    }
    // Percentage map keyed by destinoId for the selected owner
    var activeSplitPcts by rememberSaveable(selectedDuenoId, stateSaver = splitPctSaver) {
        val initial = when {
            ownerBudgets.size >= 2 -> mapOf(
                ownerBudgets[0].destino.id to 60,
                ownerBudgets[1].destino.id to 40
            )
            ownerBudgets.size == 1 -> mapOf(ownerBudgets[0].destino.id to 100)
            else -> emptyMap()
        }
        mutableStateOf(initial)
    }
    LaunchedEffect(selectedDuenoId, ownerBudgets) {
        if (ownerBudgets.isNotEmpty() && activeSplitPcts.keys.none { id -> ownerBudgets.any { it.destino.id == id } }) {
            activeSplitPcts = when {
                ownerBudgets.size >= 2 -> mapOf(
                    ownerBudgets[0].destino.id to 60,
                    ownerBudgets[1].destino.id to 40
                )
                ownerBudgets.size == 1 -> mapOf(ownerBudgets[0].destino.id to 100)
                else -> emptyMap()
            }
        }
    }

    val asignaciones = remember(activeSplitPcts, amount, ownerBudgets) {
        val entries = activeSplitPcts.entries.toList()
        var runningSum = 0.0
        entries.mapIndexedNotNull { idx, (destId, pct) ->
            val pObj = ownerBudgets.find { it.destino.id == destId } ?: return@mapIndexedNotNull null
            val m = if (idx == entries.lastIndex) {
                round((amount - runningSum) * 100.0) / 100.0
            } else {
                val part = round(amount * (pct / 100.0) * 100.0) / 100.0
                runningSum += part
                part
            }
            PresupuestoAsignacion(destId, pObj.destino.nombre, pct, m)
        }
    }

    val selectedCuenta = enabledOwnerCuentas.find { it.cuenta.id == selectedCuentaId } ?: enabledOwnerCuentas.firstOrNull()
    val currency = selectedCuenta?.cuenta?.moneda ?: "MXN"
    val currentBalance = selectedCuenta?.saldoFisico ?: 0.0
    val totalAfter = currentBalance + amount

    val canRegister = enabledCuentas.isNotEmpty() && duenos.isNotEmpty()
    LaunchedEffect(amount, concepto, canRegister) {
        onDirtyChange(canRegister && (amount > 0.0 || concepto.isNotBlank()))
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
            .testTag("register_income_sheet")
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
                Text("Registrar Ingreso", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!canRegister) {
            val allDisabled = cuentas.isNotEmpty() && enabledCuentas.isEmpty()
            EmptyStateCard(
                icon = Icons.Default.CallSplit,
                title = if (allDisabled) "No hay cuentas activas" else "Configura tus catálogos primero",
                subtitle = if (allDisabled) {
                    "Todas tus cuentas están desactivadas. Activa al menos una en Dueños para registrar ingresos."
                } else {
                    "Para registrar ingresos necesitas al menos 1 Dueño y 1 Cuenta activa."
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
            // Hero Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("INGRESO A DISTRIBUIR", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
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
                        prefix = "+ $",
                        accentColor = PrimaryLime,
                        fontSizeSp = 36,
                        autoFocus = canRegister,
                        testTag = "income_amount_input"
                    )

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Dinero en ${selectedCuenta?.cuenta?.nombre ?: "Cuenta"}: ${FormatCurrency(currentBalance)} $currency",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Quedará en total: ", color = TextSecondary, fontSize = 11.sp)
                            Text("${FormatCurrency(totalAfter)} $currency", color = PrimaryLime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
            placeholder = { Text("Ej. Nómina, Venta, Reembolso...", color = TextMuted) },
            leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = PrimaryLime) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("income_concept_input"),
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

        // Selectores Dueño -> Cuenta
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                    .padding(10.dp)
                    .testTag("income_owner_selector")
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("DUEÑO", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(14.dp))
                    }
                    val dName = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.nombre ?: "Elegir"
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(PrimaryLime)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(dName, color = OnPrimaryDark, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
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
                    .padding(10.dp)
                    .testTag("income_account_selector")
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("CUENTA", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(14.dp))
                    }
                    Text(
                        text = when {
                            selectedCuenta != null -> selectedCuenta.cuenta.nombre
                            ownerCuentas.isNotEmpty() -> "Desactivada"
                            else -> "Sin cuentas"
                        },
                        color = if (selectedCuenta != null) TextPrimary else DebtAlertRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (selectedCuenta != null) "${selectedCuenta.cuenta.tipo} • $currency" else "Requiere cuenta",
                        color = TextMuted,
                        fontSize = 10.sp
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
        }

        if (selectedCuenta == null) {
            Spacer(modifier = Modifier.height(6.dp))
            val ownerName = duenos.find { it.dueno.id == selectedDuenoId }?.dueno?.nombre ?: "Este dueño"
            Text(
                text = "$ownerName no tiene cuentas activas para depositar el ingreso.",
                color = DebtAlertRed,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // ZONA 3: Presupuestos (Distribución interactiva)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Apartados (toca para ajustar %)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .clickable {
                                dismissKeyboard()
                                val nextUnused = ownerBudgets.firstOrNull { it.destino.id !in activeSplitPcts.keys }
                                if (nextUnused != null && activeSplitPcts.isNotEmpty()) {
                                    // Rebalance evenly including the extra envelope
                                    val newKeys = activeSplitPcts.keys.toList() + nextUnused.destino.id
                                    val basePct = 100 / newKeys.size
                                    val remainder = 100 - (basePct * newKeys.size)
                                    activeSplitPcts = newKeys.mapIndexed { i, id ->
                                        id to (basePct + if (i == 0) remainder else 0)
                                    }.toMap()
                                } else {
                                    onOpenNewBudget()
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("+ Agregar", color = PrimaryLime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (ownerBudgets.isEmpty()) {
                    Text(
                        "Este dueño aún no tiene apartados. Toca '+ Agregar' para crear un apartado antes de distribuir el ingreso.",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                } else {
                    // Progress Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(ContainerHigh)
                    ) {
                        asignaciones.forEachIndexed { idx, asig ->
                            if (asig.porcentaje > 0) {
                                Box(
                                    modifier = Modifier
                                        .weight(asig.porcentaje.toFloat())
                                        .height(6.dp)
                                        .background(if (idx % 2 == 0) PrimaryLime else SecondarySky)
                                )
                            }
                        }
                    }

                    asignaciones.forEachIndexed { idx, asig ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ContainerHigh)
                                .clickable {
                                    dismissKeyboard()
                                    // Adjust split by +10% if 2+ items
                                    if (activeSplitPcts.size >= 2) {
                                        val keys = activeSplitPcts.keys.toList()
                                        val otherKey = keys[(idx + 1) % keys.size]
                                        val curPct = activeSplitPcts[asig.destinoId] ?: 0
                                        val otherPct = activeSplitPcts[otherKey] ?: 0
                                        if (otherPct >= 10) {
                                            activeSplitPcts = activeSplitPcts.toMutableMap().apply {
                                                put(asig.destinoId, curPct + 10)
                                                put(otherKey, otherPct - 10)
                                            }
                                        } else {
                                            // Reset to even distribution
                                            val base = 100 / keys.size
                                            val rem = 100 - (base * keys.size)
                                            activeSplitPcts = keys.mapIndexed { i, k -> k to (base + if (i == 0) rem else 0) }.toMap()
                                        }
                                    }
                                }
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (idx % 2 == 0) PrimaryLime else SecondarySky)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(asig.nombre, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Apartado Asignado", color = TextMuted, fontSize = 10.sp)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TabularMoneyText(amount = asig.monto, fontSize = 13, color = TextPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (idx % 2 == 0) PrimaryLime.copy(alpha = 0.2f) else SecondarySky.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        "${asig.porcentaje}%",
                                        color = if (idx % 2 == 0) PrimaryLime else SecondarySky,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Categoría Origen & Fecha
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ORIGEN DEL INGRESO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            AuraDatePickerChip(
                selectedDate = selectedDate,
                onDateSelected = { selectedDate = it },
                periodos = periodos,
                testTag = "income_date_selector"
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("income_categories_row")
        ) {
            if (onCreateCategory != null) {
                item {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(CardCerulean)
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(20.dp))
                            .clickable {
                                dismissKeyboard()
                                showInlineNewCategory = true
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("income_new_category_btn")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Nueva", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            items(incomeCats, key = { it.id }) { cat ->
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
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("income_category_chip_${cat.id}")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = getAuraIcon(cat.icono),
                            contentDescription = null,
                            tint = if (isSelected) OnPrimaryDark else SecondarySky,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            cat.nombre,
                            color = if (isSelected) OnPrimaryDark else TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                dismissKeyboard()
                val targetCuentaId = selectedCuenta?.cuenta?.id ?: return@Button
                val finalAsignaciones = asignaciones.map { Pair(it.destinoId, it.monto) }
                if (finalAsignaciones.isNotEmpty()) {
                    onSubmit(
                        targetCuentaId,
                        selectedDuenoId,
                        selectedCategoriaId,
                        concepto.ifBlank { "Ingreso registrado" },
                        finalAsignaciones,
                        selectedDate
                    )
                }
            },
            enabled = amount > 0.0 && asignaciones.isNotEmpty() && selectedCuenta != null && selectedCuenta.isHabilitadaPara(selectedDuenoId),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("submit_income_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryLime,
                contentColor = OnPrimaryDark
            )
        ) {
            Text("Guardar Ingreso (${FormatCurrency(amount, currency)})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }

    InlineNewCategoryOverlay(
        visible = showInlineNewCategory && onCreateCategory != null,
        initialTipo = "INGRESO",
        onDismiss = { showInlineNewCategory = false },
        onCreateCategory = { nombreCat, tipoCat, iconoCat ->
            onCreateCategory?.invoke(nombreCat, tipoCat, iconoCat) { newId ->
                selectedCategoriaId = newId
                showInlineNewCategory = false
            }
        }
    )
}
