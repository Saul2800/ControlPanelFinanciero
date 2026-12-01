package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoriaEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.DuenoResumen
import com.example.data.model.MovimientoEntity
import com.example.data.model.PeriodoContableEntity
import com.example.data.model.PresupuestoResumen
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val InnerDarkContainer = Color(0xFF023C50)

@Composable
fun MovementDetailDialog(
    movimiento: MovimientoEntity,
    duenos: List<DuenoResumen>,
    cuentas: List<CuentaResumen>,
    presupuestos: List<PresupuestoResumen>,
    categorias: List<CategoriaEntity> = emptyList(),
    periodos: List<PeriodoContableEntity> = emptyList(),
    baseCurrency: String = "MXN",
    onDismiss: () -> Unit,
    onEditMovement: ((MovimientoEntity) -> Unit)? = null,
    onCancelMovement: (Long) -> Unit
) {
    var showConfirmCancel by remember { mutableStateOf(false) }

    val duenoOrig = duenos.find { it.dueno.id == movimiento.duenoOrigenId }?.dueno?.nombre
    val cuentaOrig = cuentas.find { it.cuenta.id == movimiento.cuentaOrigenId }?.cuenta
    val destOrig = presupuestos.find { it.destino.id == movimiento.destinoOrigenId }?.destino?.nombre

    val duenoDest = duenos.find { it.dueno.id == movimiento.duenoDestinoId }?.dueno?.nombre
    val cuentaDest = cuentas.find { it.cuenta.id == movimiento.cuentaDestinoId }?.cuenta
    val destDest = presupuestos.find { it.destino.id == movimiento.destinoDestinoId }?.destino?.nombre

    val categoriaName = categorias.find { it.id == movimiento.categoriaId }?.nombre

    val isGasto = movimiento.tipoMovimiento == "GASTO"
    val isIngreso = movimiento.tipoMovimiento == "INGRESO"
    val isPrestamo = movimiento.tipoMovimiento == "PRESTAMO_FAMILIAR"
    val isLiquidacion = movimiento.tipoMovimiento == "LIQUIDACION_PRESTAMO"
    val isReasignacion = movimiento.tipoMovimiento == "REASIGNACION"
    val isMovInterno = movimiento.tipoMovimiento == "MOVIMIENTO_INTERNO"
    val isClosedPeriod = isMesCerrado(movimiento.mesContable, periodos)
    val isEditable = !isClosedPeriod && movimiento.tipoMovimiento in setOf(
        "GASTO", "INGRESO", "MOVIMIENTO_INTERNO", "REASIGNACION", "PRESTAMO_FAMILIAR", "LIQUIDACION_PRESTAMO"
    )

    val (badgeIcon: ImageVector, badgeColor: Color, badgeLabel: String) = when {
        isGasto -> Triple(Icons.Default.ArrowUpward, DebtAlertRed, "Gasto")
        isIngreso -> Triple(Icons.Default.ArrowDownward, PrimaryLime, "Ingreso")
        isPrestamo -> Triple(Icons.Default.Handshake, PrimaryLime, "Préstamo")
        isLiquidacion -> Triple(Icons.Default.SwapHoriz, PrimaryLime, "Abono a Deuda")
        isReasignacion -> Triple(Icons.Default.SwapHoriz, SecondarySky, "Reasignación")
        isMovInterno -> Triple(Icons.Default.SwapHoriz, SecondarySky, "Transferencia")
        else -> Triple(Icons.Default.SwapHoriz, SecondarySky, movimiento.tipoMovimiento)
    }

    val rawAmount = movimiento.montoSalida ?: movimiento.montoEntrada ?: 0.0
    val currency = cuentaOrig?.moneda ?: cuentaDest?.moneda ?: baseCurrency

    if (showConfirmCancel) {
        AlertDialog(
            onDismissRequest = { showConfirmCancel = false },
            containerColor = CardCerulean,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("¿Cancelar este movimiento?", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Se realizará un 'Control Z' de esta operación:",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        when {
                            isGasto -> "Los ${maskedCurrency(rawAmount)} $currency regresarán automáticamente al dueño, cuenta y apartado de donde salieron."
                            isIngreso -> "Los ${maskedCurrency(rawAmount)} $currency se descontarán de la cuenta y apartado donde fueron depositados."
                            isPrestamo -> "Se revertirá el préstamo y se recalculará la deuda entre dueños correspondiente."
                            isLiquidacion -> "La liquidación quedará sin efecto y la deuda volverá a su estado pendiente anterior."
                            else -> "Los fondos regresarán exactamente a sus coordenadas de origen como si el movimiento nunca hubiera ocurrido."
                        },
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmCancel = false
                        onCancelMovement(movimiento.id)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DebtAlertRed, contentColor = TextPrimary),
                    modifier = Modifier.testTag("confirm_cancel_movement_btn")
                ) {
                    Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Sí, Cancelar (Deshacer)", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmCancel = false }) {
                    Text("Volver", color = TextSecondary)
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardCerulean,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(badgeIcon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Detalle del Movimiento", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(badgeLabel, color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isClosedPeriod) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("closed_period_readonly_banner"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Mes cerrado • Solo lectura (no editable ni eliminable)",
                            color = SecondarySky,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Header amount card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(InnerDarkContainer)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            movimiento.descripcion.ifBlank { badgeLabel },
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "${maskedCurrency(rawAmount)} $currency",
                            color = badgeColor,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            "${movimiento.fechaOperacion} • Periodo ${movimiento.mesContable}",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                        if (categoriaName != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ContainerHigh)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Categoría: $categoriaName", color = SecondarySky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Origen details
                if (duenoOrig != null || cuentaOrig != null || destOrig != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ContainerHigh)
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "ORIGEN",
                                color = if (isGasto) DebtAlertRed else SecondarySky,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            if (duenoOrig != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Dueño: $duenoOrig", color = TextPrimary, fontSize = 12.sp)
                                }
                            }
                            if (cuentaOrig != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cuenta: ${cuentaOrig.nombre} (${cuentaOrig.moneda})", color = TextPrimary, fontSize = 12.sp)
                                }
                            }
                            if (destOrig != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Apartado: $destOrig", color = TextPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Destino details (if present)
                if (duenoDest != null || cuentaDest != null || destDest != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ContainerHigh)
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "DESTINO",
                                color = PrimaryLime,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            if (duenoDest != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Dueño: $duenoDest", color = TextPrimary, fontSize = 12.sp)
                                }
                            }
                            if (cuentaDest != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AccountBalance, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cuenta: ${cuentaDest.nombre} (${cuentaDest.moneda})", color = TextPrimary, fontSize = 12.sp)
                                }
                            }
                            if (destDest != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Apartado: $destDest", color = TextPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!isClosedPeriod) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isEditable && onEditMovement != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onEditMovement(movimiento)
                            },
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("edit_movement_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Editar", color = SecondarySky, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    Button(
                        onClick = { showConfirmCancel = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DebtAlertRed,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("open_cancel_movement_confirm_btn")
                    ) {
                        Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Deshacer", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = TextSecondary)
            }
        }
    )
}
