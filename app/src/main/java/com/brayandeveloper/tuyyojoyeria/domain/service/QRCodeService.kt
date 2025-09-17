package com.brayandeveloper.tuyyojoyeria.domain.service

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QRCodeService @Inject constructor() {
    
    /**
     * Genera un código QR único para un producto
     * El QR contiene información del producto en formato JSON
     */
    fun generateProductQRCode(productCode: String, productName: String): String {
        val timestamp = System.currentTimeMillis()
        val uuid = UUID.randomUUID().toString().substring(0, 8)
        
        // Crear un identificador único que incluya información del producto
        val qrData = "TUYYOJOYERIA|$productCode|$productName|$timestamp|$uuid"
        
        return qrData
    }
    
    /**
     * Genera un bitmap del código QR para mostrar en la UI
     */
    fun generateQRBitmap(qrData: String, size: Int = 512): Bitmap? {
        return try {
            val writer = QRCodeWriter()
            val hints = hashMapOf<EncodeHintType, Any>().apply {
                put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
                put(EncodeHintType.MARGIN, 1)
            }
            
            val bitMatrix = writer.encode(qrData, BarcodeFormat.QR_CODE, size, size, hints)
            val width = bitMatrix.width
            val height = bitMatrix.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            
            for (x in 0 until width) {
                for (y in 0 until height) {
                    bitmap.setPixel(x, y, if (bitMatrix[x, y]) Color.BLACK else Color.WHITE)
                }
            }
            
            bitmap
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Valida si un código QR pertenece a la aplicación
     */
    fun isValidTuYYoJoyeriaQR(qrData: String): Boolean {
        return qrData.startsWith("TUYYOJOYERIA|")
    }
    
    /**
     * Extrae el código del producto de un QR válido
     */
    fun extractProductCodeFromQR(qrData: String): String? {
        if (!isValidTuYYoJoyeriaQR(qrData)) return null
        
        return try {
            val parts = qrData.split("|")
            if (parts.size >= 2) parts[1] else null
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Extrae el nombre del producto de un QR válido
     */
    fun extractProductNameFromQR(qrData: String): String? {
        if (!isValidTuYYoJoyeriaQR(qrData)) return null
        
        return try {
            val parts = qrData.split("|")
            if (parts.size >= 3) parts[2] else null
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Genera un QR simple solo con el código del producto (para búsquedas rápidas)
     */
    fun generateSimpleProductQR(productCode: String): String {
        return "TUYYOJOYERIA|$productCode"
    }
}