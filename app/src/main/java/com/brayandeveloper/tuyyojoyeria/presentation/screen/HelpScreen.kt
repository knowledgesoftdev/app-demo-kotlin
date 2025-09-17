package com.brayandeveloper.tuyyojoyeria.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brayandeveloper.tuyyojoyeria.ui.components.AdBannerComponent
import com.brayandeveloper.tuyyojoyeria.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Ayuda y Soporte",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Banner Ad
        AdBannerComponent(
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                HelpCard(
                    title = "¿Cómo agregar productos?",
                    description = "Aprende a agregar nuevos productos a tu inventario con códigos QR y detalles completos.",
                    icon = Icons.Default.Add
                )
            }
            
            item {
                HelpCard(
                    title = "Gestión de ventas",
                    description = "Descubre cómo realizar ventas, aplicar descuentos y manejar clientes.",
                    icon = Icons.Default.ShoppingCart
                )
            }
            
            item {
                HelpCard(
                    title = "Sincronización con Firebase",
                    description = "Mantén tus datos seguros y sincronizados en la nube.",
                    icon = Icons.Default.Settings
                )
            }
            
            item {
                HelpCard(
                    title = "Reportes y estadísticas",
                    description = "Visualiza el rendimiento de tu negocio con reportes detallados.",
                    icon = Icons.Default.List
                )
            }
            
            item {
                // Banner Ad entre contenido
                AdBannerComponent(
                    modifier = Modifier.fillMaxWidth()
                )
            }
            
            item {
                HelpCard(
                    title = "Contacto y soporte",
                    description = "¿Necesitas ayuda? Contáctanos para resolver tus dudas.",
                    icon = Icons.Default.Phone
                )
            }
        }
    }
}

@Composable
fun HelpCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
    }
}

data class HelpSection(
    val title: String,
    val icon: ImageVector,
    val content: List<HelpItem>
)

