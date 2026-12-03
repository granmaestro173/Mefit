package com.mefit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mefit.app.data.LocalStore
import com.mefit.app.notify.Notifier
import com.mefit.app.ui.MeFitApp
import com.mefit.app.ui.theme.MeFitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        Notifier.createChannel(this)
        if (LocalStore(this).loadSettings().notificationsEnabled) Notifier.schedule(this)
        setContent {
            MeFitTheme { MeFitApp() }
        }
    }
}
