package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.ExpenseViewModel
import com.example.util.BackupUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(viewModel: ExpenseViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val expenses by viewModel.allExpenses.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var showCurrency by remember { mutableStateOf(false) }
    var showTheme by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    fun runOperation(block: suspend () -> String) = scope.launch {
        busy = true
        val message = runCatching { withContext(Dispatchers.IO) { block() } }
            .getOrElse { "Operation failed: ${it.message ?: "unknown error"}" }
        busy = false
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runOperation {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                it.write(BackupUtils.createJsonBackup(expenses))
            } ?: throw IllegalStateException("Could not open the selected destination.")
            "Backup exported successfully."
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runOperation {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalArgumentException("Could not read the selected backup.")
            val backup = BackupUtils.parseJsonBackup(text).getOrElse { throw it }
            val imported = viewModel.mergeBackup(backup.expenses)
            "Backup imported: $imported new transaction(s); ${backup.expenses.size - imported} duplicate(s) skipped."
        }
    }

    Scaffold { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())
        ) {
            Spacer(Modifier.height(12.dp))
            Text("Settings & Data", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.height(16.dp))
            SettingsCard("PREFERENCES") {
                SettingsRow("Currency", currency, Icons.Default.AttachMoney, !busy) { showCurrency = true }
                HorizontalDivider()
                SettingsRow("App Theme", theme, Icons.Default.Palette, !busy) { showTheme = true }
            }
            Spacer(Modifier.height(20.dp))
            SettingsCard("BACKUP & DATA") {
                SettingsRow("Export Backup (JSON)", "${expenses.size} transactions", Icons.Default.Backup, !busy, "backup_json_item") {
                    exportLauncher.launch("ExpenseTracker_Backup.json")
                }
                HorizontalDivider()
                SettingsRow("Import Backup (JSON)", "Merge transactions", Icons.Default.Restore, !busy, "restore_json_item") {
                    importLauncher.launch(arrayOf("application/json", "text/json"))
                }
                HorizontalDivider()
                SettingsRow("Delete All Data", "Clear local ledger", Icons.Default.DeleteForever, !busy, "delete_all_data_item") { showDelete = true }
            }
            if (busy) {
                Spacer(Modifier.height(18.dp))
                CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                Text("Working safely in the background…", Modifier.align(Alignment.CenterHorizontally))
            }
        }
    }

    if (showCurrency) ChoiceDialog("Select Currency", listOf("Rs.", "$", "€", "£", "₹", "PKR", "AED", "SAR", "CAD", "AUD", "¥"), currency, { viewModel.setCurrency(it); showCurrency = false }, { showCurrency = false })
    if (showTheme) ChoiceDialog("Select App Theme", listOf("SYSTEM", "LIGHT", "DARK"), theme, { viewModel.setThemeMode(it); showTheme = false }, { showTheme = false })
    if (showDelete) AlertDialog(
        onDismissRequest = { showDelete = false }, title = { Text("Delete all data?") },
        text = { Text("This permanently removes every local transaction. Export a JSON backup first if you need one.") },
        confirmButton = { TextButton(onClick = { viewModel.deleteAllData(); showDelete = false }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } }
    )
}

@Composable private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(8.dp))
    Card(Modifier.fillMaxWidth(), RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) { Column { content() } }
}

@Composable private fun SettingsRow(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, tag: String = title, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(16.dp).testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
        Spacer(Modifier.padding(8.dp))
        Column { Text(title, fontWeight = FontWeight.SemiBold); Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline) }
    }
}

@Composable private fun ChoiceDialog(title: String, choices: List<String>, selected: String, onChoice: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Column { choices.forEach { choice ->
        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().clickable { onChoice(choice) }, verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = choice == selected, onClick = { onChoice(choice) }); Text(choice)
        }
    } } }, confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}
