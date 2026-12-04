package com.luoyuan.ledger

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun AmountDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (Long) -> Unit) {
    var raw by rememberSaveable { mutableStateOf(initial) }
    val value = parseCents(raw)
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = {
        OutlinedTextField(raw, { raw = it }, label = { Text("预算金额（元）") }, singleLine = true,
            isError = raw.isNotBlank() && value == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
    }, confirmButton = {
        TextButton(onClick = { value?.let(onConfirm) }, enabled = value != null) { Text("保存") }
    }, dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EntryEditor(entry: Entry?, initialDate: LocalDate, saving: Boolean,
    onSave: (Entry) -> Unit, onDelete: (Long) -> Unit) {
    val context = LocalContext.current
    var kindName by rememberSaveable { mutableStateOf((entry?.kind ?: EntryKind.Expense).name) }
    val kind = EntryKind.valueOf(kindName)
    var category by rememberSaveable { mutableStateOf(entry?.category ?: kind.categories.first()) }
    var raw by rememberSaveable { mutableStateOf(entry?.cents?.let(::editAmount).orEmpty()) }
    var note by rememberSaveable { mutableStateOf(entry?.note.orEmpty()) }
    var day by rememberSaveable { mutableStateOf((entry?.date ?: initialDate).toString()) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.parse(day)
    val cents = parseCents(raw)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(if (entry == null) "记一笔" else "编辑账单", style = MaterialTheme.typography.headlineMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EntryKind.entries.forEach { option ->
                FilterChip(selected = kind == option, onClick = {
                    if (kind != option) {
                        kindName = option.name
                        category = option.categories.first()
                    }
                }, label = { Text(option.label) })
            }
        }
        OutlinedTextField(raw, { raw = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("金额（元）") }, isError = raw.isNotBlank() && cents == null,
            supportingText = { if (raw.isNotBlank() && cents == null) Text("输入大于 0 的金额，最多两位小数") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Text("分类", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            kind.categories.forEach { option ->
                FilterChip(selected = category == option, onClick = { category = option }, label = { Text(option) })
            }
        }
        OutlinedButton(onClick = {
            DatePickerDialog(context, { _, year, month, dayOfMonth ->
                day = LocalDate.of(year, month + 1, dayOfMonth).toString()
            }, date.year, date.monthValue - 1, date.dayOfMonth).show()
        }) { Text("日期  $day") }
        OutlinedTextField(note, { note = it.take(80) }, modifier = Modifier.fillMaxWidth(),
            label = { Text("备注（选填）") }, maxLines = 2)
        Button(onClick = {
            if (cents != null) onSave(Entry(entry?.id ?: 0L, cents, kind, category, date, note.trim()))
        }, enabled = cents != null && !saving, modifier = Modifier.fillMaxWidth()) { Text("保存账单") }
        if (entry != null) TextButton(onClick = { confirmDelete = true }, enabled = !saving) {
            Text("删除账单", color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(16.dp))
    }
    if (confirmDelete && entry != null) {
        AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("删除这笔账单？") },
            text = { Text("${entry.category}  ${money(entry.cents)}") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete(entry.id) }) { Text("确认删除") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("取消") } })
    }
}
