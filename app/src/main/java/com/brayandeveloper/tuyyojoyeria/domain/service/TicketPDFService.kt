package com.brayandeveloper.tuyyojoyeria.domain.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import com.brayandeveloper.tuyyojoyeria.domain.model.VentaCompleta
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TicketPDFService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    
    // Configuración del PDF
    private val pageWidth = 595 // A4 width in points
    private val pageHeight = 842 // A4 height in points
    private val margin = 50
    private val contentWidth = pageWidth - (margin * 2)
    
    // Configuración de fuentes
    private val titlePaint = Paint().apply {
        color = Color.BLACK
        textSize = 24f
        typeface = Typeface.DEFAULT_BOLD
        isAntiAlias = true
    }
    
    private val headerPaint = Paint().apply {
        color = Color.BLACK
        textSize = 18f
        typeface = Typeface.DEFAULT_BOLD
        isAntiAlias = true
    }
    
    private val normalPaint = Paint().apply {
        color = Color.BLACK
        textSize = 14f
        typeface = Typeface.DEFAULT
        isAntiAlias = true
    }
    
    private val smallPaint = Paint().apply {
        color = Color.GRAY
        textSize = 12f
        typeface = Typeface.DEFAULT
        isAntiAlias = true
    }
    
    private val linePaint = Paint().apply {
        color = Color.GRAY
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }
    
    suspend fun generarTicketPDF(ventaCompleta: VentaCompleta): Result<File> {
        return try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas
            
            var yPosition = margin + 50f
            
            // Header con logo y título
            yPosition = drawHeader(canvas, yPosition)
            
            // Información de la venta
            yPosition = drawVentaInfo(canvas, ventaCompleta, yPosition)
            
            // Información del cliente (si existe)
            if (ventaCompleta.cliente != null) {
                yPosition = drawClienteInfo(canvas, ventaCompleta.cliente!!, yPosition)
            }
            
            // Tabla de productos
            yPosition = drawProductosTable(canvas, ventaCompleta, yPosition)
            
            // Totales
            yPosition = drawTotales(canvas, ventaCompleta, yPosition)
            
            // QR Code para verificación
            yPosition = drawQRCode(canvas, ventaCompleta, yPosition)
            
            // Footer
            drawFooter(canvas, yPosition)
            
            pdfDocument.finishPage(page)
            
            // Guardar el archivo
            val fileName = "ticket_${ventaCompleta.venta.ventaId ?: ventaCompleta.venta.id}_${System.currentTimeMillis()}.pdf"
            val file = saveToFile(pdfDocument, fileName)
            
            pdfDocument.close()
            
            Result.success(file)
            
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun drawHeader(canvas: Canvas, startY: Float): Float {
        var yPos = startY
        
        // Título principal
        val title = "TuYYo Joyería"
        val titleWidth = titlePaint.measureText(title)
        canvas.drawText(
            title,
            (pageWidth - titleWidth) / 2,
            yPos,
            titlePaint
        )
        yPos += 40f
        
        // Subtítulo
        val subtitle = "Ticket de Venta"
        val subtitleWidth = headerPaint.measureText(subtitle)
        canvas.drawText(
            subtitle,
            (pageWidth - subtitleWidth) / 2,
            yPos,
            headerPaint
        )
        yPos += 30f
        
        // Línea separadora
        canvas.drawLine(
            margin.toFloat(),
            yPos,
            (pageWidth - margin).toFloat(),
            yPos,
            linePaint
        )
        yPos += 20f
        
        return yPos
    }
    
    private fun drawVentaInfo(canvas: Canvas, ventaCompleta: VentaCompleta, startY: Float): Float {
        var yPos = startY
        val venta = ventaCompleta.venta
        
        // Información básica de la venta
        canvas.drawText("INFORMACIÓN DE LA VENTA", margin.toFloat(), yPos, headerPaint)
        yPos += 25f
        
        canvas.drawText("Ticket #: ${venta.ventaId ?: venta.id}", margin.toFloat(), yPos, normalPaint)
        yPos += 20f
        
        canvas.drawText("Fecha: ${dateFormat.format(Date(venta.fechaVenta))}", margin.toFloat(), yPos, normalPaint)
        yPos += 20f
        
        val tipoVenta = if (venta.estado == "PENDIENTE") "Crédito" else "Contado"
        canvas.drawText("Tipo: $tipoVenta", margin.toFloat(), yPos, normalPaint)
        yPos += 20f
        
        if (!venta.observaciones.isNullOrBlank()) {
            canvas.drawText("Observaciones: ${venta.observaciones}", margin.toFloat(), yPos, normalPaint)
            yPos += 20f
        }
        
        yPos += 10f
        return yPos
    }
    
    private fun drawClienteInfo(canvas: Canvas, cliente: com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity, startY: Float): Float {
        var yPos = startY
        
        canvas.drawText("INFORMACIÓN DEL CLIENTE", margin.toFloat(), yPos, headerPaint)
        yPos += 25f
        
        canvas.drawText("Nombre: ${cliente.nombres} ${cliente.apellidos}", margin.toFloat(), yPos, normalPaint)
        yPos += 20f
        
        canvas.drawText("Celular: ${cliente.celular}", margin.toFloat(), yPos, normalPaint)
        yPos += 20f
        
        // Dirección no disponible en ClienteEntity
        
        yPos += 10f
        return yPos
    }
    
    private fun drawProductosTable(canvas: Canvas, ventaCompleta: VentaCompleta, startY: Float): Float {
        var yPos = startY
        
        canvas.drawText("PRODUCTOS", margin.toFloat(), yPos, headerPaint)
        yPos += 25f
        
        // Headers de la tabla
        val col1X = margin.toFloat()
        val col2X = margin + 280f
        val col3X = margin + 360f
        val col4X = margin + 460f
        
        canvas.drawText("Producto", col1X, yPos, normalPaint)
        canvas.drawText("Cant.", col2X, yPos, normalPaint)
        canvas.drawText("Precio", col3X, yPos, normalPaint)
        canvas.drawText("Subtotal", col4X, yPos, normalPaint)
        yPos += 20f
        
        // Línea separadora
        canvas.drawLine(
            margin.toFloat(),
            yPos,
            (pageWidth - margin).toFloat(),
            yPos,
            linePaint
        )
        yPos += 15f
        
        // Verificar si hay productos
        if (ventaCompleta.productos.isEmpty()) {
            canvas.drawText("No hay productos en esta venta", col1X, yPos, normalPaint)
            yPos += 20f
        } else {
            // Productos
            ventaCompleta.productos.forEach { productoVenta ->
                val producto = productoVenta.producto
                
                // Nombre del producto (truncado si es muy largo)
                val nombreTruncado = if (producto.nombre.length > 35) {
                    producto.nombre.take(32) + "..."
                } else {
                    producto.nombre
                }
                
                canvas.drawText(nombreTruncado, col1X, yPos, normalPaint)
                canvas.drawText(productoVenta.cantidad.toString(), col2X, yPos, normalPaint)
                canvas.drawText(currencyFormat.format(productoVenta.precioUnitario), col3X, yPos, normalPaint)
                canvas.drawText(currencyFormat.format(productoVenta.subtotal), col4X, yPos, normalPaint)
                
                yPos += 18f
            }
        }
        
        yPos += 10f
        return yPos
    }
    
    private fun drawTotales(canvas: Canvas, ventaCompleta: VentaCompleta, startY: Float): Float {
        var yPos = startY
        val venta = ventaCompleta.venta
        
        // Línea separadora
        canvas.drawLine(
            margin.toFloat(),
            yPos,
            (pageWidth - margin).toFloat(),
            yPos,
            linePaint
        )
        yPos += 20f
        
        val totalX = pageWidth - margin - 150f
        
        // Subtotal calculado
        val subtotal = ventaCompleta.productos.sumOf { it.cantidad * it.precioUnitario }
        canvas.drawText("Subtotal:", totalX, yPos, normalPaint)
        canvas.drawText(
            currencyFormat.format(subtotal),
            totalX + 80f,
            yPos,
            normalPaint
        )
        yPos += 20f
        
        // Total
        canvas.drawText("TOTAL:", totalX, yPos, headerPaint)
        canvas.drawText(
            currencyFormat.format(venta.totalVenta),
            totalX + 80f,
            yPos,
            headerPaint
        )
        yPos += 30f
        
        // Información de pago para ventas a crédito
        if (venta.estado == "PENDIENTE") {
            canvas.drawText("Pagado:", totalX, yPos, normalPaint)
            canvas.drawText(
                currencyFormat.format(venta.montoPagado),
                totalX + 80f,
                yPos,
                normalPaint
            )
            yPos += 20f
            
            canvas.drawText("Saldo:", totalX, yPos, normalPaint)
            canvas.drawText(
                currencyFormat.format(venta.saldoPendiente),
                totalX + 80f,
                yPos,
                normalPaint
            )
            yPos += 20f
        }
        
        yPos += 20f
        return yPos
    }
    
    private fun drawQRCode(canvas: Canvas, ventaCompleta: VentaCompleta, startY: Float): Float {
        var yPos = startY
        
        try {
            // Generar QR con información de la venta
            val qrContent = "TuYYo-Ticket-${ventaCompleta.venta.ventaId ?: ventaCompleta.venta.id}-${ventaCompleta.venta.fechaVenta}"
            val writer = QRCodeWriter()
            val bitMatrix = writer.encode(qrContent, BarcodeFormat.QR_CODE, 150, 150)
            
            val qrBitmap = Bitmap.createBitmap(150, 150, Bitmap.Config.RGB_565)
            for (x in 0 until 150) {
                for (y in 0 until 150) {
                    qrBitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            
            // Dibujar QR centrado
            val qrX = (pageWidth - 150) / 2f
            canvas.drawBitmap(qrBitmap, qrX, yPos, null)
            
            yPos += 160f
            
            // Texto explicativo
            val qrText = "Código de verificación del ticket"
            val qrTextWidth = smallPaint.measureText(qrText)
            canvas.drawText(
                qrText,
                (pageWidth - qrTextWidth) / 2,
                yPos,
                smallPaint
            )
            yPos += 20f
            
        } catch (e: Exception) {
            // Si falla la generación del QR, continuar sin él
            canvas.drawText(
                "Error al generar código QR",
                margin.toFloat(),
                yPos,
                smallPaint
            )
            yPos += 20f
        }
        
        return yPos
    }
    
    private fun drawFooter(canvas: Canvas, startY: Float) {
        val footerY = pageHeight - margin - 50f
        
        // Línea separadora
        canvas.drawLine(
            margin.toFloat(),
            footerY - 20f,
            (pageWidth - margin).toFloat(),
            footerY - 20f,
            linePaint
        )
        
        // Texto del footer
        val footerText = "Gracias por su compra - TuYYo Joyería"
        val footerWidth = normalPaint.measureText(footerText)
        canvas.drawText(
            footerText,
            (pageWidth - footerWidth) / 2,
            footerY,
            normalPaint
        )
        
        // Fecha de generación
        val generatedText = "Generado el ${dateFormat.format(Date())}"
        val generatedWidth = smallPaint.measureText(generatedText)
        canvas.drawText(
            generatedText,
            (pageWidth - generatedWidth) / 2,
            footerY + 20f,
            smallPaint
        )
    }
    
    private fun saveToFile(pdfDocument: PdfDocument, fileName: String): File {
        // Crear directorio si no existe
        val documentsDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "TuYYoJoyeria/Tickets")
        if (!documentsDir.exists()) {
            documentsDir.mkdirs()
        }
        
        val file = File(documentsDir, fileName)
        val outputStream = FileOutputStream(file)
        
        pdfDocument.writeTo(outputStream)
        outputStream.close()
        
        return file
    }
    
    fun getTicketsDirectory(): File {
        val documentsDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "TuYYoJoyeria/Tickets")
        if (!documentsDir.exists()) {
            documentsDir.mkdirs()
        }
        return documentsDir
    }
    
    fun deleteTicket(file: File): Boolean {
        return try {
            file.delete()
        } catch (e: Exception) {
            false
        }
    }
}