package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.network.CloudflareSyncService
import com.example.ui.components.PrivacyEyeButton
import com.example.ui.components.formatMesNombre
import com.example.ui.components.maskedCurrency
import com.example.ui.components.shiftMesContable
import com.example.ui.theme.BaseSurfaceDark
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.ActiveSheet
import com.example.ui.viewmodel.AuraUiState
import com.example.ui.viewmodel.AuraViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: AuraUiState,
    viewModel: AuraViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val config = uiState.syncConfig

    var workerUrl by remember(config?.workerUrl) { mutableStateOf(config?.workerUrl ?: "") }
    var dbId by remember(config?.databaseId) { mutableStateOf(config?.databaseId ?: "") }
    var apiToken by remember(config?.apiSecretToken) { mutableStateOf(config?.apiSecretToken ?: "") }

    val divisaBase = config?.divisaBase ?: "MXN"
    val usdMxn = config?.paridadUsdMxn ?: 20.45
    val diaRecordatorio = config?.diaRecordatorioCierre ?: 30
    val syncAutomatica = config?.syncAutomatica ?: false

    var showDivisaMenu by remember { mutableStateOf(false) }
    var showRateDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showCloseMonthStep1 by remember { mutableStateOf(false) }
    var showCloseMonthStep2 by remember { mutableStateOf(false) }
    var pendingCloseTargetMes by remember(uiState.mesContable) { mutableStateOf(uiState.mesContable) }
    var confirmedIrreversible by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var showReloadDemoConfirmDialog by remember { mutableStateOf(false) }
    var showSqlDialog by remember { mutableStateOf(false) }

    val currentPeriodo = uiState.periodos.find { it.mesContable == uiState.mesContable }
    val periodoEstado = currentPeriodo?.estado ?: "ABIERTO"
    val isPeriodoCerrado = periodoEstado == "CERRADO"
    val oldestOpenMonth = uiState.oldestOpenMonth
    val hasEarlierOpenMonth = oldestOpenMonth != null && oldestOpenMonth < uiState.mesContable
    val nextMesNombre = formatMesNombre(shiftMesContable(uiState.mesContable, 1))
    val latestArqueoDiff = uiState.arqueos.firstOrNull()?.diferencia ?: 0.0

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.exportFullBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                    viewModel.showToast("Respaldo JSON guardado con éxito")
                } catch (e: Exception) {
                    viewModel.showToast("Error al guardar respaldo: ${e.message ?: "fallo de escritura"}")
                }
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val rawJson = context.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: ""
                    viewModel.importFullBackupJson(rawJson)
                } catch (e: Exception) {
                    viewModel.showToast("No se pudo leer el archivo seleccionado: ${e.message ?: "error"}")
                }
            }
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = { viewModel.pullToRefresh() },
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 80.dp)
                .testTag("settings_screen")
        ) {
            // App Bar Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Aura", color = PrimaryLime, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("Finance", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("CONFIGURACIÓN", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PrivacyEyeButton(
                        hideBalances = uiState.ocultarSaldos,
                        onToggle = { viewModel.toggleOcultarSaldos() },
                        testTag = "settings_privacy_eye_btn"
                    )
                    IconButton(onClick = { viewModel.executeCloudflareSync() }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Sincronizar",
                            tint = if (uiState.isSyncing) PrimaryLime else TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text("Ajustes Generales", color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("Preferencias globales, periodos contables y respaldo.", color = TextSecondary, fontSize = 12.sp)

            Spacer(modifier = Modifier.height(16.dp))

        // SISTEMA & PREFERENCIAS
        Text("SISTEMA & PREFERENCIAS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Divisa Base
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Divisa Base", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Ref: 1 USD ≈ ${"%.2f".format(usdMxn)} MXN", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ContainerHigh)
                            .clickable { showDivisaMenu = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("$divisaBase ($) ▾", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        DropdownMenu(
                            expanded = showDivisaMenu,
                            onDismissRequest = { showDivisaMenu = false },
                            modifier = Modifier.background(ContainerHigh)
                        ) {
                            listOf("MXN", "USD", "EUR").forEach { curr ->
                                DropdownMenuItem(
                                    text = { Text(curr, color = if (curr == divisaBase) PrimaryLime else TextPrimary) },
                                    onClick = {
                                        viewModel.updatePreferences(divisaBase = curr)
                                        showDivisaMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Tipo de Cambio Global
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showRateDialog = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.CurrencyExchange, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Tipo de Cambio Global (USD)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Aplica a conversiones y cuentas en USD", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ContainerHigh)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("$ ${"%.2f".format(usdMxn)}", color = PrimaryLime, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.Edit, contentDescription = "Editar paridad", tint = TextSecondary, modifier = Modifier.size(12.dp))
                        }
                    }
                }

                // Ocultar Saldos en Pantalla
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Ocultar Saldos en Pantalla", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Enmascara montos estilo bancario (•••••)", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Switch(
                        checked = uiState.ocultarSaldos,
                        onCheckedChange = { viewModel.setOcultarSaldos(it) },
                        modifier = Modifier.testTag("settings_hide_balances_switch"),
                        colors = SwitchDefaults.colors(checkedThumbColor = OnPrimaryDark, checkedTrackColor = PrimaryLime)
                    )
                }

                // Catálogo de Categorías
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.openSheet(ActiveSheet.ADMINISTRAR_CATEGORIAS) }
                        .padding(vertical = 4.dp)
                        .testTag("settings_manage_categories_btn"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Category, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Catálogo de Categorías", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text("Crea, edita iconos o reasigna antes de eliminar", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ContainerHigh)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${uiState.categorias.size} activas", color = PrimaryLime, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(Icons.Default.Edit, contentDescription = "Administrar categorías", tint = TextSecondary, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // PERIODOS & AUDITORÍA
        Text("PERIODOS & AUDITORÍA", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Cerrar mes", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "Bloquea los movimientos de ${formatMesNombre(uiState.mesContable)} para evitar cambios y prepara $nextMesNombre. Tus saldos no se mueven.",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .clickable { showReminderDialog = true }
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Día $diaRecordatorio de cada mes ✎", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(CardCerulean).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text("ALERTA MENSUAL", color = SecondarySky, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (!isPeriodoCerrado && hasEarlierOpenMonth && oldestOpenMonth != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DebtAlertRed.copy(alpha = 0.14f))
                            .border(1.dp, DebtAlertRed.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "${formatMesNombre(oldestOpenMonth)} sigue abierto. Ciérralo antes de cerrar ${formatMesNombre(uiState.mesContable)}.",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Button(
                            onClick = {
                                pendingCloseTargetMes = oldestOpenMonth
                                showCloseMonthStep1 = true
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrimaryLime,
                                contentColor = OnPrimaryDark
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().height(40.dp).testTag("close_oldest_open_month_btn")
                        ) {
                            Text(
                                "Cerrar ${formatMesNombre(oldestOpenMonth)} primero",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Text(
                    if (isPeriodoCerrado)
                        "Este mes está cerrado (${currentPeriodo?.fechaCierre ?: "Bloqueado"}). No se permiten cambios ni nuevos movimientos."
                    else
                        "Tus saldos quedan iguales; solo se bloquea la edición de este mes con doble confirmación.",
                    color = if (isPeriodoCerrado) SecondarySky else TextMuted,
                    fontSize = 10.sp
                )

                Button(
                    onClick = {
                        pendingCloseTargetMes = uiState.mesContable
                        showCloseMonthStep1 = true
                    },
                    enabled = !isPeriodoCerrado && !hasEarlierOpenMonth,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ContainerHigh,
                        contentColor = TextPrimary,
                        disabledContainerColor = ContainerHigh.copy(alpha = 0.5f),
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp).testTag("close_month_btn")
                ) {
                    if (isPeriodoCerrado) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mes Cerrado (Solo Lectura)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else if (hasEarlierOpenMonth && oldestOpenMonth != null) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cierra ${formatMesNombre(oldestOpenMonth)} primero", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    } else {
                        Text("Cerrar Mes (${formatMesNombre(uiState.mesContable)})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }

                // Cuadrar Cuentas Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .clickable { viewModel.openSheet(ActiveSheet.CUADRAR) }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.FactCheck, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Cuadrar Cuentas (${uiState.arqueos.size})", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "Último ajuste al cuadrar: ${maskedCurrency(latestArqueoDiff)}",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CardCerulean)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            if (kotlin.math.abs(latestArqueoDiff) < 0.01) "Todo Cuadrado" else "Revisar",
                            color = if (kotlin.math.abs(latestArqueoDiff) < 0.01) PrimaryLime else SecondarySky,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // DATOS & RESPALDOS
        Text("DATOS & RESPALDOS", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Exportar Respaldo Completo JSON
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .clickable {
                            exportJsonLauncher.launch("AuraFinance_Respaldo_${uiState.mesContable}.json")
                        }
                        .padding(12.dp)
                        .testTag("export_json_backup_btn"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Backup, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Exportar Respaldo Completo (JSON)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Copia integral de todas las tablas y saldos locales", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                }

                // Importar Respaldo Auditado JSON
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .clickable {
                            importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        }
                        .padding(12.dp)
                        .testTag("import_json_backup_btn"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.UploadFile, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Importar Respaldo Auditado (JSON)", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Text("Valida esquema e integridad antes de restaurar", color = TextMuted, fontSize = 10.sp)
                        }
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                }

                // Recargar / Reiniciar DB con confirmación
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showReloadDemoConfirmDialog = true },
                        modifier = Modifier.weight(1f).height(44.dp).testTag("reload_demo_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondarySky)
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Recargar Demo", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { showResetConfirmDialog = true },
                        modifier = Modifier.weight(1f).height(44.dp).testTag("reset_db_btn"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF8080))
                    ) {
                        Text("Reiniciar a Cero", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // INFRAESTRUCTURA & API (CLOUDFLARE D1)
        Text("INFRAESTRUCTURA & API", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Cloud, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Conexión Cloudflare D1", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(
                                config?.ultimaSincronizacion?.let { "Última sync: $it" }
                                    ?: "Base de datos propia en Cloudflare Worker + D1",
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                    val (statusLabel, statusColor) = when {
                        uiState.syncConnected == true -> "● Conectado" to PrimaryLime
                        uiState.syncConnected == false -> "● Error" to DebtAlertRed
                        workerUrl.isNotBlank() && apiToken.isNotBlank() -> "● Configurado" to SecondarySky
                        else -> "● Sin configurar" to TextMuted
                    }
                    Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(ContainerHigh).padding(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(statusLabel, color = statusColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Botón Schema SQL
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .clickable { showSqlDialog = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Code, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ver Schema SQL D1", color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Sync Automática", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Switch(
                            checked = syncAutomatica,
                            onCheckedChange = { viewModel.updatePreferences(syncAutomatica = it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = OnPrimaryDark, checkedTrackColor = PrimaryLime)
                        )
                    }
                }

                // Worker URL input
                OutlinedTextField(
                    value = workerUrl,
                    onValueChange = { workerUrl = it },
                    label = { Text("WORKER ENDPOINT URL", color = TextSecondary, fontSize = 10.sp) },
                    placeholder = { Text("https://tu-worker.workers.dev/api/v1", color = TextMuted, fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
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

                // Database ID
                OutlinedTextField(
                    value = dbId,
                    onValueChange = { dbId = it },
                    label = { Text("CLOUDFLARE DATABASE ID", color = TextSecondary, fontSize = 10.sp) },
                    placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx", color = TextMuted, fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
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

                // API Token
                OutlinedTextField(
                    value = apiToken,
                    onValueChange = { apiToken = it },
                    label = { Text("API SECRET TOKEN", color = TextSecondary, fontSize = 10.sp) },
                    placeholder = { Text("Token secreto configurado en Cloudflare Worker", color = TextMuted, fontSize = 12.sp) },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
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

                // Status message
                if (uiState.syncStatusMessage != null) {
                    Text(
                        uiState.syncStatusMessage,
                        color = if (uiState.syncConnected == false) DebtAlertRed else PrimaryLime,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.testCloudflareConnection(overrideUrl = workerUrl, overrideToken = apiToken) },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondarySky)
                    ) {
                        Text("Probar Conexión", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { viewModel.saveSyncConfig(workerUrl, dbId, apiToken, usdMxn) },
                        modifier = Modifier.weight(1f).height(44.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ContainerHigh, contentColor = PrimaryLime)
                    ) {
                        Text("Guardar Config", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Big Button Ejecutar Sincronización
                Button(
                    onClick = {
                        viewModel.saveSyncConfig(workerUrl, dbId, apiToken, usdMxn)
                        viewModel.executeCloudflareSync()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sync_cloudflare_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime, contentColor = OnPrimaryDark)
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (uiState.isSyncing) "Sincronizando..." else "Ejecutar Sincronización",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Version info
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("● AURAFINANCE V1.0", color = PrimaryLime, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Local-First SQLite + Cloudflare D1 Sync", color = TextMuted, fontSize = 10.sp)
        }
        }
    }

    // DIALOGS
    if (showRateDialog) {
        var rateText by remember { mutableStateOf("%.2f".format(usdMxn)) }
        AlertDialog(
            onDismissRequest = { showRateDialog = false },
            containerColor = BaseSurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Tipo de Cambio USD → MXN", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = rateText,
                    onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d{0,2}$"))) rateText = it },
                    label = { Text("Paridad (ej. 20.45)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CardCerulean,
                        unfocusedContainerColor = CardCerulean,
                        focusedBorderColor = PrimaryLime,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val parsed = rateText.toDoubleOrNull()
                    if (parsed != null && parsed > 0) {
                        viewModel.updatePreferences(paridadUsdMxn = parsed)
                    }
                    showRateDialog = false
                }) {
                    Text("Guardar", color = PrimaryLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRateDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (showReminderDialog) {
        var dayVal by remember { mutableIntStateOf(diaRecordatorio) }
        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            containerColor = BaseSurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Día de Recordatorio de Cierre", fontWeight = FontWeight.Bold) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(onClick = { if (dayVal > 1) dayVal-- }) {
                        Text("−", fontSize = 18.sp, color = TextPrimary)
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Día $dayVal", color = PrimaryLime, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.width(16.dp))
                    OutlinedButton(onClick = { if (dayVal < 31) dayVal++ }) {
                        Text("+", fontSize = 18.sp, color = TextPrimary)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updatePreferences(diaRecordatorioCierre = dayVal)
                    showReminderDialog = false
                }) {
                    Text("Guardar", color = PrimaryLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    val targetNextMesNombre = formatMesNombre(shiftMesContable(pendingCloseTargetMes, 1))

    if (showCloseMonthStep1) {
        AlertDialog(
            onDismissRequest = { showCloseMonthStep1 = false },
            containerColor = BaseSurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("¿Cerrar ${formatMesNombre(pendingCloseTargetMes)}?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Tus saldos en cuentas y apartados quedarán iguales, sin mover dinero. Se bloqueará este mes para evitar cambios y se prepararán los gastos fijos de $targetNextMesNombre.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCloseMonthStep1 = false
                        confirmedIrreversible = false
                        showCloseMonthStep2 = true
                    },
                    modifier = Modifier.testTag("close_month_step1_continue_btn")
                ) {
                    Text("Continuar", color = PrimaryLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseMonthStep1 = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (showCloseMonthStep2) {
        AlertDialog(
            onDismissRequest = { showCloseMonthStep2 = false },
            containerColor = BaseSurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed) },
            title = { Text("Confirmación Irreversible", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Una vez que cierres ${formatMesNombre(pendingCloseTargetMes)}, ya NO podrás agregar, editar ni eliminar movimientos ni cuadres de cuentas en este mes.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .clickable { confirmedIrreversible = !confirmedIrreversible }
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = confirmedIrreversible,
                            onCheckedChange = { confirmedIrreversible = it },
                            modifier = Modifier.testTag("close_month_irreversible_checkbox"),
                            colors = CheckboxDefaults.colors(
                                checkedColor = PrimaryLime,
                                checkmarkColor = OnPrimaryDark,
                                uncheckedColor = TextMuted
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Entiendo que no podré modificar este mes después del cierre",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.cerrarMesContable(pendingCloseTargetMes)
                        showCloseMonthStep2 = false
                    },
                    enabled = confirmedIrreversible,
                    modifier = Modifier.testTag("close_month_final_confirm_btn")
                ) {
                    Text(
                        "Confirmar Cierre",
                        color = if (confirmedIrreversible) DebtAlertRed else TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseMonthStep2 = false }) {
                    Text("Volver", color = TextSecondary)
                }
            }
        )
    }

    uiState.backupAuditResult?.let { audit ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissBackupAuditResult() },
            containerColor = BaseSurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            icon = {
                Icon(
                    if (audit.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (audit.isValid) PrimaryLime else DebtAlertRed
                )
            },
            title = {
                Text(
                    if (audit.isValid) "Respaldo Auditado e Importado" else "Respaldo Rechazado por Auditoría",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (audit.isValid) {
                    Text(audit.summary, color = TextSecondary, fontSize = 13.sp)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "El archivo no coincide con la estructura e integridad del Ledger. Tu base de datos actual NO fue modificada:",
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        audit.errors.forEach { err ->
                            Text("• $err", color = DebtAlertRed, fontSize = 12.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissBackupAuditResult() }) {
                    Text(
                        "Entendido",
                        color = if (audit.isValid) PrimaryLime else SecondarySky,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            containerColor = BaseSurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("¿Reiniciar aplicación a cero?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Se borrarán todos los dueños, cuentas, apartados, categorías, gastos fijos y movimientos de este dispositivo. La app quedará completamente vacía.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetDatabase()
                    showResetConfirmDialog = false
                }) {
                    Text("Sí, reiniciar a cero", color = DebtAlertRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (showReloadDemoConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showReloadDemoConfirmDialog = false },
            containerColor = BaseSurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("¿Recargar datos de ejemplo?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Se restaurarán los datos iniciales de ejemplo (Carlos, Familiar, cuentas, apartados y gastos fijos).")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.reloadDemoData()
                    showReloadDemoConfirmDialog = false
                }) {
                    Text("Recargar Demo", color = SecondarySky, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReloadDemoConfirmDialog = false }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    if (showSqlDialog) {
        AlertDialog(
            onDismissRequest = { showSqlDialog = false },
            containerColor = BaseSurfaceDark,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Schema SQL para Cloudflare D1", fontWeight = FontWeight.Bold) },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                ) {
                    Text(
                        CloudflareSyncService.D1_SCHEMA_SQL,
                        color = TextPrimary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, CloudflareSyncService.D1_SCHEMA_SQL)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Compartir Schema SQL D1"))
                }) {
                    Text("Compartir SQL", color = PrimaryLime, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSqlDialog = false }) {
                    Text("Cerrar", color = TextSecondary)
                }
            }
        )
    }
}
