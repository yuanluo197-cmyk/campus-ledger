package com.luoyuan.ledger

data class CategoryTotal(val category: String, val cents: Long)
data class MonthlyTotals(val income: Long, val expense: Long, val categories: List<CategoryTotal>) {
    val balance get() = income - expense
}

fun summarize(entries: List<Entry>): MonthlyTotals {
    val expenses = entries.filter { it.kind == EntryKind.Expense }
    return MonthlyTotals(
        income = entries.filter { it.kind == EntryKind.Income }.sumOf { it.cents },
        expense = expenses.sumOf { it.cents },
        categories = expenses.groupBy { it.category }
            .map { (category, rows) -> CategoryTotal(category, rows.sumOf { it.cents }) }
            .sortedWith(compareByDescending<CategoryTotal> { it.cents }.thenBy { it.category })
    )
}

data class BudgetStatus(val spent: Long, val limit: Long?) {
    val remaining: Long? get() = limit?.minus(spent)
    val fraction: Float get() = limit?.let { (spent.toDouble() / it).toFloat() } ?: 0f
    val message: String get() = when {
        limit == null -> "尚未设置预算"
        spent > limit -> "已超出预算"
        spent == limit -> "预算已用完"
        spent * 5 >= limit * 4 -> "接近预算上限"
        else -> "支出在预算内"
    }
}
