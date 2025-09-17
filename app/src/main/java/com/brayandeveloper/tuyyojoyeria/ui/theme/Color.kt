package com.brayandeveloper.tuyyojoyeria.ui.theme

import androidx.compose.ui.graphics.Color

// Colores principales según la paleta de "Tú y Yo Joyería"
val PrimaryGreen = Color(0xFFA0C878)      // #A0C878 - botones primarios, acentos importantes
val SecondaryGreen = Color(0xFFDDEB9D)    // #DDEB9D - fondos destacados, tarjetas principales

// Colores de fondo
val BackgroundPrimary = Color(0xFFFFFDF6)  // #FFFDF6 - fondos principales, pantallas
val BackgroundSecondary = Color(0xFFFAF6E9) // #FAF6E9 - secciones secundarias, formularios

// Colores adicionales para la UI
val TextPrimary = Color(0xFF2C2C2C)       // Texto principal
val TextSecondary = Color(0xFF6B6B6B)     // Texto secundario
val TextHint = Color(0xFF9E9E9E)          // Texto de sugerencia

// Colores de estado
val SuccessGreen = Color(0xFF4CAF50)      // Verde para éxito
val ErrorRed = Color(0xFFE53E3E)          // Rojo para errores
val WarningOrange = Color(0xFFFF9800)     // Naranja para advertencias
val InfoBlue = Color(0xFF2196F3)          // Azul para información

// Colores de superficie
val SurfaceLight = Color(0xFFFFFFFF)      // Superficie clara
val SurfaceDark = Color(0xFFF5F5F5)       // Superficie oscura

// Colores para elementos específicos
val DividerColor = Color(0xFFE0E0E0)      // Divisores
val BorderColor = Color(0xFFD0D0D0)       // Bordes
val ShadowColor = Color(0x1A000000)       // Sombras

// Colores para categorías de productos
val CategoryPulsera = Color(0xFFE8F5E8)   // Verde claro para pulseras
val CategoryCollar = Color(0xFFF0F8FF)    // Azul claro para collares
val CategoryArete = Color(0xFFFFF0F5)     // Rosa claro para aretes
val CategoryDuo = Color(0xFFFFFAF0)       // Amarillo claro para duos
val CategoryTrio = Color(0xFFF5F0FF)      // Púrpura claro para trios

// Gradientes
val GradientStart = PrimaryGreen
val GradientEnd = SecondaryGreen

// Colores para estados de stock
val StockAlto = SuccessGreen              // Stock alto (>10)
val StockMedio = WarningOrange            // Stock medio (4-10)
val StockBajo = ErrorRed                  // Stock bajo (≤3)

// Colores para estados de venta
val VentaPagada = SuccessGreen            // Venta completamente pagada
val VentaPendiente = WarningOrange        // Venta con saldo pendiente
val VentaVencida = ErrorRed               // Venta vencida

// Colores para métodos de pago
val PagoEfectivo = Color(0xFF4CAF50)      // Verde para efectivo
val PagoTarjeta = Color(0xFF2196F3)       // Azul para tarjeta
val PagoTransferencia = Color(0xFF9C27B0) // Púrpura para transferencia

// Transparencias
val Overlay = Color(0x80000000)           // Overlay semi-transparente
val OverlayLight = Color(0x40000000)      // Overlay ligero