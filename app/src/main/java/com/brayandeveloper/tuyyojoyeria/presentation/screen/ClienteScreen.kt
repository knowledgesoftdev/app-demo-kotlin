package com.brayandeveloper.tuyyojoyeria.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import com.brayandeveloper.tuyyojoyeria.presentation.components.KeyboardDismissHandler
import com.brayandeveloper.tuyyojoyeria.presentation.components.ClienteFormDialog
import com.brayandeveloper.tuyyojoyeria.presentation.viewmodel.ClienteViewModel
import com.brayandeveloper.tuyyojoyeria.ui.components.AdBannerComponent
import com.brayandeveloper.tuyyojoyeria.ads.InterstitialAdManager
import androidx.compose.ui.platform.LocalContext
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import com.brayandeveloper.tuyyojoyeria.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ClienteInterstitialAdEntryPoint {
    fun interstitialAdManager(): InterstitialAdManager
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteScreen(
    onNavigateToAddCliente: () -> Unit = {},
    onNavigateToEditCliente: (Long) -> Unit = {},
    viewModel: ClienteViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val interstitialAdManager = remember {
        val hiltEntryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            ClienteInterstitialAdEntryPoint::class.java
        )
        hiltEntryPoint.interstitialAdManager()
    }
    
    // Load interstitial ad when screen is first composed
    LaunchedEffect(Unit) {
        interstitialAdManager.loadInterstitialAd(context)
    }
    
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    
    // Manejar mensajes de éxito
    LaunchedEffect(uiState.mensajeExito) {
        uiState.mensajeExito?.let { mensaje ->
            snackbarHostState.showSnackbar(mensaje)
            viewModel.limpiarMensajeExito()
        }
    }
    
    // Manejar errores
    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(error)
            viewModel.limpiarError()
        }
    }
    
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    // Show interstitial ad before adding client
                    // if (interstitialAdManager.isAdReady()) {
            //     interstitialAdManager.showInterstitialAd(context as androidx.fragment.app.FragmentActivity)
            // }
                    viewModel.mostrarDialogoAgregar()
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Agregar Cliente"
                )
            }
        }
    ) { paddingValues ->
        KeyboardDismissHandler(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header con botón de sincronización
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Clientes",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    
                    IconButton(
                        onClick = { viewModel.sincronizarConFirebase() },
                        enabled = !uiState.isLoading
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                 imageVector = Icons.Default.Refresh,
                                 contentDescription = "Sincronizar con Firebase",
                                 tint = MaterialTheme.colorScheme.primary
                             )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Banner Ad
                AdBannerComponent(
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Barra de búsqueda
                OutlinedTextField(
                    value = uiState.busqueda,
                    onValueChange = { viewModel.buscarClientes(it) },
                    label = { Text("Buscar cliente") },
                    placeholder = { Text("Nombre, apellido, DNI o código") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar"
                        )
                    },
                    trailingIcon = {
                        if (uiState.busqueda.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.buscarClientes("") }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Limpiar"
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Estadísticas rápidas
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EstadisticaCard(
                        titulo = "Total",
                        valor = uiState.clientes.size.toString(),
                        icono = Icons.Default.Person,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    
                    EstadisticaCard(
                        titulo = "Con Deuda",
                        valor = uiState.clientes.count { it.totalDeuda > 0 }.toString(),
                        icono = Icons.Default.Warning,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Lista de clientes
                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (uiState.clientesFiltrados.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = if (uiState.busqueda.isEmpty()) "No hay clientes registrados" else "No se encontraron clientes",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.clientesFiltrados) { cliente ->
                            ClienteCard(
                                cliente = cliente,
                                onEditClick = { viewModel.mostrarDialogoEditar(cliente) },
                                onDeleteClick = { viewModel.mostrarDialogoEliminar(cliente) }
                            )
                        }
                    }
                }
            }
        }
    }
    
    // Diálogos
    if (uiState.mostrarDialogoAgregar) {
        ClienteFormDialog(
            titulo = "Agregar Cliente",
            formState = formState,
            onFormChange = viewModel::actualizarFormulario,
            onConfirm = viewModel::guardarCliente,
            onDismiss = viewModel::cerrarDialogos,
            isLoading = uiState.isLoading
        )
    }
    
    if (uiState.mostrarDialogoEditar) {
        ClienteFormDialog(
            titulo = "Editar Cliente",
            formState = formState,
            onFormChange = viewModel::actualizarFormulario,
            onConfirm = viewModel::editarCliente,
            onDismiss = viewModel::cerrarDialogos,
            isLoading = uiState.isLoading
        )
    }
    
    if (uiState.mostrarDialogoEliminar) {
        AlertDialog(
            onDismissRequest = viewModel::cerrarDialogos,
            title = { Text("Eliminar Cliente") },
            text = {
                Text("¿Estás seguro de que deseas eliminar a ${uiState.clienteSeleccionado?.nombres} ${uiState.clienteSeleccionado?.apellidos}?")
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::eliminarCliente,
                    enabled = !uiState.isLoading
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    } else {
                        Text("Eliminar")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::cerrarDialogos,
                    enabled = !uiState.isLoading
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

// Preview Composables
@Preview(showBackground = true)
@Composable
fun ClienteCardPreview() {
    MaterialTheme {
        ClienteCard(
            cliente = ClienteEntity(
                clienteId = "CL001",
                nombres = "Juan",
                apellidos = "Pérez",
                dni = "12345678",
                direccion = "Calle 123 #45-67",
                sexo = "M",
                celular = "3001234567"
            ),
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun EstadisticaCardPreview() {
    MaterialTheme {
        EstadisticaCard(
            titulo = "Total Clientes",
            valor = "25",
            icono = Icons.Default.Person,
            color = PrimaryGreen
        )
    }
}

@Preview(showBackground = true)
@Composable
fun InfoRowPreview() {
    MaterialTheme {
        Column {
            InfoRow(
                label = "Teléfono",
                value = "3001234567"
            )
            InfoRow(
                label = "Email",
                value = "juan.perez@email.com"
            )
            InfoRow(
                label = "Dirección",
                value = "Calle 123 #45-67, Barrio Centro",
                maxLines = 2
            )
        }
    }
}

@Composable
fun EstadisticaCard(
    titulo: String,
    valor: String,
    icono: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = color.copy(alpha = 0.1f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = valor,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteCard(
    cliente: ClienteEntity,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("es", "PE")) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header con nombre y código
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${cliente.nombres} ${cliente.apellidos}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = cliente.clienteId,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                // Indicador de deuda
                if (cliente.totalDeuda > 0) {
                    Box(
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                                CircleShape
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "DEUDA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Información del cliente
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    InfoRow("DNI", cliente.dni)
                    InfoRow("Celular", cliente.celular)
                    if (cliente.telefono?.isNotEmpty() == true) {
                        InfoRow("Teléfono", cliente.telefono!!)
                    }
                }
                
                Column(modifier = Modifier.weight(1f)) {
                    InfoRow("Sexo", cliente.sexo)
                    InfoRow("Dirección", cliente.direccion, maxLines = 2)
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Información financiera
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total Comprado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = currencyFormat.format(cliente.totalComprado),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                if (cliente.totalDeuda > 0) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Deuda Pendiente",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = currencyFormat.format(cliente.totalDeuda),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Botones de acción
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onEditClick
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Editar")
                }
                
                TextButton(
                    onClick = onDeleteClick,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Eliminar")
                }
            }
        }
    }
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    maxLines: Int = 1
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}