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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.util.Locale

@Composable
fun ReconcileSheet(
    cuentas: List<CuentaResumen>,
    duenos: List<DuenoResumen>,
    presupuestos: List<PresupuestoResumen>,
    mesContable: String = getCurrentSystemMonth(),
    periodos: List<PeriodoContableEntity> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (
        cuentaId: Long,
        saldoTeorico: Double,
        saldoFisicoReal: Double,
        duenoAbsorbeId: Long,
        destinoAbsorbeId: Long,
        nota: String?,
        fecha: String
    ) -> Unit,
    onDirtyChange: (Boolean) -> Unit = {}
) {
    val enabledCuentas = cuentas.filter { c ->
        val owners = duenos.filter { c.belongsToOwner(it.dueno.id) }
        if (owners.isEmpty()) c.cuenta.habilitada else owners.any { c.isHabilitadaPara(it.dueno.id) }
    }
    var selectedCuentaId by rememberSaveable { mutableStateOf(enabledCuentas.firstOrNull()?.cuenta?.id ?: 0L) }
    LaunchedEffect(enabledCuentas) {
        if (enabledCuentas.isNotEmpty() && enabledCuentas.none { it.cuenta.id == selectedCuentaId }) {
            selectedCuentaId = enabledCuentas.first().cuenta.id
        }
    }
    val cuenta = enabledCuentas.find { it.cuenta.id == selectedCuentaId } ?: enabledCuentas.firstOrNull()
    val cuentaDuenos = duenos.filter { d -> cuenta?.belongsToOwner(d.dueno.id) == true }.ifEmpty { duenos }
    val enabledCuentaDuenos = cuentaDuenos.filter { d -> cuenta?.isHabilitadaPara(d.dueno.id) != false }
    var selectedDuenoId by rememberSaveable(selectedCuentaId) {
        mutableStateOf(enabledCuentaDuenos.firstOrNull()?.dueno?.id ?: cuentaDuenos.firstOrNull()?.dueno?.id ?: 0L)
    }
    LaunchedEffect(selectedCuentaId, cuentaDuenos, enabledCuentaDuenos) {
        if (enabledCuentaDuenos.isNotEmpty() && enabledCuentaDuenos.none { it.dueno.id == selectedDuenoId }) {
            selectedDuenoId = enabledCuentaDuenos.first().dueno.id
        } else if (cuentaDuenos.isNotEmpty() && cuentaDuenos.none { it.dueno.id == selectedDuenoId }) {
            selectedDuenoId = cuentaDuenos.first().dueno.id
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
    val selectedDestinoObj = duenoPresupuestos.find { it.destino.id == selectedDestinoId } ?: duenoPresupuestos.firstOrNull()
    val saldoTeorico = cuenta?.saldoFisico ?: 0.0
    val currency = cuenta?.cuenta?.moneda ?: "MXN"

    val initialTeoricoStr = remember(selectedCuentaId, saldoTeorico) {
        String.format(Locale.US, "%.2f", saldoTeorico)
    }
    var realCashValue by rememberSaveable(selectedCuentaId, initialTeoricoStr, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(text = initialTeoricoStr, selection = TextRange(0, initialTeoricoStr.length)))
    }
    var nota by rememberSaveable { mutableStateOf("") }

    var selectedDate by rememberSaveable(mesContable) {
        mutableStateOf(defaultOpenDateForMes(mesContable, periodos))
    }
    var showCuentaMenu by remember { mutableStateOf(false) }
    var showDuenoMenu by remember { mutableStateOf(false) }
    var showDestinoMenu by remember { mutableStateOf(false) }

    val realCash = realCashValue.text.toDoubleOrNull() ?: 0.0
    val diferencia = realCash - saldoTeorico
    val isDiferencia = kotlin.math.abs(diferencia) > 0.01
    val canReconcile = enabledCuentas.isNotEmpty() && duenos.isNotEmpty() && presupuestos.isNotEmpty()

    LaunchedEffect(realCashValue.text, initialTeoricoStr, nota, canReconcile) {
        onDirtyChange(canReconcile && (realCashValue.text != initialTeoricoStr || nota.isNotBlank()))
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
            .testTag("reconcile_sheet")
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
            Text("Cuadrar Cuentas", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = {
                dismissKeyboard()
                onDismiss()
            }) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!canReconcile) {
            EmptyStateCard(
                icon = Icons.Default.FactCheck,
                title = "Sin cuentas para revisar",
                subtitle = "Crea al menos 1 Dueño, 1 Cuenta y 1 Apartado para cuadrar una cuenta.",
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
            // Card 1: Cuenta Auditar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
            Column {
                Text("CUENTA A AUDITAR", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .clickable {
                            dismissKeyboard()
                            showCuentaMenu = true
                        }
                        .padding(10.dp)
                        .testTag("reconcile_account_selector"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(cuenta?.cuenta?.nombre ?: "Seleccionar", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("▾", color = TextSecondary, fontSize = 14.sp)
                }

                DropdownMenu(
                    expanded = showCuentaMenu,
                    onDismissRequest = { showCuentaMenu = false },
                    modifier = Modifier.background(ContainerHigh)
                ) {
                    cuentas.forEach { c ->
                        val isEnabled = enabledCuentas.any { it.cuenta.id == c.cuenta.id }
                        DropdownMenuItem(
                            enabled = isEnabled,
                            text = {
                                Text(
                                    if (isEnabled) "${c.cuenta.nombre} (${FormatCurrency(c.saldoFisico)} ${c.cuenta.moneda})"
                                    else "${c.cuenta.nombre} (${FormatCurrency(c.saldoFisico)} ${c.cuenta.moneda}) • Desactivada",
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

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Dinero registrado:", color = TextSecondary, fontSize = 11.sp)
                    Text("${FormatCurrency(saldoTeorico)} $currency", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Card 2: Dinero Físico Real Encontrado
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Column {
                Text("DINERO FÍSICO REAL ENCONTRADO", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    HeroAmountField(
                        value = realCashValue,
                        onValueChange = { realCashValue = it },
                        currency = currency,
                        prefix = "$",
                        accentColor = PrimaryLime,
                        fontSizeSp = 28,
                        autoFocus = canReconcile,
                        autoFocusKey = selectedCuentaId,
                        testTag = "reconcile_amount_input",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Card 3: Análisis y Resolución
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ANÁLISIS Y RESOLUCIÓN", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    if (isDiferencia) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(DebtAlertContainer)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Diferencia: ${FormatCurrency(diferencia)}",
                                color = OnDebtAlert,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isDiferencia) {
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text("Discrepancia Neta", color = TextSecondary, fontSize = 10.sp)
                                    Text("${FormatCurrency(diferencia)} $currency", color = DebtAlertRed, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(DebtAlertContainer)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(if (diferencia < 0) "Faltante" else "Sobrante", color = OnDebtAlert, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Dueño que absorbe (participantes de la cuenta auditada)
                Text("DUEÑO QUE ABSORBE EL AJUSTE", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .clickable(enabled = cuentaDuenos.isNotEmpty()) {
                            dismissKeyboard()
                            showDuenoMenu = true
                        }
                        .padding(10.dp)
                        .testTag("reconcile_owner_selector")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            val dName = cuentaDuenos.find { it.dueno.id == selectedDuenoId }?.dueno?.nombre ?: "Elegir"
                            Text(dName, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("▾", color = TextSecondary)
                    }

                    DropdownMenu(
                        expanded = showDuenoMenu,
                        onDismissRequest = { showDuenoMenu = false },
                        modifier = Modifier.background(ContainerHigh)
                    ) {
                        cuentaDuenos.forEach { d ->
                            val isOwnerEnabled = cuenta?.isHabilitadaPara(d.dueno.id) != false
                            DropdownMenuItem(
                                enabled = isOwnerEnabled,
                                text = {
                                    Text(
                                        if (isOwnerEnabled) d.dueno.nombre else "${d.dueno.nombre} • Desactivada",
                                        color = if (isOwnerEnabled) TextPrimary else TextMuted
                                    )
                                },
                                onClick = {
                                    selectedDuenoId = d.dueno.id
                                    showDuenoMenu = false
                                }
                            )
                        }
                    }
                }

                // Presupuesto asignado al ajuste (estricto del dueño que absorbe)
                Text("APARTADO AL QUE SE REGISTRARÁ EL AJUSTE", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .clickable(enabled = duenoPresupuestos.isNotEmpty()) {
                            dismissKeyboard()
                            showDestinoMenu = true
                        }
                        .padding(10.dp)
                        .testTag("reconcile_budget_selector")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val pName = selectedDestinoObj?.destino?.nombre ?: "Sin apartados para este dueño"
                        Text(
                            pName,
                            color = if (selectedDestinoObj != null) TextPrimary else DebtAlertRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text("▾", color = if (duenoPresupuestos.isNotEmpty()) TextSecondary else TextMuted)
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
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Card 4: Contexto
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                .padding(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DETALLES DEL CUADRE", color = TextSecondary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    AuraDatePickerChip(
                        selectedDate = selectedDate,
                        onDateSelected = { selectedDate = it },
                        periodos = periodos,
                        testTag = "reconcile_date_selector"
                    )
                }

                OutlinedTextField(
                    value = nota,
                    onValueChange = { nota = it },
                    placeholder = { Text("Ej. Compra en efectivo sin comprobante...", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, tint = SecondarySky) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = ContainerHigh,
                        unfocusedContainerColor = ContainerHigh,
                        focusedBorderColor = PrimaryLime,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.1f),
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                dismissKeyboard()
                val targetCuentaId = cuenta?.cuenta?.id ?: return@Button
                val targetDestinoId = selectedDestinoObj?.destino?.id ?: return@Button
                onConfirm(
                    targetCuentaId,
                    saldoTeorico,
                    realCash,
                    selectedDuenoId,
                    targetDestinoId,
                    nota.ifBlank { null },
                    selectedDate
                )
            },
            enabled = cuenta != null && cuenta.isHabilitadaPara(selectedDuenoId) && realCashValue.text.isNotBlank() && selectedDestinoObj != null,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("submit_reconcile_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = PrimaryLime,
                contentColor = OnPrimaryDark
            )
        ) {
            Text("Aplicar y Cuadrar Cuenta", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}
