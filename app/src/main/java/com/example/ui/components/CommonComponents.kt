package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalBar
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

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

fun getTodayDateStr(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

fun defaultDateForMes(mesContable: String): String {
    val today = getTodayDateStr()
    if (!mesContable.matches(Regex("^\\d{4}-(0[1-9]|1[0-2])$"))) return today
    if (mesContable == getCurrentSystemMonth()) return today
    val parts = mesContable.split("-")
    val year = parts[0].toIntOrNull() ?: return today
    val month = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12)
    val todayDay = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
    val cal = Calendar.getInstance().apply {
        set(Calendar.YEAR, year)
        set(Calendar.MONTH, month - 1)
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val day = todayDay.coerceIn(1, maxDay)
    return "%04d-%02d-%02d".format(year, month, day)
}

fun dateStrToUtcMillis(fecha: String): Long {
    val utc = TimeZone.getTimeZone("UTC")
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = utc
        isLenient = false
    }
    val parsed = runCatching { sdf.parse(fecha) }.getOrNull()
    if (parsed != null) return parsed.time
    val todayLocal = getTodayDateStr()
    return runCatching { sdf.parse(todayLocal)?.time }.getOrNull() ?: System.currentTimeMillis()
}

fun utcMillisToDateStr(utcMillis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    return sdf.format(Date(utcMillis))
}

fun formatAuraDateLabel(fecha: String): String {
    val today = getTodayDateStr()
    val calYesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val yesterday = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(calYesterday.time)
    val parts = fecha.split("-")
    if (parts.size != 3) return fecha
    val year = parts[0]
    val monthIdx = ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11)
    val day = parts[2].toIntOrNull() ?: 1
    val monthShort = MONTH_NAMES[monthIdx].take(3).lowercase(Locale("es", "MX"))
    return when (fecha) {
        today -> "Hoy, $day $monthShort"
        yesterday -> "Ayer, $day $monthShort"
        else -> "$day $monthShort $year"
    }
}

fun latestClosedMonth(periodos: List<PeriodoContableEntity>): String? =
    periodos.filter { it.estado == "CERRADO" }.maxOfOrNull { it.mesContable }

fun isMesCerrado(mesContable: String, periodos: List<PeriodoContableEntity>): Boolean {
    if (!mesContable.matches(Regex("^\\d{4}-(0[1-9]|1[0-2])$"))) return false
    if (periodos.any { it.mesContable == mesContable && it.estado == "CERRADO" }) return true
    val latestClosed = latestClosedMonth(periodos)
    return latestClosed != null && mesContable <= latestClosed
}

fun defaultOpenDateForMes(mesContable: String, periodos: List<PeriodoContableEntity>): String {
    if (!isMesCerrado(mesContable, periodos)) return defaultDateForMes(mesContable)
    val currentMes = getCurrentSystemMonth()
    if (!isMesCerrado(currentMes, periodos)) return getTodayDateStr()
    val latestClosed = latestClosedMonth(periodos)
    return if (latestClosed != null) {
        defaultDateForMes(shiftMesContable(latestClosed, 1))
    } else {
        getTodayDateStr()
    }
}

