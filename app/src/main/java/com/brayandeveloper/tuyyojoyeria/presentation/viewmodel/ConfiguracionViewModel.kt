package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.data.backup.BackupService
import com.brayandeveloper.tuyyojoyeria.data.database.entities.EmpresaEntity
import com.brayandeveloper.tuyyojoyeria.domain.repository.EmpresaRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.ClienteRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.ProductoRepository
import com.brayandeveloper.tuyyojoyeria.data.repository.CategoryRepository
import com.brayandeveloper.tuyyojoyeria.domain.repository.VentaRepository
import com.brayandeveloper.tuyyojoyeria.data.service.PrinterBluetoothService
import com.brayandeveloper.tuyyojoyeria.data.service.PrinterWiFiService
import com.brayandeveloper.tuyyojoyeria.data.service.PrinterDevice
import com.brayandeveloper.tuyyojoyeria.data.service.WiFiPrinterDevice
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

@HiltViewModel
class ConfiguracionViewModel @Inject constructor(
    private val empresaRepository: EmpresaRepository,
    private val clienteRepository: ClienteRepository,
    private val productoRepository: ProductoRepository,
    private val categoryRepository: CategoryRepository,
    private val ventaRepository: VentaRepository,
    private val backupService: BackupService,
    private val printerBluetoothService: PrinterBluetoothService,
    private val printerWiFiService: PrinterWiFiService,
    @ApplicationContext private val context: Context
) : ViewModel() {
    
    // Callback para notificar cuando se complete la configuración inicial
    var onInitialSetupCompleted: (() -> Unit)? = null
    
    // SharedPreferences para configuración
    private val sharedPreferences: SharedPreferences = context.getSharedPreferences("configuracion_app", Context.MODE_PRIVATE)
    private val firestore = FirebaseFirestore.getInstance()
    
    companion object {
        private const val KEY_SINCRONIZACION_AUTOMATICA = "sincronizacion_automatica"
        private const val KEY_ULTIMA_SINCRONIZACION = "ultima_sincronizacion"
        private const val KEY_IMPRESORA_PREDETERMINADA = "impresora_predeterminada"
        private const val KEY_TAMANO_PAPEL = "tamano_papel"
    }

    private val _uiState = MutableStateFlow(ConfiguracionUiState())
    val uiState: StateFlow<ConfiguracionUiState> = _uiState.asStateFlow()
    
    // Estados de impresoras
    val bluetoothPrinters: StateFlow<List<PrinterDevice>> = printerBluetoothService.availablePrinters
    val wifiPrinters: StateFlow<List<WiFiPrinterDevice>> = printerWiFiService.availableWiFiPrinters
    val connectedBluetoothPrinter: StateFlow<PrinterDevice?> = printerBluetoothService.connectedPrinter
    val connectedWiFiPrinter: StateFlow<WiFiPrinterDevice?> = printerWiFiService.connectedPrinter
    val isBluetoothScanning: StateFlow<Boolean> = printerBluetoothService.isScanning
    val isWiFiScanning: StateFlow<Boolean> = printerWiFiService.isScanning

    init {
        cargarConfiguracion()
    }

    private fun cargarConfiguracion() {
        viewModelScope.launch {
            try {
                // Crear empresa por defecto si no existe
                empresaRepository.crearEmpresaPorDefecto()
                
                // Si la sincronización automática está activada, sincronizar con Firebase primero
                if (obtenerSincronizacionAutomatica()) {
                    val syncResult = empresaRepository.syncFromFirebase()
                    if (syncResult.isFailure) {
                        // Si falla la sincronización desde Firebase, intentar subir datos locales
                        android.util.Log.w("ConfiguracionViewModel", "Error en sincronización desde Firebase: ${syncResult.exceptionOrNull()?.message}")
                        
                        // Intentar subir datos locales a Firebase si existen
                        val empresaLocal = empresaRepository.getEmpresa()
                        if (empresaLocal != null && empresaLocal.nombre.isNotBlank()) {
                            val uploadResult = empresaRepository.saveEmpresa(empresaLocal)
                            if (uploadResult.isSuccess) {
                                android.util.Log.d("ConfiguracionViewModel", "Datos locales subidos a Firebase exitosamente")
                            }
                        }
                    }
                }
                
                // Cargar información de la empresa (ya sincronizada si estaba activada)
                val empresa = empresaRepository.getEmpresa()
                
                _uiState.value = _uiState.value.copy(
                    nombreEmpresa = empresa?.nombre ?: "DEMO APP",
                    direccionEmpresa = empresa?.direccion ?: "",
                    telefonoEmpresa = empresa?.telefono ?: "",
                    emailEmpresa = empresa?.email ?: "",
                    rucEmpresa = empresa?.ruc ?: "",
                    impresoraPredeterminada = obtenerImpresoraPredeterminada(),
                    tamanoPapel = obtenerTamanoPapel(),
                    firebaseConectado = verificarEstadoFirebase(),
                    sincronizacionAutomatica = obtenerSincronizacionAutomatica(),
                    ultimaSincronizacion = obtenerUltimaSincronizacion(),
                    versionApp = obtenerVersionApp(),
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    mensaje = "Error al cargar configuración: ${e.message}"
                )
            }
        }
    }

    // Métodos para mostrar diálogos
    fun mostrarDialogoNombreEmpresa() {
        _uiState.value = _uiState.value.copy(mostrarDialogoNombreEmpresa = true)
    }

    fun mostrarDialogoDireccion() {
        _uiState.value = _uiState.value.copy(mostrarDialogoDireccion = true)
    }

    fun mostrarDialogoTelefono() {
        _uiState.value = _uiState.value.copy(mostrarDialogoTelefono = true)
    }

    fun mostrarDialogoEmail() {
        _uiState.value = _uiState.value.copy(mostrarDialogoEmail = true)
    }
    
    fun mostrarDialogoRuc() {
        _uiState.value = _uiState.value.copy(mostrarDialogoRuc = true)
    }

    fun mostrarDialogoImpresora() {
        _uiState.value = _uiState.value.copy(mostrarDialogoImpresora = true)
    }

    fun mostrarDialogoTamanoPapel() {
        _uiState.value = _uiState.value.copy(mostrarDialogoTamanoPapel = true)
    }

    fun ocultarDialogos() {
        _uiState.value = _uiState.value.copy(
            mostrarDialogoNombreEmpresa = false,
            mostrarDialogoDireccion = false,
            mostrarDialogoTelefono = false,
            mostrarDialogoEmail = false,
            mostrarDialogoRuc = false,
            mostrarDialogoImpresora = false,
            mostrarDialogoTamanoPapel = false
        )
    }

    // Métodos para actualizar valores temporales
    fun actualizarNombreEmpresa(nombre: String) {
        _uiState.value = _uiState.value.copy(nombreEmpresa = nombre)
    }

    fun actualizarDireccion(direccion: String) {
        _uiState.value = _uiState.value.copy(direccionEmpresa = direccion)
    }

    fun actualizarTelefono(telefono: String) {
        _uiState.value = _uiState.value.copy(telefonoEmpresa = telefono)
    }

    fun actualizarEmail(email: String) {
        _uiState.value = _uiState.value.copy(emailEmpresa = email)
    }
    
    fun actualizarRuc(ruc: String) {
        _uiState.value = _uiState.value.copy(rucEmpresa = ruc)
    }
    
    fun actualizarImpresoraPredeterminada(impresora: String) {
        _uiState.value = _uiState.value.copy(impresoraPredeterminada = impresora)
    }
    
    fun actualizarTamanoPapel(tamano: String) {
        _uiState.value = _uiState.value.copy(tamanoPapel = tamano)
    }

    // Métodos para guardar configuración
    fun guardarNombreEmpresa() {
        viewModelScope.launch {
            try {
                val result = empresaRepository.updateNombre(_uiState.value.nombreEmpresa)
                if (result.isSuccess) {
                    ocultarDialogos()
                    _uiState.value = _uiState.value.copy(mensaje = "Nombre de empresa guardado")
                    checkIfSetupCompleted()
                } else {
                    _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${result.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${e.message}")
            }
        }
    }

    fun guardarDireccion() {
        viewModelScope.launch {
            try {
                val result = empresaRepository.updateDireccion(_uiState.value.direccionEmpresa)
                if (result.isSuccess) {
                    ocultarDialogos()
                    _uiState.value = _uiState.value.copy(mensaje = "Dirección guardada")
                    checkIfSetupCompleted()
                } else {
                    _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${result.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${e.message}")
            }
        }
    }

    fun guardarTelefono() {
        viewModelScope.launch {
            try {
                val result = empresaRepository.updateTelefono(_uiState.value.telefonoEmpresa)
                if (result.isSuccess) {
                    ocultarDialogos()
                    _uiState.value = _uiState.value.copy(mensaje = "Teléfono guardado")
                    checkIfSetupCompleted()
                } else {
                    _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${result.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${e.message}")
            }
        }
    }

    fun guardarEmail() {
        viewModelScope.launch {
            try {
                val result = empresaRepository.updateEmail(_uiState.value.emailEmpresa)
                if (result.isSuccess) {
                    ocultarDialogos()
                    _uiState.value = _uiState.value.copy(mensaje = "Email guardado")
                    checkIfSetupCompleted()
                } else {
                    _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${result.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${e.message}")
            }
        }
    }
    
    fun guardarRuc() {
        viewModelScope.launch {
            try {
                val result = empresaRepository.updateRuc(_uiState.value.rucEmpresa.ifEmpty { null })
                if (result.isSuccess) {
                    ocultarDialogos()
                    _uiState.value = _uiState.value.copy(mensaje = "RUC guardado")
                } else {
                    _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${result.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(mensaje = "Error al guardar: ${e.message}")
            }
        }
    }
    
    fun guardarImpresoraPredeterminada() {
        viewModelScope.launch {
            try {
                // Guardar en SharedPreferences
                sharedPreferences.edit()
                    .putString(KEY_IMPRESORA_PREDETERMINADA, _uiState.value.impresoraPredeterminada)
                    .apply()
                
                _uiState.value = _uiState.value.copy(
                    mostrarDialogoImpresora = false,
                    mensaje = "Impresora predeterminada actualizada"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    mensaje = "Error al guardar impresora: ${e.message}"
                )
            }
        }
    }
    
    fun guardarTamanoPapel() {
        viewModelScope.launch {
            try {
                // Guardar en SharedPreferences
                sharedPreferences.edit()
                    .putString(KEY_TAMANO_PAPEL, _uiState.value.tamanoPapel)
                    .apply()
                
                _uiState.value = _uiState.value.copy(
                    mostrarDialogoTamanoPapel = false,
                    mensaje = "Tamaño de papel actualizado"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    mensaje = "Error al guardar tamaño de papel: ${e.message}"
                )
            }
        }
    }

    // Métodos para Firebase y sincronización
    fun verificarConexionFirebase() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isLoading = true)
                
                // Verificación real de Firebase intentando acceder a un documento
                val conectado = verificarConexionFirebaseReal()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    firebaseConectado = conectado,
                    mensaje = if (conectado) "Conectado a Firebase" else "Desconectado de Firebase"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    firebaseConectado = false,
                    mensaje = "Error al verificar conexión: ${e.message}"
                )
            }
        }
    }
    
    private suspend fun verificarConexionFirebaseReal(): Boolean {
        return try {
            // Intentar acceder a la colección de empresas para verificar conectividad
            val testDoc = firestore.collection("companies").document("empresa_principal")
            testDoc.get().await()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun toggleSincronizacionAutomatica() {
        viewModelScope.launch {
            try {
                val nuevoEstado = !_uiState.value.sincronizacionAutomatica
                guardarSincronizacionAutomatica(nuevoEstado)
                _uiState.value = _uiState.value.copy(
                    sincronizacionAutomatica = nuevoEstado,
                    mensaje = if (nuevoEstado) "Sincronización automática activada" else "Sincronización automática desactivada"
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(mensaje = "Error al cambiar configuración: ${e.message}")
            }
        }
    }

    fun sincronizarAhora() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(isSyncing = true)
                val result = empresaRepository.syncFromFirebase()
                
                val fechaActual = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                
                if (result.isSuccess) {
                    // Guardar fecha de sincronización
                    guardarUltimaSincronizacion(fechaActual)
                    // Recargar configuración después de sincronizar
                    cargarConfiguracion()
                    _uiState.value = _uiState.value.copy(
                        isSyncing = false,
                        ultimaSincronizacion = fechaActual,
                        mensaje = "Sincronización completada"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isSyncing = false,
                        mensaje = "Error en sincronización: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    mensaje = "Error en sincronización: ${e.message}"
                )
            }
        }
    }

    // Métodos para respaldo y restauración
    fun exportarDatos() {
        android.util.Log.d("ConfiguracionViewModel", "exportarDatos() llamado")
        viewModelScope.launch {
            try {
                android.util.Log.d("ConfiguracionViewModel", "Iniciando exportación de datos")
                _uiState.value = _uiState.value.copy(
                    isLoading = true,
                    mensaje = "Exportando datos..."
                )
                
                android.util.Log.d("ConfiguracionViewModel", "Llamando a backupService.exportarDatos()")
                val result = backupService.exportarDatos()
                
                if (result.isSuccess) {
                    val filePath = result.getOrNull()
                    android.util.Log.d("ConfiguracionViewModel", "Exportación exitosa: $filePath")
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mensaje = "Datos exportados exitosamente en: $filePath"
                    )
                } else {
                    android.util.Log.e("ConfiguracionViewModel", "Error en exportación: ${result.exceptionOrNull()?.message}")
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mensaje = "Error al exportar datos: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                android.util.Log.e("ConfiguracionViewModel", "Excepción en exportarDatos: ${e.message}", e)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    mensaje = "Error al exportar datos: ${e.message}"
                )
            }
        }
    }

    fun importarDatos(uri: Uri) {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(
                    isLoading = true,
                    mensaje = "Validando archivo de respaldo..."
                )
                
                // Primero validar el archivo
                val validationResult = backupService.validarBackup(uri)
                
                if (validationResult.isFailure) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mensaje = "Archivo de respaldo inválido: ${validationResult.exceptionOrNull()?.message}"
                    )
                    return@launch
                }
                
                val backupData = validationResult.getOrNull()!!
                
                _uiState.value = _uiState.value.copy(
                    mensaje = "Importando datos..."
                )
                
                // Proceder con la importación
                val result = backupService.importarDatos(uri)
                
                if (result.isSuccess) {
                    val message = result.getOrNull()!!
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mensaje = message
                    )
                    
                    // Recargar configuración después de la importación
                    cargarConfiguracion()
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        mensaje = "Error al importar datos: ${result.exceptionOrNull()?.message}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    mensaje = "Error al importar datos: ${e.message}"
                )
            }
        }
    }
    
    fun mostrarInformacionBackup(uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val result = backupService.validarBackup(uri)
                
                if (result.isSuccess) {
                    val backupData = result.getOrNull()!!
                    val info = buildString {
                        appendLine("Información del Respaldo:")
                        appendLine("Versión: ${backupData.version}")
                        appendLine("Fecha: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(backupData.timestamp))}")
                        appendLine()
                        appendLine("Contenido:")
                        if (backupData.empresa != null) appendLine("• Información de empresa")
                        if (backupData.categorias.isNotEmpty()) appendLine("• ${backupData.categorias.size} categorías")
                        if (backupData.productos.isNotEmpty()) appendLine("• ${backupData.productos.size} productos")
                        if (backupData.clientes.isNotEmpty()) appendLine("• ${backupData.clientes.size} clientes")
                        if (backupData.ventas.isNotEmpty()) appendLine("• ${backupData.ventas.size} ventas")
                        if (backupData.ventaDetalles.isNotEmpty()) appendLine("• ${backupData.ventaDetalles.size} detalles de venta")
                    }
                    onResult(info)
                } else {
                    onResult("Error al leer el archivo: ${result.exceptionOrNull()?.message}")
                }
            } catch (e: Exception) {
                onResult("Error al procesar el archivo: ${e.message}")
            }
        }
    }

    fun limpiarMensaje() {
        _uiState.value = _uiState.value.copy(mensaje = null)
    }
    
    /**
     * Verifica si la configuración inicial está completa
     */
    private suspend fun checkIfSetupCompleted() {
        val empresa = empresaRepository.getEmpresa()
        if (empresa != null) {
            val isComplete = empresa.nombre.isNotBlank() && 
                           empresa.direccion.isNotBlank() && 
                           empresa.telefono.isNotBlank() && 
                           empresa.email.isNotBlank()
            
            if (isComplete) {
                onInitialSetupCompleted?.invoke()
            }
        }
     }
 
     // Método para sincronizar con Firebase (sincronización completa)
    fun sincronizarConFirebase() {
        viewModelScope.launch {
            try {
                _uiState.value = _uiState.value.copy(
                    isSyncing = true,
                    syncMessage = "Iniciando sincronización completa...",
                    syncProgress = 0f,
                    mensaje = null
                )

                // Sincronizar empresa
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando datos de empresa...",
                    syncProgress = 0.1f
                )
                val empresaResult = empresaRepository.syncFromFirebase()
                if (empresaResult.isFailure) {
                    throw Exception("Error sincronizando empresa: ${empresaResult.exceptionOrNull()?.message}")
                }

                // Sincronizar categorías
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando categorías...",
                    syncProgress = 0.3f
                )
                categoryRepository.syncAllCategories().getOrThrow()

                // Sincronizar productos
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando productos...",
                    syncProgress = 0.5f
                )
                productoRepository.syncProductsFromFirebase()

                // Sincronizar clientes
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando clientes...",
                    syncProgress = 0.7f
                )
                clienteRepository.syncClientesFromFirebase().getOrThrow()

                // Sincronizar ventas
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando ventas...",
                    syncProgress = 0.85f
                )
                ventaRepository.syncVentasFromFirebase()

                // Sincronizar detalles de ventas
                _uiState.value = _uiState.value.copy(
                    syncMessage = "Sincronizando detalles de ventas...",
                    syncProgress = 0.95f
                )
                ventaRepository.syncVentaDetallesFromFirebase()

                // Completado
                val fechaActual = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                guardarUltimaSincronizacion(fechaActual)
                cargarConfiguracion() // Recargar datos de empresa
                
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    syncMessage = "Sincronización completa exitosa",
                    syncProgress = 1.0f,
                    ultimaSincronizacion = fechaActual,
                    mensaje = "Sincronización completa completada exitosamente"
                )

                // Limpiar mensaje de progreso después de 3 segundos
                kotlinx.coroutines.delay(3000)
                _uiState.value = _uiState.value.copy(
                    syncMessage = "",
                    syncProgress = 0f
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSyncing = false,
                    syncMessage = "",
                    syncProgress = 0f,
                    mensaje = "Error en sincronización completa: ${e.message}"
                )
            }
        }
    }

    private fun obtenerImpresoraPredeterminada(): String {
        return sharedPreferences.getString(KEY_IMPRESORA_PREDETERMINADA, "") ?: ""
    }

    private fun obtenerTamanoPapel(): String {
        return sharedPreferences.getString(KEY_TAMANO_PAPEL, "A4") ?: "A4"
    }

    private fun verificarEstadoFirebase(): Boolean {
        return try {
            // Verificar si Firebase está disponible
            firestore != null
        } catch (e: Exception) {
            false
        }
    }

    private fun obtenerSincronizacionAutomatica(): Boolean {
        return sharedPreferences.getBoolean(KEY_SINCRONIZACION_AUTOMATICA, true)
    }

    private fun obtenerUltimaSincronizacion(): String {
        return sharedPreferences.getString(KEY_ULTIMA_SINCRONIZACION, "") ?: ""
    }
    
    private fun guardarUltimaSincronizacion(fecha: String) {
        sharedPreferences.edit()
            .putString(KEY_ULTIMA_SINCRONIZACION, fecha)
            .apply()
    }
    
    private fun guardarSincronizacionAutomatica(activada: Boolean) {
        sharedPreferences.edit()
            .putBoolean(KEY_SINCRONIZACION_AUTOMATICA, activada)
            .apply()
    }

    private fun obtenerVersionApp(): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
        } catch (e: Exception) {
            "1.0.0"
        }
    }
    
    fun connectToPrinter(printer: Any) {
        // Implementación básica para conectar con impresora
        viewModelScope.launch {
            when (printer) {
                is PrinterDevice -> {
                    printerBluetoothService.connectToPrinter(printer)
                }
                is WiFiPrinterDevice -> {
                    printerWiFiService.connectToWiFiPrinter(printer)
                }
            }
        }
    }
    
    // Funciones para manejo de impresoras
    fun iniciarDeteccionBluetooth() {
        viewModelScope.launch {
            printerBluetoothService.startDiscovery()
        }
    }
    
    fun detenerDeteccionBluetooth() {
        printerBluetoothService.stopDiscovery()
    }
    
    fun iniciarDeteccionWiFi() {
        viewModelScope.launch {
            printerWiFiService.startDiscovery()
        }
    }
    
    fun detenerDeteccionWiFi() {
        printerWiFiService.stopDiscovery()
    }
    
    fun conectarImpresoraBluetooth(printer: PrinterDevice) {
        viewModelScope.launch {
            val success = printerBluetoothService.connectToPrinter(printer)
            if (success) {
                // Actualizar configuración con la impresora conectada
                actualizarImpresoraPredeterminada("${printer.name} (Bluetooth)")
                guardarImpresoraPredeterminada()
                _uiState.value = _uiState.value.copy(mensaje = "Conectado a ${printer.name}")
            } else {
                _uiState.value = _uiState.value.copy(mensaje = "Error al conectar con ${printer.name}")
            }
        }
    }
    
    fun conectarImpresoraWiFi(printer: WiFiPrinterDevice) {
        viewModelScope.launch {
            val success = printerWiFiService.connectToWiFiPrinter(printer)
            if (success) {
                // Actualizar configuración con la impresora conectada
                actualizarImpresoraPredeterminada("${printer.name} (WiFi - ${printer.ipAddress})")
                guardarImpresoraPredeterminada()
                _uiState.value = _uiState.value.copy(mensaje = "Conectado a ${printer.name}")
            } else {
                _uiState.value = _uiState.value.copy(mensaje = "Error al conectar con ${printer.name}")
            }
        }
    }
    
    fun desconectarImpresora() {
        viewModelScope.launch {
            printerBluetoothService.disconnect()
            printerWiFiService.disconnect()
            _uiState.value = _uiState.value.copy(mensaje = "Impresora desconectada")
        }
    }
    
    fun imprimirTicketPrueba() {
        viewModelScope.launch {
            val empresa = _uiState.value
            val ticketContent = buildString {
                appendLine("================================")
                appendLine("        TICKET DE PRUEBA")
                appendLine("================================")
                appendLine(empresa.nombreEmpresa)
                if (empresa.direccionEmpresa.isNotEmpty()) {
                    appendLine(empresa.direccionEmpresa)
                }
                if (empresa.telefonoEmpresa.isNotEmpty()) {
                    appendLine("Tel: ${empresa.telefonoEmpresa}")
                }
                if (empresa.rucEmpresa.isNotEmpty()) {
                    appendLine("RUC: ${empresa.rucEmpresa}")
                }
                appendLine("================================")
                appendLine("Fecha: ${java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())}")
                appendLine("")
                appendLine("Producto de prueba    S/. 10.00")
                appendLine("Cantidad: 1")
                appendLine("")
                appendLine("TOTAL:               S/. 10.00")
                appendLine("")
                appendLine("¡Gracias por su compra!")
                appendLine("================================")
            }
            
            val bluetoothSuccess = printerBluetoothService.printText(ticketContent)
            val wifiSuccess = printerWiFiService.printText(ticketContent)
            
            if (bluetoothSuccess || wifiSuccess) {
                _uiState.value = _uiState.value.copy(mensaje = "Ticket de prueba enviado")
            } else {
                _uiState.value = _uiState.value.copy(mensaje = "Error: No hay impresora conectada")
            }
        }
    }

}

data class ConfiguracionUiState(
    val isLoading: Boolean = true,
    val isSyncing: Boolean = false,
    val syncMessage: String = "",
    val syncProgress: Float = 0f,
    val nombreEmpresa: String = "",
    val direccionEmpresa: String = "",
    val telefonoEmpresa: String = "",
    val emailEmpresa: String = "",
    val rucEmpresa: String = "",
    val impresoraPredeterminada: String = "",
    val tamanoPapel: String = "A4",
    val firebaseConectado: Boolean = false,
    val sincronizacionAutomatica: Boolean = true,
    val ultimaSincronizacion: String = "",
    val versionApp: String = "1.0.0",
    val mostrarDialogoNombreEmpresa: Boolean = false,
    val mostrarDialogoDireccion: Boolean = false,
    val mostrarDialogoTelefono: Boolean = false,
    val mostrarDialogoEmail: Boolean = false,
    val mostrarDialogoRuc: Boolean = false,
    val mostrarDialogoImpresora: Boolean = false,
    val mostrarDialogoTamanoPapel: Boolean = false,
    val mensaje: String? = null
)