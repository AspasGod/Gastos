package com.zepeda.misgastos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = ExpenseRepository(applicationContext)
        setContent {
            MaterialTheme { MisGastosApp(repository) }
        }
    }
}

private enum class Screen(val label: String) {
    LIST("Gastos"), ADD("Agregar"), SUMMARY("Resumen")
}

private fun money(value: Double) = String.format(Locale.US, "$%,.2f", value)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisGastosApp(repository: ExpenseRepository) {
    var screen by remember { mutableStateOf(Screen.LIST) }
    val expenses = remember { mutableStateListOf<Expense>().apply { addAll(repository.load()) } }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Mis gastos zepeda") }) },
        bottomBar = {
            NavigationBar {
                Screen.values().forEach { s ->
                    NavigationBarItem(
                        selected = screen == s,
                        onClick = { screen = s },
                        icon = {},
                        label = { Text(s.label) }
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (screen) {
                Screen.LIST -> ExpenseListScreen(expenses) { expense ->
                    expenses.remove(expense)
                    repository.save(expenses.toList())
                }
                Screen.ADD -> AddExpenseScreen { newExpense ->
                    expenses.add(0, newExpense)
                    repository.save(expenses.toList())
                    screen = Screen.LIST
                }
                Screen.SUMMARY -> SummaryScreen(expenses)
            }
        }
    }
}

/** Pantalla principal: total acumulado y lista de gastos. */
@Composable
fun ExpenseListScreen(expenses: List<Expense>, onDelete: (Expense) -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Total acumulado", fontSize = 14.sp)
                Text(
                    money(expenses.sumOf { it.amount }),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        if (expenses.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Aún no tienes gastos. Registra el primero en la pestaña Agregar.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(expenses, key = { it.id }) { expense ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(expense.description, fontWeight = FontWeight.SemiBold)
                                Text("${expense.category} · ${expense.date}", fontSize = 12.sp)
                            }
                            Text(money(expense.amount), fontWeight = FontWeight.Bold)
                            TextButton(onClick = { onDelete(expense) }) { Text("Eliminar") }
                        }
                    }
                }
            }
        }
    }
}

/** Formulario para registrar un nuevo gasto, con validaciones. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(onSave: (Expense) -> Unit) {
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(CATEGORIES.first()) }
    var expanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Descripción") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = { Text("Monto") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
            OutlinedTextField(
                value = category,
                onValueChange = {},
                readOnly = true,
                label = { Text("Categoría") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                CATEGORIES.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = { category = option; expanded = false }
                    )
                }
            }
        }

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = {
                val amount = amountText.replace(",", ".").toDoubleOrNull()
                when {
                    description.isBlank() -> error = "Escribe una descripción."
                    amount == null || amount <= 0.0 -> error = "Ingresa un monto mayor que cero."
                    else -> {
                        error = null
                        val today = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
                        onSave(
                            Expense(
                                id = System.currentTimeMillis(),
                                description = description.trim(),
                                amount = amount,
                                category = category,
                                date = today
                            )
                        )
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Guardar gasto") }
    }
}

/** Resumen: subtotal por categoría. */
@Composable
fun SummaryScreen(expenses: List<Expense>) {
    val totals = CATEGORIES.associateWith { c -> expenses.filter { it.category == c }.sumOf { it.amount } }
    val grand = expenses.sumOf { it.amount }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Gastos por categoría", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        totals.forEach { (category, total) ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp)) {
                    Text(category, Modifier.weight(1f))
                    Text(money(total), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row {
            Text("Total", Modifier.weight(1f), fontWeight = FontWeight.Bold)
            Text(money(grand), fontWeight = FontWeight.Bold)
        }
    }
}
