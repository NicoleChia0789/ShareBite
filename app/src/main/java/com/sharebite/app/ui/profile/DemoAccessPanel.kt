package com.sharebite.app.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sharebite.app.data.remote.BackendProvider
import kotlinx.coroutines.launch

@Composable
fun DemoAccessPanel(onChoose: (String, String) -> Unit) {
    var showReset by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text("OFFLINE DEMO — data stays on this device", style = MaterialTheme.typography.titleSmall)
            Text("Password for all demo accounts: DemoPass123!", style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("Merchant", "User", "Charity").forEach { role ->
                    TextButton(onClick = { onChoose("${role.lowercase()}@sharebite.demo", "DemoPass123!") }) {
                        Text("Use $role")
                    }
                }
            }
            TextButton(onClick = { showReset = true }) { Text("Reset demo data") }
        }
    }
    if (showReset) AlertDialog(
        onDismissRequest = { showReset = false },
        title = { Text("Reset this device's demo data?") },
        text = { Text("This removes local accounts, donations, requests and reservations and restores the sample accounts. It does not contact a server.") },
        confirmButton = { TextButton(onClick = { scope.launch { BackendProvider.resetDemoData(); showReset = false } }) { Text("Reset") } },
        dismissButton = { TextButton(onClick = { showReset = false }) { Text("Keep data") } }
    )
}
