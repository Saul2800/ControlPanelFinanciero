package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CuentaResumen
import com.example.data.model.isHabilitadaPara
import com.example.data.model.isVisiblePara
import com.example.data.model.saldoPara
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
fun VisibleAccountsSheet(
    cuentas: List<CuentaResumen>,
    duenoId: Long? = null,
    duenoNombre: String? = null,
    paridadUsdMxn: Double,
    baseCurrency: String = "MXN",
    onDismiss: () -> Unit,
    onApply: (Map<Long, Boolean>) -> Unit
) {
    val selectionMap = remember(cuentas, duenoId) {
        mutableStateMapOf<Long, Boolean>().apply {
            cuentas.forEach {
                put(it.cuenta.id, it.isHabilitadaPara(duenoId) && it.isVisiblePara(duenoId))
            }
        }
    }

    val rate = if (paridadUsdMxn > 0.0) paridadUsdMxn else 20.45
    fun toBase(amount: Double, moneda: String): Double = when {
        moneda == baseCurrency -> amount
        moneda == "USD" && baseCurrency == "MXN" -> amount * rate
        moneda == "MXN" && baseCurrency == "USD" -> amount / rate
        moneda == "EUR" && baseCurrency == "MXN" -> amount * rate
        moneda == "MXN" && baseCurrency == "EUR" -> amount / rate
        else -> amount
    }

    val activeCount = cuentas.count { it.isHabilitadaPara(duenoId) && selectionMap[it.cuenta.id] == true }
    val calculatedTotal = cuentas.sumOf { c ->
        if (c.isHabilitadaPara(duenoId) && selectionMap[c.cuenta.id] == true) {
            toBase(c.saldoPara(duenoId), c.cuenta.moneda)
        } else 0.0
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("visible_accounts_sheet")
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(40.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f))
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardCerulean),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = SecondarySky,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = if (duenoNombre != null) "Cuentas Sumadas • $duenoNombre" else "Cuentas Sumadas",
                        color = TextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Solo afecta el total global; tus apartados mantienen su monto.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Accounts List
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(cuentas, key = { it.cuenta.id }) { c ->
                val isEnabled = c.isHabilitadaPara(duenoId)
                val isChecked = isEnabled && (selectionMap[c.cuenta.id] ?: false)
                val isShared = c.desglosePorDueno.size > 1
                val displayAmount = c.saldoPara(duenoId)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isEnabled) ContainerHigh else ContainerHigh.copy(alpha = 0.45f))
                        .clickable(enabled = isEnabled) {
                            selectionMap[c.cuenta.id] = !isChecked
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("visible_account_row_${c.cuenta.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        val icon = when (c.cuenta.tipo) {
                            "EFECTIVO" -> Icons.Default.Payments
                            "AHORRO" -> Icons.Default.Savings
                            else -> Icons.Default.AccountBalance
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardCerulean.copy(alpha = if (isEnabled) 1f else 0.35f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = if (isEnabled) SecondarySky else TextMuted, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = c.cuenta.nombre,
                                    color = if (isEnabled) TextPrimary else TextMuted,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CardCerulean.copy(alpha = if (isEnabled) 1f else 0.35f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = c.cuenta.moneda,
                                        color = if (isEnabled) SecondarySky else TextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            val typeLabel = if (c.cuenta.tipo == "BANCO") "Operativa" else c.cuenta.tipo.lowercase().replaceFirstChar { it.uppercase() }
                            val statusText = when {
                                !isEnabled -> "$typeLabel • Desactivada"
                                isShared && duenoId != null -> "Tu parte • Total: ${maskedCurrency(c.saldoFisico, c.cuenta.moneda)}"
                                else -> typeLabel
                            }
                            Text(
                                text = statusText,
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        TabularMoneyText(
                            amount = displayAmount,
                            currency = c.cuenta.moneda,
                            color = if (isEnabled) TextPrimary else TextMuted,
                            fontSize = 14
                        )
                        if (c.cuenta.moneda != baseCurrency) {
                            Text(
                                text = "≈ ${maskedCurrency(toBase(displayAmount, c.cuenta.moneda), baseCurrency)}",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Checkbox(
                        checked = isChecked,
                        enabled = isEnabled,
                        onCheckedChange = { if (isEnabled) selectionMap[c.cuenta.id] = it },
                        colors = CheckboxDefaults.colors(
                            checkedColor = PrimaryLime,
                            checkmarkColor = OnPrimaryDark,
                            uncheckedColor = TextMuted,
                            disabledUncheckedColor = TextMuted.copy(alpha = 0.4f)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Total Summary
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(PrimaryLime)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Cuentas activas: $activeCount de ${cuentas.size}",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = "SALDO CALCULADO",
                color = SecondarySky,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            TabularMoneyText(
                amount = calculatedTotal,
                color = TextPrimary,
                fontSize = 24,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = baseCurrency,
                color = TextSecondary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Text(
            text = "(Incluyendo fondos de inversión y divisas convertidas en tu total acumulado).",
            color = TextMuted,
            fontSize = 11.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
            ) {
                Text("Cancelar")
            }
            Button(
                onClick = { onApply(selectionMap.toMap()) },
                modifier = Modifier
                    .weight(1.5f)
                    .height(48.dp)
                    .testTag("visible_accounts_apply_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryLime,
                    contentColor = OnPrimaryDark
                )
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Aplicar Selección", fontWeight = FontWeight.Bold)
            }
        }
    }
}
