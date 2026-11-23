package com.ego.mobile

import android.graphics.Color
import com.ego.mobile.widget.WidgetRequest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ego.mobile.app.EgoApp

class MainActivity : ComponentActivity() {
    private val pending = androidx.compose.runtime.mutableStateOf<WidgetRequest?>(null, androidx.compose.runtime.neverEqualPolicy())

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pending.value = WidgetRequest.from(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        pending.value = WidgetRequest.from(intent)
        setContent {
            EgoApp(pending.value) {
                pending.value = null
                intent.removeExtra("widgetRoute")
            }
        }
    }
}

