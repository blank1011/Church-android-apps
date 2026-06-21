package com.churchfinances.offline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.churchfinances.offline.ui.ChurchFinancesApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as ChurchFinanceApplication
        setContent {
            ChurchFinancesApp(appContainer = app.appContainer)
        }
    }
}
