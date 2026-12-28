package com.sharebite.app.util

import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.sharebite.app.BuildConfig

fun openExternalDemoAware(context: Context, intent: Intent) {
    if (BuildConfig.OFFLINE_DEMO) {
        Toast.makeText(context, "Offline demo: external maps and contact actions are not available.", Toast.LENGTH_LONG).show()
    } else {
        runCatching { context.startActivity(intent) }
            .onFailure { Toast.makeText(context, "No compatible app is installed.", Toast.LENGTH_LONG).show() }
    }
}
