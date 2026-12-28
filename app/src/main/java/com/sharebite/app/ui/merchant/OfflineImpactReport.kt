package com.sharebite.app.ui.merchant

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sharebite.app.data.repository.MerchantRepository

@Composable
fun OfflineImpactReport(padding: PaddingValues, onBack: () -> Unit) {
    var lines by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(Unit) {
        val repository = MerchantRepository()
        val reservations = repository.getMyReservations()
        val requests = repository.getMyAllRequests()
        val completedUsers = reservations.filter { it.status == "Completed" }
        val completedCharities = requests.filter { it.status == "Completed" }
        lines = listOf(
            "Completed user pickups: ${completedUsers.size}",
            "Completed charity pickups: ${completedCharities.size}",
            "Collected quantity (mixed units): ${completedUsers.sumOf { it.quantityNum } + completedCharities.sumOf { it.quantity }}",
            "Cancelled pickups: ${reservations.count { it.status == "Cancelled" } + requests.count { it.status == "Cancelled" }}"
        )
    }
    Column(Modifier.fillMaxSize().padding(padding).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Offline demo activity", style = MaterialTheme.typography.headlineSmall)
        Text("Calculated from this device's saved records. These are simulated pickups, not real-world impact measurements.")
        lines.forEach { Text(it) }
        Text("Quantities may use different units. No weight, meal or CO2 conversion is claimed.")
        Button(onClick = onBack) { Text("Back to Dashboard") }
    }
}
