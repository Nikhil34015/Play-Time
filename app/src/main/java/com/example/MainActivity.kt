package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.ads.RewardedAdManager
import com.example.ui.PerkVaultApp
import com.example.ui.theme.PerkVaultTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        RewardedAdManager.initializeAndPreload(this)
        enableEdgeToEdge()
        setContent {
            PerkVaultTheme {
                PerkVaultApp()
            }
        }
    }
}
