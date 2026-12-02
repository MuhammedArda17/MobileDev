package com.example.mobiledev.ui.customer

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.mobiledev.R

private data class CustomerTab(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
)

private val customerTabs = listOf(
    CustomerTab("discover", R.string.tab_discover, Icons.Default.Home),
    CustomerTab("map", R.string.tab_map, Icons.Default.Place),
    CustomerTab("orders", R.string.tab_orders, Icons.Default.ShoppingCart),
    CustomerTab("favorites", R.string.tab_favorites, Icons.Default.Favorite)
)

/** Startscherm van de klant: bottom navigation met 4 tabbladen. */
@Composable
fun CustomerHome(onLogout: () -> Unit) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Naar een tabblad gaan (zelfde manier als de knoppen in de balk onderaan)
    val goToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openBag: (String) -> Unit = { bagId -> navController.navigate("bag/$bagId") }

    Scaffold(
        bottomBar = {
            NavigationBar {
                customerTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { goToTab(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(stringResource(tab.labelRes)) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "discover",
            modifier = Modifier.padding(padding)
        ) {
            composable("discover") {
                DiscoverScreen(onLogout = onLogout, onOpenBag = openBag)
            }
            composable("map") { MapScreen(onOpenBag = openBag) } // K4
            // K7: detailscherm van een pakket. Het bagId zit in de route.
            composable(
                route = "bag/{bagId}",
                arguments = listOf(navArgument("bagId") { type = NavType.StringType })
            ) {
                BagDetailScreen(
                    onBack = { navController.popBackStack() },
                    onGoToOrders = { goToTab("orders") }
                )
            }
            composable("orders") { ComingSoon() }     // week 6
            composable("favorites") { ComingSoon() }  // week 6
        }
    }
}

@Composable
private fun ComingSoon() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(stringResource(R.string.coming_soon))
    }
}