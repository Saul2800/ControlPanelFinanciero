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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.DuenoResumen
import com.example.data.model.PresupuestoResumen
import com.example.data.model.isHabilitadaPara
import com.example.data.repository.DeleteResolutionMode
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

sealed interface DeleteEntityTarget {
    data class Owner(
        val dueno: DuenoResumen,
        val totalSaldoBase: Double,
        val accountsCount: Int,
        val budgetsCount: Int,
        val pendingCount: Int,
        val templatesCount: Int,
        val hasCrossOwnerDebt: Boolean
    ) : DeleteEntityTarget

    data class Account(
        val cuenta: CuentaResumen,
        val ownerSharesCount: Int,
        val pendingCount: Int,
        val templatesCount: Int
    ) : DeleteEntityTarget

    data class Budget(
        val presupuesto: PresupuestoResumen,
        val pendingCount: Int,
        val templatesCount: Int
    ) : DeleteEntityTarget
}

private data class TransferCandidate(
    val id: Long,
    val label: String,
    val subtitle: String
)

@Composable
fun DeleteResolutionDialog(
    target: DeleteEntityTarget,
    availableOwners: List<DuenoResumen>,
    availableAccounts: List<CuentaResumen>,
    availableBudgets: List<PresupuestoResumen>,
    baseCurrency: String = "MXN",
    onDismiss: () -> Unit,
    onGoToDebtManager: () -> Unit = {},
    onConfirm: (mode: DeleteResolutionMode, targetId: Long?) -> Unit
) {
    val entityTitle: String
    val impactSummary: String
    val amountWarningLabel: String
    val hasCrossOwnerDebt: Boolean
    val hasResources: Boolean
    val candidates: List<TransferCandidate>
    val transferTitle: String
    val transferSubtitle: String

    when (target) {
        is DeleteEntityTarget.Owner -> {
            entityTitle = "Eliminar a ${target.dueno.dueno.nombre}"
            hasCrossOwnerDebt = target.hasCrossOwnerDebt
            hasResources = abs(target.totalSaldoBase) >= 0.01 ||
                target.accountsCount > 0 ||
                target.budgetsCount > 0 ||
                target.pendingCount > 0 ||
                target.templatesCount > 0
            amountWarningLabel = "${maskedCurrency(target.totalSaldoBase)} $baseCurrency"
            val parts = mutableListOf<String>()
            if (abs(target.totalSaldoBase) >= 0.01) parts.add("Saldo: ${maskedCurrency(target.totalSaldoBase)} $baseCurrency")
            if (target.accountsCount > 0) parts.add("${target.accountsCount} cuenta(s)")
            if (target.budgetsCount > 0) parts.add("${target.budgetsCount} apartado(s)")
            if (target.templatesCount > 0) parts.add("${target.templatesCount} plantilla(s) fija(s)")
            if (target.pendingCount > 0) parts.add("${target.pendingCount} pendiente(s)")
            impactSummary = parts.joinToString(" • ")

            val regularOthers = availableOwners.filter { it.dueno.id != target.dueno.dueno.id && !it.dueno.esFondoAhorro }
            val fallbackOthers = availableOwners.filter { it.dueno.id != target.dueno.dueno.id }
            candidates = (regularOthers.ifEmpty { fallbackOthers }).map {
                TransferCandidate(
                    id = it.dueno.id,
                    label = it.dueno.nombre,
                    subtitle = "Saldo actual: ${maskedCurrency(it.saldoFisicoTotal)} $baseCurrency"
                )
            }
            transferTitle = "Traspasar todo a otro dueño"
            transferSubtitle = "Mueve su dinero, cuentas, apartados y plantillas fijas al dueño elegido."
        }

        is DeleteEntityTarget.Account -> {
            entityTitle = "Eliminar ${target.cuenta.cuenta.nombre}"
            hasCrossOwnerDebt = false
            hasResources = abs(target.cuenta.saldoFisico) >= 0.01 ||
                target.pendingCount > 0 ||
                target.templatesCount > 0
            val moneda = target.cuenta.cuenta.moneda
            amountWarningLabel = "${maskedCurrency(target.cuenta.saldoFisico)} $moneda"
            val parts = mutableListOf<String>()
            if (abs(target.cuenta.saldoFisico) >= 0.01) parts.add("Saldo físico: ${maskedCurrency(target.cuenta.saldoFisico)} $moneda")
            if (target.ownerSharesCount > 1) parts.add("Compartida entre ${target.ownerSharesCount} dueños")
            if (target.templatesCount > 0) parts.add("${target.templatesCount} plantilla(s) fija(s)")
            if (target.pendingCount > 0) parts.add("${target.pendingCount} pendiente(s)")
            impactSummary = parts.joinToString(" • ")

            val targetOwners = target.cuenta.desglosePorDueno.keys
                .ifEmpty { setOfNotNull(target.cuenta.cuenta.duenoPrincipalId) }
            candidates = availableAccounts
                .filter { cand ->
                    cand.cuenta.id != target.cuenta.cuenta.id &&
                        if (targetOwners.isEmpty()) {
                            cand.cuenta.habilitada
                        } else {
                            targetOwners.all { ownerId -> cand.isHabilitadaPara(ownerId) }
                        }
                }
                .map {
                    TransferCandidate(
                        id = it.cuenta.id,
                        label = "${it.cuenta.nombre} (${it.cuenta.moneda})",
                        subtitle = "Saldo: ${maskedCurrency(it.saldoFisico)} ${it.cuenta.moneda}"
                    )
                }
            transferTitle = "Traspasar saldo a otra cuenta"
            transferSubtitle = if (target.ownerSharesCount > 1) {
                "Conserva el reparto exacto de cada dueño y apartado al mover todo a la nueva cuenta."
            } else {
                "Transfiere el dinero y redirige las plantillas/pendientes sin perder respaldo."
            }
        }

        is DeleteEntityTarget.Budget -> {
            entityTitle = "Eliminar ${target.presupuesto.destino.nombre}"
            hasCrossOwnerDebt = false
            hasResources = abs(target.presupuesto.saldoDisponible) >= 0.01 ||
                target.pendingCount > 0 ||
                target.templatesCount > 0
            amountWarningLabel = "${maskedCurrency(target.presupuesto.saldoDisponible)} $baseCurrency"
            val parts = mutableListOf<String>()
            if (abs(target.presupuesto.saldoDisponible) >= 0.01) parts.add("Disponible: ${maskedCurrency(target.presupuesto.saldoDisponible)} $baseCurrency")
            if (target.templatesCount > 0) parts.add("${target.templatesCount} plantilla(s) fija(s)")
            if (target.pendingCount > 0) parts.add("${target.pendingCount} pendiente(s)")
            impactSummary = parts.joinToString(" • ")

            candidates = availableBudgets
                .filter {
                    it.destino.id != target.presupuesto.destino.id &&
                        it.destino.duenoId == target.presupuesto.destino.duenoId
                }
                .map {
                    TransferCandidate(
                        id = it.destino.id,
                        label = it.destino.nombre,
                        subtitle = "Disponible: ${maskedCurrency(it.saldoDisponible)} $baseCurrency"
                    )
                }
            transferTitle = "Traspasar a otro apartado"
            transferSubtitle = "Reasigna el dinero restante y los pagos programados a otro apartado de ${target.presupuesto.duenoNombre}."
        }
    }

    if (hasCrossOwnerDebt) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CardCerulean,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Deuda pendiente entre dueños", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Text(
                    "Este dueño tiene deudas cruzadas activas con otro dueño. Debes liquidarlas o condonarlas antes de poder eliminarlo para mantener el balance cuadrado.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismiss()
                        onGoToDebtManager()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime, contentColor = OnPrimaryDark)
                ) {
                    Text("Ir a Mover / Préstamo", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cerrar", color = TextSecondary)
                }
            }
        )
        return
    }

    if (!hasResources) {
        AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = CardCerulean,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text(entityTitle, fontWeight = FontWeight.Bold) },
            text = {
                Text("No tiene fondos, plantillas fijas ni pendientes asociados. ¿Confirmas eliminarlo?")
            },
            confirmButton = {
                TextButton(
                    onClick = { onConfirm(DeleteResolutionMode.ONLY_IF_EMPTY, null) },
                    modifier = Modifier.testTag("confirm_empty_delete_btn")
                ) {
                    Text("Eliminar", color = DebtAlertRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
        return
    }

    var selectedMode by remember(target) {
        mutableStateOf(
            if (candidates.isNotEmpty()) DeleteResolutionMode.TRANSFER else DeleteResolutionMode.WRITE_OFF
        )
    }
    var selectedTargetId by remember(target) { mutableStateOf(candidates.firstOrNull()?.id) }
    var showTargetDropdown by remember { mutableStateOf(false) }
    var confirmWriteOffChecked by remember(target) { mutableStateOf(false) }

    val selectedCandidate = candidates.find { it.id == selectedTargetId } ?: candidates.firstOrNull()
    val canConfirm = when (selectedMode) {
        DeleteResolutionMode.TRANSFER -> selectedCandidate != null
        DeleteResolutionMode.WRITE_OFF -> confirmWriteOffChecked
        DeleteResolutionMode.ONLY_IF_EMPTY -> true
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardCerulean,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Column {
                Text(entityTitle, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Elige qué hacer con los fondos y elementos asociados",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .padding(10.dp)
                ) {
                    Column {
                        Text("CONTENIDO ACTUAL", color = SecondarySky, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(impactSummary, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Opción 1: Traspasar
                val isTransferSelected = selectedMode == DeleteResolutionMode.TRANSFER
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ContainerHigh)
                        .border(
                            width = if (isTransferSelected) 1.5.dp else 1.dp,
                            color = if (isTransferSelected) PrimaryLime else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = candidates.isNotEmpty()) {
                            selectedMode = DeleteResolutionMode.TRANSFER
                            confirmWriteOffChecked = false
                        }
                        .padding(12.dp)
                        .testTag("delete_mode_transfer_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isTransferSelected,
                                onClick = if (candidates.isNotEmpty()) {
                                    {
                                        selectedMode = DeleteResolutionMode.TRANSFER
                                        confirmWriteOffChecked = false
                                    }
                                } else null,
                                colors = RadioButtonDefaults.colors(selectedColor = PrimaryLime, unselectedColor = TextSecondary)
                            )
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(transferTitle, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(transferSubtitle, color = TextSecondary, fontSize = 11.sp)
                            }
                        }

                        if (candidates.isEmpty()) {
                            Text(
                                "No hay otro destino disponible para traspasar. Crea otro primero o elige eliminación definitiva abajo.",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        } else if (isTransferSelected && selectedCandidate != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CardCerulean)
                                    .clickable { showTargetDropdown = true }
                                    .padding(10.dp)
                                    .testTag("delete_transfer_target_selector")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(selectedCandidate.label, color = PrimaryLime, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        Text(selectedCandidate.subtitle, color = TextSecondary, fontSize = 11.sp)
                                    }
                                    Text("▾", color = TextSecondary, fontSize = 14.sp)
                                }
                                DropdownMenu(
                                    expanded = showTargetDropdown,
                                    onDismissRequest = { showTargetDropdown = false },
                                    modifier = Modifier.background(ContainerHigh)
                                ) {
                                    candidates.forEach { cand ->
                                        DropdownMenuItem(
                                            text = {
                                                Column {
                                                    Text(cand.label, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                    Text(cand.subtitle, color = TextSecondary, fontSize = 11.sp)
                                                }
                                            },
                                            onClick = {
                                                selectedTargetId = cand.id
                                                showTargetDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Opción 2: Eliminación definitiva (el dinero ya no existe)
                val isWriteOffSelected = selectedMode == DeleteResolutionMode.WRITE_OFF
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ContainerHigh)
                        .border(
                            width = if (isWriteOffSelected) 1.5.dp else 1.dp,
                            color = if (isWriteOffSelected) DebtAlertRed else Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { selectedMode = DeleteResolutionMode.WRITE_OFF }
                        .padding(12.dp)
                        .testTag("delete_mode_writeoff_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = isWriteOffSelected,
                                onClick = { selectedMode = DeleteResolutionMode.WRITE_OFF },
                                colors = RadioButtonDefaults.colors(selectedColor = DebtAlertRed, unselectedColor = TextSecondary)
                            )
                            Icon(Icons.Default.DeleteForever, contentDescription = null, tint = DebtAlertRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Eliminar definitivamente (el dinero ya no existe)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Registra una baja contable en el mes actual; el saldo se descontará de tu patrimonio y se eliminarán sus plantillas y pendientes.",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (isWriteOffSelected) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(DebtAlertRed.copy(alpha = 0.14f))
                                    .clickable { confirmWriteOffChecked = !confirmWriteOffChecked }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = confirmWriteOffChecked,
                                    onCheckedChange = { confirmWriteOffChecked = it },
                                    modifier = Modifier.testTag("delete_writeoff_confirm_checkbox"),
                                    colors = CheckboxDefaults.colors(checkedColor = DebtAlertRed, checkmarkColor = TextPrimary)
                                )
                                Text(
                                    "Confirmo dar de baja definitivamente $amountWarningLabel y borrar sus pendientes.",
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val targetId = if (selectedMode == DeleteResolutionMode.TRANSFER) selectedCandidate?.id else null
                    onConfirm(selectedMode, targetId)
                },
                enabled = canConfirm,
                modifier = Modifier.testTag("confirm_guided_delete_btn"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedMode == DeleteResolutionMode.WRITE_OFF) DebtAlertRed else PrimaryLime,
                    contentColor = if (selectedMode == DeleteResolutionMode.WRITE_OFF) TextPrimary else OnPrimaryDark
                )
            ) {
                Text(
                    if (selectedMode == DeleteResolutionMode.TRANSFER) "Traspasar y Eliminar" else "Confirmar Baja Definitiva",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
