package com.brayandeveloper.tuyyojoyeria.domain.service

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.brayandeveloper.tuyyojoyeria.domain.model.VentaCompleta
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WhatsAppService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ticketPDFService: TicketPDFService
) {
    
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    
    suspend fun compartirTicketPorWhatsApp(
        ventaCompleta: VentaCompleta,
        numeroTelefono: String? = null
    ): Result<Intent> {
        return try {
            // Generar el PDF del ticket
            val pdfResult = ticketPDFService.generarTicketPDF(ventaCompleta)
            
            if (pdfResult.isFailure) {
                return Result.failure(pdfResult.exceptionOrNull() ?: Exception("Error al generar PDF"))
            }
            
            val pdfFile = pdfResult.getOrNull()!!
            
            // Crear el mensaje de WhatsApp
            val mensaje = crearMensajeTicket(ventaCompleta)
            
            // Crear intent para compartir
            val intent = crearIntentWhatsApp(pdfFile, mensaje, numeroTelefono)
            
            Result.success(intent)
            
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    fun compartirSoloMensaje(
        ventaCompleta: VentaCompleta,
        numeroTelefono: String? = null
    ): Intent {
        val mensaje = crearMensajeTicket(ventaCompleta)
        return crearIntentWhatsAppSoloTexto(mensaje, numeroTelefono)
    }
    
    private fun crearMensajeTicket(ventaCompleta: VentaCompleta): String {
        val venta = ventaCompleta.venta
        val cliente = ventaCompleta.cliente
        
        val mensaje = StringBuilder()
        
        // Encabezado
        mensaje.append("🏪 *TuYYo Joyería*\n")
        mensaje.append("📄 *Ticket de Venta*\n\n")
        
        // Información básica
        mensaje.append("🎫 *Ticket #:* ${venta.id}\n")
        mensaje.append("📅 *Fecha:* ${dateFormat.format(Date(venta.fechaVenta))}\n")
        
        val tipoVenta = if (venta.estado == "PENDIENTE") "💳 Crédito" else "💰 Contado"
        mensaje.append("💼 *Tipo:* $tipoVenta\n\n")
        
        // Información del cliente (si existe)
        if (cliente != null) {
            mensaje.append("👤 *Cliente:* ${cliente.nombres} ${cliente.apellidos}\n")
            if (!cliente.telefono.isNullOrBlank()) {
                mensaje.append("📞 *Teléfono:* ${cliente.telefono}\n")
            }
            mensaje.append("\n")
        }
        
        // Productos
        mensaje.append("🛍️ *Productos:*\n")
        mensaje.append("━━━━━━━━━━━━━━━━━━━━\n")
        
        ventaCompleta.productos.forEach { productoVenta ->
            val producto = productoVenta.producto
            mensaje.append("• *${producto.nombre}*\n")
            mensaje.append("  📦 Código: ${producto.codigo}\n")
            mensaje.append("  🔢 Cantidad: ${productoVenta.cantidad}\n")
            mensaje.append("  💵 Precio: ${currencyFormat.format(productoVenta.precioUnitario)}\n")
            mensaje.append("  💰 Subtotal: ${currencyFormat.format(productoVenta.cantidad * productoVenta.precioUnitario)}\n\n")
        }
        
        // Totales
        mensaje.append("━━━━━━━━━━━━━━━━━━━━\n")
        mensaje.append("💰 *TOTAL:* ${currencyFormat.format(venta.totalVenta)}\n")
        
        // Información de pago para crédito
        if (venta.estado == "PENDIENTE") {
            mensaje.append("\n💳 *Información de Crédito:*\n")
            mensaje.append("✅ *Pagado:* ${currencyFormat.format(venta.montoPagado)}\n")
            mensaje.append("⏳ *Saldo pendiente:* ${currencyFormat.format(venta.saldoPendiente)}\n")
            
            if (venta.fechaVencimiento != null) {
                mensaje.append("📅 *Vence:* ${dateFormat.format(Date(venta.fechaVencimiento))}\n")
            }
        }
        
        // Observaciones
        if (!venta.observaciones.isNullOrBlank()) {
            mensaje.append("\n📝 *Observaciones:*\n")
            mensaje.append(venta.observaciones)
            mensaje.append("\n")
        }
        
        // Footer
        mensaje.append("\n━━━━━━━━━━━━━━━━━━━━\n")
        mensaje.append("✨ *¡Gracias por su compra!* ✨\n")
        mensaje.append("🏪 TuYYo Joyería - Su confianza es nuestro compromiso")
        
        return mensaje.toString()
    }
    
    private fun crearIntentWhatsApp(
        pdfFile: File,
        mensaje: String,
        numeroTelefono: String?
    ): Intent {
        // Crear URI del archivo PDF usando FileProvider
        val pdfUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_TEXT, mensaje)
            putExtra(Intent.EXTRA_STREAM, pdfUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            
            // Si se proporciona número de teléfono, intentar abrir chat específico
            if (!numeroTelefono.isNullOrBlank()) {
                val numeroLimpio = limpiarNumeroTelefono(numeroTelefono)
                // Intentar abrir WhatsApp Business primero, luego WhatsApp normal
                setPackage("com.whatsapp.w4b")
                putExtra("jid", "$numeroLimpio@s.whatsapp.net")
            } else {
                setPackage("com.whatsapp")
            }
        }
        
        // Crear chooser para manejar casos donde WhatsApp no esté instalado
        return Intent.createChooser(intent, "Compartir ticket por WhatsApp")
    }
    
    private fun crearIntentWhatsAppSoloTexto(
        mensaje: String,
        numeroTelefono: String?
    ): Intent {
        return if (!numeroTelefono.isNullOrBlank()) {
            // Crear intent con número específico
            val numeroLimpio = limpiarNumeroTelefono(numeroTelefono)
            val url = "https://wa.me/$numeroLimpio?text=${Uri.encode(mensaje)}"
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
        } else {
            // Intent genérico de WhatsApp
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, mensaje)
                setPackage("com.whatsapp")
            }
        }
    }
    
    private fun limpiarNumeroTelefono(numero: String): String {
        // Remover espacios, guiones y otros caracteres
        var numeroLimpio = numero.replace("[^0-9+]".toRegex(), "")
        
        // Si no tiene código de país, agregar +57 (Colombia)
        if (!numeroLimpio.startsWith("+")) {
            if (numeroLimpio.startsWith("57")) {
                numeroLimpio = "+$numeroLimpio"
            } else {
                numeroLimpio = "+57$numeroLimpio"
            }
        }
        
        return numeroLimpio
    }
    
    fun esWhatsAppInstalado(): Boolean {
        return try {
            val packageManager = context.packageManager
            packageManager.getPackageInfo("com.whatsapp", 0)
            true
        } catch (e: Exception) {
            try {
                val packageManager = context.packageManager
                packageManager.getPackageInfo("com.whatsapp.w4b", 0)
                true
            } catch (e: Exception) {
                false
            }
        }
    }
    
    fun crearMensajeRecordatorioCredito(
        ventaCompleta: VentaCompleta,
        diasVencimiento: Int
    ): String {
        val venta = ventaCompleta.venta
        val cliente = ventaCompleta.cliente
        
        val mensaje = StringBuilder()
        
        mensaje.append("🏪 *TuYYo Joyería*\n")
        mensaje.append("⏰ *Recordatorio de Pago*\n\n")
        
        if (cliente != null) {
            mensaje.append("👤 Estimado/a *${cliente.nombres} ${cliente.apellidos}*,\n\n")
        }
        
        mensaje.append("Le recordamos que tiene un saldo pendiente:\n\n")
        mensaje.append("🎫 *Ticket #:* ${venta.id}\n")
        mensaje.append("📅 *Fecha de compra:* ${dateFormat.format(Date(venta.fechaVenta))}\n")
        mensaje.append("💰 *Saldo pendiente:* ${currencyFormat.format(venta.saldoPendiente)}\n")
        
        if (venta.fechaVencimiento != null) {
            mensaje.append("📅 *Fecha de vencimiento:* ${dateFormat.format(venta.fechaVencimiento)}\n")
            
            when {
                diasVencimiento < 0 -> {
                    mensaje.append("🚨 *VENCIDO hace ${-diasVencimiento} días*\n")
                }
                diasVencimiento == 0 -> {
                    mensaje.append("⚠️ *VENCE HOY*\n")
                }
                diasVencimiento <= 3 -> {
                    mensaje.append("⚠️ *Vence en $diasVencimiento días*\n")
                }
            }
        }
        
        mensaje.append("\n📞 Para coordinar su pago, puede contactarnos respondiendo este mensaje.\n\n")
        mensaje.append("✨ Gracias por su preferencia\n")
        mensaje.append("🏪 TuYYo Joyería")
        
        return mensaje.toString()
    }
    
    fun crearMensajeConfirmacionAbono(
        ventaCompleta: VentaCompleta,
        montoAbono: Double
    ): String {
        val venta = ventaCompleta.venta
        val cliente = ventaCompleta.cliente
        
        val mensaje = StringBuilder()
        
        mensaje.append("🏪 *TuYYo Joyería*\n")
        mensaje.append("✅ *Confirmación de Abono*\n\n")
        
        if (cliente != null) {
            mensaje.append("👤 *Cliente:* ${cliente.nombres} ${cliente.apellidos}\n\n")
        }
        
        mensaje.append("💰 *Abono recibido:* ${currencyFormat.format(montoAbono)}\n")
        mensaje.append("🎫 *Ticket #:* ${venta.id}\n")
        mensaje.append("📅 *Fecha:* ${dateFormat.format(Date())}\n\n")
        
        mensaje.append("💳 *Estado actual del crédito:*\n")
        mensaje.append("💰 *Total de la compra:* ${currencyFormat.format(venta.totalVenta)}\n")
        mensaje.append("✅ *Total pagado:* ${currencyFormat.format(venta.montoPagado)}\n")
        mensaje.append("⏳ *Saldo restante:* ${currencyFormat.format(venta.saldoPendiente)}\n")
        
        if (venta.saldoPendiente <= 0) {
            mensaje.append("\n🎉 *¡CRÉDITO PAGADO COMPLETAMENTE!* 🎉\n")
            mensaje.append("✨ Gracias por completar su pago\n")
        } else if (venta.fechaVencimiento != null) {
            mensaje.append("\n📅 *Vencimiento:* ${dateFormat.format(venta.fechaVencimiento)}\n")
        }
        
        mensaje.append("\n━━━━━━━━━━━━━━━━━━━━\n")
        mensaje.append("✨ Gracias por su pago\n")
        mensaje.append("🏪 TuYYo Joyería")
        
        return mensaje.toString()
    }
}