package com.ego.mobile

import android.app.Application
import com.ego.mobile.widget.WidgetUpdateManager

class EgoApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        WidgetUpdateManager.init(this)
    }
}
