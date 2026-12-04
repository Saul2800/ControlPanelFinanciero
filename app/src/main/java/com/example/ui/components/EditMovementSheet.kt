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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoriaEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.DuenoResumen
import com.example.data.model.MovimientoEntity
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
import java.util.Locale
import kotlin.math.round

@Composable
fun EditMovementSheet(
    movimiento: MovimientoEntity,
    cuentas: List<CuentaResumen>,
    duenos: List<DuenoResumen>,
    presupuestos: List<PresupuestoResumen>,
    categorias: List<CategoriaEntity>,
    periodos: List<PeriodoContableEntity> = emptyList(),
    baseCurrency: String = "MXN",
    paridadUsdMxn: Double = 20.45,
    onDismiss: () -> Unit,
    onSave: (MovimientoEntity) -> Unit,
    onCreateCategory: ((nombre: String, tipo: String, icono: String, onCreated: (Long) -> Unit) -> Unit)? = null,
    onDirtyChange: (Boolean) -> Unit = {}
) {
    val isReadOnly = isMesCerrado(movimiento.mesContable, periodos)
    val tipo = movimiento.tipoMovimiento
    val usesOrigin = tipo in setOf("GASTO", "MOVIMIENTO_INTERNO", "REASIGNACION", "PRESTAMO_FAMILIAR", "LIQUIDACION_PRESTAMO")
    val usesDest = tipo in setOf("INGRESO", "MOVIMIENTO_INTERNO", "REASIGNACION", "PRESTAMO_FAMILIAR", "LIQUIDACION_PRESTAMO")
    val usesCategory = tipo in setOf("GASTO", "INGRESO", "PRESTAMO_FAMILIAR")
    val isReasignacion = tipo == "REASIGNACION"
    val isPrestamo = tipo == "PRESTAMO_FAMILIAR"

    val initialAmount = movimiento.montoSalida ?: movimiento.montoEntrada ?: 0.0
    val initialDestAmount = movimiento.montoEntrada ?: movimiento.montoSalida ?: 0.0

    var amountValue by rememberSaveable(movimiento.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(if (initialAmount > 0.0) String.format(Locale.US, "%.2f", initialAmount) else ""))
    }
    var destAmountValue by rememberSaveable(movimiento.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(if (initialDestAmount > 0.0) String.format(Locale.US, "%.2f", initialDestAmount) else ""))
    }
    var destAmountManuallyEdited by rememberSaveable(movimiento.id) { mutableStateOf(false) }

    var selectedFecha by rememberSaveable(movimiento.id) { mutableStateOf(movimiento.fechaOperacion) }
    var descripcion by rememberSaveable(movimiento.id) { mutableStateOf(movimiento.descripcion) }
    var selectedCatId by rememberSaveable(movimiento.id) { mutableStateOf(movimiento.categoriaId) }

    val initialOrigOwnerId = movimiento.duenoOrigenId ?: duenos.firstOrNull { !it.dueno.esFondoAhorro }?.dueno?.id ?: 0L
    var duenoOrigId by rememberSaveable(movimiento.id) {
        mutableStateOf(initialOrigOwnerId)
    }
    var cuentaOrigId by rememberSaveable(movimiento.id) {
        mutableStateOf(movimiento.cuentaOrigenId ?: cuentas.firstOrNull { it.isHabilitadaPara(initialOrigOwnerId) }?.cuenta?.id ?: 0L)
    }
    var destinoOrigId by rememberSaveable(movimiento.id) {
        mutableStateOf(movimiento.destinoOrigenId ?: 0L)
    }

    var duenoDestId by rememberSaveable(movimiento.id) {
        mutableStateOf(movimiento.duenoDestinoId ?: duenos.firstOrNull { !it.dueno.esFondoAhorro }?.dueno?.id ?: 0L)
    }
    var cuentaDestId by rememberSaveable(movimiento.id) {
        mutableStateOf(movimiento.cuentaDestinoId)
    }
    var destinoDestId by rememberSaveable(movimiento.id) {
        mutableStateOf(movimiento.destinoDestinoId)
    }

    var showInlineNewCategory by rememberSaveable(movimiento.id) { mutableStateOf(false) }
    var showCatMenu by remember { mutableStateOf(false) }
    var showDuenoOrigMenu by remember { mutableStateOf(false) }
    var showCuentaOrigMenu by remember { mutableStateOf(false) }
    var showDestOrigMenu by remember { mutableStateOf(false) }
    var showDuenoDestMenu by remember { mutableStateOf(false) }
    var showCuentaDestMenu by remember { mutableStateOf(false) }
    var showDestDestMenu by remember { mutableStateOf(false) }

    val dismissKeyboard = rememberDismissKeyboard()
    val scrollState = rememberScrollState()

    val availableCats = remember(categorias, tipo) {
        when (tipo) {
            "INGRESO" -> categorias.filter { it.tipo == "INGRESO" || it.tipo == "AMBOS" }.ifEmpty { categorias }
            else -> categorias.filter { it.tipo == "GASTO" || it.tipo == "AMBOS" }.ifEmpty { categorias }
        }
    }

    val origOwnerAccounts = remember(cuentas, duenoOrigId, movimiento.cuentaOrigenId) {
        val enabled = cuentas.filter { it.isHabilitadaPara(duenoOrigId) || it.cuenta.id == movimiento.cuentaOrigenId }
        val owned = enabled.filter { it.belongsToOwner(duenoOrigId) }
        owned.ifEmpty { enabled }
    }
    val effectiveCuentaOrig = origOwnerAccounts.find { it.cuenta.id == cuentaOrigId } ?: origOwnerAccounts.firstOrNull()
    val origOwnerBudgets = remember(presupuestos, duenoOrigId) {
        presupuestos.filter { it.destino.duenoId == duenoOrigId }
    }
    val effectiveDestinoOrig = origOwnerBudgets.find { it.destino.id == destinoOrigId } ?: origOwnerBudgets.firstOrNull()

    val effectiveDuenoDestId = if (isReasignacion) duenoOrigId else duenoDestId
    val destOwnerAccounts = remember(cuentas, effectiveDuenoDestId, movimiento.cuentaDestinoId) {
        val enabled = cuentas.filter { it.isHabilitadaPara(effectiveDuenoDestId) || it.cuenta.id == movimiento.cuentaDestinoId }
        val owned = enabled.filter { it.belongsToOwner(effectiveDuenoDestId) }
        owned.ifEmpty { enabled }
    }
    val effectiveCuentaDestId = if (isReasignacion) effectiveCuentaOrig?.cuenta?.id else cuentaDestId
    val effectiveCuentaDest = effectiveCuentaDestId?.let { id ->
        cuentas.find { it.cuenta.id == id } ?: destOwnerAccounts.firstOrNull()
    }
    val destOwnerBudgets = remember(presupuestos, effectiveDuenoDestId) {
        presupuestos.filter { it.destino.duenoId == effectiveDuenoDestId }
    }
    val effectiveDestinoDest = destinoDestId?.let { id ->
        destOwnerBudgets.find { it.destino.id == id } ?: destOwnerBudgets.firstOrNull()
    }

    val origCurrency = effectiveCuentaOrig?.cuenta?.moneda ?: effectiveCuentaDest?.cuenta?.moneda ?: baseCurrency
    val destCurrency = effectiveCuentaDest?.cuenta?.moneda ?: origCurrency
    val isCrossCurrency = usesOrigin && usesDest && !isReasignacion &&
        effectiveCuentaOrig != null && effectiveCuentaDest != null && origCurrency != destCurrency

    val montoOrigen = amountValue.text.toDoubleOrNull() ?: 0.0
    val montoDestino = if (isCrossCurrency) {
        if (destAmountManuallyEdited) {
            destAmountValue.text.toDoubleOrNull() ?: 0.0
        } else {
            val rate = when {
                origCurrency == "USD" && destCurrency == "MXN" -> paridadUsdMxn
                origCurrency == "MXN" && destCurrency == "USD" -> if (paridadUsdMxn > 0) 1.0 / paridadUsdMxn else 1.0
                origCurrency == "EUR" && destCurrency == "MXN" -> paridadUsdMxn
                origCurrency == "MXN" && destCurrency == "EUR" -> if (paridadUsdMxn > 0) 1.0 / paridadUsdMxn else 1.0
                else -> 1.0
            }
            round((montoOrigen * rate) * 100.0) / 100.0
        }
    } else {
        montoOrigen
    }

    LaunchedEffect(montoOrigen, isCrossCurrency, destAmountManuallyEdited, origCurrency, destCurrency) {
        if (isCrossCurrency && !destAmountManuallyEdited) {
            destAmountValue = if (montoDestino > 0.0) {
                TextFieldValue(String.format(Locale.US, "%.2f", montoDestino))
            } else TextFieldValue("")
        }
    }

    val isDirty = remember(
        amountValue.text, selectedFecha, descripcion, selectedCatId,
        duenoOrigId, cuentaOrigId, destinoOrigId, duenoDestId, cuentaDestId, destinoDestId
    ) {
        amountValue.text.toDoubleOrNull() != round(initialAmount * 100.0) / 100.0 ||
            selectedFecha != movimiento.fechaOperacion ||
            descripcion != movimiento.descripcion ||
            selectedCatId != movimiento.categoriaId ||
            duenoOrigId != (movimiento.duenoOrigenId ?: 0L) ||
            cuentaOrigId != (movimiento.cuentaOrigenId ?: 0L) ||
            destinoOrigId != (movimiento.destinoOrigenId ?: 0L) ||
            duenoDestId != (movimiento.duenoDestinoId ?: 0L) ||
            cuentaDestId != movimiento.cuentaDestinoId ||
            destinoDestId != movimiento.destinoDestinoId
    }
    LaunchedEffect(isDirty) {
        onDirtyChange(isDirty)
    }

    val tipoTitle = when (tipo) {
        "GASTO" -> "Editar Gasto"
        "INGRESO" -> "Editar Ingreso"
        "MOVIMIENTO_INTERNO" -> "Editar Transferencia"
        "REASIGNACION" -> "Editar Reasignación"
        "PRESTAMO_FAMILIAR" -> "Editar Préstamo"
        "LIQUIDACION_PRESTAMO" -> "Editar Abono a Deuda"
        else -> "Editar Movimiento"
    }

    val accentColor = when (tipo) {
        "GASTO" -> DebtAlertRed
        "INGRESO", "PRESTAMO_FAMILIAR", "LIQUIDACION_PRESTAMO" -> PrimaryLime
        else -> SecondarySky
    }

    val hasValidOrigin = !usesOrigin || (
        duenoOrigId > 0L && effectiveCuentaOrig != null && effectiveDestinoOrig != null
    )
    val hasValidDest = !usesDest || when {
        isReasignacion -> effectiveDestinoDest != null && effectiveDestinoDest.destino.id != effectiveDestinoOrig?.destino?.id
        isPrestamo && movimiento.destinoDestinoId == null -> duenoDestId > 0L
        else -> effectiveDuenoDestId > 0L && effectiveCuentaDest != null && effectiveDestinoDest != null
    }
    val hasValidAmounts = montoOrigen > 0.0 && (!isCrossCurrency || montoDestino > 0.0)
    val canSubmit = hasValidAmounts && hasValidOrigin && hasValidDest

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("edit_movement_sheet")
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
                Column {
                    Text(
                        if (isReadOnly) "$tipoTitle (Solo Lectura)" else tipoTitle,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (isReadOnly) "Mes cerrado • No permite cambios ni eliminación" else "Recalculará los saldos involucrados",
                        color = if (isReadOnly) SecondarySky else TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            AuraDatePickerChip(
                selectedDate = selectedFecha,
                onDateSelected = { selectedFecha = it },
                periodos = periodos,
                enabled = !isReadOnly,
                testTag = "edit_movement_date_chip"
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isReadOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .padding(10.dp)
                        .testTag("edit_movement_readonly_banner"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Este movimiento pertenece a un mes cerrado y solo puede consultarse.",
                        color = SecondarySky,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (!movimiento.operacionPadreId.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Registro parte de una operación dividida; aquí editas únicamente este movimiento.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardCerulean)
                    .border(1.dp, accentColor.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (isCrossCurrency) "MONTO EN ORIGEN ($origCurrency)" else "MONTO DEL MOVIMIENTO",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    HeroAmountField(
                        value = amountValue,
                        onValueChange = { amountValue = it },
                        currency = origCurrency,
                        accentColor = accentColor,
                        autoFocus = false,
                        enabled = !isReadOnly,
                        testTag = "edit_movement_amount_input"
                    )
                }
            }

            if (isCrossCurrency) {
                OutlinedTextField(
                    value = destAmountValue,
                    onValueChange = { next ->
                        destAmountManuallyEdited = true
                        destAmountValue = sanitizeDecimalAmountValue(next, destAmountValue)
                    },
                    enabled = !isReadOnly,
                    readOnly = isReadOnly,
                    label = { Text("Monto recibido en destino ($destCurrency)", color = TextSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
                    modifier = Modifier.fillMaxWidth().testTag("edit_movement_dest_amount_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardCerulean,
                        unfocusedContainerColor = CardCerulean,
                        focusedBorderColor = SecondarySky,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }

            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                enabled = !isReadOnly,
                readOnly = isReadOnly,
                label = { Text("Concepto / Descripción", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth().testTag("edit_movement_concept_input"),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardCerulean,
                    unfocusedContainerColor = CardCerulean,
                    focusedBorderColor = PrimaryLime,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            if (usesCategory && availableCats.isNotEmpty()) {
                val activeCat = availableCats.find { it.id == selectedCatId }
                Text("CATEGORÍA", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardCerulean)
                        .clickable(enabled = !isReadOnly) {
                            dismissKeyboard()
                            showCatMenu = true
                        }
                        .padding(12.dp)
                        .testTag("edit_movement_category_dropdown")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = activeCat?.let { getAuraIcon(it.icono) } ?: Icons.Default.Category,
                                contentDescription = null,
                                tint = SecondarySky,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(activeCat?.nombre ?: "Sin categoría", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                        Text("▾", color = TextSecondary)
                    }
                    DropdownMenu(
                        expanded = showCatMenu,
                        onDismissRequest = { showCatMenu = false },
                        modifier = Modifier.background(ContainerHigh)
                    ) {
                        availableCats.forEach { cat ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(getAuraIcon(cat.icono), contentDescription = null, tint = SecondarySky, modifier = Modifier.size(18.dp))
                                },
                                text = { Text(cat.nombre, color = TextPrimary) },
                                onClick = {
                                    selectedCatId = cat.id
                                    showCatMenu = false
                                }
                            )
                        }
                        if (onCreateCategory != null) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, tint = PrimaryLime) },
                                text = { Text("+ Nueva Categoría", color = PrimaryLime, fontWeight = FontWeight.Bold) },
                                onClick = {
                                    showCatMenu = false
                                    showInlineNewCategory = true
                                }
                            )
                        }
                    }
                }
            }

            if (usesOrigin) {
                Text(
                    text = if (isPrestamo) "ACREEDOR (DE DONDE SALE)" else "COORDENADAS DE ORIGEN",
                    color = SecondarySky,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                EditCoordinateBlock(
                    duenos = duenos,
                    selectedDuenoId = duenoOrigId,
                    onSelectDueno = { newOwner ->
                        duenoOrigId = newOwner
                        val accs = cuentas.filter { it.isHabilitadaPara(newOwner) && it.belongsToOwner(newOwner) }
                        accs.firstOrNull()?.let { cuentaOrigId = it.cuenta.id }
                        presupuestos.firstOrNull { it.destino.duenoId == newOwner }?.let { destinoOrigId = it.destino.id }
                    },
                    cuentas = origOwnerAccounts,
                    selectedCuentaId = effectiveCuentaOrig?.cuenta?.id ?: 0L,
                    onSelectCuenta = { cuentaOrigId = it },
                    presupuestos = origOwnerBudgets,
                    selectedDestinoId = effectiveDestinoOrig?.destino?.id ?: 0L,
                    onSelectDestino = { destinoOrigId = it },
                    showDuenoMenu = showDuenoOrigMenu,
                    onShowDuenoMenu = { showDuenoOrigMenu = it },
                    showCuentaMenu = showCuentaOrigMenu,
                    onShowCuentaMenu = { showCuentaOrigMenu = it },
                    showDestinoMenu = showDestOrigMenu,
                    onShowDestinoMenu = { showDestOrigMenu = it },
                    onBeforeOpen = dismissKeyboard,
                    enabled = !isReadOnly,
                    tagPrefix = "edit_orig"
                )
            }

            if (usesDest) {
                Text(
                    text = when {
                        isReasignacion -> "APARTADO DESTINO"
                        isPrestamo -> "DEUDOR (QUIEN RECIBE LA DEUDA)"
                        else -> "COORDENADAS DE DESTINO"
                    },
                    color = PrimaryLime,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                if (isReasignacion) {
                    val destOptions = origOwnerBudgets.filter { it.destino.id != effectiveDestinoOrig?.destino?.id }
                    val chosenDest = destOptions.find { it.destino.id == destinoDestId } ?: destOptions.firstOrNull()
                    LaunchedEffect(chosenDest?.destino?.id) {
                        if (chosenDest != null && destinoDestId != chosenDest.destino.id) {
                            destinoDestId = chosenDest.destino.id
                        }
                    }
                    EditDropdownChip(
                        icon = Icons.Default.FolderOpen,
                        label = "Apartado destino",
                        valueText = chosenDest?.destino?.nombre ?: "Sin otro apartado disponible",
                        expanded = showDestDestMenu,
                        onExpandChange = {
                            if (!isReadOnly) {
                                dismissKeyboard()
                                showDestDestMenu = it
                            }
                        },
                        enabled = !isReadOnly,
                        testTag = "edit_dest_budget_dropdown"
                    ) {
                        destOptions.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.destino.nombre, color = TextPrimary) },
                                onClick = {
                                    destinoDestId = p.destino.id
                                    showDestDestMenu = false
                                }
                            )
                        }
                    }
                } else {
                    EditCoordinateBlock(
                        duenos = duenos,
                        selectedDuenoId = effectiveDuenoDestId,
                        onSelectDueno = { newOwner ->
                            duenoDestId = newOwner
                            val accs = cuentas.filter { it.isHabilitadaPara(newOwner) && it.belongsToOwner(newOwner) }
                            if (cuentaDestId != null) {
                                accs.firstOrNull()?.let { cuentaDestId = it.cuenta.id }
                            }
                            if (destinoDestId != null) {
                                presupuestos.firstOrNull { it.destino.duenoId == newOwner }?.let { destinoDestId = it.destino.id }
                            }
                        },
                        cuentas = destOwnerAccounts,
                        selectedCuentaId = effectiveCuentaDest?.cuenta?.id ?: 0L,
                        onSelectCuenta = { cuentaDestId = it },
                        presupuestos = destOwnerBudgets,
                        selectedDestinoId = effectiveDestinoDest?.destino?.id ?: 0L,
                        onSelectDestino = { destinoDestId = it },
                        showAccountRow = !(isPrestamo && movimiento.cuentaDestinoId == null),
                        showBudgetRow = !(isPrestamo && movimiento.destinoDestinoId == null),
                        showDuenoMenu = showDuenoDestMenu,
                        onShowDuenoMenu = { showDuenoDestMenu = it },
                        showCuentaMenu = showCuentaDestMenu,
                        onShowCuentaMenu = { showCuentaDestMenu = it },
                        showDestinoMenu = showDestDestMenu,
                        onShowDestinoMenu = { showDestDestMenu = it },
                        onBeforeOpen = dismissKeyboard,
                        enabled = !isReadOnly,
                        tagPrefix = "edit_dest"
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!isReadOnly) {
            Button(
                onClick = {
                    dismissKeyboard()
                    val rate = if (montoOrigen > 0.0 && isCrossCurrency) montoDestino / montoOrigen else 1.0
                    val updated = movimiento.copy(
                        fechaOperacion = selectedFecha,
                        mesContable = if (selectedFecha.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) {
                            selectedFecha.substring(0, 7)
                        } else movimiento.mesContable,
                        categoriaId = if (usesCategory) selectedCatId else movimiento.categoriaId,
                        cuentaOrigenId = if (usesOrigin) effectiveCuentaOrig?.cuenta?.id else null,
                        duenoOrigenId = if (usesOrigin) duenoOrigId else null,
                        destinoOrigenId = if (usesOrigin) effectiveDestinoOrig?.destino?.id else null,
                        mesOrigen = if (usesOrigin) (movimiento.mesOrigen ?: selectedFecha.take(7)) else null,
                        montoSalida = if (usesOrigin) round(montoOrigen * 100.0) / 100.0 else null,
                        cuentaDestinoId = when {
                            !usesDest -> null
                            isReasignacion -> effectiveCuentaOrig?.cuenta?.id
                            isPrestamo && movimiento.cuentaDestinoId == null -> null
                            else -> effectiveCuentaDest?.cuenta?.id
                        },
                        duenoDestinoId = when {
                            !usesDest -> null
                            isReasignacion -> duenoOrigId
                            else -> effectiveDuenoDestId
                        },
                        destinoDestinoId = when {
                            !usesDest -> null
                            isPrestamo && movimiento.destinoDestinoId == null -> null
                            else -> effectiveDestinoDest?.destino?.id
                        },
                        mesDestino = when {
                            !usesDest -> null
                            isReasignacion -> movimiento.mesDestino ?: selectedFecha.take(7)
                            isPrestamo && movimiento.destinoDestinoId == null -> null
                            else -> selectedFecha.take(7)
                        },
                        montoEntrada = if (usesDest) round(montoDestino * 100.0) / 100.0 else null,
                        tipoCambio = rate,
                        descripcion = descripcion.trim()
                    )
                    onSave(updated)
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_edited_movement_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime, contentColor = OnPrimaryDark)
            ) {
                Text("Guardar Cambios", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }

    InlineNewCategoryOverlay(
        visible = showInlineNewCategory && onCreateCategory != null,
        initialTipo = if (tipo == "INGRESO") "INGRESO" else "GASTO",
        onDismiss = { showInlineNewCategory = false },
        onCreateCategory = { catNombre, catTipo, catIcono ->
            onCreateCategory?.invoke(catNombre, catTipo, catIcono) { newId ->
                selectedCatId = newId
                showInlineNewCategory = false
            }
        }
    )
}

@Composable
private fun EditCoordinateBlock(
    duenos: List<DuenoResumen>,
    selectedDuenoId: Long,
    onSelectDueno: (Long) -> Unit,
    cuentas: List<CuentaResumen>,
    selectedCuentaId: Long,
    onSelectCuenta: (Long) -> Unit,
    presupuestos: List<PresupuestoResumen>,
    selectedDestinoId: Long,
    onSelectDestino: (Long) -> Unit,
    showAccountRow: Boolean = true,
    showBudgetRow: Boolean = true,
    showDuenoMenu: Boolean,
    onShowDuenoMenu: (Boolean) -> Unit,
    showCuentaMenu: Boolean,
    onShowCuentaMenu: (Boolean) -> Unit,
    showDestinoMenu: Boolean,
    onShowDestinoMenu: (Boolean) -> Unit,
    onBeforeOpen: () -> Unit,
    enabled: Boolean = true,
    tagPrefix: String
) {
    val activeDueno = duenos.find { it.dueno.id == selectedDuenoId } ?: duenos.firstOrNull()
    val activeCuenta = cuentas.find { it.cuenta.id == selectedCuentaId } ?: cuentas.firstOrNull()
    val activeDestino = presupuestos.find { it.destino.id == selectedDestinoId } ?: presupuestos.firstOrNull()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EditDropdownChip(
            icon = Icons.Default.Person,
            label = "Dueño",
            valueText = activeDueno?.dueno?.nombre ?: "Seleccionar",
            expanded = showDuenoMenu,
            onExpandChange = {
                if (enabled) {
                    onBeforeOpen()
                    onShowDuenoMenu(it)
                }
            },
            enabled = enabled,
            testTag = "${tagPrefix}_owner_dropdown"
        ) {
            duenos.forEach { d ->
                DropdownMenuItem(
                    text = { Text(d.dueno.nombre, color = TextPrimary) },
                    onClick = {
                        onSelectDueno(d.dueno.id)
                        onShowDuenoMenu(false)
                    }
                )
            }
        }

        if (showAccountRow) {
            EditDropdownChip(
                icon = Icons.Default.AccountBalance,
                label = "Cuenta",
                valueText = activeCuenta?.let { "${it.cuenta.nombre} (${it.cuenta.moneda})" } ?: "Sin cuentas",
                expanded = showCuentaMenu,
                onExpandChange = {
                    if (enabled) {
                        onBeforeOpen()
                        onShowCuentaMenu(it)
                    }
                },
                enabled = enabled,
                testTag = "${tagPrefix}_account_dropdown"
            ) {
                cuentas.forEach { c ->
                    DropdownMenuItem(
                        text = { Text("${c.cuenta.nombre} (${c.cuenta.moneda})", color = TextPrimary) },
                        onClick = {
                            onSelectCuenta(c.cuenta.id)
                            onShowCuentaMenu(false)
                        }
                    )
                }
            }
        }

        if (showBudgetRow) {
            EditDropdownChip(
                icon = Icons.Default.FolderOpen,
                label = "Apartado",
                valueText = activeDestino?.destino?.nombre ?: "Sin apartados",
                expanded = showDestinoMenu,
                onExpandChange = {
                    if (enabled) {
                        onBeforeOpen()
                        onShowDestinoMenu(it)
                    }
                },
                enabled = enabled,
                testTag = "${tagPrefix}_budget_dropdown"
            ) {
                presupuestos.forEach { p ->
                    DropdownMenuItem(
                        text = { Text(p.destino.nombre, color = TextPrimary) },
                        onClick = {
                            onSelectDestino(p.destino.id)
                            onShowDestinoMenu(false)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun EditDropdownChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    valueText: String,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    testTag: String,
    menuContent: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardCerulean)
            .clickable(enabled = enabled) { onExpandChange(true) }
            .padding(12.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, contentDescription = null, tint = if (enabled) SecondarySky else TextMuted, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(label.uppercase(), color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    Text(valueText, color = if (enabled) TextPrimary else TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (enabled) {
                Text("▾", color = TextSecondary)
            }
        }
        DropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { onExpandChange(false) },
            modifier = Modifier.background(ContainerHigh)
        ) {
            menuContent()
        }
    }
}
