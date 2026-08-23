package org.dogathon.fosterflow

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewmodel.compose.viewModel
import org.dogathon.fosterflow.notifications.FosterFlowNotifications
import org.dogathon.fosterflow.ui.AppViewModel
import org.dogathon.fosterflow.ui.FosterFlowApp
import org.dogathon.fosterflow.ui.theme.FosterFlowTheme

class MainActivity : ComponentActivity() {
    private val requestedConversationId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        captureNotificationIntent(intent)
        enableEdgeToEdge()
        setContent {
            FosterFlowTheme {
                val appViewModel: AppViewModel = viewModel()
                FosterFlowApp(
                    viewModel = appViewModel,
                    requestedConversationId = requestedConversationId.value,
                    onRequestedConversationConsumed = ::consumeRequestedConversation,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureNotificationIntent(intent)
    }

    private fun captureNotificationIntent(intent: Intent?) {
        requestedConversationId.value = intent
            ?.getStringExtra(FosterFlowNotifications.EXTRA_CONVERSATION_ID)
    }

    private fun consumeRequestedConversation() {
        requestedConversationId.value = null
        intent?.removeExtra(FosterFlowNotifications.EXTRA_CONVERSATION_ID)
    }
}
