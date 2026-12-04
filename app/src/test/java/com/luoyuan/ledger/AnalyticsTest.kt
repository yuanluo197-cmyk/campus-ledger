package com.luoyuan.ledger

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class AnalyticsTest {
    private fun row(id: Long, cents: Long, category: String, kind: EntryKind = EntryKind.Expense) =
        Entry(id, cents, kind, category, LocalDate.of(2026, 11, 26), "")

    @Test fun amountUsesExactCentsAndRejectsInvalidInput() {
        assertEquals(101L, parseCents("1.01"))
        assertEquals(10L, parseCents("0.1"))
        assertEquals(999999999L, parseCents("9999999.99"))
        listOf("0", "-1", "12.345", "10000000", "1e2", "").forEach { assertNull(parseCents(it)) }
    }

    @Test fun categoriesExcludeIncomeAndCombineEqualCategories() {
        val result = summarize(listOf(row(1, 1800, "餐饮"), row(2, 200, "餐饮"),
            row(3, 6500, "学习"), row(4, 20000, "生活费", EntryKind.Income)))
        assertEquals(8500L, result.expense)
        assertEquals(20000L, result.income)
        assertEquals(11500L, result.balance)
        assertEquals(listOf(CategoryTotal("学习", 6500), CategoryTotal("餐饮", 2000)), result.categories)
    }

    @Test fun budgetHandlesAllBoundaries() {
        assertEquals("尚未设置预算", BudgetStatus(0, null).message)
        assertEquals("支出在预算内", BudgetStatus(7999, 10000).message)
        assertEquals("接近预算上限", BudgetStatus(8000, 10000).message)
        assertEquals("预算已用完", BudgetStatus(10000, 10000).message)
        val over = BudgetStatus(10300, 10000)
        assertEquals("已超出预算", over.message)
        assertEquals(-300L, over.remaining)
    }
}
