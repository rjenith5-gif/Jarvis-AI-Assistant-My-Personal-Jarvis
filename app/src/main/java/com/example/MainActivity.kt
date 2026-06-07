package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import com.example.data.JarvisDatabase
import com.example.data.JarvisRepository
import com.example.ui.JarvisScreen
import com.example.ui.JarvisViewModel
import com.example.ui.JarvisViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Initialize Room Persisted Database & Repository Protocols
    val database = JarvisDatabase.getDatabase(this)
    val dao = database.jarvisDao()
    val repository = JarvisRepository(dao)

    // Construct the ViewModel via its modular Factory
    val viewModelFactory = JarvisViewModelFactory(repository, applicationContext)
    val viewModel = ViewModelProvider(this, viewModelFactory)[JarvisViewModel::class.java]

    setContent {
      MyApplicationTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background
        ) {
          JarvisScreen(viewModel = viewModel)
        }
      }
    }
  }
}

