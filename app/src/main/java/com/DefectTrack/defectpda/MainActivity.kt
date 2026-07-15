package com.DefectTrack.defectpda

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.DefectTrack.defectpda.ui.theme.DefectPDATheme
import com.DefectTrack.defectpda.presentation.AppNavigation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DefectPDATheme {
                AppNavigation()
            }
        }
    }
}
