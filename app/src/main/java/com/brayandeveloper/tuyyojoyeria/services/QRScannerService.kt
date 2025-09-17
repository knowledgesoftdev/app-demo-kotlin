package com.brayandeveloper.tuyyojoyeria.services

import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.mlkit.vision.MlKitAnalyzer
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.Barcode

class QRScannerService {
    private var cameraController: LifecycleCameraController? = null
    private var barcodeScanner: BarcodeScanner? = null
    
    fun startScanning(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        onQRCodeDetected: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        try {
            // Crear el scanner de códigos de barras con opciones específicas para QR
            val options = BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_QR_CODE,
                    Barcode.FORMAT_AZTEC,
                    Barcode.FORMAT_DATA_MATRIX
                )
                .build()
            
            barcodeScanner = BarcodeScanning.getClient(options)
            
            // Crear el controlador de cámara
            cameraController = LifecycleCameraController(context).apply {
                // Configurar el selector de cámara trasera
                cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                
                // Configurar el analizador ML Kit
                setImageAnalysisAnalyzer(
                    ContextCompat.getMainExecutor(context),
                    MlKitAnalyzer(
                        listOf(barcodeScanner!!),
                        CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                        ContextCompat.getMainExecutor(context)
                    ) { result ->
                        try {
                            val barcodes = result.getValue(barcodeScanner!!)
                            barcodes?.let { detectedBarcodes ->
                                for (barcode in detectedBarcodes) {
                                    when (barcode.valueType) {
                                        Barcode.TYPE_TEXT -> {
                                            barcode.displayValue?.let { value ->
                                                onQRCodeDetected(value)
                                            }
                                        }
                                        Barcode.TYPE_URL -> {
                                            barcode.url?.url?.let { url ->
                                                onQRCodeDetected(url)
                                            }
                                        }
                                        else -> {
                                            barcode.rawValue?.let { value ->
                                                onQRCodeDetected(value)
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            onError(e)
                        }
                    }
                )
                
                // Vincular al ciclo de vida
                bindToLifecycle(lifecycleOwner)
            }
            
            // Configurar el PreviewView
            previewView.controller = cameraController
            
        } catch (e: Exception) {
            onError(e)
        }
    }
    
    fun stopScanning() {
        try {
            cameraController?.unbind()
            cameraController = null
            barcodeScanner?.close()
            barcodeScanner = null
        } catch (e: Exception) {
            // Log error if needed
        }
    }
    
    fun pauseScanning() {
        cameraController?.let { controller ->
            controller.clearImageAnalysisAnalyzer()
        }
    }
    
    fun resumeScanning(
        context: Context,
        onQRCodeDetected: (String) -> Unit,
        onError: (Exception) -> Unit
    ) {
        cameraController?.let { controller ->
            barcodeScanner?.let { scanner ->
                controller.setImageAnalysisAnalyzer(
                    ContextCompat.getMainExecutor(context),
                    MlKitAnalyzer(
                        listOf(scanner),
                        CameraController.COORDINATE_SYSTEM_VIEW_REFERENCED,
                        ContextCompat.getMainExecutor(context)
                    ) { result ->
                        try {
                            val barcodes = result.getValue(scanner)
                            barcodes?.let { detectedBarcodes ->
                                for (barcode in detectedBarcodes) {
                                    when (barcode.valueType) {
                                        Barcode.TYPE_TEXT -> {
                                            barcode.displayValue?.let { value ->
                                                onQRCodeDetected(value)
                                            }
                                        }
                                        Barcode.TYPE_URL -> {
                                            barcode.url?.url?.let { url ->
                                                onQRCodeDetected(url)
                                            }
                                        }
                                        else -> {
                                            barcode.rawValue?.let { value ->
                                                onQRCodeDetected(value)
                                            }
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            onError(e)
                        }
                    }
                )
            }
        }
    }
}