package com.devmastercrack.finia.presentation

import android.content.Intent
import android.os.Bundle
import com.devmastercrack.finia.data.capture.BankCapture
import com.devmastercrack.finia.data.capture.CaptureStore
import javax.inject.Inject
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.devmastercrack.finia.core.theme.FiniaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var capture: CaptureStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openReviewIfAsked(intent)
        enableEdgeToEdge()
        setContent {
            FiniaTheme {
                SessionGate(modifier = Modifier.fillMaxSize())
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openReviewIfAsked(intent)
    }

    /** [Revisar] en la notificación "Detecté $350 en OXXO…" abre la bandeja Por revisar. */
    private fun openReviewIfAsked(intent: Intent?) {
        if (intent?.action == BankCapture.ACTION_REVIEW) capture.reviewRequested.value = true
    }
}
