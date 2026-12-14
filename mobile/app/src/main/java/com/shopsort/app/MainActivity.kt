package com.shopsort.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.shopsort.app.presentation.classify.ClassifyScreen
import com.shopsort.app.presentation.classify.ClassifyViewModel
import com.shopsort.app.presentation.theme.ShopSortTheme

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ShopSortApp).container
        setContent {
            ShopSortTheme {
                val vm: ClassifyViewModel = viewModel(
                    factory = viewModelFactory { initializer { ClassifyViewModel(container.classifyProductUseCase) } },
                )
                Scaffold(topBar = { TopAppBar(title = { Text("ShopSort") }) }) { padding ->
                    ClassifyScreen(vm, Modifier.fillMaxSize().padding(padding))
                }
            }
        }
    }
}
