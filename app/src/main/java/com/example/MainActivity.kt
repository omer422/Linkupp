package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LinkuppApp
import com.example.ui.LinkuppViewModel
import com.example.ui.theme.LinkuppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: LinkuppViewModel = viewModel()
            val prefs by viewModel.sessionPrefs.collectAsStateWithLifecycle()

            LinkuppTheme(
                paletteId = prefs.paletteId,
                chatFontSize = prefs.chatFontSize
            ) {
                LinkuppApp(viewModel = viewModel)
            }
        }
    }
}
