package com.brayandeveloper.tuyyojoyeria.data.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.IOException
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

data class WiFiPrinterDevice(
    val name: String,
    val ipAddress: String,
    val port: Int = 9100, // Puerto estándar para impresoras de red
    val isConnected: Boolean = false,
    val isOnline: Boolean = false
)

@Singleton
class PrinterWiFiService @Inject constructor(
    private val context: Context
) {
    companion object {
        private const val TAG = "PrinterWiFiService"
        private const val DEFAULT_PRINTER_PORT = 9100
        private const val CONNECTION_TIMEOUT = 5000 // 5 segundos
        private const val SOCKET_TIMEOUT = 3000 // 3 segundos
    }

    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    
    private val _availableWiFiPrinters = MutableStateFlow<List<WiFiPrinterDevice>>(emptyList())
    val availableWiFiPrinters: StateFlow<List<WiFiPrinterDevice>> = _availableWiFiPrinters.asStateFlow()
    
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    
    private val _connectedPrinter = MutableStateFlow<WiFiPrinterDevice?>(null)
    val connectedPrinter: StateFlow<WiFiPrinterDevice?> = _connectedPrinter.asStateFlow()
    
    private var printerSocket: Socket? = null
    private var outputStream: OutputStream? = null
    
    fun isWiFiEnabled(): Boolean {
        return wifiManager.isWifiEnabled
    }
    
    fun isConnectedToWiFi(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
    
    private fun getCurrentNetworkInfo(): String? {
        if (!isWiFiEnabled() || !isConnectedToWiFi()) {
            return null
        }
        
        val wifiInfo = wifiManager.connectionInfo
        val ipAddress = wifiInfo.ipAddress
        
        // Convertir IP de int a string
        val ip = String.format(
            "%d.%d.%d.%d",
            ipAddress and 0xff,
            ipAddress shr 8 and 0xff,
            ipAddress shr 16 and 0xff,
            ipAddress shr 24 and 0xff
        )
        
        return ip
    }
    
    suspend fun scanForWiFiPrinters() = withContext(Dispatchers.IO) {
        if (!isWiFiEnabled() || !isConnectedToWiFi()) {
            Log.w(TAG, "WiFi no está habilitado o no conectado")
            return@withContext
        }
        
        _isScanning.value = true
        val foundPrinters = mutableListOf<WiFiPrinterDevice>()
        
        try {
            val currentIp = getCurrentNetworkInfo()
            if (currentIp == null) {
                Log.w(TAG, "No se pudo obtener la IP actual")
                _isScanning.value = false
                return@withContext
            }
            
            Log.d(TAG, "Escaneando red desde IP: $currentIp")
            
            // Obtener la red base (ej: 192.168.1.x)
            val ipParts = currentIp.split(".")
            if (ipParts.size != 4) {
                Log.w(TAG, "Formato de IP inválido: $currentIp")
                _isScanning.value = false
                return@withContext
            }
            
            val networkBase = "${ipParts[0]}.${ipParts[1]}.${ipParts[2]}"
            
            // Escanear rango de IPs (1-254)
            for (i in 1..254) {
                val targetIp = "$networkBase.$i"
                
                // Intentar conectar a puertos comunes de impresoras
                val commonPorts = listOf(9100, 515, 631, 9101, 9102)
                
                for (port in commonPorts) {
                    try {
                        val socket = Socket()
                        socket.connect(InetSocketAddress(targetIp, port), CONNECTION_TIMEOUT)
                        
                        if (socket.isConnected) {
                            val printerName = "Impresora WiFi ($targetIp:$port)"
                            val printer = WiFiPrinterDevice(
                                name = printerName,
                                ipAddress = targetIp,
                                port = port,
                                isOnline = true
                            )
                            
                            foundPrinters.add(printer)
                            Log.d(TAG, "Impresora encontrada: $printerName")
                            
                            socket.close()
                            break // Solo agregar una vez por IP
                        }
                        
                        socket.close()
                    } catch (e: SocketTimeoutException) {
                        // Timeout normal, continuar
                    } catch (e: IOException) {
                        // Error de conexión, continuar
                    }
                }
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error durante el escaneo WiFi", e)
        } finally {
            _availableWiFiPrinters.value = foundPrinters
            _isScanning.value = false
            Log.d(TAG, "Escaneo WiFi completado. Impresoras encontradas: ${foundPrinters.size}")
        }
    }
    
    suspend fun connectToWiFiPrinter(printer: WiFiPrinterDevice): Boolean = withContext(Dispatchers.IO) {
        try {
            // Cerrar conexión anterior si existe
            disconnect()
            
            Log.d(TAG, "Conectando a impresora WiFi: ${printer.name}")
            
            printerSocket = Socket()
            printerSocket?.connect(InetSocketAddress(printer.ipAddress, printer.port), CONNECTION_TIMEOUT)
            printerSocket?.soTimeout = SOCKET_TIMEOUT
            
            outputStream = printerSocket?.outputStream
            
            // Actualizar estado de conexión
            val updatedPrinter = printer.copy(isConnected = true)
            _connectedPrinter.value = updatedPrinter
            
            // Actualizar la lista de impresoras disponibles
            val updatedList = _availableWiFiPrinters.value.map { device ->
                if (device.ipAddress == printer.ipAddress && device.port == printer.port) {
                    device.copy(isConnected = true)
                } else {
                    device.copy(isConnected = false)
                }
            }
            _availableWiFiPrinters.value = updatedList
            
            Log.d(TAG, "Conectado exitosamente a: ${printer.name}")
            return@withContext true
            
        } catch (e: IOException) {
            Log.e(TAG, "Error al conectar con la impresora WiFi", e)
            disconnect()
            return@withContext false
        }
    }
    
    fun disconnect() {
        try {
            outputStream?.close()
            printerSocket?.close()
            outputStream = null
            printerSocket = null
            
            _connectedPrinter.value = null
            
            // Actualizar estado de todas las impresoras
            val updatedList = _availableWiFiPrinters.value.map { device ->
                device.copy(isConnected = false)
            }
            _availableWiFiPrinters.value = updatedList
            
            Log.d(TAG, "Desconectado de la impresora WiFi")
        } catch (e: IOException) {
            Log.e(TAG, "Error al desconectar", e)
        }
    }
    
    fun printText(text: String): Boolean {
        if (outputStream == null) {
            Log.w(TAG, "No hay conexión con impresora WiFi")
            return false
        }
        
        try {
            // Comandos ESC/POS básicos
            val initPrinter = byteArrayOf(0x1B, 0x40) // ESC @ - Inicializar impresora
            val textBytes = text.toByteArray(Charsets.UTF_8)
            val feedLines = byteArrayOf(0x0A, 0x0A, 0x0A) // Salto de línea
            val cutPaper = byteArrayOf(0x1D, 0x56, 0x42, 0x00) // Cortar papel
            
            outputStream?.write(initPrinter)
            outputStream?.write(textBytes)
            outputStream?.write(feedLines)
            outputStream?.write(cutPaper)
            outputStream?.flush()
            
            Log.d(TAG, "Texto enviado a impresora WiFi: $text")
            return true
            
        } catch (e: IOException) {
            Log.e(TAG, "Error al imprimir texto en WiFi", e)
            return false
        }
    }
    
    fun addManualPrinter(ipAddress: String, port: Int = DEFAULT_PRINTER_PORT, name: String? = null) {
        val printerName = name ?: "Impresora Manual ($ipAddress:$port)"
        val printer = WiFiPrinterDevice(
            name = printerName,
            ipAddress = ipAddress,
            port = port,
            isOnline = false // Se verificará al conectar
        )
        
        val currentList = _availableWiFiPrinters.value.toMutableList()
        val existingPrinter = currentList.find { it.ipAddress == ipAddress && it.port == port }
        
        if (existingPrinter == null) {
            currentList.add(printer)
            _availableWiFiPrinters.value = currentList
            Log.d(TAG, "Impresora manual agregada: $printerName")
        } else {
            Log.d(TAG, "La impresora ya existe: $printerName")
        }
    }
    
    fun removePrinter(printer: WiFiPrinterDevice) {
        val currentList = _availableWiFiPrinters.value.toMutableList()
        currentList.removeAll { it.ipAddress == printer.ipAddress && it.port == printer.port }
        _availableWiFiPrinters.value = currentList
        
        // Si era la impresora conectada, desconectar
        if (_connectedPrinter.value?.ipAddress == printer.ipAddress && 
            _connectedPrinter.value?.port == printer.port) {
            disconnect()
        }
        
        Log.d(TAG, "Impresora removida: ${printer.name}")
    }
    
    suspend fun testConnection(printer: WiFiPrinterDevice): Boolean = withContext(Dispatchers.IO) {
        try {
            val testSocket = Socket()
            testSocket.connect(InetSocketAddress(printer.ipAddress, printer.port), CONNECTION_TIMEOUT)
            val isConnected = testSocket.isConnected
            testSocket.close()
            
            // Actualizar estado en la lista
            val updatedList = _availableWiFiPrinters.value.map { device ->
                if (device.ipAddress == printer.ipAddress && device.port == printer.port) {
                    device.copy(isOnline = isConnected)
                } else {
                    device
                }
            }
            _availableWiFiPrinters.value = updatedList
            
            Log.d(TAG, "Test de conexión para ${printer.name}: $isConnected")
            return@withContext isConnected
            
        } catch (e: IOException) {
            Log.d(TAG, "Test de conexión fallido para ${printer.name}: ${e.message}")
            return@withContext false
        }
    }
    
    fun clearPrinters() {
        disconnect()
        _availableWiFiPrinters.value = emptyList()
        Log.d(TAG, "Lista de impresoras WiFi limpiada")
    }
    
    fun startDiscovery() {
        _isScanning.value = true
        
        // Usar la función existente scanForWiFiPrinters
        CoroutineScope(Dispatchers.IO).launch {
            scanForWiFiPrinters()
        }
    }
    
    fun startScan() {
        startDiscovery()
    }
    
    fun stopDiscovery() {
        _isScanning.value = false
        // Cancelar cualquier operación de búsqueda en curso
    }
    
    fun stopScan() {
        stopDiscovery()
    }
}