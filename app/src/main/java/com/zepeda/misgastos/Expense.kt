package com.zepeda.misgastos

/** Categorías disponibles para clasificar un gasto. */
val CATEGORIES = listOf("Comida", "Transporte", "Servicios", "Entretenimiento", "Otros")

/** Modelo de datos de un gasto. */
data class Expense(
    val id: Long,
    val description: String,
    val amount: Double,
    val category: String,
    val date: String
)
