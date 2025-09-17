package com.brayandeveloper.tuyyojoyeria.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.NavType
import androidx.hilt.navigation.compose.hiltViewModel
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.presentation.screen.LoginScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.AddEditProductScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.ProductosScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.VentasScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.TicketsScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.CreditoScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.NotificationScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.DashboardScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.CategoryScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.ClienteScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.ConfiguracionScreen
import com.brayandeveloper.tuyyojoyeria.presentation.screen.HelpScreen
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.VentaViewModel
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.AuthViewModel
import com.brayandeveloper.tuyyojoyeria.ui.screens.QRScannerScreen
import com.google.gson.Gson

// Navigation Routes
object Routes {
    const val LOGIN = "login"
    const val PRODUCTOS = "productos"
    const val ADD_PRODUCT = "add_product"
    const val EDIT_PRODUCT = "edit_product/{producto}"
    const val VENTAS = "ventas"
    const val TICKETS = "tickets"
    const val CREDITO = "credito"
    const val NOTIFICATIONS = "notifications"
    const val CLIENTES = "clientes"
    const val DASHBOARD = "dashboard"
    const val CONFIGURACION = "configuracion"
    const val CATEGORIAS = "categorias"
    const val QR_SCANNER = "qr_scanner"
    
    // Nuevas rutas para drawer menu
    const val CLIENTS = "clients"
    const val INVENTORY = "inventory"
    const val CREDIT_SALES = "credit_sales"
    const val SETTINGS = "settings"
    const val HELP = "help"
    
    fun editProduct(producto: ProductoEntity): String {
        val gson = Gson()
        val productoJson = gson.toJson(producto)
        return "edit_product/$productoJson"
    }
}

@Composable
fun AppNavigation(
    navController: NavHostController,
    startDestination: String = Routes.DASHBOARD,
    modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier,
    authViewModel: AuthViewModel? = null
) {
    var currentVentaViewModel: VentaViewModel? by remember { mutableStateOf(null) }
    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        // Login Screen
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Routes.DASHBOARD) {
                        popUpTo(Routes.LOGIN) { inclusive = true }
                    }
                }
            )
        }
        
        // Productos Screen
        composable(Routes.PRODUCTOS) {
            ProductosScreen(
                onNavigateToAddProduct = {
                    navController.navigate(Routes.ADD_PRODUCT)
                },
                onNavigateToEditProduct = { producto ->
                    navController.navigate(Routes.editProduct(producto))
                }
            )
        }
        
        // Add Product Screen
        composable(Routes.ADD_PRODUCT) {
            AddEditProductScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToQRScanner = {
                    navController.navigate(Routes.QR_SCANNER)
                },
                onNavigateToProducts = {
                    navController.navigate(Routes.PRODUCTOS) {
                        popUpTo(Routes.PRODUCTOS) { inclusive = true }
                    }
                }
            )
        }
        
        // Edit Product Screen
        composable(
            route = Routes.EDIT_PRODUCT,
            arguments = listOf(
                navArgument("producto") {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val productoJson = backStackEntry.arguments?.getString("producto")
            val gson = Gson()
            val producto = gson.fromJson(productoJson, ProductoEntity::class.java)
            
            AddEditProductScreen(
                producto = producto,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToQRScanner = {
                    navController.navigate(Routes.QR_SCANNER)
                },
                onNavigateToProducts = {
                    navController.navigate(Routes.PRODUCTOS) {
                        popUpTo(Routes.PRODUCTOS) { inclusive = true }
                    }
                }
            )
        }
        
        // Ventas Screen
        composable(Routes.VENTAS) { backStackEntry ->
            val ventaViewModel: VentaViewModel = hiltViewModel(backStackEntry)
            currentVentaViewModel = ventaViewModel
            VentasScreen(
                onNavigateToQRScanner = {
                    navController.navigate(Routes.QR_SCANNER)
                },
                viewModel = ventaViewModel
            )
        }
        
        // Tickets Screen
        composable(Routes.TICKETS) {
            TicketsScreen()
        }
        
        composable(Routes.CREDITO) {
            CreditoScreen()
        }
        
        composable(Routes.NOTIFICATIONS) {
            NotificationScreen(
                onNavigateToInventory = {
                    navController.navigate(Routes.PRODUCTOS)
                },
                onNavigateToCredits = {
                    navController.navigate(Routes.CREDITO)
                }
            )
        }
        
        // Clientes Screen
        composable(Routes.CLIENTES) {
            ClienteScreen()
        }
        
        // Dashboard Screen
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onNavigateToInventory = {
                    navController.navigate(Routes.PRODUCTOS)
                },
                onNavigateToSales = {
                    navController.navigate(Routes.VENTAS)
                },
                onNavigateToCredits = {
                    navController.navigate(Routes.CREDITO)
                }
            )
        }
        
        // Configuración Screen
        composable(Routes.CONFIGURACION) {
            ConfiguracionScreen(
                authViewModel = authViewModel
            )
        }
        
        // Categorías Screen
        composable(Routes.CATEGORIAS) {
            CategoryScreen()
        }
        
        // QR Scanner Screen
        composable(Routes.QR_SCANNER) {
            QRScannerScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onProductFound = { productCode ->
                    // Get the previous back stack entry to check the source
                    val previousEntry = navController.previousBackStackEntry
                    if (previousEntry?.destination?.route == Routes.VENTAS) {
                        // From VentasScreen: process QR for sales (automatic)
                        currentVentaViewModel?.procesarCodigoQR(productCode)
                        navController.popBackStack()
                    } else {
                        // From AddEditProductScreen: process QR for inventory (requires quantity input)
                        // Don't navigate back here, let the screen handle the flow
                    }
                },
                onNavigateToProducts = {
                    navController.navigate(Routes.PRODUCTOS) {
                        popUpTo(Routes.PRODUCTOS) { inclusive = true }
                    }
                }
            )
        }
        
        // Pantallas del drawer menu que no necesitan redirección se manejan directamente
        
        composable(Routes.HELP) {
            HelpScreen()
        }
    }
}