@Composable
fun rememberDismissKeyboard(): () -> Unit {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    return remember(focusManager, keyboardController) {
        {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraDatePickerChip(
    selectedDate: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    periodos: List<PeriodoContableEntity> = emptyList(),
    maxAllowedMonth: String = getCurrentSystemMonth(),
    enabled: Boolean = true,
    testTag: String = "date_picker_chip",
    onBeforeOpen: () -> Unit = {}
) {
    val dismissKeyboard = rememberDismissKeyboard()
    var showPicker by remember { mutableStateOf(false) }

    val effectiveMaxMonth = remember(maxAllowedMonth, selectedDate) {
        val current = getCurrentSystemMonth()
        maxOf(maxAllowedMonth, current)
    }

    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (enabled) CardCerulean else ContainerHigh.copy(alpha = 0.6f))
            .border(
                1.dp,
                if (enabled) SecondarySky.copy(alpha = 0.4f) else TextMuted.copy(alpha = 0.25f),
                RoundedCornerShape(20.dp)
            )
            .clickable(enabled = enabled) {
                dismissKeyboard()
                onBeforeOpen()
                showPicker = true
            }
            .padding(horizontal = 12.dp, vertical = 7.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.CalendarToday,
                contentDescription = if (enabled) "Cambiar fecha" else "Fecha bloqueada",
                tint = if (enabled) SecondarySky else TextMuted,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = formatAuraDateLabel(selectedDate),
                color = if (enabled) TextPrimary else TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (enabled) {
                Spacer(modifier = Modifier.width(2.dp))
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
            }
        }
    }

    if (showPicker && enabled) {
        val minSelectableYear = remember(periodos) {
            latestClosedMonth(periodos)?.take(4)?.toIntOrNull() ?: 2000
        }
        val maxSelectableYear = remember(effectiveMaxMonth) {
            effectiveMaxMonth.take(4).toIntOrNull() ?: 2100
        }
        val selectableDates = remember(periodos, effectiveMaxMonth, minSelectableYear, maxSelectableYear) {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val dateStr = utcMillisToDateStr(utcTimeMillis)
                    val mes = if (dateStr.length >= 7) dateStr.substring(0, 7) else return true
                    return !isMesCerrado(mes, periodos) && mes <= effectiveMaxMonth
                }

                override fun isSelectableYear(year: Int): Boolean {
                    return year in minSelectableYear..maxSelectableYear
                }
            }
        }
        val initialMillis = remember(selectedDate, periodos) {
            val safeDate = if (isMesCerrado(selectedDate.take(7), periodos)) {
                defaultOpenDateForMes(effectiveMaxMonth, periodos)
            } else {
                selectedDate
            }
            dateStrToUtcMillis(safeDate)
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            yearRange = minSelectableYear..maxSelectableYear,
            selectableDates = selectableDates
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            colors = DatePickerDefaults.colors(containerColor = CardCerulean),
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = utcMillisToDateStr(millis)
                            val pickedMes = picked.take(7)
                            if (!isMesCerrado(pickedMes, periodos) && pickedMes <= effectiveMaxMonth) {
                                onDateSelected(picked)
                            }
                        }
                        showPicker = false
                    },
                    modifier = Modifier.testTag("${testTag}_confirm")
                ) {
                    Text("Seleccionar", color = PrimaryLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = CardCerulean,
                    titleContentColor = TextSecondary,
                    headlineContentColor = TextPrimary,
                    weekdayContentColor = TextMuted,
                    subheadContentColor = TextSecondary,
                    yearContentColor = TextPrimary,
                    currentYearContentColor = PrimaryLime,
                    selectedYearContentColor = OnPrimaryDark,
                    selectedYearContainerColor = PrimaryLime,
                    dayContentColor = TextPrimary,
                    disabledDayContentColor = TextMuted.copy(alpha = 0.3f),
                    selectedDayContentColor = OnPrimaryDark,
                    selectedDayContainerColor = PrimaryLime,
                    todayContentColor = SecondarySky,
                    todayDateBorderColor = SecondarySky,
                    navigationContentColor = TextPrimary
                )
            )
        }
    }
}

data class AuraIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

val AURA_ICON_CATALOG: List<AuraIconOption> = listOf(
    AuraIconOption("shopping_cart", "Súper", Icons.Default.ShoppingCart),
    AuraIconOption("shopping_bag", "Compras", Icons.Default.ShoppingBag),
    AuraIconOption("restaurant", "Comida", Icons.Default.Restaurant),
    AuraIconOption("coffee", "Café", Icons.Default.Coffee),
    AuraIconOption("local_bar", "Bebidas", Icons.Default.LocalBar),
    AuraIconOption("cake", "Postres", Icons.Default.Cake),
    AuraIconOption("home", "Hogar", Icons.Default.Home),
    AuraIconOption("chair", "Muebles", Icons.Default.Chair),
    AuraIconOption("checkroom", "Ropa", Icons.Default.Checkroom),
    AuraIconOption("cleaning_services", "Limpieza", Icons.Default.CleaningServices),
    AuraIconOption("bolt", "Luz", Icons.Default.Bolt),
    AuraIconOption("water_drop", "Agua", Icons.Default.WaterDrop),
    AuraIconOption("wifi", "Internet", Icons.Default.Wifi),
    AuraIconOption("phone_android", "Celular", Icons.Default.PhoneAndroid),
    AuraIconOption("subscriptions", "Suscripciones", Icons.Default.Subscriptions),
    AuraIconOption("handyman", "Reparaciones", Icons.Default.Handyman),
    AuraIconOption("directions_car", "Auto", Icons.Default.DirectionsCar),
    AuraIconOption("local_gas_station", "Gasolina", Icons.Default.LocalGasStation),
    AuraIconOption("directions_bus", "Transporte", Icons.Default.DirectionsBus),
    AuraIconOption("flight", "Viajes", Icons.Default.Flight),
    AuraIconOption("hotel", "Hospedaje", Icons.Default.Hotel),
    AuraIconOption("local_hospital", "Salud", Icons.Default.LocalHospital),
    AuraIconOption("medication", "Farmacia", Icons.Default.Medication),
    AuraIconOption("fitness_center", "Gimnasio", Icons.Default.FitnessCenter),
    AuraIconOption("spa", "Bienestar", Icons.Default.Spa),
    AuraIconOption("pets", "Mascotas", Icons.Default.Pets),
    AuraIconOption("child_care", "Familia", Icons.Default.ChildCare),
    AuraIconOption("school", "Educación", Icons.Default.School),
    AuraIconOption("menu_book", "Libros", Icons.Default.MenuBook),
    AuraIconOption("sports_esports", "Ocio", Icons.Default.SportsEsports),
    AuraIconOption("movie", "Cine", Icons.Default.Movie),
    AuraIconOption("music_note", "Música", Icons.Default.MusicNote),
    AuraIconOption("gift", "Regalos", Icons.Default.CardGiftcard),
    AuraIconOption("savings", "Ahorro", Icons.Default.Savings),
    AuraIconOption("work", "Trabajo", Icons.Default.Work),
    AuraIconOption("trending_up", "Inversión", Icons.Default.TrendingUp),
    AuraIconOption("account_balance_wallet", "Efectivo", Icons.Default.AccountBalanceWallet),
    AuraIconOption("credit_card", "Tarjetas", Icons.Default.CreditCard),
    AuraIconOption("receipt_long", "Recibos", Icons.Default.ReceiptLong),
    AuraIconOption("folder_open", "Apartado", Icons.Default.FolderOpen),
    AuraIconOption("more", "Otros", Icons.Default.MoreHoriz)
)

