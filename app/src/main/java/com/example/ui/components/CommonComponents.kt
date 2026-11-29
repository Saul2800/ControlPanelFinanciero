package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import kotlinx.coroutines.delay
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MovimientoEntity
import com.example.data.model.PeriodoContableEntity
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val LocalHideBalances = staticCompositionLocalOf { false }

fun FormatAmount(
    amount: Double,
    showDecimals: Boolean = true
): String {
    val formatter = NumberFormat.getNumberInstance(Locale("es", "MX")).apply {
        minimumFractionDigits = if (showDecimals) 2 else 0
        maximumFractionDigits = if (showDecimals) 2 else 0
    }
    return formatter.format(kotlin.math.abs(amount))
}

fun FormatCurrency(
    amount: Double,
    currency: String = "MXN",
    showDecimals: Boolean = true,
    includeSign: Boolean = false
): String {
    val formatted = FormatAmount(amount, showDecimals)
    val prefix = if (includeSign) {
        when {
            amount > 0 -> "+$"
            amount < 0 -> "-$"
            else -> "$"
        }
    } else if (amount < 0) "-$" else "$"
    return "$prefix$formatted"
}

@Composable
fun maskedCurrency(
    amount: Double,
    currency: String = "MXN",
    showDecimals: Boolean = true,
    includeSign: Boolean = false,
    ignorePrivacyMask: Boolean = false
): String {
    val hide = LocalHideBalances.current && !ignorePrivacyMask
    if (hide) {
        return when {
            includeSign && amount < 0 -> "-$•••••"
            includeSign && amount > 0 -> "+$•••••"
            amount < 0 -> "-$•••••"
            else -> "$•••••"
        }
    }
    return FormatCurrency(amount, currency, showDecimals, includeSign)
}

@Composable
fun PrivacyEyeButton(
    hideBalances: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onToggle,
        modifier = modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = if (hideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
            contentDescription = if (hideBalances) "Mostrar saldos" else "Ocultar saldos",
            tint = if (hideBalances) PrimaryLime else TextSecondary
        )
    }
}

private val MONTH_NAMES = listOf(
    "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
    "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
)

fun formatMesNombre(mesContable: String, uppercaseMonthOnly: Boolean = false): String {
    val parts = mesContable.split("-")
    if (parts.size != 2) return mesContable
    val year = parts[0]
    val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
    val monthName = MONTH_NAMES.getOrElse(monthIdx.coerceIn(0, 11)) { "Mes" }
    return if (uppercaseMonthOnly) monthName.uppercase() else "$monthName $year"
}

fun formatDiaMesCorto(mesContable: String, dia: Int): String {
    val parts = mesContable.split("-")
    val monthIdx = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
    val monthShort = MONTH_NAMES.getOrElse(monthIdx.coerceIn(0, 11)) { "Mes" }.take(3)
    return "%02d %s".format(dia.coerceIn(1, 31), monthShort)
}

fun shiftMesContable(mesContable: String, deltaMonths: Int): String {
    val parts = mesContable.split("-")
    if (parts.size != 2) return mesContable
    var year = parts[0].toIntOrNull() ?: return mesContable
    var month = (parts[1].toIntOrNull() ?: 1) + deltaMonths
    while (month > 12) {
        month -= 12
        year += 1
    }
    while (month < 1) {
        month += 12
        year -= 1
    }
    return "%04d-%02d".format(year, month)
}

fun getCurrentSystemMonth(): String {
    return SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
}

fun getSelectableMonths(
    currentMonth: String = getCurrentSystemMonth(),
    periodos: List<PeriodoContableEntity> = emptyList(),
    movimientos: List<MovimientoEntity> = emptyList()
): List<String> {
    val monthRegex = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
    val existing = buildSet {
        add(currentMonth)
        periodos.forEach { if (it.mesContable.matches(monthRegex)) add(it.mesContable) }
        movimientos.forEach { if (it.mesContable.matches(monthRegex)) add(it.mesContable) }
    }
    return existing.filter { it <= currentMonth }.sortedDescending()
}

fun getAvailableMonths(centerMes: String): List<String> {
    val current = getCurrentSystemMonth()
    return (-3..0).map { shiftMesContable(centerMes, it) }.filter { it <= current }
}

