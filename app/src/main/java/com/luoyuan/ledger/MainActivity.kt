package com.luoyuan.ledger

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

class MainActivity : ComponentActivity() {
    private val database by lazy { LedgerDb(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Color(0xFF145B50), onPrimary = Color.White,
                primaryContainer = Color(0xFFD2F1E5), onPrimaryContainer = Color(0xFF103E35),
                secondaryContainer = Color(0xFFDDEDE6), background = Color(0xFFF8FAF4),
                surface = Color(0xFFF8FAF4), surfaceVariant = Color(0xFFE4ECE5)
            )) { LedgerApp(database) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LedgerApp(database: LedgerDb) {
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf(LedgerSnapshot()) }
    var loaded by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var monthKey by rememberSaveable { mutableStateOf(YearMonth.now().toString()) }
    var page by rememberSaveable { mutableStateOf(0) }
    var editorId by rememberSaveable { mutableStateOf<Long?>(null) }
    val month = YearMonth.parse(monthKey)
    val entries = remember(snapshot, month) {
        snapshot.entries.filter { YearMonth.from(it.date) == month }
    }
    val totals = remember(entries) { summarize(entries) }

    suspend fun refresh() {
        snapshot = withContext(Dispatchers.IO) { database.read() }
        loaded = true
    }

    fun retry() {
        scope.launch {
            try { refresh() } catch (_: android.database.sqlite.SQLiteException) {
                feedback = "无法读取本地账本，请重试"
            }
        }
    }

    LaunchedEffect(database) { retry() }

    fun change(write: () -> Unit, success: () -> Unit = {}) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { write() }
                success()
                refresh()
            } catch (_: android.database.sqlite.SQLiteException) {
                feedback = "本地数据库操作失败"
            } catch (_: IllegalStateException) {
                feedback = "记录已变动，请重新打开账本"
            } finally {
                busy = false
            }
        }
    }

    BackHandler(enabled = editorId != null && !busy) { editorId = null }
    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    if (editorId != null) TextButton(onClick = { editorId = null }, enabled = !busy) { Text("返回") }
                })
        },
        bottomBar = {
            if (editorId == null) NavigationBar {
                val labels = listOf("账本", "统计", "预算")
                val marks = listOf("▤", "▥", "◉")
                labels.forEachIndexed { index, label ->
                    NavigationBarItem(selected = page == index, onClick = { page = index },
                        icon = { Text(marks[index], style = MaterialTheme.typography.titleLarge) }, label = { Text(label) })
                }
            }
        },
        floatingActionButton = {
            if (loaded && !busy && editorId == null && page == 0) ExtendedFloatingActionButton(
                text = { Text("记一笔") }, icon = { Text("+", style = MaterialTheme.typography.titleLarge) },
                onClick = { editorId = 0L })
        }
    ) { inset ->
        Column(Modifier.padding(inset).fillMaxSize().padding(horizontal = 16.dp)) {
            val editing = editorId
            when {
                !loaded -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (feedback == null) "正在读取账本…" else "账本暂时无法读取")
                    if (feedback != null) Button(onClick = { feedback = null; retry() }) { Text("重试") }
                }
                editing != null -> {
                    val entry = snapshot.entries.firstOrNull { it.id == editing }
                    if (editing != 0L && entry == null) {
                        Text("这笔账单已不存在")
                    } else {
                        val today = LocalDate.now()
                        EntryEditor(entry, if (YearMonth.from(today) == month) today else month.atDay(1),
                            busy, onSave = { updated ->
                                change({ database.save(updated) }) {
                                    monthKey = YearMonth.from(updated.date).toString()
                                    editorId = null
                                }
                            }, onDelete = { id -> change({ database.delete(id) }) { editorId = null } })
                    }
                }
                else -> {
                    MonthBar(month, enabled = !busy) { monthKey = it.toString() }
                    when (page) {
                        0 -> LedgerScreen(entries, totals) { editorId = it.id }
                        1 -> key(month) { StatsScreen(totals, entries) { editorId = it.id } }
                        2 -> key(month) {
                            BudgetScreen(BudgetStatus(totals.expense, snapshot.budgets[month]), busy) {
                                change({ database.saveBudget(month, it) })
                            }
                        }
                    }
                }
            }
        }
    }
    val message = feedback
    if (message != null) AlertDialog(onDismissRequest = { feedback = null }, title = { Text(message) },
        confirmButton = { TextButton(onClick = { feedback = null }) { Text("确定") } })
}

@Composable
private fun MonthBar(month: YearMonth, enabled: Boolean, onChange: (YearMonth) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { onChange(month.minusMonths(1)) }, enabled = enabled) { Text("‹ 上月") }
        Text("${month.year} 年 ${month.monthValue} 月", style = MaterialTheme.typography.titleMedium)
        TextButton(onClick = { onChange(month.plusMonths(1)) }, enabled = enabled) { Text("下月 ›") }
    }
}

@Composable
private fun LedgerScreen(entries: List<Entry>, totals: MonthlyTotals, onEdit: (Entry) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("本月结余", color = MaterialTheme.colorScheme.onPrimary)
                    Text(money(totals.balance), style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onPrimary)
                    Text("收入 ${money(totals.income)}    支出 ${money(totals.expense)}",
                        color = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }
        item { Text("账单明细", style = MaterialTheme.typography.titleLarge) }
        if (entries.isEmpty()) item { Text("本月还没有账单。点「记一笔」开始记录。") }
        entries.groupBy { it.date }.forEach { (date, rows) ->
            item(key = date.toString()) {
                Text(date.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(rows, key = { it.id }) { entry -> EntryRow(entry) { onEdit(entry) } }
        }
    }
}

@Composable
fun EntryRow(entry: Entry, onClick: () -> Unit) {
    val income = entry.kind == EntryKind.Income
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(entry.category, style = MaterialTheme.typography.titleMedium)
                if (entry.note.isNotBlank()) Text(entry.note, style = MaterialTheme.typography.bodySmall)
            }
            Text((if (income) "+" else "−") + money(entry.cents),
                color = if (income) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        }
    }
}
