package com.example.pomodoro.ui.tasks

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.pomodoro.R
import com.example.pomodoro.data.AppData
import com.example.pomodoro.data.Label
import com.example.pomodoro.data.Task
import com.example.pomodoro.ui.components.DangerConfirmDialog
import com.example.pomodoro.ui.theme.LabelColors
import com.example.pomodoro.ui.theme.labelColor

// Görev düzenleme ve silme pencereleri için hangi görevin açık olduğu
private sealed interface TaskDialog {
    data class Edit(val id: Long) : TaskDialog
    data class Delete(val id: Long) : TaskDialog
    data object Labels : TaskDialog
    data object ClearAll : TaskDialog
}

// Domateslerim: her görev çalıştıkça yeşilden kırmızıya olgunlaşan bir domates
@Composable
fun TasksScreen(
    onGoToTimer: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TasksViewModel = viewModel(),
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var dialog by remember { mutableStateOf<TaskDialog?>(null) }
    var showHarvested by rememberSaveable { mutableStateOf(false) }
    var newLabelFor by remember { mutableStateOf<((Long) -> Unit)?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Column {
                Text(stringResource(R.string.tasks_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    stringResource(R.string.tasks_summary, data.openTasks.size, data.harvestedTasks.size),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            QuickAdd(
                labels = data.labels,
                onAdd = viewModel::add,
                onNewLabel = { onCreated ->
                    newLabelFor = onCreated
                    dialog = TaskDialog.Labels
                },
                onManageLabels = {
                    newLabelFor = null
                    dialog = TaskDialog.Labels
                },
            )
        }
        item { TipBox() }

        if (data.openTasks.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.tasks_empty),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                )
            }
        }
        items(data.openTasks, key = { it.id }) { task ->
            TaskRow(
                task = task,
                label = data.labelOf(task),
                active = task.id == data.activeTaskId,
                onSelect = {
                    if (data.activeTaskId != task.id) {
                        viewModel.select(task.id)
                        Toast.makeText(context, context.getString(R.string.task_selected, task.title), Toast.LENGTH_SHORT).show()
                    }
                },
                onStart = {
                    viewModel.startNow(task.id)
                    onGoToTimer()
                },
                onEdit = { dialog = TaskDialog.Edit(task.id) },
            )
        }

        if (data.harvestedTasks.isNotEmpty()) {
            item {
                TextButton(onClick = { showHarvested = !showHarvested }) {
                    Text(
                        stringResource(R.string.harvested_count, data.harvestedTasks.size) + if (showHarvested) "  ▲" else "  ▼",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            if (showHarvested) {
                items(data.harvestedTasks, key = { "h${it.id}" }) { task ->
                    HarvestedRow(task, onRestore = { viewModel.restore(task.id) })
                }
            }
        }

        // Yanlışlıkla basılmasın diye en altta ve çizgiyle ayrılmış
        item {
            Column(Modifier.padding(top = 18.dp)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TextButton(
                    onClick = { dialog = TaskDialog.ClearAll },
                    enabled = data.tasks.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) { Text(
                        stringResource(R.string.clear_tasks),
                        color = if (data.tasks.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                    ) }
            }
        }
    }

    when (val d = dialog) {
        is TaskDialog.Edit -> data.tasks.firstOrNull { it.id == d.id }?.let { task ->
            EditTaskSheet(
                task = task,
                labels = data.labels,
                onSave = { title, est, label -> viewModel.update(task.id, title, est, label) },
                onHarvest = {
                    viewModel.harvest(task.id)
                    Toast.makeText(context, context.getString(R.string.task_harvested, task.title), Toast.LENGTH_SHORT).show()
                },
                onDelete = { dialog = TaskDialog.Delete(task.id) },
                onNewLabel = { onCreated ->
                    newLabelFor = onCreated
                    dialog = TaskDialog.Labels
                },
                onDismiss = { dialog = null },
            )
        } ?: run { dialog = null }
        is TaskDialog.Delete -> data.tasks.firstOrNull { it.id == d.id }?.let { task ->
            DangerConfirmDialog(
                title = stringResource(R.string.delete_task_title),
                message = stringResource(R.string.delete_task_message, task.title),
                confirm = stringResource(R.string.delete),
                onConfirm = { viewModel.delete(task.id) },
                onDismiss = { dialog = null },
            )
        }
        TaskDialog.Labels -> LabelSheet(
            data = data,
            onAdd = { name, color ->
                viewModel.addLabel(name, color)
                val created = viewModel.data.value.labels.lastOrNull()
                newLabelFor?.let { cb -> created?.let { cb(it.id) } }
                if (newLabelFor != null) dialog = null
            },
            onDelete = viewModel::deleteLabel,
            onDismiss = { dialog = null },
        )
        TaskDialog.ClearAll -> DangerConfirmDialog(
            title = stringResource(R.string.clear_tasks_title),
            message = stringResource(R.string.clear_tasks_message),
            confirm = stringResource(R.string.delete),
            onConfirm = viewModel::clearTasks,
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

// Yeşilden kırmızıya olgunlaşan küçük domates
@Composable
fun RipeTomato(ripeness: Float, size: Int = 36) {
    val body = lerp(Color(0xFF7FBF4A), Color(0xFFE5533D), ripeness)
    Box(Modifier.size(size.dp)) {
        Box(Modifier.fillMaxSize().padding(top = (size / 9).dp).clip(CircleShape).background(body))
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .size((size / 2.6).dp, (size / 5).dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0xFF3F7D2A)),
        )
    }
}

// Üstte yazıp eklemek için kutu, altında domates sayısı ve etiket seçimi hep görünür
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAdd(
    labels: List<Label>,
    onAdd: (String, Int, Long?) -> Unit,
    onNewLabel: ((Long) -> Unit) -> Unit,
    onManageLabels: () -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var estimate by rememberSaveable { mutableIntStateOf(1) }
    var labelId by rememberSaveable { mutableStateOf<Long?>(null) }
    val focus = LocalFocusManager.current
    val submit = {
        if (title.isNotBlank()) {
            onAdd(title, estimate, labelId)
            title = ""
            estimate = 1
            labelId = null
            focus.clearFocus()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 60) title = it },
                placeholder = { Text(stringResource(R.string.task_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            )
            Button(onClick = submit, enabled = title.isNotBlank()) { Text(stringResource(R.string.task_add)) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.how_many_tomatoes), modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Stepper(estimate, onChange = { estimate = it })
        }
        LabelChips(
            labels = labels,
            selected = labelId,
            onPick = { labelId = it },
            onNew = { onNewLabel { id -> labelId = id } },
            onManage = onManageLabels,
        )
    }
}

// Domates sayısı için küçük artı eksi
@Composable
private fun Stepper(value: Int, onChange: (Int) -> Unit, range: IntRange = 1..20) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SmallRound("−", enabled = value > range.first) { onChange(value - 1) }
        Text("$value 🍅", fontWeight = FontWeight.Bold, modifier = Modifier.width(52.dp), textAlign = TextAlign.Center)
        SmallRound("+", enabled = value < range.last) { onChange(value + 1) }
    }
}

@Composable
private fun SmallRound(text: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (enabled) colors.primaryContainer else colors.surfaceContainerHigh)
            .clickable(enabled = enabled, onClick = onClick),
    ) { Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.onPrimaryContainer) }
}

