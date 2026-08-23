package org.dogathon.fosterflow

import android.app.Application
import org.dogathon.fosterflow.notifications.FosterFlowNotifications

class FosterFlowApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FosterFlowNotifications.createChannel(this)
    }
}
