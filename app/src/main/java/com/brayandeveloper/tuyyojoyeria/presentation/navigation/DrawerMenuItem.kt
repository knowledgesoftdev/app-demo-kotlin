package com.brayandeveloper.tuyyojoyeria.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart

import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.graphics.vector.ImageVector

sealed class DrawerMenuItem(
    val route: String,
    val title: String,
    val icon: ImageVector,
    val isAction: Boolean = false
) {
    object Dashboard : DrawerMenuItem(
        route = "dashboard",
        title = "Dashboard",
        icon = Icons.Filled.Home
    )
    
    object Clients : DrawerMenuItem(
        route = "clientes",
        title = "Clientes",
        icon = Icons.Filled.Person
    )
    
    object Inventory : DrawerMenuItem(
        route = "productos",
        title = "Inventario",
        icon = Icons.Filled.List
    )
    
    object Categories : DrawerMenuItem(
        route = "categorias",
        title = "Categorías",
        icon = Icons.Filled.List
    )
    
    object CreditSales : DrawerMenuItem(
        route = "credito",
        title = "Ventas a Crédito",
        icon = Icons.Filled.AccountBox
    )
    
    object Tickets : DrawerMenuItem(
        route = "tickets",
        title = "Tickets Digitales",
        icon = Icons.Filled.ShoppingCart
    )
    
    object Notifications : DrawerMenuItem(
        route = "notifications",
        title = "Notificaciones",
        icon = Icons.Filled.Notifications
    )
    
    object Settings : DrawerMenuItem(
        route = "configuracion",
        title = "Configuración",
        icon = Icons.Filled.Settings
    )
    
    object QRScanner : DrawerMenuItem(
        route = "qr_scanner",
        title = "Escanear QR",
        icon = Icons.Filled.Search
    )
    
    object Sync : DrawerMenuItem(
        route = "sync",
        title = "Sincronización",
        icon = Icons.Filled.Refresh,
        isAction = true
    )
    
    object Help : DrawerMenuItem(
        route = "help",
        title = "Ayuda",
        icon = Icons.Filled.Info
    )
    
    object Logout : DrawerMenuItem(
        route = "logout",
        title = "Cerrar Sesión",
        icon = Icons.Filled.ExitToApp,
        isAction = true
    )
}

val drawerMenuItems = listOf(
    DrawerMenuItem.Dashboard,
    DrawerMenuItem.Clients,
    DrawerMenuItem.Inventory,
    DrawerMenuItem.Categories,
    DrawerMenuItem.QRScanner,
    DrawerMenuItem.CreditSales,
    DrawerMenuItem.Tickets,
    DrawerMenuItem.Notifications,
    DrawerMenuItem.Settings,
    DrawerMenuItem.Sync,
    DrawerMenuItem.Help,
    DrawerMenuItem.Logout
)