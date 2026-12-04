package com.luoyuan.ledger

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

enum class EntryKind(val label: String, val categories: List<String>) {
    Expense("支出", listOf("餐饮", "交通", "学习", "日用品", "娱乐", "其他")),
    Income("收入", listOf("生活费", "兼职", "奖学金", "其他收入"))
}

data class Entry(val id: Long, val cents: Long, val kind: EntryKind,
    val category: String, val date: LocalDate, val note: String)

data class LedgerSnapshot(val entries: List<Entry> = emptyList(), val budgets: Map<YearMonth, Long> = emptyMap())

fun parseCents(raw: String): Long? {
    val input = raw.trim()
    if (!Regex("[0-9]{1,7}(\\.[0-9]{1,2})?").matches(input)) return null
    val cents = input.toBigDecimal().movePointRight(2).longValueExact()
    return cents.takeIf { it > 0 }
}

fun amount(cents: Long): String = String.format(Locale.ROOT, "%,.2f",
    java.math.BigDecimal.valueOf(cents, 2))
fun money(cents: Long) = "¥" + amount(cents)
fun editAmount(cents: Long) = java.math.BigDecimal.valueOf(cents, 2).toPlainString()

class LedgerDb(context: Context) : SQLiteOpenHelper(context.applicationContext, "campus-ledger.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE entries (
              id INTEGER PRIMARY KEY AUTOINCREMENT,
              cents INTEGER NOT NULL CHECK(cents > 0),
              kind TEXT NOT NULL, category TEXT NOT NULL,
              entry_date TEXT NOT NULL, note TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX entries_date ON entries(entry_date)")
        db.execSQL("CREATE TABLE budgets (month TEXT PRIMARY KEY, cents INTEGER NOT NULL CHECK(cents > 0))")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("数据库版本不受支持")
    }

    fun read(): LedgerSnapshot {
        val db = readableDatabase
        val entries = db.query("entries", arrayOf("id", "cents", "kind", "category", "entry_date", "note"),
            null, null, null, null, "entry_date DESC, id DESC").use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(Entry(cursor.getLong(0), cursor.getLong(1), EntryKind.valueOf(cursor.getString(2)),
                        cursor.getString(3), LocalDate.parse(cursor.getString(4)), cursor.getString(5)))
                }
            }
        }
        val budgets = db.query("budgets", arrayOf("month", "cents"), null, null, null, null, null).use { cursor ->
            buildMap {
                while (cursor.moveToNext()) put(YearMonth.parse(cursor.getString(0)), cursor.getLong(1))
            }
        }
        return LedgerSnapshot(entries, budgets)
    }

    fun save(entry: Entry) {
        val values = ContentValues().apply {
            put("cents", entry.cents)
            put("kind", entry.kind.name)
            put("category", entry.category)
            put("entry_date", entry.date.toString())
            put("note", entry.note)
        }
        if (entry.id == 0L) writableDatabase.insertOrThrow("entries", null, values)
        else check(writableDatabase.update("entries", values, "id=?", arrayOf(entry.id.toString())) == 1)
    }

    fun delete(id: Long) {
        check(writableDatabase.delete("entries", "id=?", arrayOf(id.toString())) == 1)
    }

    fun saveBudget(month: YearMonth, limit: Long?) {
        if (limit == null) {
            writableDatabase.delete("budgets", "month=?", arrayOf(month.toString()))
            return
        }
        val values = ContentValues().apply { put("month", month.toString()); put("cents", limit) }
        check(writableDatabase.insertWithOnConflict("budgets", null, values, SQLiteDatabase.CONFLICT_REPLACE) != -1L)
    }
}
