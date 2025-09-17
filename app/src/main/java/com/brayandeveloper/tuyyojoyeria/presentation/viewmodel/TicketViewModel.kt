package com.brayandeveloper.tuyyojoyeria.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.brayandeveloper.tuyyojoyeria.domain.model.VentaCompleta
import com.brayandeveloper.tuyyojoyeria.domain.repository.VentaRepository
import com.brayandeveloper.tuyyojoyeria.domain.service.TicketPDFService
import com.brayandeveloper.tuyyojoyeria.domain.service.WhatsAppService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class TicketViewModel @Inject constructor(
    private val ventaRepository: VentaRepository,
    private val ticketPDFService: TicketPDFService,
    private val whatsAppService: WhatsAppService
) : ViewModel() {
    
    private val _uiState = MutableStateFlow(TicketUiState())
    val uiState: StateFlow<TicketUiState> = _uiState.asStateFlow()
    
    private val _ticketGenerado = MutableStateFlow<File?>(null)
    val ticketGenerado: StateFlow<File?> = _ticketGenerado.asStateFlow()
    
    fun generarTicketPDF(ventaId: Long) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null
            )
            
            try {
                // Obtener la venta completa
                val ventaCompleta = ventaRepository.getVentaCompleta(ventaId)
                
                if (ventaCompleta == null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Venta no encontrada"
                    )
                    return@launch
                }
                
                // Generar el PDF
                val result = ticketPDFService.generarTicketPDF(ventaCompleta)
                
                if (result.isSuccess) {
                    val pdfFile = result.getOrNull()!!
                    _ticketGenerado.value = pdfFile
                    
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        ventaCompleta = ventaCompleta,
                        ticketGenerado = true,
                        rutaArchivo = pdfFile.absolutePath
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Error al generar el ticket: ${result.exceptionOrNull()?.message}"
                    )
                }
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error inesperado: ${e.message}"
                )
            }
        }
    }
    
    fun compartirPorWhatsApp(numeroTelefono: String? = null) {
        viewModelScope.launch {
            val ventaCompleta = _uiState.value.ventaCompleta
            
            if (ventaCompleta == null) {
                _uiState.value = _uiState.value.copy(
                    error = "No hay venta seleccionada"
                )
                return@launch
            }
            
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                error = null
            )
            
            try {
                val result = whatsAppService.compartirTicketPorWhatsApp(
                    ventaCompleta = ventaCompleta,
                    numeroTelefono = numeroTelefono
                )
                
                if (result.isSuccess) {
                    val intent = result.getOrNull()!!
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        intentWhatsApp = intent
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = "Error al preparar WhatsApp: ${result.exceptionOrNull()?.message}"
                    )
                }
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Error inesperado: ${e.message}"
                )
            }
        }
    }
    
    fun compartirSoloMensaje(numeroTelefono: String? = null) {
        val ventaCompleta = _uiState.value.ventaCompleta
        
        if (ventaCompleta == null) {
            _uiState.value = _uiState.value.copy(
                error = "No hay venta seleccionada"
            )
            return
        }
        
        try {
            val intent = whatsAppService.compartirSoloMensaje(
                ventaCompleta = ventaCompleta,
                numeroTelefono = numeroTelefono
            )
            
            _uiState.value = _uiState.value.copy(
                intentWhatsApp = intent
            )
            
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                error = "Error al preparar mensaje: ${e.message}"
            )
        }
    }
    
    fun verificarWhatsAppInstalado(): Boolean {
        return whatsAppService.esWhatsAppInstalado()
    }
    
    fun obtenerTicketsGuardados(): List<File> {
        return try {
            val ticketsDir = ticketPDFService.getTicketsDirectory()
            ticketsDir.listFiles()?.filter { it.extension == "pdf" }?.sortedByDescending { it.lastModified() } ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    fun eliminarTicket(archivo: File) {
        viewModelScope.launch {
            try {
                val eliminado = ticketPDFService.deleteTicket(archivo)
                if (eliminado) {
                    _uiState.value = _uiState.value.copy(
                        mensaje = "Ticket eliminado correctamente"
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        error = "No se pudo eliminar el ticket"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al eliminar: ${e.message}"
                )
            }
        }
    }
    
    fun limpiarError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
    
    fun limpiarMensaje() {
        _uiState.value = _uiState.value.copy(mensaje = null)
    }
    
    fun limpiarIntent() {
        _uiState.value = _uiState.value.copy(intentWhatsApp = null)
    }
    
    fun reiniciarEstado() {
        _uiState.value = TicketUiState()
        _ticketGenerado.value = null
    }
    
    // Función para generar recordatorio de crédito
    fun generarRecordatorioCredito(ventaId: Long, diasVencimiento: Int, numeroTelefono: String) {
        viewModelScope.launch {
            try {
                val ventaCompleta = ventaRepository.getVentaCompleta(ventaId)
                
                if (ventaCompleta == null) {
                    _uiState.value = _uiState.value.copy(
                        error = "Venta no encontrada"
                    )
                    return@launch
                }
                
                val mensaje = whatsAppService.crearMensajeRecordatorioCredito(
                    ventaCompleta = ventaCompleta,
                    diasVencimiento = diasVencimiento
                )
                
                val intent = whatsAppService.compartirSoloMensaje(
                    ventaCompleta = ventaCompleta,
                    numeroTelefono = numeroTelefono
                )
                
                _uiState.value = _uiState.value.copy(
                    intentWhatsApp = intent,
                    mensaje = "Recordatorio preparado"
                )
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al generar recordatorio: ${e.message}"
                )
            }
        }
    }
    
    // Función para confirmar abono
    fun generarConfirmacionAbono(ventaId: Long, montoAbono: Double, numeroTelefono: String) {
        viewModelScope.launch {
            try {
                val ventaCompleta = ventaRepository.getVentaCompleta(ventaId)
                
                if (ventaCompleta == null) {
                    _uiState.value = _uiState.value.copy(
                        error = "Venta no encontrada"
                    )
                    return@launch
                }
                
                val mensaje = whatsAppService.crearMensajeConfirmacionAbono(
                    ventaCompleta = ventaCompleta,
                    montoAbono = montoAbono
                )
                
                val intent = whatsAppService.compartirSoloMensaje(
                    ventaCompleta = ventaCompleta,
                    numeroTelefono = numeroTelefono
                )
                
                _uiState.value = _uiState.value.copy(
                    intentWhatsApp = intent,
                    mensaje = "Confirmación de abono preparada"
                )
                
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Error al generar confirmación: ${e.message}"
                )
            }
        }
    }
    
    fun limpiarTicketGenerado() {
        _uiState.value = _uiState.value.copy(
            ticketGenerado = false,
            rutaArchivo = null
        )
    }
}

data class TicketUiState(
    val isLoading: Boolean = false,
    val ventaCompleta: VentaCompleta? = null,
    val ticketGenerado: Boolean = false,
    val rutaArchivo: String? = null,
    val intentWhatsApp: android.content.Intent? = null,
    val error: String? = null,
    val mensaje: String? = null
)