fun getAuraIcon(iconKey: String): ImageVector {
    return when (iconKey.lowercase()) {
        "bolt" -> Icons.Default.Bolt
        "shopping_cart" -> Icons.Default.ShoppingCart
        "home" -> Icons.Default.Home
        "directions_car" -> Icons.Default.DirectionsCar
        "restaurant" -> Icons.Default.Restaurant
        "medication" -> Icons.Default.Medication
        "local_hospital" -> Icons.Default.LocalHospital
        "wifi" -> Icons.Default.Wifi
        "work" -> Icons.Default.Work
        "trending_up" -> Icons.Default.TrendingUp
        "fact_check" -> Icons.Default.FactCheck
        "savings" -> Icons.Default.Savings
        "person" -> Icons.Default.Person
        "pets" -> Icons.Default.Pets
        "sports_esports" -> Icons.Default.SportsEsports
        "account_balance_wallet" -> Icons.Default.AccountBalanceWallet
        "folder_open" -> Icons.Default.FolderOpen
        else -> Icons.Default.Category
    }
}

@Composable
fun TabularMoneyText(
    amount: Double,
    modifier: Modifier = Modifier,
    color: Color = TextPrimary,
    fontSize: Int = 20,
    fontWeight: FontWeight = FontWeight.Bold,
    currency: String = "MXN",
    showDecimals: Boolean = true,
    includeSign: Boolean = false,
    ignorePrivacyMask: Boolean = false
) {
    Text(
        text = maskedCurrency(amount, currency, showDecimals, includeSign, ignorePrivacyMask),
        modifier = modifier,
        color = color,
        fontSize = fontSize.sp,
        fontWeight = fontWeight,
        fontFamily = FontFamily.SansSerif,
        style = TextStyle(fontFeatureSettings = "tnum")
    )
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(CardCerulean)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(ContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(22.dp))
            }
            Text(title, color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(subtitle, color = TextSecondary, fontSize = 12.sp, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime, contentColor = OnPrimaryDark),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(40.dp)
                ) {
                    Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private val DECIMAL_AMOUNT_REGEX = Regex("^\\d{0,9}(\\.\\d{0,2})?$")

fun sanitizeDecimalAmountValue(
    incoming: TextFieldValue,
    previous: TextFieldValue
): TextFieldValue {
    var normalized = incoming.text.replace(',', '.')
    if (normalized.startsWith(".")) {
        normalized = "0$normalized"
    }
    if (normalized.length > 1 && normalized.startsWith("0") && !normalized.startsWith("0.")) {
        val trimmed = normalized.trimStart('0')
        normalized = if (trimmed.isEmpty() || trimmed.startsWith(".")) "0$trimmed" else trimmed
    }
    if (!normalized.matches(DECIMAL_AMOUNT_REGEX)) {
        return previous
    }
    val adjustedSel = if (normalized != incoming.text) {
        TextRange(normalized.length)
    } else {
        TextRange(
            incoming.selection.start.coerceIn(0, normalized.length),
            incoming.selection.end.coerceIn(0, normalized.length)
        )
    }
    return incoming.copy(text = normalized, selection = adjustedSel)
}

@Composable
fun HeroAmountField(
    value: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    currency: String,
    modifier: Modifier = Modifier,
    prefix: String = "$",
    accentColor: Color = PrimaryLime,
    fontSizeSp: Int = 34,
    autoFocus: Boolean = true,
    autoFocusKey: Any? = Unit,
    testTag: String = "hero_amount_input",
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(autoFocus, autoFocusKey) {
        if (autoFocus) {
            delay(120)
            runCatching {
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null
        ) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    ) {
        Text(
            text = prefix,
            color = accentColor,
            fontSize = (fontSizeSp - 8).coerceAtLeast(18).sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        BasicTextField(
            value = value,
            onValueChange = { next ->
                onValueChange(sanitizeDecimalAmountValue(next, value))
            },
            singleLine = true,
            textStyle = TextStyle(
                color = TextPrimary,
                fontSize = fontSizeSp.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            cursorBrush = SolidColor(accentColor),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            ),
            modifier = Modifier
                .widthIn(min = 76.dp, max = 210.dp)
                .focusRequester(focusRequester)
                .testTag(testTag),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.text.isEmpty()) {
                        Text(
                            text = "0.00",
                            color = TextMuted,
                            fontSize = fontSizeSp.sp,
                            fontWeight = FontWeight.Bold,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                    innerTextField()
                }
            }
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = currency,
            color = TextSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
    }
}

