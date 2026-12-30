package com.reelguard.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.reelguard.app.ui.MainViewModel
import com.reelguard.app.ui.navigation.ReelGuardRoot
import com.reelguard.app.ui.theme.ReelGuardTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ReelGuardTheme {
                ReelGuardRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-check Android permissions and refresh live UsageStats whenever user returns.
        viewModel.refreshAll()
    }
}
