package com.spamshield.mobile

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.spamshield.mobile.ui.SpamShieldApp
import com.spamshield.mobile.ui.scan.ScanViewModel
import com.spamshield.mobile.ui.theme.SpamShieldTheme

class MainActivity : ComponentActivity() {

    private val scanViewModel: ScanViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SpamShieldTheme {
                SpamShieldApp(scanViewModel)
            }
        }
        // Only handle the launch intent the first time; after a rotation the ViewModel already has the text.
        if (savedInstanceState == null) handleIncoming(intent)
    }

    // launchMode="singleTop": a second share while the app is open arrives here.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncoming(intent)
    }

    /** Share sheet (ACTION_SEND) and text-selection menu (ACTION_PROCESS_TEXT) both land here. */
    private fun handleIncoming(intent: Intent?) {
        val text: CharSequence? = when (intent?.action) {
            Intent.ACTION_SEND ->
                if (intent.type?.startsWith("text/") == true) intent.getCharSequenceExtra(Intent.EXTRA_TEXT) else null
            Intent.ACTION_PROCESS_TEXT ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)
                } else null
            else -> null
        }
        text?.toString()?.let(scanViewModel::receiveSharedText)
    }
}
