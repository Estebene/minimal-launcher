package com.este.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.este.launcher.ui.LauncherApp
import com.este.launcher.ui.LauncherViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            LauncherApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing the system Home button while in the drawer or settings returns cleanly to Home
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.openHome()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshApps()
    }
}
