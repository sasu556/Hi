package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.ai.MalikiAiService
import com.example.data.local.FatwaRepository
import com.example.data.local.MuwattaDatabase
import com.example.ui.MuwattaApp
import com.example.ui.theme.MuwattaSmartTheme
import com.example.ui.viewmodel.FatwaViewModel
import com.example.ui.viewmodel.SavedViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val database = MuwattaDatabase.getInstance(applicationContext)
        val repository = FatwaRepository(database.fatwaDao())
        val aiService = MalikiAiService()

        val fatwaViewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    FatwaViewModel(aiService, repository) as T
            },
        )[FatwaViewModel::class.java]

        val savedViewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    SavedViewModel(repository) as T
            },
        )[SavedViewModel::class.java]

        setContent {
            MuwattaSmartTheme {
                MuwattaApp(
                    fatwaViewModel = fatwaViewModel,
                    savedViewModel = savedViewModel,
                )
            }
        }
    }
}
