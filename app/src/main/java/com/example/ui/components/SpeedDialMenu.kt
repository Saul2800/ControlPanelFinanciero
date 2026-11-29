package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SpeedDialOverlay(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    onSelectGastoRapido: () -> Unit,
    onSelectGastoFijo: () -> Unit,
    onSelectIngreso: () -> Unit,
    onSelectMoverReasignar: () -> Unit,
    onSelectCuadrar: () -> Unit
) {
    AnimatedVisibility(
        visible = isOpen,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.75f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 80.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Gasto Rápido
                SpeedDialItem(
                    title = "Gasto Rápido",
                    subtitle = "Registrar gasto",
                    icon = Icons.Default.TrendingDown,
                    iconBg = PrimaryLime,
                    iconTint = OnPrimaryDark,
                    onClick = onSelectGastoRapido
                )

                // 2. Gasto Fijo
                SpeedDialItem(
                    title = "Gasto Fijo",
                    subtitle = "Administrar plantillas y pagos",
                    icon = Icons.Default.Repeat,
                    iconBg = ContainerHigh,
                    iconTint = PrimaryLime,
                    onClick = onSelectGastoFijo
                )

                // 3. Ingreso
                SpeedDialItem(
                    title = "Ingreso",
                    subtitle = "Ingresar dinero a cuentas",
                    icon = Icons.Default.CallSplit,
                    iconBg = ContainerHigh,
                    iconTint = PrimaryLime,
                    onClick = onSelectIngreso
                )

                // 4. Mover / Préstamo
                SpeedDialItem(
                    title = "Mover / Préstamo",
                    subtitle = "Transferir, reasignar o prestar",
                    icon = Icons.Default.SwapHoriz,
                    iconBg = ContainerHigh,
                    iconTint = SecondarySky,
                    onClick = onSelectMoverReasignar
                )

                // 5. Cuadrar
                SpeedDialItem(
                    title = "Cuadrar",
                    subtitle = "Cuadrar físico con registros",
                    icon = Icons.Default.FactCheck,
                    iconBg = CardCerulean,
                    iconTint = SecondarySky,
                    onClick = onSelectCuadrar
                )
            }

            // Central Dismiss FAB
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(PrimaryLime)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = Color.White)
                            ) { onDismiss() }
                            .testTag("speed_dial_close_fab"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Cerrar menú",
                            tint = OnPrimaryDark,
                            modifier = Modifier
                                .size(28.dp)
                                .rotate(45f)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "TOCA PARA CERRAR",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SpeedDialItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .testTag("speed_dial_item_${title.lowercase().replace(" ", "_")}")
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(CardCerulean)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
