package com.sharebite.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.maps.android.compose.*
import com.sharebite.app.BuildConfig

@Composable
fun OfflineAwareMap(
    modifier: Modifier = Modifier,
    cameraPositionState: CameraPositionState,
    uiSettings: MapUiSettings,
    properties: MapProperties,
    content: @Composable @GoogleMapComposable () -> Unit
) {
    if (BuildConfig.OFFLINE_DEMO) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Offline demo: use the pickup address shown here.\nLive maps and directions require the connected version.", Modifier.padding(20.dp))
        }
    } else {
        GoogleMap(modifier = modifier, cameraPositionState = cameraPositionState,
            uiSettings = uiSettings, properties = properties, content = content)
    }
}
