package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ui.GorusAppRoot
import com.example.util.AdMobManager
import com.example.util.configureAppCheck

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        AdMobManager.initialize(applicationContext)
        enableEdgeToEdge()
        setContent {
            GorusAppRoot()
        }
    }
}
