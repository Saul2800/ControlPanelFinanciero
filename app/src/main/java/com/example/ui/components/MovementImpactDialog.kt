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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.PendingMovementAction

@Composable
fun MovementImpactDoubleConfirmDialog(
    pendingAction: PendingMovementAction,
    onDismiss: () -> Unit,
    onConfirmForce: () -> Unit
) {
    var step by remember(pendingAction) { mutableIntStateOf(1) }
    val preview = pendingAction.preview
    val negativeImpacts = preview.impacts.filter { it.isNegativeWarning }
    val allImpacts = preview.impacts
    val actionVerb = when (pendingAction) {
        is PendingMovementAction.Edit -> "editar"
        is PendingMovementAction.Cancel -> "cancelar"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardCerulean,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        modifier = Modifier.testTag("movement_impact_double_confirm_dialog"),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = DebtAlertRed,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = if (step == 1) "Advertencia de Saldo Negativo" else "Confirmación Final (Paso 2/2)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = if (step == 1) "Revisa cómo afectará a cuentas y dueños" else "Doble aceptación requerida para continuar",
                        fontSize = 11.sp,
                        color = if (step == 1) SecondarySky else DebtAlertRed,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (step == 1) {
                        "Al $actionVerb este movimiento, ${negativeImpacts.size} registro(s) quedarían con saldo insuficiente o negativo:"
                    } else {
                        "Estás por autorizar explícitamente un saldo negativo al $actionVerb este movimiento. Verifica por última vez:"
                    },
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                val displayImpacts = if (negativeImpacts.isNotEmpty() && step == 2) negativeImpacts else allImpacts
                displayImpacts.forEach { impact ->
                    val highlightColor = if (impact.isNegativeWarning) DebtAlertRed else PrimaryLime
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(ContainerHigh)
                            .border(
                                width = 1.dp,
                                color = if (impact.isNegativeWarning) DebtAlertRed.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${impact.duenoNombre} • ${impact.cuentaNombre}",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (!impact.destinoNombre.isNullOrBlank()) {
                                Text(
                                    text = "Apartado: ${impact.destinoNombre}",
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${maskedCurrency(impact.saldoAntes, ignorePrivacyMask = true)} ${impact.moneda}",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "cambia a",
                                    tint = highlightColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${maskedCurrency(impact.saldoDespues, ignorePrivacyMask = true)} ${impact.moneda}",
                                    color = highlightColor,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (step == 2) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DebtAlertRed.copy(alpha = 0.16f))
                            .border(1.dp, DebtAlertRed.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Esta operación modificará el libro mayor dejando saldo negativo y quedará registrada en la auditoría histórica con doble aceptación.",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = { step = 2 },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryLime,
                        contentColor = OnPrimaryDark
                    ),
                    modifier = Modifier.testTag("double_confirm_step1_btn")
                ) {
                    Text("Entiendo, continuar", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onConfirmForce,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DebtAlertRed,
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier.testTag("double_confirm_step2_btn")
                ) {
                    Text("Confirmar definitivamente", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("double_confirm_cancel_btn")
            ) {
                Text("Cancelar", color = TextSecondary)
            }
        }
    )
}