// Etiketsiz, var olan etiketler, yeni etiket ve etiketleri yönetme çipleri
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LabelChips(
    labels: List<Label>,
    selected: Long?,
    onPick: (Long?) -> Unit,
    onNew: () -> Unit,
    onManage: (() -> Unit)? = null,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Chip(stringResource(R.string.no_label), null, selected == null) { onPick(null) }
        labels.forEach { l -> Chip(l.name, labelColor(l.colorIndex), selected == l.id) { onPick(l.id) } }
        Chip(stringResource(R.string.new_label), null, false, dashed = true, onClick = onNew)
        if (onManage != null && labels.isNotEmpty()) Chip(stringResource(R.string.manage_labels), null, false, dashed = true, onClick = onManage)
    }
}

@Composable
private fun Chip(text: String, dot: Color?, selected: Boolean, dashed: Boolean = false, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) colors.primaryContainer else colors.surfaceContainerHigh)
            .border(
                if (selected) 2.dp else 1.dp,
                if (selected) colors.primary else if (dashed) colors.outline else Color.Transparent,
                CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        if (dot != null) Box(Modifier.size(10.dp).clip(CircleShape).background(dot))
        Text(text, style = MaterialTheme.typography.labelLarge, color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant)
    }
}

// Göreve dokun, ▶ ve ✎ düğmelerinin ne yaptığını hep gösteren üç sütunlu bilgi
@Composable
private fun TipBox() {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.primaryContainer.copy(alpha = .6f))
            .padding(vertical = 10.dp),
    ) {
        TipColumn(stringResource(R.string.tip_tap_title), stringResource(R.string.tip_tap))
        Box(Modifier.width(1.dp).fillMaxHeight().background(colors.outlineVariant))
        TipColumn(stringResource(R.string.tip_play_title), stringResource(R.string.tip_play))
        Box(Modifier.width(1.dp).fillMaxHeight().background(colors.outlineVariant))
        TipColumn(stringResource(R.string.tip_edit_title), stringResource(R.string.tip_edit))
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TipColumn(title: String, body: String) {
    Column(Modifier.weight(1f).padding(horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

// Tek görev satırı: domates, ad, ilerleme, başlat ve düzenle
@Composable
private fun TaskRow(
    task: Task,
    label: Label?,
    active: Boolean,
    onSelect: () -> Unit,
    onStart: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(18.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (active) colors.primaryContainer else colors.surfaceContainer)
            .border(if (active) 2.dp else 0.dp, if (active) colors.primary else Color.Transparent, shape)
            .clickable(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        RipeTomato(task.ripeness)
        Column(Modifier.weight(1f)) {
            Text(task.title, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val progress = if (task.remaining == 0) stringResource(R.string.task_ripe)
            else stringResource(R.string.task_progress, task.pomodoros, task.estimate, task.remaining)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (label != null) Box(Modifier.size(8.dp).clip(CircleShape).background(labelColor(label.colorIndex)))
                Text(progress, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1)
            }
            if (active) Text(stringResource(R.string.task_active), style = MaterialTheme.typography.labelSmall, color = colors.primary, fontWeight = FontWeight.Bold)
        }
        FilledIconButton(
            onClick = onStart,
            modifier = Modifier.size(40.dp),
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.primary),
        ) {
            Icon(painterResource(R.drawable.ic_play_fill), contentDescription = stringResource(R.string.tip_play_title), modifier = Modifier.size(18.dp))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outline, CircleShape)
                .clickable(onClick = onEdit),
        ) { Text("✎", fontSize = 18.sp, color = colors.onSurface) }
    }
}

@Composable
private fun HarvestedRow(task: Task, onRestore: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text("🧺")
        Text(task.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${task.pomodoros} 🍅", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = onRestore) { Text(stringResource(R.string.restore)) }
    }
}

// Alttan açılan düzenleme paneli
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditTaskSheet(
    task: Task,
    labels: List<Label>,
    onSave: (String, Int, Long?) -> Unit,
    onHarvest: () -> Unit,
    onDelete: () -> Unit,
    onNewLabel: ((Long) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember(task.id) { mutableStateOf(task.title) }
    var estimate by remember(task.id) { mutableIntStateOf(task.estimate) }
    var labelId by remember(task.id) { mutableStateOf(task.labelId) }
    val save = {
        if (title.isNotBlank() && (title != task.title || estimate != task.estimate || labelId != task.labelId)) {
            onSave(title, estimate, labelId)
        }
    }
    ModalBottomSheet(
        onDismissRequest = {
            save()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.edit_task), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 60) title = it },
                singleLine = true,
                label = { Text(stringResource(R.string.task_name)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.how_many_tomatoes), modifier = Modifier.weight(1f))
                Stepper(estimate, onChange = { estimate = it }, range = maxOf(1, task.pomodoros)..20)
            }
            LabelChips(labels, labelId, onPick = { labelId = it }, onNew = { onNewLabel { id -> labelId = id } })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = {
                        save()
                        onHarvest()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) { Text(stringResource(R.string.harvest)) }
            }
            Button(
                onClick = {
                    save()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

// Yeni etiket ekleme, renk seçme ve var olan etiketleri silme paneli
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LabelSheet(
    data: AppData,
    onAdd: (String, Int) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var color by remember { mutableIntStateOf(data.labels.size % LabelColors.size) }
    var deleting by remember { mutableStateOf<Label?>(null) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.labels), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 20) name = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.label_placeholder)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(stringResource(R.string.color), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LabelColors.forEachIndexed { i, c ->
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (i == color) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            .clickable { color = i },
                    )
                }
            }
            Button(
                onClick = {
                    onAdd(name, color)
                    name = ""
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(R.string.add_label)) }

            if (data.labels.isNotEmpty()) {
                Text(stringResource(R.string.existing_labels), style = MaterialTheme.typography.labelLarge)
                data.labels.forEach { l ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(labelColor(l.colorIndex)))
                        Text(l.name, modifier = Modifier.weight(1f))
                        Text(
                            stringResource(R.string.label_task_count, data.tasks.count { it.labelId == l.id }),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(onClick = { deleting = l }) { Text("✕", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
    deleting?.let { l ->
        DangerConfirmDialog(
            title = stringResource(R.string.delete_label_title),
            message = stringResource(R.string.delete_label_message, l.name),
            confirm = stringResource(R.string.delete),
            onConfirm = { onDelete(l.id) },
            onDismiss = { deleting = null },
        )
    }
}
