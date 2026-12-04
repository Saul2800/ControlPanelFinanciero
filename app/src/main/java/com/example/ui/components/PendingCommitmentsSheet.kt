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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CompromisoMesEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.DuenoResumen
import com.example.data.model.PresupuestoResumen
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

@Composable
fun PendingCommitmentsSheet(
    mesContable: String,
    compromisos: List<CompromisoMesEntity>,
    overdueCompromisos: List<CompromisoMesEntity> = emptyList(),
    duenos: List<DuenoResumen>,
    cuentas: List<CuentaResumen>,
    presupuestos: List<PresupuestoResumen>,
    baseCurrency: String,
    paridadUsdMxn: Double,
    onDismiss: () -> Unit,
    onPayCommitment: (Long) -> Unit,
    onOpenTemplates: () -> Unit
) {
    val pending = compromisos
        .filter { it.estado == "PENDIENTE" }
        .sortedBy { it.diaVencimiento }
    val overdue = overdueCompromisos
        .filter { it.estado == "PENDIENTE" && it.mesContable < mesContable }
        .sortedWith(compareBy({ it.mesContable }, { it.diaVencimiento }))
    val allPending = overdue + pending

    val cuentasMap = cuentas.associateBy { it.cuenta.id }
    val duenosMap = duenos.associateBy { it.dueno.id }
    val presupuestosMap = presupuestos.associateBy { it.destino.id }

    val totalPendienteBase = allPending.sumOf { comp ->
        val cur = cuentasMap[comp.cuentaId]?.cuenta?.moneda ?: baseCurrency
        when {
            cur == "USD" && baseCurrency == "MXN" -> comp.montoEsperado * paridadUsdMxn
            cur == "MXN" && baseCurrency == "USD" && paridadUsdMxn > 0 -> comp.montoEsperado / paridadUsdMxn
            else -> comp.montoEsperado
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("pending_commitments_sheet")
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
            Column {
                Text("Gastos Pendientes", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    buildString {
                        append("${formatMesNombre(mesContable)} • ${pending.size} del mes")
                        if (overdue.isNotEmpty()) append(" • ${overdue.size} atrasado(s)")
                    },
                    color = TextSecondary,
                    fontSize = 12.sp
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (allPending.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.CheckCircle,
                title = "¡Todo al día este mes!",
                subtitle = "No tienes gastos fijos pendientes por pagar en ${formatMesNombre(mesContable)}.",
                actionLabel = "Administrar Plantillas",
                onAction = onOpenTemplates
            )
            Spacer(modifier = Modifier.height(8.dp))
            return@Column
        }

        // Total pendiente resumen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "TOTAL COMPROMETIDO",
                        color = TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        "${maskedCurrency(totalPendienteBase)} $baseCurrency",
                        color = PrimaryLime,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        "${allPending.size} pendientes",
                        color = if (overdue.isNotEmpty()) DebtAlertRed else SecondarySky,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (overdue.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "REZAGADOS DE MESES ANTERIORES (SE REGISTRAN CON FECHA DE HOY)",
                color = DebtAlertRed,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            allPending.forEach { comp ->
                val isOverdue = comp.mesContable < mesContable
                val icon = when {
                    comp.nombre.contains("CFE", ignoreCase = true) -> Icons.Default.Bolt
                    comp.nombre.contains("Internet", ignoreCase = true) -> Icons.Default.Wifi
                    else -> Icons.Default.CreditCard
                }
                val duenoNombre = duenosMap[comp.duenoId]?.dueno?.nombre
                val cuentaRes = cuentasMap[comp.cuentaId]
                val cuentaObj = cuentaRes?.cuenta
                val isCuentaEnabled = cuentaRes?.isHabilitadaPara(comp.duenoId) == true
                val presNombre = presupuestosMap[comp.destinoId]?.destino?.nombre
                val currency = cuentaObj?.moneda ?: baseCurrency

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isOverdue) DebtAlertContainer else CardCerulean)
                        .border(
                            1.dp,
                            if (isOverdue) DebtAlertRed.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.1f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp)
                        .testTag("pending_sheet_item_${comp.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(ContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    icon,
                                    contentDescription = null,
                                    tint = when {
                                        !isCuentaEnabled -> TextMuted
                                        isOverdue -> DebtAlertRed
                                        else -> PrimaryLime
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        comp.nombre,
                                        color = TextPrimary,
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
                                            .background(if (isOverdue) DebtAlertRed.copy(alpha = 0.22f) else ContainerHigh)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            if (isOverdue) "Rezagado • ${formatMesNombre(comp.mesContable)}"
                                            else formatDiaMesCorto(comp.mesContable, comp.diaVencimiento),
                                            color = if (isOverdue) DebtAlertRed else TextSecondary,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    "${maskedCurrency(comp.montoEsperado)} $currency",
                                    color = if (isCuentaEnabled) PrimaryLime else TextMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                val cuentaLabel = cuentaObj?.let {
                                    if (isCuentaEnabled) it.nombre else "${it.nombre} (Desactivada)"
                                }
                                val detailLine = listOfNotNull(
                                    duenoNombre,
                                    cuentaLabel,
                                    presNombre
                                ).joinToString(" • ")
                                if (detailLine.isNotEmpty()) {
                                    Text(
                                        detailLine,
                                        color = TextMuted,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Button(
                            onClick = { onPayCommitment(comp.id) },
                            enabled = isCuentaEnabled,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryLime,
                                contentColor = OnPrimaryDark,
                                disabledContainerColor = ContainerHigh,
                                disabledContentColor = TextMuted
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("sheet_pay_commitment_${comp.id}")
                        ) {
                            Text(
                                when {
                                    !isCuentaEnabled -> "Inactiva"
                                    isOverdue -> "Pagar hoy"
                                    else -> "Pagar"
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        TextButton(
            onClick = onOpenTemplates,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("pending_sheet_templates_btn")
        ) {
            Icon(Icons.Default.Repeat, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                "Administrar plantillas de gastos fijos",
                color = SecondarySky,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
