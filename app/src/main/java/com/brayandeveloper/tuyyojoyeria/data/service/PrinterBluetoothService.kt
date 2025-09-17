package com.brayandeveloper.tuyyojoyeria.data.service

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

data class PrinterDevice(
    val name: String,
    val address: String,
    val isPaired: Boolean,
    val isConnected: Boolean = false,
    val device: BluetoothDevice? = null
)

@Singleton
class PrinterBluetoothService @Inject constructor(
    private val context: Context
) {
    companion object {
        private const val TAG = "PrinterBluetoothService"
        private val PRINTER_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    
    private val _availablePrinters = MutableStateFlow<List<PrinterDevice>>(emptyList())
    val availablePrinters: StateFlow<List<PrinterDevice>> = _availablePrinters.asStateFlow()
    
    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()
    
    private val _connectedPrinter = MutableStateFlow<PrinterDevice?>(null)
    val connectedPrinter: StateFlow<PrinterDevice?> = _connectedPrinter.asStateFlow()
    
    private var bluetoothSocket: BluetoothSocket? = null
    private var outputStream: OutputStream? = null
    
    private val discoveryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    device?.let { addDiscoveredDevice(it) }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    _isScanning.value = false
                    Log.d(TAG, "Bluetooth discovery finished")
                }
            }
        }
    }
    
    init {
        // Registrar el receiver para descubrimiento de dispositivos
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        context.registerReceiver(discoveryReceiver, filter)
        
        // Cargar dispositivos emparejados al inicio
        loadPairedDevices()
    }
    
    fun isBluetoothEnabled(): Boolean {
        return bluetoothAdapter?.isEnabled == true
    }
    
    fun hasBluetoothPermissions(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
        } else {
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    private fun loadPairedDevices() {
        if (!hasBluetoothPermissions() || bluetoothAdapter == null) {
            Log.w(TAG, "No hay permisos de Bluetooth o adaptador no disponible")
            return
        }
        
        try {
            val pairedDevices = bluetoothAdapter.bondedDevices
            val printerDevices = pairedDevices.filter { device ->
                // Filtrar dispositivos que podrían ser impresoras
                device.name?.contains("printer", ignoreCase = true) == true ||
                device.name?.contains("thermal", ignoreCase = true) == true ||
                device.name?.contains("pos", ignoreCase = true) == true ||
                device.name?.contains("receipt", ignoreCase = true) == true ||
                device.bluetoothClass?.majorDeviceClass == 1536 // Imaging class
            }.map { device ->
                PrinterDevice(
                    name = device.name ?: "Dispositivo desconocido",
                    address = device.address,
                    isPaired = true,
                    device = device
                )
            }
            
            _availablePrinters.value = printerDevices
            Log.d(TAG, "Dispositivos emparejados cargados: ${printerDevices.size}")
        } catch (e: SecurityException) {
            Log.e(TAG, "Error de permisos al cargar dispositivos emparejados", e)
        }
    }
    
    fun startDiscovery() {
        if (!hasBluetoothPermissions() || bluetoothAdapter == null) {
            Log.w(TAG, "No hay permisos de Bluetooth o adaptador no disponible")
            return
        }
        
        if (!isBluetoothEnabled()) {
            Log.w(TAG, "Bluetooth no está habilitado")
            return
        }
        
        try {
            if (bluetoothAdapter.isDiscovering) {
                bluetoothAdapter.cancelDiscovery()
            }
            
            _isScanning.value = true
            bluetoothAdapter.startDiscovery()
            Log.d(TAG, "Iniciando descubrimiento de dispositivos Bluetooth")
        } catch (e: SecurityException) {
            Log.e(TAG, "Error de permisos al iniciar descubrimiento", e)
            _isScanning.value = false
        }
    }
    
    fun stopDiscovery() {
        if (!hasBluetoothPermissions() || bluetoothAdapter == null) return
        
        try {
            if (bluetoothAdapter.isDiscovering) {
                bluetoothAdapter.cancelDiscovery()
            }
            _isScanning.value = false
            Log.d(TAG, "Descubrimiento de dispositivos detenido")
        } catch (e: SecurityException) {
            Log.e(TAG, "Error de permisos al detener descubrimiento", e)
        }
    }
    
    private fun addDiscoveredDevice(device: BluetoothDevice) {
        if (!hasBluetoothPermissions()) return
        
        try {
            val deviceName = device.name ?: "Dispositivo desconocido"
            
            // Filtrar solo dispositivos que podrían ser impresoras
            val isPotentialPrinter = deviceName.contains("printer", ignoreCase = true) ||
                    deviceName.contains("thermal", ignoreCase = true) ||
                    deviceName.contains("pos", ignoreCase = true) ||
                    deviceName.contains("receipt", ignoreCase = true) ||
                    device.bluetoothClass?.majorDeviceClass == 1536
            
            if (isPotentialPrinter) {
                val currentList = _availablePrinters.value.toMutableList()
                val existingDevice = currentList.find { it.address == device.address }
                
                if (existingDevice == null) {
                    val printerDevice = PrinterDevice(
                        name = deviceName,
                        address = device.address,
                        isPaired = device.bondState == BluetoothDevice.BOND_BONDED,
                        device = device
                    )
                    currentList.add(printerDevice)
                    _availablePrinters.value = currentList
                    Log.d(TAG, "Impresora descubierta: $deviceName")
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Error de permisos al agregar dispositivo descubierto", e)
        }
    }
    
    suspend fun connectToPrinter(printerDevice: PrinterDevice): Boolean {
        if (!hasBluetoothPermissions() || printerDevice.device == null) {
            Log.w(TAG, "No hay permisos o dispositivo no válido")
            return false
        }
        
        try {
            // Cerrar conexión anterior si existe
            disconnect()
            
            Log.d(TAG, "Conectando a impresora: ${printerDevice.name}")
            
            bluetoothSocket = printerDevice.device.createRfcommSocketToServiceRecord(PRINTER_UUID)
            bluetoothSocket?.connect()
            outputStream = bluetoothSocket?.outputStream
            
            // Actualizar estado de conexión
            val updatedDevice = printerDevice.copy(isConnected = true)
            _connectedPrinter.value = updatedDevice
            
            // Actualizar la lista de dispositivos disponibles
            val updatedList = _availablePrinters.value.map { device ->
                if (device.address == printerDevice.address) {
                    device.copy(isConnected = true)
                } else {
                    device.copy(isConnected = false)
                }
            }
            _availablePrinters.value = updatedList
            
            Log.d(TAG, "Conectado exitosamente a: ${printerDevice.name}")
            return true
            
        } catch (e: IOException) {
            Log.e(TAG, "Error al conectar con la impresora", e)
            disconnect()
            return false
        } catch (e: SecurityException) {
            Log.e(TAG, "Error de permisos al conectar", e)
            return false
        }
    }
    
    fun disconnect() {
        try {
            outputStream?.close()
            bluetoothSocket?.close()
            outputStream = null
            bluetoothSocket = null
            
            _connectedPrinter.value = null
            
            // Actualizar estado de todos los dispositivos
            val updatedList = _availablePrinters.value.map { device ->
                device.copy(isConnected = false)
            }
            _availablePrinters.value = updatedList
            
            Log.d(TAG, "Desconectado de la impresora")
        } catch (e: IOException) {
            Log.e(TAG, "Error al desconectar", e)
        }
    }
    
    fun printText(text: String): Boolean {
        if (outputStream == null) {
            Log.w(TAG, "No hay conexión con impresora")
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
            
            Log.d(TAG, "Texto enviado a impresora: $text")
            return true
            
        } catch (e: IOException) {
            Log.e(TAG, "Error al imprimir texto", e)
            return false
        }
    }
    
    fun startScan() {
        startDiscovery()
    }
    
    fun stopScan() {
        stopDiscovery()
    }
    
    fun refreshDevices() {
        loadPairedDevices()
        if (!_isScanning.value) {
            startDiscovery()
        }
    }
    
    fun cleanup() {
        try {
            stopDiscovery()
            disconnect()
            context.unregisterReceiver(discoveryReceiver)
        } catch (e: Exception) {
            Log.e(TAG, "Error durante cleanup", e)
        }
    }
}