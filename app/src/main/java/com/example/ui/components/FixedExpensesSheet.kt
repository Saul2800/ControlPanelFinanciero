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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CategoriaEntity
import com.example.data.model.CompromisoMesEntity
import com.example.data.model.CuentaResumen
import com.example.data.model.DuenoResumen
import com.example.data.model.GastoFijoEntity
import com.example.data.model.MovimientoEntity
import com.example.data.model.PeriodoContableEntity
import com.example.data.model.PresupuestoResumen
import com.example.data.model.belongsToOwner
import com.example.data.model.isHabilitadaPara
import com.example.data.repository.DeleteResolutionMode
import com.example.ui.theme.BaseSurfaceDark
import com.example.ui.theme.CardCerulean
import com.example.ui.theme.ContainerHigh
import com.example.ui.theme.DebtAlertRed
import com.example.ui.theme.OnPrimaryDark
import com.example.ui.theme.PrimaryLime
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private fun formatFrecuenciaBadge(frecuenciaMeses: Int): String = when (frecuenciaMeses.coerceAtLeast(1)) {
    1 -> "Mensual"
    2 -> "Bimestral (c/2m)"
    3 -> "Trimestral (c/3m)"
    6 -> "Semestral (c/6m)"
    12 -> "Anual (c/12m)"
    else -> "Cada $frecuenciaMeses meses"
}

private fun formatFrecuenciaRate(frecuenciaMeses: Int): String = when (frecuenciaMeses.coerceAtLeast(1)) {
    1 -> "MXN / mes"
    2 -> "MXN / bimestre"
    else -> "MXN / cada $frecuenciaMeses meses"
}

