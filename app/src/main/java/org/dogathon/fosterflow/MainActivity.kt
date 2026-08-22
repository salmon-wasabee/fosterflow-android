package org.dogathon.fosterflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import org.dogathon.fosterflow.ui.AppViewModel
import org.dogathon.fosterflow.ui.FosterFlowApp
import org.dogathon.fosterflow.ui.theme.FosterFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FosterFlowTheme {
                val appViewModel: AppViewModel = viewModel()
                FosterFlowApp(appViewModel)
            }
        }
    }
}
