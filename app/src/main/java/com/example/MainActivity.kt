package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rarekeyboard.RareKeyboardApp
import com.rarekeyboard.ui.RareKeyboardRoot
import com.rarekeyboard.ui.RareKeyboardViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val deepLinkRoute = intent?.getStringExtra("start_route")
        val appContainer = (application as RareKeyboardApp).container

        setContent {
            val vm: RareKeyboardViewModel = viewModel(
                factory = RareKeyboardViewModel.factory(appContainer)
            )
            RareKeyboardRoot(
                viewModel = vm,
                initialDeepLinkRoute = deepLinkRoute
            )
        }
    }
}
