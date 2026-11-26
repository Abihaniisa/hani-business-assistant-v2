package com.abihaniisa.hani

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.abihaniisa.hani.ui.about.AboutScreen
import com.abihaniisa.hani.ui.ledger.CustomerDetailScreen
import com.abihaniisa.hani.ui.ledger.LedgerScreen
import com.abihaniisa.hani.ui.ledger.LedgerViewModel
import com.abihaniisa.hani.ui.memory.MemoryScreen
import com.abihaniisa.hani.ui.memory.MemoryViewModel
import com.abihaniisa.hani.ui.products.ProductsScreen
import com.abihaniisa.hani.ui.products.ProductsViewModel
import com.abihaniisa.hani.ui.theme.HaniTheme

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repo = (application as HaniApplication).repository

        setContent {
            HaniTheme {
                HaniRootApp(repo)
            }
        }
    }
}

@Composable
private fun HaniRootApp(repo: com.abihaniisa.hani.data.repository.HaniRepository) {
    val navController = rememberNavController()
    val productsVm: ProductsViewModel = viewModel(factory = ProductsViewModel.Factory(repo))
    val ledgerVm: LedgerViewModel = viewModel(factory = LedgerViewModel.Factory(repo))
    val memoryVm: MemoryViewModel = viewModel(factory = MemoryViewModel.Factory(repo))

    val topDestinations = listOf(
        TopLevelDestination(
            route = "products",
            label = "Costing",
            selectedIcon = Icons.Rounded.Inventory2,
            unselectedIcon = Icons.Outlined.Inventory2
        ),
        TopLevelDestination(
            route = "ledger",
            label = "Ledger",
            selectedIcon = Icons.Rounded.AccountBalanceWallet,
            unselectedIcon = Icons.Outlined.AccountBalanceWallet
        ),
        TopLevelDestination(
            route = "memory",
            label = "Memory",
            selectedIcon = Icons.Rounded.Psychology,
            unselectedIcon = Icons.Outlined.Psychology
        )
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = topDestinations.any { dest ->
        currentDestination?.hierarchy?.any { it.route == dest.route } == true
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    topDestinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }
        }
    ) { outerPadding ->
        NavHost(
            navController = navController,
            startDestination = "products",
            modifier = Modifier.padding(bottom = outerPadding.calculateBottomPadding())
        ) {
            composable("products") {
                ProductsScreen(
                    viewModel = productsVm,
                    onOpenAbout = { navController.navigate("about") }
                )
            }
            composable("ledger") {
                LedgerScreen(
                    viewModel = ledgerVm,
                    onOpenCustomerDetail = { id -> navController.navigate("customer/$id") },
                    onOpenAbout = { navController.navigate("about") }
                )
            }
            composable("memory") {
                MemoryScreen(
                    viewModel = memoryVm,
                    onOpenCustomerDetail = { id -> navController.navigate("customer/$id") },
                    onOpenAbout = { navController.navigate("about") }
                )
            }
            composable(
                route = "customer/{customerId}",
                arguments = listOf(navArgument("customerId") { type = NavType.LongType })
            ) { backStackEntry ->
                val customerId = backStackEntry.arguments?.getLong("customerId") ?: 0L
                CustomerDetailScreen(
                    customerId = customerId,
                    viewModel = ledgerVm,
                    onBack = { navController.popBackStack() }
                )
            }
            composable("about") {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
