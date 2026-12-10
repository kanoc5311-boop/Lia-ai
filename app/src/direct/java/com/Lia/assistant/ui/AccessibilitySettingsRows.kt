package com.Lia.assistant.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.Lia.assistant.R
import com.Lia.assistant.action.NovaAccessibilityService
import androidx.compose.ui.res.stringResource

@Composable
fun AccessibilitySettingsRows() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(false) }
    var overlay by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        enabled = NovaAccessibilityService.isEnabled(context)
        overlay = Settings.canDrawOverlays(context)
        onPauseOrDispose {}
    }
    Text(stringResource(R.string.accessibility_description))
    OutlinedButton(onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }) {
        Text(if (enabled) "Screen control: on" else "Turn on screen control")
    }
    OutlinedButton(
        onClick = {
            context.startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        },
    ) {
        Text(if (overlay) "Display over apps: on" else "Allow display over apps")
    }
}
