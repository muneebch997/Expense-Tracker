package com.example.ui.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.Expense
import com.example.ui.components.AddEditExpenseDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExpenseHistoryScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.ExpenseViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    data object Dashboard : Screen("dashboard", "Dashboard", Icons.Default.Dashboard)
    data object History : Screen("history", "History", Icons.Default.History)
    data object Calendar : Screen("calendar", "Calendar", Icons.Default.CalendarMonth)
    data object Reports : Screen("reports", "Reports", Icons.Default.BarChart)
    data object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

@Composable
fun MainAppNavigation(viewModel: ExpenseViewModel) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val currencySymbol by viewModel.currency.collectAsStateWithLifecycle()

    val useDarkTheme = when (themeMode) {
        "LIGHT" -> false
        "DARK" -> true
        else -> isSystemInDarkTheme()
    }

    MyApplicationTheme(darkTheme = useDarkTheme) {
        val navController = rememberNavController()
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Dashboard.route

        val items = listOf(
            Screen.Dashboard,
            Screen.History,
            Screen.Calendar,
            Screen.Reports,
            Screen.Settings
        )

        var showAddEditDialog by remember { mutableStateOf(false) }
        var expenseToEdit by remember { mutableStateOf<Expense?>(null) }

        var showDeleteDialog by remember { mutableStateOf(false) }
        var expenseToDelete by remember { mutableStateOf<Expense?>(null) }

        Scaffold(
            bottomBar = {
                NavigationBar {
                    items.forEach { screen ->
                        NavigationBarItem(
                            selected = currentRoute == screen.route,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(imageVector = screen.icon, contentDescription = screen.title) },
                            label = { Text(screen.title, fontWeight = if (currentRoute == screen.route) FontWeight.Bold else FontWeight.Normal) },
                            modifier = Modifier.testTag("nav_item_${screen.route}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Screen.Dashboard.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(Screen.Dashboard.route) {
                    DashboardScreen(
                        viewModel = viewModel,
                        onNavigateToHistory = { navController.navigate(Screen.History.route) },
                        onAddExpenseClick = {
                            expenseToEdit = null
                            showAddEditDialog = true
                        },
                        onEditExpenseClick = { expense ->
                            expenseToEdit = expense
                            showAddEditDialog = true
                        },
                        onDeleteExpenseClick = { expense ->
                            expenseToDelete = expense
                            showDeleteDialog = true
                        }
                    )
                }

                composable(Screen.History.route) {
                    ExpenseHistoryScreen(
                        viewModel = viewModel,
                        onEditExpenseClick = { expense ->
                            expenseToEdit = expense
                            showAddEditDialog = true
                        },
                        onDeleteExpenseClick = { expense ->
                            expenseToDelete = expense
                            showDeleteDialog = true
                        }
                    )
                }

                composable(Screen.Calendar.route) {
                    CalendarScreen(
                        viewModel = viewModel,
                        onEditExpenseClick = { expense ->
                            expenseToEdit = expense
                            showAddEditDialog = true
                        },
                        onDeleteExpenseClick = { expense ->
                            expenseToDelete = expense
                            showDeleteDialog = true
                        }
                    )
                }

                composable(Screen.Reports.route) {
                    ReportsScreen(
                        viewModel = viewModel
                    )
                }

                composable(Screen.Settings.route) {
                    SettingsScreen(
                        viewModel = viewModel
                    )
                }
            }
        }

        // Global Add/Edit Expense Dialog
        if (showAddEditDialog) {
            AddEditExpenseDialog(
                expenseToEdit = expenseToEdit,
                currencySymbol = currencySymbol,
                onDismiss = { showAddEditDialog = false },
                onSave = { amount, category, paymentMethod, description, date, time ->
                    if (expenseToEdit == null) {
                        viewModel.addExpense(amount, category, paymentMethod, description, date, time)
                    } else {
                        viewModel.updateExpense(expenseToEdit!!, amount, category, paymentMethod, description, date, time)
                    }
                    showAddEditDialog = false
                }
            )
        }

        // Global Delete Expense Confirmation Dialog
        if (showDeleteDialog && expenseToDelete != null) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Delete Expense?") },
                text = { Text("Are you sure you want to delete this expense of $currencySymbol ${expenseToDelete!!.amount} (${expenseToDelete!!.category})?") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.deleteExpense(expenseToDelete!!)
                            showDeleteDialog = false
                            expenseToDelete = null
                        },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
