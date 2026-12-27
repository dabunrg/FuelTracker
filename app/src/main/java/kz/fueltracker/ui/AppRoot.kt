package kz.fueltracker.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kz.fueltracker.AppContainer
import kz.fueltracker.R

private enum class Tab(val route: String, @StringRes val label: Int) {
    HOME("home", R.string.tab_home),
    FUEL("fuel", R.string.tab_fuel),
    SERVICE("service", R.string.tab_service),
    PRICES("prices", R.string.tab_prices),
}

@Composable
fun AppRoot(
    container: AppContainer,
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    onToggleLanguage: (String) -> Unit = {},
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val openTab: (Tab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                Tab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { openTab(tab) },
                        icon = {
                            val painter = when (tab) {
                                Tab.HOME -> rememberVectorPainter(Icons.Filled.Home)
                                Tab.FUEL -> painterResource(R.drawable.ic_fuel)
                                Tab.SERVICE -> rememberVectorPainter(Icons.Filled.Build)
                                Tab.PRICES -> painterResource(R.drawable.ic_prices)
                            }
                            Icon(painter, contentDescription = null)
                        },
                        label = { Text(stringResource(tab.label), maxLines = 1) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Tab.HOME.route,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding),
        ) {
            composable(Tab.HOME.route) {
                DashboardScreen(
                    viewModel = viewModel(factory = DashboardViewModel.factory(container)),
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = onToggleTheme,
                    onToggleLanguage = onToggleLanguage,
                    onOpenFuel = { openTab(Tab.FUEL) },
                    onOpenService = { openTab(Tab.SERVICE) },
                )
            }
            composable(Tab.FUEL.route) { FuelScreen(viewModel(factory = FuelViewModel.factory(container))) }
            composable(Tab.SERVICE.route) { ServiceScreen(viewModel(factory = ServiceViewModel.factory(container))) }
            composable(Tab.PRICES.route) { PricesScreen(viewModel(factory = PricesViewModel.factory(container))) }
        }
    }
}
