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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.navArgument
import com.shopsort.app.presentation.history.HistoryDetailScreen
import com.shopsort.app.presentation.history.HistoryScreen
import com.shopsort.app.presentation.history.HistoryViewModel
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shopsort.app.presentation.categories.CategoriesScreen
import com.shopsort.app.presentation.categories.CategoriesViewModel
import com.shopsort.app.presentation.classify.ClassifyScreen
import com.shopsort.app.presentation.classify.ClassifyViewModel
import com.shopsort.app.presentation.theme.ShopSortTheme

private object Routes {
    const val CLASSIFY = "classify"
    const val CATEGORIES = "categories"
    const val HISTORY = "history"
    const val HISTORY_DETAIL = "history/{id}"
    fun historyDetail(id: Long) = "history/$id"
}

private fun titleFor(route: String?) = when (route) {
    Routes.CATEGORIES -> "Категорії"
    Routes.HISTORY -> "Історія"
    Routes.HISTORY_DETAIL -> "Деталі результату"
    else -> "ShopSort"
}

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ShopSortApp).container
        setContent {
            ShopSortTheme {
                val nav = rememberNavController()
                val backStack by nav.currentBackStackEntryAsState()
                val route = backStack?.destination?.route
                // ViewModel класифікації прив'язаний до Activity, щоб довідник міг підставити приклад у поле вводу.
                val classifyVm: ClassifyViewModel = viewModel(
                    factory = viewModelFactory { initializer {
                        ClassifyViewModel(container.classifyProductUseCase, container.chooseAlternativeUseCase)
                    } },
                )
                val historyVm: HistoryViewModel = viewModel(
                    factory = viewModelFactory { initializer { HistoryViewModel(container.historyRepository) } },
                )
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(titleFor(route)) },
                            navigationIcon = {
                                if (route != Routes.CLASSIFY && route != null) {
                                    TextButton(onClick = { nav.popBackStack() }) { Text("Назад") }
                                }
                            },
                            actions = {
                                if (route == Routes.CLASSIFY) {
                                    TextButton(onClick = { nav.navigate(Routes.CATEGORIES) }) { Text("Категорії") }
                                    TextButton(onClick = { nav.navigate(Routes.HISTORY) }) { Text("Історія") }
                                }
                            },
                        )
                    },
                ) { padding ->
                    NavHost(nav, startDestination = Routes.CLASSIFY, modifier = Modifier.padding(padding)) {
                        composable(Routes.CLASSIFY) {
                            ClassifyScreen(classifyVm, Modifier.fillMaxSize())
                        }
                        composable(Routes.CATEGORIES) {
                            val vm: CategoriesViewModel = viewModel(
                                factory = viewModelFactory { initializer { CategoriesViewModel(container.catalogRepository) } },
                            )
                            CategoriesScreen(vm, onExampleClick = { example ->
                                classifyVm.useExample(example)
                                nav.popBackStack()
                            })
                        }
                        composable(Routes.HISTORY) {
                            HistoryScreen(historyVm, onOpen = { nav.navigate(Routes.historyDetail(it)) })
                        }
                        composable(
                            Routes.HISTORY_DETAIL,
                            arguments = listOf(navArgument("id") { type = NavType.LongType }),
                        ) { entry ->
                            val id = entry.arguments?.getLong("id") ?: -1L
                            HistoryDetailScreen(historyVm, id, onDeleted = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}
