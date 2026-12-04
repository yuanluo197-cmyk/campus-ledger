package com.luoyuan.ledger

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun StatsScreen(totals: MonthlyTotals, entries: List<Entry>, onEdit: (Entry) -> Unit) {
    var selected by remember(totals.categories.map { it.category }) { mutableStateOf<String?>(null) }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("支出统计", style = MaterialTheme.typography.titleLarge)
            Text("本月支出  ${money(totals.expense)}", style = MaterialTheme.typography.headlineSmall)
        }
        if (totals.categories.isEmpty()) item { Text("本月还没有支出记录。") }
        items(totals.categories, key = { it.category }) { category ->
            val fraction = category.cents.toDouble() / totals.expense
            Card(Modifier.fillMaxWidth().clickable {
                selected = if (selected == category.category) null else category.category
            }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(category.category, style = MaterialTheme.typography.titleMedium)
                        Text("${money(category.cents)}  ·  ${(fraction * 100).roundToInt()}%")
                    }
                    LinearProgressIndicator(progress = { fraction.toFloat() }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        val category = selected
        if (category != null) {
            item { Text("$category · 支出明细", style = MaterialTheme.typography.titleMedium) }
            items(entries.filter { it.kind == EntryKind.Expense && it.category == category }, key = { it.id }) {
                EntryRow(it) { onEdit(it) }
            }
        }
    }
}

@Composable
fun BudgetScreen(status: BudgetStatus, busy: Boolean, onSave: (Long?) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var confirmRemove by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("月度预算", style = MaterialTheme.typography.titleLarge) }
        item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(status.message, style = MaterialTheme.typography.titleMedium)
                    Text(money(status.spent), style = MaterialTheme.typography.headlineLarge)
                    Text("本月已花")
                    val limit = status.limit
                    if (limit != null) {
                        LinearProgressIndicator(progress = { status.fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                        val remaining = limit - status.spent
                        Text("总预算 ${money(limit)}   ·   已用 ${(status.fraction * 100).toLong()}%")
                        Text(if (remaining >= 0) "剩余 ${money(remaining)}" else "超出 ${money(-remaining)}",
                            color = if (remaining < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { editing = true }, enabled = !busy) {
                    Text(if (status.limit == null) "设置预算" else "修改预算")
                }
                if (status.limit != null) TextButton(onClick = { confirmRemove = true }, enabled = !busy) { Text("清除预算") }
            }
        }
        item { Text("预算只统计本月支出。收入会计入账本结余。", color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
    if (editing) {
        AmountDialog("设置本月预算", status.limit?.let(::editAmount).orEmpty(),
            onDismiss = { editing = false }, onConfirm = { editing = false; onSave(it) })
    }
    if (confirmRemove) {
        AlertDialog(onDismissRequest = { confirmRemove = false }, title = { Text("清除本月预算？") },
            text = { Text("已记账单仍保留。") },
            confirmButton = { TextButton(onClick = { confirmRemove = false; onSave(null) }) { Text("清除") } },
            dismissButton = { TextButton(onClick = { confirmRemove = false }) { Text("取消") } })
    }
}
