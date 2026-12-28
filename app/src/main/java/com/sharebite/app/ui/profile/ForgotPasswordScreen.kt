package com.sharebite.app.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sharebite.app.BuildConfig

@Suppress("UNUSED_PARAMETER")
@Composable
fun ForgotPasswordScreen(paddingValues: PaddingValues, onBack: () -> Unit, onSendResetLink: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(paddingValues).padding(24.dp)) {
        Text("Password recovery", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(16.dp))
        Text(if (BuildConfig.OFFLINE_DEMO)
            "Sample accounts use DemoPass123!. To restore them, return to sign-in and choose Reset demo data. This clears this device's demo records. Signed-in users can change their password using the current password."
        else "This prototype has no verified email recovery service. Contact the project maintainer, or use Change Password while signed in. An email address alone cannot authorize a password reset.")
        Spacer(Modifier.height(20.dp))
        Button(onClick = onBack) { Text("Go back") }
    }
}