@Composable
fun GastosFijosSheet(
    gastosFijos: List<GastoFijoEntity>,
    duenos: List<DuenoResumen>,
    cuentas: List<CuentaResumen>,
    presupuestos: List<PresupuestoResumen>,
    categorias: List<CategoriaEntity>,
    onDismiss: () -> Unit,
    onAddNew: () -> Unit,
    onEdit: (GastoFijoEntity) -> Unit = {},
    onToggleActivo: (GastoFijoEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onSyncMonth: () -> Unit
) {
    var selectedDuenoFilter by remember { mutableStateOf<Long?>(null) }
    var pendingDeleteGf by remember { mutableStateOf<GastoFijoEntity?>(null) }
    val scrollState = rememberScrollState()

    val activos = gastosFijos.filter { it.activo }
    val totalEstimado = activos.sumOf { it.montoEstimado / it.frecuenciaMeses.coerceAtLeast(1) }
    val regularDuenos = duenos.filter { !it.dueno.esFondoAhorro }

    val filteredList = if (selectedDuenoFilter == null) {
        gastosFijos
    } else {
        gastosFijos.filter { it.duenoId == selectedDuenoFilter }
    }

    pendingDeleteGf?.let { gfToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteGf = null },
            containerColor = CardCerulean,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Eliminar plantilla «${gfToDelete.nombre}»", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Se eliminará únicamente la plantilla recurrente para que no vuelva a generarse en los próximos meses.\n\nTodo tu historial de pagos ya registrados en el libro mayor permanecerá intacto.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteGf = null
                        onDelete(gfToDelete.id)
                    },
                    modifier = Modifier.testTag("confirm_delete_fixed_template_btn")
                ) {
                    Text("Eliminar plantilla", color = DebtAlertRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteGf = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("gastos_fijos_sheet")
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

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
                }
                Text("Gastos Fijos", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(PrimaryLime)
                    .clickable { onAddNew() }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("new_fixed_expense_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = OnPrimaryDark, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Nuevo", color = OnPrimaryDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Total Estimado Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("TOTAL ESTIMADO ACTIVO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    TabularMoneyText(amount = totalEstimado, fontSize = 28, color = TextPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("MXN / mes est.", color = PrimaryLime, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                }

                if (regularDuenos.isNotEmpty()) {
                    if (regularDuenos.size <= 2) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            regularDuenos.forEach { d ->
                                val ownerItems = activos.filter { it.duenoId == d.dueno.id }
                                val ownerSum = ownerItems.sumOf { it.montoEstimado / it.frecuenciaMeses.coerceAtLeast(1) }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ContainerHigh)
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(d.dueno.nombre, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Text("${ownerItems.size} fijos", color = PrimaryLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        TabularMoneyText(amount = ownerSum, fontSize = 14, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    } else {
                        LazyRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(regularDuenos, key = { it.dueno.id }) { d ->
                                val ownerItems = activos.filter { it.duenoId == d.dueno.id }
                                val ownerSum = ownerItems.sumOf { it.montoEstimado / it.frecuenciaMeses.coerceAtLeast(1) }
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 140.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ContainerHigh)
                                        .padding(10.dp)
                                ) {
                                    Column {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(d.dueno.nombre, color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            Text("${ownerItems.size} fijos", color = PrimaryLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        TabularMoneyText(amount = ownerSum, fontSize = 14, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ContainerHigh)
                        .padding(10.dp)
                ) {
                    Text(
                        "Estas plantillas activas se clonan como Compromisos del Mes en Inicio para controlar pagos pendientes.",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Filter Chips
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                val isSel = selectedDuenoFilter == null
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { selectedDuenoFilter = null }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Todos (${gastosFijos.size})", color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            items(regularDuenos, key = { it.dueno.id }) { d ->
                val isSel = selectedDuenoFilter == d.dueno.id
                val count = gastosFijos.count { it.duenoId == d.dueno.id }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { selectedDuenoFilter = d.dueno.id }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("${d.dueno.nombre} ($count)", color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredList.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Repeat,
                title = "Sin plantillas de gastos fijos",
                subtitle = "Crea pagos recurrentes (luz, internet, renta o tarjetas) para proyectar tu disponible real.",
                actionLabel = "Crear Plantilla Fija",
                onAction = onAddNew
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredList.forEach { gf ->
                    val duenoNombre = duenos.find { it.dueno.id == gf.duenoId }?.dueno?.nombre ?: "-"
                    val presNombre = presupuestos.find { it.destino.id == gf.destinoId }?.destino?.nombre ?: "-"
                    val cuentaNombre = cuentas.find { it.cuenta.id == gf.cuentaSugeridaId }?.cuenta?.nombre ?: "-"
                    val cat = categorias.find { it.id == gf.categoriaId }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(CardCerulean)
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(ContainerHigh),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            getAuraIcon(cat?.icono ?: "bolt"),
                                            contentDescription = null,
                                            tint = PrimaryLime,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(gf.nombre, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Schedule, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Día ${gf.diaVencimiento}", color = PrimaryLime, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(ContainerHigh)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    formatFrecuenciaBadge(gf.frecuenciaMeses),
                                                    color = SecondarySky,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = gf.activo,
                                        onCheckedChange = { onToggleActivo(gf) },
                                        colors = SwitchDefaults.colors(checkedThumbColor = OnPrimaryDark, checkedTrackColor = PrimaryLime)
                                    )
                                    IconButton(
                                        onClick = { onEdit(gf) },
                                        modifier = Modifier.testTag("edit_fixed_expense_btn_${gf.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar plantilla", tint = SecondarySky, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { pendingDeleteGf = gf }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar plantilla", tint = TextMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.Bottom) {
                                TabularMoneyText(amount = gf.montoEstimado, fontSize = 20, color = TextPrimary)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(formatFrecuenciaRate(gf.frecuenciaMeses), color = PrimaryLime, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 2.dp))
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CoordinateChip(Modifier.weight(1f), "DUEÑO", duenoNombre)
                                CoordinateChip(Modifier.weight(1f), "APARTADO", presNombre)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CoordinateChip(Modifier.weight(1f), "CUENTA SUGERIDA", cuentaNombre)
                                CoordinateChip(Modifier.weight(1f), "CATEGORÍA", cat?.nombre ?: "-")
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (activos.isNotEmpty()) {
            Button(
                onClick = onSyncMonth,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ContainerHigh, contentColor = PrimaryLime)
            ) {
                Icon(Icons.Default.Repeat, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Clonar Activos como Compromisos del Mes", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CoordinateChip(modifier: Modifier, label: String, value: String) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(ContainerHigh)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Column {
            Text(label, color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun NewFixedExpenseSheet(
    cuentas: List<CuentaResumen>,
    duenos: List<DuenoResumen>,
    presupuestos: List<PresupuestoResumen>,
    categorias: List<CategoriaEntity>,
    editingGastoFijo: GastoFijoEntity? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        nombre: String,
        monto: Double,
        diaVencimiento: Int,
        cuentaId: Long,
        duenoId: Long,
        destinoId: Long,
        categoriaId: Long,
        frecuenciaMeses: Int
    ) -> Unit,
    onCreateCategory: ((nombre: String, tipo: String, icono: String, onCreated: (Long) -> Unit) -> Unit)? = null,
    onDirtyChange: (Boolean) -> Unit = {}
) {
    val isEditing = editingGastoFijo != null
    val initialFreq = (editingGastoFijo?.frecuenciaMeses ?: 1).coerceAtLeast(1)
    val initialAmountText = editingGastoFijo?.montoEstimado?.let {
        if (it % 1.0 == 0.0) it.toLong().toString() else String.format(java.util.Locale.US, "%.2f", it)
    } ?: ""

    val regularDuenos = duenos.filter { !it.dueno.esFondoAhorro }
    var nombre by rememberSaveable(editingGastoFijo?.id) { mutableStateOf(editingGastoFijo?.nombre ?: "") }
    var amountValue by rememberSaveable(editingGastoFijo?.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialAmountText))
    }
    var diaVencimiento by rememberSaveable(editingGastoFijo?.id) { mutableIntStateOf(editingGastoFijo?.diaVencimiento ?: 10) }
    var frecuenciaMeses by rememberSaveable(editingGastoFijo?.id) { mutableIntStateOf(initialFreq) }
    var customFreqMode by rememberSaveable(editingGastoFijo?.id) {
        mutableStateOf(initialFreq !in setOf(1, 2, 3, 6, 12))
    }

    var selectedDuenoId by rememberSaveable(editingGastoFijo?.id) {
        mutableStateOf(
            editingGastoFijo?.duenoId
                ?: regularDuenos.firstOrNull()?.dueno?.id
                ?: duenos.firstOrNull()?.dueno?.id
                ?: 0L
        )
    }
    LaunchedEffect(duenos) {
        if (duenos.isNotEmpty() && duenos.none { it.dueno.id == selectedDuenoId }) {
            selectedDuenoId = regularDuenos.firstOrNull()?.dueno?.id ?: duenos.first().dueno.id
        }
    }
    val duenoPresupuestos = presupuestos.filter { it.destino.duenoId == selectedDuenoId }
    var selectedDestinoId by rememberSaveable(selectedDuenoId, editingGastoFijo?.id) {
        val preferred = editingGastoFijo?.destinoId
            ?.takeIf { prefId -> duenoPresupuestos.any { it.destino.id == prefId } }
        mutableStateOf(preferred ?: duenoPresupuestos.firstOrNull()?.destino?.id ?: 0L)
    }
    LaunchedEffect(selectedDuenoId, duenoPresupuestos) {
        if (duenoPresupuestos.isNotEmpty() && duenoPresupuestos.none { it.destino.id == selectedDestinoId }) {
            selectedDestinoId = duenoPresupuestos.first().destino.id
        }
    }
    val enabledCuentas = cuentas.filter { c ->
        val owners = duenos.filter { c.belongsToOwner(it.dueno.id) }
        if (owners.isEmpty()) c.cuenta.habilitada else owners.any { c.isHabilitadaPara(it.dueno.id) }
    }
    val ownerCuentas = cuentas.filter { it.belongsToOwner(selectedDuenoId) }
    val enabledOwnerCuentas = ownerCuentas.filter { it.isHabilitadaPara(selectedDuenoId) }
    var selectedCuentaId by rememberSaveable(selectedDuenoId, editingGastoFijo?.id) {
        val preferred = editingGastoFijo?.cuentaSugeridaId
            ?.takeIf { prefId -> enabledOwnerCuentas.any { it.cuenta.id == prefId } }
        mutableStateOf(preferred ?: enabledOwnerCuentas.firstOrNull()?.cuenta?.id ?: 0L)
    }
    LaunchedEffect(selectedDuenoId, enabledOwnerCuentas) {
        if (enabledOwnerCuentas.isNotEmpty() && enabledOwnerCuentas.none { it.cuenta.id == selectedCuentaId }) {
            selectedCuentaId = enabledOwnerCuentas.first().cuenta.id
        }
    }
    val gastoCats = categorias.filter { it.tipo == "GASTO" || it.tipo == "AMBOS" }.ifEmpty { categorias }
    var selectedCatId by rememberSaveable(editingGastoFijo?.id) {
        val preferred = editingGastoFijo?.categoriaId
            ?.takeIf { prefId -> gastoCats.any { it.id == prefId } }
        mutableStateOf(preferred ?: gastoCats.firstOrNull()?.id ?: 0L)
    }
    LaunchedEffect(gastoCats) {
        if (selectedCatId == 0L && gastoCats.isNotEmpty()) {
            selectedCatId = gastoCats.first().id
        }
    }

    var showDestinoMenu by remember { mutableStateOf(false) }
    var showCuentaMenu by remember { mutableStateOf(false) }
    var showCatMenu by remember { mutableStateOf(false) }
    var showInlineNewCategory by rememberSaveable(editingGastoFijo?.id) { mutableStateOf(false) }

    val monto = amountValue.text.toDoubleOrNull() ?: 0.0
    val canCreate = enabledCuentas.isNotEmpty() && duenos.isNotEmpty() && presupuestos.isNotEmpty() && categorias.isNotEmpty()
    val scrollState = rememberScrollState()
    val dismissKeyboard = rememberDismissKeyboard()

    val selectedCuentaObj = enabledOwnerCuentas.find { it.cuenta.id == selectedCuentaId } ?: enabledOwnerCuentas.firstOrNull()
    val currency = selectedCuentaObj?.cuenta?.moneda ?: "MXN"

    LaunchedEffect(
        nombre, monto, diaVencimiento, frecuenciaMeses,
        selectedDuenoId, selectedDestinoId, selectedCuentaId, selectedCatId, canCreate
    ) {
        val dirty = if (editingGastoFijo != null) {
            canCreate && (
                nombre.trim() != editingGastoFijo.nombre ||
                    kotlin.math.abs(monto - editingGastoFijo.montoEstimado) > 0.009 ||
                    diaVencimiento != editingGastoFijo.diaVencimiento ||
                    frecuenciaMeses != editingGastoFijo.frecuenciaMeses ||
                    selectedDuenoId != editingGastoFijo.duenoId ||
                    selectedDestinoId != editingGastoFijo.destinoId ||
                    selectedCuentaId != editingGastoFijo.cuentaSugeridaId ||
                    selectedCatId != editingGastoFijo.categoriaId
                )
        } else {
            canCreate && (nombre.isNotBlank() || monto > 0.0 || diaVencimiento != 10 || frecuenciaMeses != 1)
        }
        onDirtyChange(dirty)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("new_fixed_expense_dialog")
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (isEditing) "Editar Plantilla Fija" else "Nueva Plantilla Fija",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (isEditing) "Los cambios se reflejarán en compromisos pendientes de meses abiertos."
                    else "Se clonará como compromiso pendiente al abrir cada mes.",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = {
                dismissKeyboard()
                onDismiss()
            }) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (!canCreate) {
            val allDisabled = cuentas.isNotEmpty() && enabledCuentas.isEmpty()
            EmptyStateCard(
                icon = Icons.Default.Bolt,
                title = if (allDisabled) "No hay cuentas activas" else "Faltan catálogos base",
                subtitle = if (allDisabled) {
                    "Todas tus cuentas están desactivadas. Activa al menos una en Dueños para crear un gasto fijo."
                } else {
                    "Para crear un gasto fijo necesitas tener al menos 1 Dueño, 1 Cuenta activa, 1 Apartado y 1 Categoría."
                },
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
            // ZONA 1: Monto Estimado Hero con autoFocus nativo decimal
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "MONTO ESTIMADO",
                            color = TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(ContainerHigh)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = formatFrecuenciaBadge(frecuenciaMeses),
                                color = SecondarySky,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    HeroAmountField(
                        value = amountValue,
                        onValueChange = { amountValue = it },
                        currency = currency,
                        prefix = "$",
                        accentColor = PrimaryLime,
                        fontSizeSp = 34,
                        autoFocus = canCreate && !isEditing,
                        testTag = "fixed_expense_amount_input"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = nombre,
                onValueChange = { nombre = it },
                label = { Text("CONCEPTO DEL GASTO RECURRENTE *", color = TextSecondary, fontSize = 10.sp) },
                placeholder = { Text("Ej. CFE Electricidad, Internet Fibra, Renta...", color = TextMuted) },
                leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = null, tint = SecondarySky) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fixed_expense_concept_input"),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { dismissKeyboard() }),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardCerulean,
                    unfocusedContainerColor = CardCerulean,
                    focusedBorderColor = PrimaryLime,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.15f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Día de corte / pago
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("DÍA DE CORTE / PAGO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("Día $diaVencimiento de cada mes", color = TextMuted, fontSize = 11.sp)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ContainerHigh)
                                .clickable {
                                    dismissKeyboard()
                                    if (diaVencimiento > 1) diaVencimiento--
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("−", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("$diaVencimiento", color = PrimaryLime, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(ContainerHigh)
                                .clickable {
                                    dismissKeyboard()
                                    if (diaVencimiento < 31) diaVencimiento++
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("+", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Frecuencia de cobro
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("FRECUENCIA DE COBRO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                    val presets = listOf(
                        1 to "Mensual",
                        2 to "Bimestral",
                        3 to "Trimestral",
                        6 to "Semestral",
                        12 to "Anual"
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presets) { (months, label) ->
                            val isSel = !customFreqMode && frecuenciaMeses == months
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSel) PrimaryLime else ContainerHigh)
                                    .clickable {
                                        dismissKeyboard()
                                        customFreqMode = false
                                        frecuenciaMeses = months
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("freq_chip_$months")
                            ) {
                                Text(label, color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        item {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (customFreqMode) PrimaryLime else ContainerHigh)
                                    .clickable {
                                        dismissKeyboard()
                                        customFreqMode = true
                                        if (frecuenciaMeses <= 1) frecuenciaMeses = 2
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                                    .testTag("freq_chip_custom")
                            ) {
                                Text("Cada N meses", color = if (customFreqMode) OnPrimaryDark else TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (customFreqMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ContainerHigh)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Repetir cada", color = TextSecondary, fontSize = 12.sp)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CardCerulean)
                                        .clickable {
                                            dismissKeyboard()
                                            if (frecuenciaMeses > 1) frecuenciaMeses--
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("−", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("$frecuenciaMeses meses", color = PrimaryLime, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(CardCerulean)
                                        .clickable {
                                            dismissKeyboard()
                                            if (frecuenciaMeses < 24) frecuenciaMeses++
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("+", color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Text(
                        if (frecuenciaMeses == 1) {
                            "Se generará cada mes como compromiso pendiente."
                        } else {
                            "Se programará en este mes y después volverá a generarse cada $frecuenciaMeses meses."
                        },
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Coordenadas del Sistema (4 Variables)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardCerulean)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Coordenadas del Sistema", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(ContainerHigh).padding(horizontal = 6.dp, vertical = 2.dp)) {
                            Text("4 Variables", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("1. Dueño Asignado", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    val selectableDuenos = regularDuenos.ifEmpty { duenos }
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(selectableDuenos, key = { it.dueno.id }) { d ->
                            val isSel = selectedDuenoId == d.dueno.id
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 84.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) PrimaryLime else ContainerHigh)
                                    .clickable {
                                        dismissKeyboard()
                                        selectedDuenoId = d.dueno.id
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("fixed_owner_chip_${d.dueno.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    d.dueno.nombre,
                                    color = if (isSel) OnPrimaryDark else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 2. Presupuesto Asignado (solo del dueño seleccionado)
                    val pObj = duenoPresupuestos.find { it.destino.id == selectedDestinoId } ?: duenoPresupuestos.firstOrNull()
                    Text("2. Apartado Asignado", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .clickable(enabled = duenoPresupuestos.isNotEmpty()) {
                                dismissKeyboard()
                                showDestinoMenu = true
                            }
                            .padding(12.dp)
                            .testTag("fixed_budget_selector")
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = pObj?.destino?.nombre ?: "Sin apartados para este dueño",
                                color = if (pObj != null) TextPrimary else DebtAlertRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text("▾", color = if (duenoPresupuestos.isNotEmpty()) TextSecondary else TextMuted)
                        }
                        DropdownMenu(expanded = showDestinoMenu, onDismissRequest = { showDestinoMenu = false }, modifier = Modifier.background(ContainerHigh)) {
                            duenoPresupuestos.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.destino.nombre} (Disp: ${FormatCurrency(p.saldoDisponible)})", color = TextPrimary) },
                                    onClick = {
                                        dismissKeyboard()
                                        selectedDestinoId = p.destino.id
                                        showDestinoMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // 3. Cuenta Sugerida (solo cuentas asociadas al dueño seleccionado)
                    val cObj = selectedCuentaObj
                    Text("3. Cuenta Sugerida de Pago", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .clickable(enabled = ownerCuentas.isNotEmpty()) {
                                dismissKeyboard()
                                showCuentaMenu = true
                            }
                            .padding(12.dp)
                            .testTag("fixed_account_selector")
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                text = when {
                                    cObj != null -> cObj.cuenta.nombre
                                    ownerCuentas.isNotEmpty() -> "Todas las cuentas desactivadas"
                                    else -> "Sin cuentas para este dueño"
                                },
                                color = if (cObj != null) TextPrimary else DebtAlertRed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text("▾", color = if (ownerCuentas.isNotEmpty()) TextSecondary else TextMuted)
                        }
                        DropdownMenu(expanded = showCuentaMenu, onDismissRequest = { showCuentaMenu = false }, modifier = Modifier.background(ContainerHigh)) {
                            ownerCuentas.forEach { c ->
                                val isEnabled = c.isHabilitadaPara(selectedDuenoId)
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (isEnabled) "${c.cuenta.nombre} (${c.cuenta.moneda})" else "${c.cuenta.nombre} • Desactivada",
                                            color = if (isEnabled) TextPrimary else TextMuted
                                        )
                                    },
                                    enabled = isEnabled,
                                    onClick = {
                                        dismissKeyboard()
                                        selectedCuentaId = c.cuenta.id
                                        showCuentaMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // 4. Categoría Analítica
                    val catObj = gastoCats.find { it.id == selectedCatId } ?: gastoCats.firstOrNull()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("4. Categoría Analítica", color = TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        if (onCreateCategory != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ContainerHigh)
                                    .clickable {
                                        dismissKeyboard()
                                        showInlineNewCategory = true
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("fixed_new_category_btn")
                            ) {
                                Text("+ Nueva", color = PrimaryLime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ContainerHigh)
                            .clickable {
                                dismissKeyboard()
                                showCatMenu = true
                            }
                            .padding(12.dp)
                            .testTag("fixed_category_selector")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (catObj != null) {
                                    Icon(
                                        imageVector = getAuraIcon(catObj.icono),
                                        contentDescription = null,
                                        tint = PrimaryLime,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(catObj?.nombre ?: "Seleccionar", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("▾", color = TextSecondary)
                        }
                        DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }, modifier = Modifier.background(ContainerHigh)) {
                            gastoCats.forEach { cat ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = getAuraIcon(cat.icono),
                                            contentDescription = null,
                                            tint = if (cat.id == selectedCatId) PrimaryLime else SecondarySky,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    text = { Text(cat.nombre, color = TextPrimary) },
                                    onClick = {
                                        dismissKeyboard()
                                        selectedCatId = cat.id
                                        showCatMenu = false
                                    }
                                )
                            }
                        }
                    }

                    if (pObj == null || cObj == null) {
                        val ownerName = selectableDuenos.find { it.dueno.id == selectedDuenoId }?.dueno?.nombre ?: "Este dueño"
                        Text(
                            text = "$ownerName necesita al menos 1 cuenta activa y 1 apartado asignado para programar gastos fijos.",
                            color = DebtAlertRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))

        val effectiveDestinoId = duenoPresupuestos.find { it.destino.id == selectedDestinoId }?.destino?.id
            ?: duenoPresupuestos.firstOrNull()?.destino?.id ?: 0L
        val effectiveCuentaId = selectedCuentaObj?.cuenta?.id ?: 0L

        Button(
            onClick = {
                dismissKeyboard()
                if (nombre.isNotBlank() && monto > 0 && effectiveCuentaId > 0L && effectiveDestinoId > 0L && selectedDuenoId > 0L && selectedCatId > 0L) {
                    onSubmit(nombre.trim(), monto, diaVencimiento, effectiveCuentaId, selectedDuenoId, effectiveDestinoId, selectedCatId, frecuenciaMeses)
                }
            },
            enabled = nombre.isNotBlank() && monto > 0 && effectiveCuentaId > 0L && effectiveDestinoId > 0L && selectedCatId > 0L,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("submit_fixed_expense_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime, contentColor = OnPrimaryDark)
        ) {
            Text(
                if (isEditing) "Guardar Cambios" else "Crear Plantilla de Gasto Fijo",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }

    InlineNewCategoryOverlay(
        visible = showInlineNewCategory && onCreateCategory != null,
        initialTipo = "GASTO",
        onDismiss = { showInlineNewCategory = false },
        onCreateCategory = { catNombre, tipo, icono ->
            onCreateCategory?.invoke(catNombre, tipo, icono) { newId ->
                selectedCatId = newId
                showInlineNewCategory = false
            }
        }
    )
}

@Composable
fun BudgetDetailSheet(
    presupuesto: PresupuestoResumen,
    mesContable: String,
    movimientos: List<MovimientoEntity>,
    cuentas: List<CuentaResumen>,
    allPresupuestos: List<PresupuestoResumen> = emptyList(),
    gastosFijos: List<GastoFijoEntity> = emptyList(),
    compromisos: List<CompromisoMesEntity> = emptyList(),
    baseCurrency: String = "MXN",
    duenos: List<DuenoResumen> = emptyList(),
    categorias: List<CategoriaEntity> = emptyList(),
    periodos: List<PeriodoContableEntity> = emptyList(),
    onDismiss: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onDeleteWithOption: (DeleteResolutionMode, Long?) -> Unit = { _, _ -> onDelete() },
    onCancelMovement: (Long) -> Unit = {},
    onEditMovement: ((MovimientoEntity) -> Unit)? = null
) {
    var filterTab by remember { mutableStateOf("TODOS") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var selectedMovementForDetail by remember { mutableStateOf<MovimientoEntity?>(null) }
    val scrollState = rememberScrollState()

    val baseLimite = if (presupuesto.limite > 0) presupuesto.limite else (presupuesto.saldoDisponible + presupuesto.gastadoMes)
    val restantePct = if (baseLimite > 0) ((presupuesto.saldoDisponible / baseLimite) * 100.0).coerceIn(0.0, 100.0) else 0.0
    val consumidoPct = if (baseLimite > 0) ((presupuesto.gastadoMes / baseLimite) * 100.0).coerceIn(0.0, 100.0) else 0.0

    val allBudgetMovs = movimientos.filter {
        (it.mesContable == mesContable &&
            (it.destinoOrigenId == presupuesto.destino.id || it.destinoDestinoId == presupuesto.destino.id)) ||
            (it.tipoMovimiento == "CAMBIO_NOMBRE" &&
                (it.destinoOrigenId == presupuesto.destino.id || it.duenoOrigenId == presupuesto.destino.duenoId))
    }
    val filteredMovs = when (filterTab) {
        "GASTOS" -> allBudgetMovs.filter { it.tipoMovimiento == "GASTO" }
        "ASIGNACIONES" -> allBudgetMovs.filter { it.tipoMovimiento == "INGRESO" }
        "REASIGNACION" -> allBudgetMovs.filter { it.tipoMovimiento == "REASIGNACION" || it.tipoMovimiento == "MOVIMIENTO_INTERNO" }
        else -> allBudgetMovs
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("budget_detail_sheet")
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
                }
                Text("Detalle Apartado", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(CardCerulean).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(formatMesNombre(mesContable), color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("edit_budget_btn")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar apartado", tint = SecondarySky, modifier = Modifier.size(19.dp))
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("delete_budget_btn")
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar apartado", tint = DebtAlertRed, modifier = Modifier.size(19.dp))
                }
            }
        }

        if (showDeleteConfirm) {
            val pendingCount = compromisos.count { it.destinoId == presupuesto.destino.id && it.estado == "PENDIENTE" }
            val templatesCount = gastosFijos.count { it.destinoId == presupuesto.destino.id && it.activo }
            DeleteResolutionDialog(
                target = DeleteEntityTarget.Budget(
                    presupuesto = presupuesto,
                    pendingCount = pendingCount,
                    templatesCount = templatesCount
                ),
                availableOwners = emptyList(),
                availableAccounts = cuentas,
                availableBudgets = allPresupuestos,
                baseCurrency = baseCurrency,
                onDismiss = { showDeleteConfirm = false },
                onConfirm = { mode, targetId ->
                    showDeleteConfirm = false
                    onDeleteWithOption(mode, targetId)
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(CardCerulean),
                contentAlignment = Alignment.Center
            ) {
                Icon(getAuraIcon(presupuesto.destino.icono), contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(presupuesto.destino.nombre, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Dueño: ${presupuesto.duenoNombre} • $baseCurrency", color = SecondarySky, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DISPONIBLE EN APARTADO", color = TextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Box(modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(ContainerHigh).padding(horizontal = 8.dp, vertical = 2.dp)) {
                        Text("${"%.1f".format(restantePct)}% Restante", color = PrimaryLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    TabularMoneyText(amount = presupuesto.saldoDisponible, fontSize = 30, color = PrimaryLime)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(baseCurrency, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(ContainerHigh)
                ) {
                    val fillFraction = (1f - (consumidoPct.toFloat() / 100f)).coerceIn(0f, 1f)
                    if (fillFraction > 0f) {
                        Box(modifier = Modifier.fillMaxWidth(fillFraction).height(6.dp).background(PrimaryLime))
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${"%.1f".format(consumidoPct)}% Consumido", color = TextSecondary, fontSize = 10.sp)
                    Text("Límite: ${maskedCurrency(baseLimite)}", color = PrimaryLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(ContainerHigh).padding(10.dp)) {
                        Column {
                            Text("Asignado de Mes", color = TextSecondary, fontSize = 10.sp)
                            TabularMoneyText(amount = presupuesto.asignadoMes, fontSize = 14, color = TextPrimary)
                        }
                    }
                    Box(modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(ContainerHigh).padding(10.dp)) {
                        Column {
                            Text("Consumido total", color = TextSecondary, fontSize = 10.sp)
                            TabularMoneyText(amount = -presupuesto.gastadoMes, includeSign = true, fontSize = 14, color = DebtAlertRed)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Respaldo Físico
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CardCerulean)
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = SecondarySky, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Respaldo Físico", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(ContainerHigh).padding(horizontal = 8.dp, vertical = 2.dp)) {
                        Text("${presupuesto.respaldosFisicos.size} Cuentas", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text("Ubicación bancaria real del disponible asignado a este apartado:", color = TextMuted, fontSize = 11.sp)

                if (presupuesto.respaldosFisicos.isEmpty()) {
                    Text("Sin saldo físico asignado actualmente.", color = TextSecondary, fontSize = 12.sp)
                } else {
                    presupuesto.respaldosFisicos.forEach { resp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ContainerHigh)
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(resp.cuentaNombre, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                if (resp.monedaOriginal != baseCurrency) {
                                    Text(
                                        "${maskedCurrency(resp.montoOriginal)} ${resp.monedaOriginal} convertido a $baseCurrency",
                                        color = SecondarySky,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                TabularMoneyText(amount = resp.monto, fontSize = 13, color = TextPrimary)
                                Text("${"%.1f".format(resp.porcentaje)}%", color = PrimaryLime, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = PrimaryLime, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        "Total Respaldado: ${maskedCurrency(presupuesto.saldoDisponible)} $baseCurrency",
                        color = PrimaryLime,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Movimientos del Mes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Movimientos del Mes", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("${allBudgetMovs.size} registros", color = SecondarySky, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val tabs = listOf(
                "TODOS" to "Todos",
                "GASTOS" to "Gastos",
                "ASIGNACIONES" to "Asignaciones",
                "REASIGNACION" to "Reasignación"
            )
            items(tabs) { (key, label) ->
                val isSel = filterTab == key
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { filterTab = key }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(label, color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (filteredMovs.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.FolderOpen,
                title = "Sin movimientos en este filtro",
                subtitle = "Los ingresos, gastos o reasignaciones del apartado aparecerán aquí."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filteredMovs.forEach { m ->
                    val isAudit = m.tipoMovimiento == "CAMBIO_NOMBRE"
                    val isEntrada = m.destinoDestinoId == presupuesto.destino.id && m.tipoMovimiento != "GASTO"
                    val amountVal = if (isEntrada) (m.montoEntrada ?: 0.0) else (m.montoSalida ?: 0.0)
                    val cuentaName = cuentas.find { it.cuenta.id == (m.cuentaOrigenId ?: m.cuentaDestinoId) }?.cuenta?.nombre ?: "Interno"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(CardCerulean)
                            .clickable { if (!isAudit) selectedMovementForDetail = m }
                            .padding(12.dp)
                            .testTag("budget_movement_item_${m.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.descripcion.ifBlank { m.tipoMovimiento }, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text("${m.fechaOperacion} • $cuentaName", color = TextMuted, fontSize = 11.sp)
                            }
                            if (isAudit) {
                                Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(ContainerHigh).padding(horizontal = 8.dp, vertical = 4.dp)) {
                                    Text("Auditoría", color = SecondarySky, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TabularMoneyText(
                                        amount = if (isEntrada) amountVal else -amountVal,
                                        includeSign = true,
                                        fontSize = 14,
                                        color = if (isEntrada) PrimaryLime else DebtAlertRed
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { selectedMovementForDetail = m },
                                        modifier = Modifier.size(24.dp).testTag("cancel_budget_movement_icon_${m.id}")
                                    ) {
                                        Icon(
                                            Icons.Default.Undo,
                                            contentDescription = "Cancelar movimiento",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedMovementForDetail?.let { mov ->
        MovementDetailDialog(
            movimiento = mov,
            duenos = duenos,
            cuentas = cuentas,
            presupuestos = allPresupuestos,
            categorias = categorias,
            baseCurrency = baseCurrency,
            periodos = periodos,
            onDismiss = { selectedMovementForDetail = null },
            onCancelMovement = onCancelMovement,
            onEditMovement = onEditMovement
        )
    }
}
