package com.chulo.kaching.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.chulo.kaching.compose_demo.KachingComposeTheme
import com.chulo.kaching.ui.screens.MainScreen
import com.chulo.kaching.util.LocaleHelper

/**
 * Main Activity - Entry point for the Jetpack Compose App.
 */
class MainActivity : ComponentActivity() {
    
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            KachingComposeTheme {
                MainScreen()
            }
        }
    }
}
