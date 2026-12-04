package com.example.ui.components

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.example.data.model.CategoriaEntity
import com.example.data.model.CompromisoMesEntity
import com.example.data.model.GastoFijoEntity
import com.example.data.model.MovimientoEntity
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

@Composable
fun CategoriesManagerSheet(
    categorias: List<CategoriaEntity>,
    movimientos: List<MovimientoEntity>,
    gastosFijos: List<GastoFijoEntity>,
    compromisos: List<CompromisoMesEntity>,
    onDismiss: () -> Unit,
    onCreateCategory: (nombre: String, tipo: String, icono: String) -> Unit,
    onUpdateCategory: (categoriaId: Long, nombre: String, tipo: String, icono: String) -> Unit,
    onDeleteCategory: (categoriaId: Long, replacementCategoriaId: Long?) -> Unit
) {
    val dismissKeyboard = rememberDismissKeyboard()
    var filterTipo by rememberSaveable { mutableStateOf("TODAS") }
    var showCreateOverlay by rememberSaveable { mutableStateOf(false) }
    var editingCat by remember { mutableStateOf<CategoriaEntity?>(null) }
    var deletingCat by remember { mutableStateOf<CategoriaEntity?>(null) }

    val filtered = when (filterTipo) {
        "GASTO" -> categorias.filter { it.tipo == "GASTO" || it.tipo == "AMBOS" }
        "INGRESO" -> categorias.filter { it.tipo == "INGRESO" || it.tipo == "AMBOS" }
        else -> categorias
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(BaseSurfaceDark)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag("categories_manager_sheet")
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
                Column {
                    Text("Catálogo de Categorías", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("${categorias.size} activas • Editar, crear o reasignar", color = TextSecondary, fontSize = 11.sp)
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(PrimaryLime)
                    .clickable {
                        dismissKeyboard()
                        showCreateOverlay = true
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
                    .testTag("categories_add_btn")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = OnPrimaryDark, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Nueva", color = OnPrimaryDark, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("TODAS" to "Todas (${categorias.size})", "GASTO" to "Gastos", "INGRESO" to "Ingresos").forEach { (key, label) ->
                val isSel = filterTipo == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable { filterTipo = key }
                        .padding(vertical = 8.dp)
                        .testTag("categories_filter_$key"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Default.Category,
                title = "Sin categorías para este filtro",
                subtitle = "Agrega una nueva categoría con su ícono personalizado."
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                filtered.forEach { cat ->
                    val usageCount = movimientos.count { it.categoriaId == cat.id } +
                        gastosFijos.count { it.categoriaId == cat.id } +
                        compromisos.count { it.categoriaId == cat.id }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardCerulean)
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                            .testTag("category_row_${cat.id}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        getAuraIcon(cat.icono),
                                        contentDescription = null,
                                        tint = PrimaryLime,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(cat.nombre, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${cat.tipo} • $usageCount uso(s)",
                                        color = SecondarySky,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { editingCat = cat },
                                    modifier = Modifier.testTag("edit_category_btn_${cat.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Editar categoría", tint = SecondarySky, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { deletingCat = cat },
                                    modifier = Modifier.testTag("delete_category_btn_${cat.id}")
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar categoría", tint = DebtAlertRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    InlineNewCategoryOverlay(
        visible = showCreateOverlay,
        initialTipo = if (filterTipo == "INGRESO") "INGRESO" else "GASTO",
        onDismiss = { showCreateOverlay = false },
        onCreateCategory = { nombre, tipo, icono ->
            onCreateCategory(nombre, tipo, icono)
            showCreateOverlay = false
        }
    )

    editingCat?.let { catToEdit ->
        EditCategoryOverlayDialog(
            categoria = catToEdit,
            onDismiss = { editingCat = null },
            onSubmit = { nombre, tipo, icono ->
                onUpdateCategory(catToEdit.id, nombre, tipo, icono)
                editingCat = null
            }
        )
    }

    deletingCat?.let { catToDelete ->
        val otherCategories = categorias.filter { it.id != catToDelete.id }
        val usageCount = movimientos.count { it.categoriaId == catToDelete.id } +
            gastosFijos.count { it.categoriaId == catToDelete.id } +
            compromisos.count { it.categoriaId == catToDelete.id }
        var replacementId by remember(catToDelete.id, otherCategories) {
            mutableStateOf(otherCategories.firstOrNull()?.id)
        }
        var showRepMenu by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { deletingCat = null },
            containerColor = CardCerulean,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = DebtAlertRed, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Eliminar «${catToDelete.nombre}»", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (otherCategories.isEmpty()) {
                        Text(
                            "No puedes eliminar la última categoría activa del catálogo.",
                            color = DebtAlertRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else if (usageCount > 0) {
                        Text(
                            "Esta categoría tiene $usageCount registro(s) asociado(s). Selecciona a qué categoría reasignarlos antes de eliminar:",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                        val selectedRep = otherCategories.find { it.id == replacementId } ?: otherCategories.firstOrNull()
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(ContainerHigh)
                                .clickable { showRepMenu = true }
                                .padding(12.dp)
                                .testTag("delete_category_replacement_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(selectedRep?.nombre ?: "Seleccionar", color = TextPrimary, fontWeight = FontWeight.Bold)
                                Text("▾", color = TextSecondary)
                            }
                            DropdownMenu(
                                expanded = showRepMenu,
                                onDismissRequest = { showRepMenu = false },
                                modifier = Modifier.background(ContainerHigh)
                            ) {
                                otherCategories.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text("${option.nombre} (${option.tipo})", color = TextPrimary) },
                                        onClick = {
                                            replacementId = option.id
                                            showRepMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            "Esta categoría no tiene movimientos vinculados. Se eliminará del catálogo.",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            },
            confirmButton = {
                if (otherCategories.isNotEmpty()) {
                    Button(
                        onClick = {
                            onDeleteCategory(catToDelete.id, if (usageCount > 0) replacementId else null)
                            deletingCat = null
                        },
                        enabled = usageCount == 0 || replacementId != null,
                        colors = ButtonDefaults.buttonColors(containerColor = DebtAlertRed, contentColor = TextPrimary),
                        modifier = Modifier.testTag("confirm_delete_category_btn")
                    ) {
                        Text(if (usageCount > 0) "Reasignar y Eliminar" else "Eliminar", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCat = null }) {
                    Text("Cancelar", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun EditCategoryOverlayDialog(
    categoria: CategoriaEntity,
    onDismiss: () -> Unit,
    onSubmit: (nombre: String, tipo: String, icono: String) -> Unit
) {
    val dismissKeyboard = rememberDismissKeyboard()
    var nombre by rememberSaveable(categoria.id) { mutableStateOf(categoria.nombre) }
    var tipo by rememberSaveable(categoria.id) { mutableStateOf(categoria.tipo) }
    var selectedIcon by rememberSaveable(categoria.id) { mutableStateOf(categoria.icono) }

    @Composable
    fun HeaderSection() {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Editar Categoría", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = {
                dismissKeyboard()
                onDismiss()
            }) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = TextSecondary)
            }
        }
    }

    @Composable
    fun FormFieldsSection() {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("GASTO" to "Gasto", "INGRESO" to "Ingreso", "AMBOS" to "Ambos").forEach { (key, label) ->
                val isSel = tipo == key
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) PrimaryLime else CardCerulean)
                        .clickable {
                            dismissKeyboard()
                            tipo = key
                        }
                        .padding(vertical = 10.dp)
                        .testTag("edit_category_type_$key"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (isSel) OnPrimaryDark else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it },
            label = { Text("Nombre de la Categoría *", color = TextSecondary) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("edit_category_name_input"),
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

        Spacer(modifier = Modifier.height(14.dp))

        AuraIconPicker(
            selectedIcon = selectedIcon,
            onSelectIcon = { selectedIcon = it },
            title = "ÍCONO DE CATEGORÍA"
        )
    }

    @Composable
    fun SubmitButton() {
        Button(
            onClick = {
                if (nombre.isNotBlank()) {
                    dismissKeyboard()
                    onSubmit(nombre.trim(), tipo, selectedIcon)
                }
            },
            enabled = nombre.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("edit_category_submit_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryLime, contentColor = OnPrimaryDark)
        ) {
            Text("Guardar Cambios", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }

    Dialog(
        onDismissRequest = {
            dismissKeyboard()
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { win ->
                WindowCompat.setDecorFitsSystemWindows(win, false)
                @Suppress("DEPRECATION")
                win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            dismissKeyboard()
                            onDismiss()
                        }
                    )
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(BaseSurfaceDark)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("edit_category_dialog")
            ) {
                if (maxHeight >= 260.dp) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HeaderSection()
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                        ) {
                            FormFieldsSection()
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        SubmitButton()
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        HeaderSection()
                        Spacer(modifier = Modifier.height(12.dp))
                        FormFieldsSection()
                        Spacer(modifier = Modifier.height(16.dp))
                        SubmitButton()
                    }
                }
            }
        }
    }
}
