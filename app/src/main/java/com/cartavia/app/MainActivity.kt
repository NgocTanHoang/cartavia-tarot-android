package com.cartavia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cartavia.app.core.designsystem.theme.CartaviaTheme
import com.cartavia.app.presentation.navigation.CartaviaNavHost
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CartaviaTheme {
                CartaviaNavHost()
            }
        }
    }
}
