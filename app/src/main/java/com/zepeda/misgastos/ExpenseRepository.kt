package com.zepeda.misgastos

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Guarda y recupera los gastos en el dispositivo (SharedPreferences, en formato JSON).
 * Ningún dato sale del teléfono.
 */
class ExpenseRepository(context: Context) {

    private val prefs = context.getSharedPreferences("mis_gastos", Context.MODE_PRIVATE)

    fun load(): List<Expense> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).map { i ->
                val o = array.getJSONObject(i)
                Expense(
                    id = o.getLong("id"),
                    description = o.getString("description"),
                    amount = o.getDouble("amount"),
                    category = o.getString("category"),
                    date = o.getString("date")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(expenses: List<Expense>) {
        val array = JSONArray()
        expenses.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("description", it.description)
                    .put("amount", it.amount)
                    .put("category", it.category)
                    .put("date", it.date)
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private companion object {
        const val KEY = "expenses"
    }
}
