package com.brayandeveloper.tuyyojoyeria.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavigationItem(
    val route: String,
    val title: String,
    val icon: ImageVector
) {
    object Dashboard : BottomNavigationItem(
        route = "dashboard",
        title = "Dashboard",
        icon = Icons.Filled.Home
    )
    
    object Products : BottomNavigationItem(
        route = "productos",
        title = "Productos",
        icon = Icons.Filled.List
    )
    
    object Sales : BottomNavigationItem(
        route = "ventas",
        title = "Ventas",
        icon = Icons.Filled.ShoppingCart
    )
    
    object Reports : BottomNavigationItem(
        route = "notifications",
        title = "Reportes",
        icon = Icons.Filled.Notifications
    )
}

val bottomNavigationItems = listOf(
    BottomNavigationItem.Dashboard,
    BottomNavigationItem.Products,
    BottomNavigationItem.Sales,
    BottomNavigationItem.Reports
)