data class HelpItem(
    val title: String,
    val description: String,
    val steps: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreenDetailed() {
    var selectedSection by remember { mutableStateOf<HelpSection?>(null) }
    
    val helpSections = remember {
        listOf(
            HelpSection(
                title = "Autenticación y Configuración Inicial",
                icon = Icons.Default.AccountCircle,
                content = listOf(
                    HelpItem(
                        title = "Iniciar Sesión",
                        description = "Cómo acceder a la aplicación por primera vez",
                        steps = listOf(
                            "1. Abra la aplicación TuYYoJoyería",
                            "2. Toque el botón 'Iniciar sesión con Google'",
                            "3. Seleccione su cuenta de Google",
                            "4. Autorice los permisos necesarios",
                            "5. Será redirigido al Dashboard principal"
                        )
                    ),
                    HelpItem(
                        title = "Configuración Inicial",
                        description = "Personalice su experiencia desde el primer uso",
                        steps = listOf(
                            "1. Vaya a Configuración desde el menú lateral",
                            "2. Configure el nombre de su empresa",
                            "3. Seleccione su impresora predeterminada",
                            "4. Configure el tamaño de papel para tickets",
                            "5. Guarde los cambios"
                        )
                    )
                )
            ),
            HelpSection(
                title = "Dashboard y Navegación",
                icon = Icons.Default.Home,
                content = listOf(
                    HelpItem(
                        title = "Panel Principal",
                        description = "Comprenda la información del Dashboard",
                        steps = listOf(
                            "• Resumen de ventas del día actual",
                            "• Productos más vendidos",
                            "• Clientes con deudas pendientes",
                            "• Productos con stock bajo",
                            "• Gráficos de ventas por período"
                        )
                    ),
                    HelpItem(
                        title = "Menú de Navegación",
                        description = "Acceda a todas las funciones desde el menú lateral",
                        steps = listOf(
                            "• Dashboard: Resumen general",
                            "• Productos: Gestión de inventario",
                            "• Ventas: Realizar transacciones",
                            "• Clientes: Administrar base de datos",
                            "• Créditos: Gestionar ventas a crédito",
                            "• Configuración: Ajustes de la app"
                        )
                    )
                )
            ),
            HelpSection(
                title = "Gestión de Productos",
                icon = Icons.Default.List,
                content = listOf(
                    HelpItem(
                        title = "Agregar Productos",
                        description = "Cómo añadir nuevos productos al inventario",
                        steps = listOf(
                            "1. Vaya a la sección 'Productos'",
                            "2. Toque el botón '+' (Agregar)",
                            "3. Complete la información:",
                            "   • Nombre del producto",
                            "   • Descripción",
                            "   • Precio de venta",
                            "   • Categoría",
                            "   • Cantidad disponible",
                            "4. Opcionalmente agregue una imagen",
                            "5. Toque 'Guardar' para confirmar"
                        )
                    ),
                    HelpItem(
                        title = "Editar Productos",
                        description = "Modificar información de productos existentes",
                        steps = listOf(
                            "1. En la lista de productos, toque el producto a editar",
                            "2. Modifique los campos necesarios",
                            "3. Toque 'Actualizar' para guardar cambios"
                        )
                    ),
                    HelpItem(
                        title = "Categorías",
                        description = "Organice sus productos por categorías",
                        steps = listOf(
                            "1. Vaya a 'Categorías' desde el menú",
                            "2. Toque '+' para agregar nueva categoría",
                            "3. Ingrese nombre y descripción",
                            "4. Confirme para crear la categoría"
                        )
                    ),
                    HelpItem(
                        title = "Códigos QR",
                        description = "Use códigos QR para agilizar las ventas",
                        steps = listOf(
                            "• Cada producto genera automáticamente un código QR",
                            "• Use el escáner QR en ventas para agregar productos rápidamente",
                            "• Los códigos QR se pueden imprimir desde la ficha del producto"
                        )
                    )
                )
            ),
            HelpSection(
                title = "Sistema de Ventas",
                icon = Icons.Default.ShoppingCart,
                content = listOf(
                    HelpItem(
                        title = "Realizar Venta",
                        description = "Proceso completo de una transacción",
                        steps = listOf(
                            "1. Vaya a la sección 'Ventas'",
                            "2. Busque productos por:",
                            "   • Nombre (barra de búsqueda)",
                            "   • Código QR (botón de escáner)",
                            "   • Navegación por categorías",
                            "3. Toque el producto para agregarlo al carrito",
                            "4. Ajuste cantidades si es necesario",
                            "5. Seleccione método de pago:",
                            "   • Efectivo",
                            "   • Crédito (requiere cliente)",
                            "6. Confirme la venta",
                            "7. Imprima el ticket si es necesario"
                        )
                    ),
                    HelpItem(
                        title = "Carrito de Compras",
                        description = "Gestione los productos antes de finalizar la venta",
                        steps = listOf(
                            "• Vea el resumen de productos seleccionados",
                            "• Modifique cantidades tocando los botones +/-",
                            "• Elimine productos deslizando o tocando el ícono de basura",
                            "• Vea el total actualizado en tiempo real"
                        )
                    ),
                    HelpItem(
                        title = "Métodos de Pago",
                        description = "Opciones disponibles para completar transacciones",
                        steps = listOf(
                            "• Efectivo: Pago inmediato, no requiere cliente",
                            "• Crédito: Requiere seleccionar un cliente registrado",
                            "• El sistema actualiza automáticamente el inventario",
                            "• Se genera un registro de la transacción"
                        )
                    )
                )
            ),
            HelpSection(
                title = "Gestión de Clientes",
                icon = Icons.Default.Person,
                content = listOf(
                    HelpItem(
                        title = "Registrar Clientes",
                        description = "Cómo agregar nuevos clientes al sistema",
                        steps = listOf(
                            "1. Vaya a la sección 'Clientes'",
                            "2. Toque el botón '+' (Agregar Cliente)",
                            "3. Complete la información:",
                            "   • Nombre completo",
                            "   • Teléfono",
                            "   • Dirección (opcional)",
                            "   • Email (opcional)",
                            "4. Toque 'Guardar' para registrar"
                        )
                    ),
                    HelpItem(
                        title = "Editar Información",
                        description = "Actualizar datos de clientes existentes",
                        steps = listOf(
                            "1. En la lista de clientes, toque el cliente a editar",
                            "2. Modifique los campos necesarios",
                            "3. Toque 'Actualizar' para guardar cambios"
                        )
                    ),
                    HelpItem(
                        title = "Historial de Compras",
                        description = "Consulte el historial de transacciones por cliente",
                        steps = listOf(
                            "• Cada cliente muestra su saldo de crédito actual",
                            "• Vea el historial completo de compras",
                            "• Consulte fechas y montos de transacciones"
                        )
                    )
                )
            ),
            HelpSection(
                title = "Sistema de Créditos",
                icon = Icons.Default.DateRange,
                content = listOf(
                    HelpItem(
                        title = "Ventas a Crédito",
                        description = "Cómo realizar ventas con pago diferido",
                        steps = listOf(
                            "1. En la pantalla de ventas, agregue productos al carrito",
                            "2. Seleccione 'Crédito' como método de pago",
                            "3. Elija el cliente de la lista",
                            "4. Confirme la venta a crédito",
                            "5. El monto se agregará al saldo del cliente"
                        )
                    ),
                    HelpItem(
                        title = "Gestionar Abonos",
                        description = "Registre pagos parciales de clientes",
                        steps = listOf(
                            "1. Vaya a la sección 'Créditos'",
                            "2. Seleccione el cliente con deuda",
                            "3. Toque 'Registrar Abono'",
                            "4. Ingrese el monto del pago",
                            "5. Confirme el abono",
                            "6. El saldo se actualizará automáticamente"
                        )
                    ),
                    HelpItem(
                        title = "Control de Deudas",
                        description = "Monitoree los saldos pendientes",
                        steps = listOf(
                            "• Vea la lista completa de clientes con deudas",
                            "• Consulte el monto total adeudado por cliente",
                            "• Revise el historial de abonos realizados",
                            "• Identifique clientes con pagos vencidos"
                        )
                    )
                )
            ),
            HelpSection(
                title = "Configuración y Personalización",
                icon = Icons.Default.Settings,
                content = listOf(
                    HelpItem(
                        title = "Configuración de Empresa",
                        description = "Personalice la información de su negocio",
                        steps = listOf(
                            "1. Vaya a 'Configuración'",
                            "2. En 'Información de la Empresa':",
                            "   • Ingrese el nombre de su empresa",
                            "   • Este nombre aparecerá en los tickets",
                            "3. Toque 'Guardar' para aplicar cambios"
                        )
                    ),
                    HelpItem(
                        title = "Configuración de Impresión",
                        description = "Configure impresoras para tickets",
                        steps = listOf(
                            "1. En Configuración, vaya a 'Configuración de Impresión'",
                            "2. Seleccione 'Impresora predeterminada'",
                            "3. Elija entre impresoras Bluetooth o WiFi disponibles",
                            "4. Configure el tamaño de papel (58mm, 80mm)",
                            "5. Pruebe la impresión con 'Imprimir Prueba'"
                        )
                    ),
                    HelpItem(
                        title = "Respaldo de Datos",
                        description = "Proteja su información con copias de seguridad",
                        steps = listOf(
                            "1. En Configuración, seleccione 'Respaldo de datos'",
                            "2. Toque 'Exportar datos locales'",
                            "3. Elija la ubicación para guardar el archivo",
                            "4. Para restaurar: 'Restaurar datos' > Seleccionar archivo",
                            "5. Confirme la restauración"
                        )
                    ),
                    HelpItem(
                        title = "Cerrar Sesión",
                        description = "Salir de la aplicación de forma segura",
                        steps = listOf(
                            "1. Abra el menú lateral",
                            "2. Toque 'Cerrar Sesión' al final del menú",
                            "3. Confirme la acción",
                            "4. Será redirigido a la pantalla de login"
                        )
                    )
                )
            )
        )
    }
    
    if (selectedSection == null) {
        // Vista principal con lista de secciones
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Manual de Usuario",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = "TuYYoJoyería - Sistema de Gestión",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            }
            
            items(helpSections) { section ->
                HelpSectionCard(
                    section = section,
                    onClick = { selectedSection = section }
                )
            }
            
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Información Adicional",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "• Para soporte técnico, contacte al desarrollador\n" +
                                    "• Mantenga la aplicación actualizada\n" +
                                    "• Realice respaldos periódicos de sus datos\n" +
                                    "• Use códigos QR para agilizar las ventas",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    } else {
        // Vista detallada de una sección
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header con botón de regreso
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { selectedSection = null }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = selectedSection!!.icon,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = selectedSection!!.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            
            // Contenido de la sección
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(selectedSection!!.content) { helpItem ->
                    HelpItemCard(helpItem = helpItem)
                }
            }
        }
    }
}

@Composable
fun HelpSectionCard(
    section: HelpSection,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 4.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = section.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${section.content.size} temas disponibles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun HelpItemCard(
    helpItem: HelpItem
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = helpItem.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = helpItem.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            if (helpItem.steps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                helpItem.steps.forEach { step ->
                    Text(
                        text = step,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 2.dp),
                        lineHeight = 20.sp
                    )
                }
            }
        }
    }
}