private val AURA_ICON_MAP: Map<String, ImageVector> = AURA_ICON_CATALOG.associate { it.key to it.icon } + mapOf(
    "fact_check" to Icons.Default.FactCheck,
    "person" to Icons.Default.Person,
    "tag" to Icons.Default.Category
)

fun getAuraIcon(iconKey: String): ImageVector {
    return AURA_ICON_MAP[iconKey.lowercase()] ?: Icons.Default.Category
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuraIconPicker(
    selectedIcon: String,
    onSelectIcon: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "ÍCONO TÁCTIL"
) {
    val dismissKeyboard = rememberDismissKeyboard()
    var showAll by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ContainerHigh)
                    .clickable {
                        dismissKeyboard()
                        showAll = !showAll
                    }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("icon_picker_expand_toggle"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (showAll) "Ocultar" else "Ver todos (${AURA_ICON_CATALOG.size})",
                    color = SecondarySky,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(2.dp))
                Icon(
                    imageVector = if (showAll) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = SecondarySky,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (showAll) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AURA_ICON_CATALOG.forEach { option ->
                    val isSel = selectedIcon == option.key
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) PrimaryLime else CardCerulean)
                            .border(
                                width = 1.dp,
                                color = if (isSel) PrimaryLime else Color.White.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                dismissKeyboard()
                                onSelectIcon(option.key)
                            }
                            .testTag("icon_option_${option.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = option.label,
                            tint = if (isSel) OnPrimaryDark else TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        } else {
            val pairedColumns = remember { AURA_ICON_CATALOG.chunked(2) }
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(pairedColumns) { pair ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { option ->
                            val isSel = selectedIcon == option.key
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) PrimaryLime else CardCerulean)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSel) PrimaryLime else Color.White.copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        dismissKeyboard()
                                        onSelectIcon(option.key)
                                    }
                                    .testTag("icon_option_${option.key}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.label,
                                    tint = if (isSel) OnPrimaryDark else TextSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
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
    enabled: Boolean = true,
    testTag: String = "hero_amount_input",
    focusRequester: FocusRequester = remember { FocusRequester() }
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var hasAutoFocused by remember { mutableStateOf(false) }

    LaunchedEffect(autoFocus, enabled) {
        if (enabled && autoFocus && !hasAutoFocused) {
            hasAutoFocused = true
            if (value.text.isEmpty()) {
                delay(120)
                runCatching {
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
            }
        }
    }

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier.clickable(
            enabled = enabled,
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
                if (enabled) {
                    onValueChange(sanitizeDecimalAmountValue(next, value))
                }
            },
            enabled = enabled,
            readOnly = !enabled,
            singleLine = true,
            textStyle = TextStyle(
                color = if (enabled) TextPrimary else TextSecondary,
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
                    hasAutoFocused = true
                    focusManager.clearFocus(force = true)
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

