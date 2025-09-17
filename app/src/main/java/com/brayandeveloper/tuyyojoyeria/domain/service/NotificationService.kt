package com.brayandeveloper.tuyyojoyeria.domain.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.brayandeveloper.tuyyojoyeria.MainActivity
import com.brayandeveloper.tuyyojoyeria.R
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ProductoEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.VentaEntity
import com.brayandeveloper.tuyyojoyeria.data.database.entities.ClienteEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton

data class NotificationData(
    val id: Int,
    val title: String,
    val message: String,
    val type: NotificationType,
    val priority: NotificationPriority = NotificationPriority.NORMAL
)

enum class NotificationType {
    STOCK_BAJO,
    DEUDA_VENCIMIENTO,
    DEUDA_VENCIDA,
    VENTA_COMPLETADA,
    ABONO_REGISTRADO
}

enum class NotificationPriority {
    LOW,
    NORMAL,
    HIGH
}

@Singleton
class NotificationService @Inject constructor(
    @ApplicationContext private val context: Context
) {
    
    companion object {
        const val CHANNEL_STOCK = "stock_channel"
        const val CHANNEL_DEUDAS = "deudas_channel"
        const val CHANNEL_VENTAS = "ventas_channel"
        
        const val NOTIFICATION_STOCK_BASE_ID = 1000
        const val NOTIFICATION_DEUDA_BASE_ID = 2000
        const val NOTIFICATION_VENTA_BASE_ID = 3000
    }
    
    private val notificationManager = NotificationManagerCompat.from(context)
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("es", "CO"))
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    
    init {
        createNotificationChannels()
    }
    
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channels = listOf(
                NotificationChannel(
                    CHANNEL_STOCK,
                    "Inventario",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notificaciones de stock bajo"
                },
                NotificationChannel(
                    CHANNEL_DEUDAS,
                    "Deudas y Créditos",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Notificaciones de deudas próximas a vencer"
                },
                NotificationChannel(
                    CHANNEL_VENTAS,
                    "Ventas",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notificaciones de ventas y abonos"
                }
            )
            
            val systemNotificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            channels.forEach { channel ->
                systemNotificationManager.createNotificationChannel(channel)
            }
        }
    }
    
    fun notificarStockBajo(productos: List<ProductoEntity>) {
        if (productos.isEmpty()) return
        
        val title = if (productos.size == 1) {
            "Stock bajo: ${productos.first().nombre}"
        } else {
            "Stock bajo en ${productos.size} productos"
        }
        
        val message = if (productos.size == 1) {
            val producto = productos.first()
            "${producto.nombre} (${producto.codigo}) - Quedan ${producto.cantidadDisponible} unidades"
        } else {
            productos.joinToString("\n") { "• ${it.nombre} (${it.cantidadDisponible} unidades)" }
        }
        
        val notification = createNotification(
            channelId = CHANNEL_STOCK,
            title = title,
            message = message,
            notificationId = NOTIFICATION_STOCK_BASE_ID,
            priority = NotificationPriority.NORMAL
        )
        
        notificationManager.notify(NOTIFICATION_STOCK_BASE_ID, notification)
    }
    
    fun notificarDeudaProximaVencer(ventas: List<Pair<VentaEntity, ClienteEntity?>>) {
        if (ventas.isEmpty()) return
        
        val title = if (ventas.size == 1) {
            "Deuda próxima a vencer"
        } else {
            "${ventas.size} deudas próximas a vencer"
        }
        
        val message = if (ventas.size == 1) {
            val (venta, cliente) = ventas.first()
            val clienteNombre = cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Cliente no especificado"
            val fechaVencimiento = venta.fechaVencimiento?.let { Date(it) }
            "$clienteNombre - ${currencyFormat.format(venta.saldoPendiente)}\n" +
                    "Vence: ${fechaVencimiento?.let { dateFormat.format(it) } ?: "No especificado"}"
        } else {
            ventas.take(3).joinToString("\n") { (venta, cliente) ->
                val clienteNombre = cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Sin cliente"
                "• $clienteNombre - ${currencyFormat.format(venta.saldoPendiente)}"
            } + if (ventas.size > 3) "\n...y ${ventas.size - 3} más" else ""
        }
        
        val notification = createNotification(
            channelId = CHANNEL_DEUDAS,
            title = title,
            message = message,
            notificationId = NOTIFICATION_DEUDA_BASE_ID,
            priority = NotificationPriority.HIGH
        )
        
        notificationManager.notify(NOTIFICATION_DEUDA_BASE_ID, notification)
    }
    
    fun notificarDeudaVencida(ventas: List<Pair<VentaEntity, ClienteEntity?>>) {
        if (ventas.isEmpty()) return
        
        val title = if (ventas.size == 1) {
            "¡Deuda vencida!"
        } else {
            "¡${ventas.size} deudas vencidas!"
        }
        
        val message = if (ventas.size == 1) {
            val (venta, cliente) = ventas.first()
            val clienteNombre = cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Cliente no especificado"
            val fechaVencimiento = venta.fechaVencimiento?.let { Date(it) }
            "$clienteNombre - ${currencyFormat.format(venta.saldoPendiente)}\n" +
                    "Venció: ${fechaVencimiento?.let { dateFormat.format(it) } ?: "No especificado"}"
        } else {
            val totalDeuda = ventas.sumOf { it.first.saldoPendiente }
            "Total adeudado: ${currencyFormat.format(totalDeuda)}\n" +
                    ventas.take(2).joinToString("\n") { (venta, cliente) ->
                        val clienteNombre = cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Sin cliente"
                        "• $clienteNombre - ${currencyFormat.format(venta.saldoPendiente)}"
                    } + if (ventas.size > 2) "\n...y ${ventas.size - 2} más" else ""
        }
        
        val notification = createNotification(
            channelId = CHANNEL_DEUDAS,
            title = title,
            message = message,
            notificationId = NOTIFICATION_DEUDA_BASE_ID + 1,
            priority = NotificationPriority.HIGH
        )
        
        notificationManager.notify(NOTIFICATION_DEUDA_BASE_ID + 1, notification)
    }
    
    fun notificarVentaCompletada(venta: VentaEntity, cliente: ClienteEntity?) {
        val clienteNombre = cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Cliente no especificado"
        
        val notification = createNotification(
            channelId = CHANNEL_VENTAS,
            title = "Venta completada",
            message = "Venta ${venta.numeroVenta}\n$clienteNombre - ${currencyFormat.format(venta.totalVenta)}",
            notificationId = NOTIFICATION_VENTA_BASE_ID,
            priority = NotificationPriority.NORMAL
        )
        
        notificationManager.notify(NOTIFICATION_VENTA_BASE_ID, notification)
    }
    
    fun notificarAbonoRegistrado(venta: VentaEntity, cliente: ClienteEntity?, montoAbono: Double) {
        val clienteNombre = cliente?.let { "${it.nombres} ${it.apellidos}" } ?: "Cliente no especificado"
        
        val notification = createNotification(
            channelId = CHANNEL_VENTAS,
            title = "Abono registrado",
            message = "$clienteNombre\nAbono: ${currencyFormat.format(montoAbono)}\nSaldo: ${currencyFormat.format(venta.saldoPendiente)}",
            notificationId = NOTIFICATION_VENTA_BASE_ID + 1,
            priority = NotificationPriority.NORMAL
        )
        
        notificationManager.notify(NOTIFICATION_VENTA_BASE_ID + 1, notification)
    }
    
    private fun createNotification(
        channelId: String,
        title: String,
        message: String,
        notificationId: Int,
        priority: NotificationPriority
    ): android.app.Notification {
        
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notificationPriority = when (priority) {
            NotificationPriority.LOW -> NotificationCompat.PRIORITY_LOW
            NotificationPriority.NORMAL -> NotificationCompat.PRIORITY_DEFAULT
            NotificationPriority.HIGH -> NotificationCompat.PRIORITY_HIGH
        }
        
        return NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // Usar un ícono por defecto
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(notificationPriority)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
    }
    
    fun cancelarNotificacion(notificationId: Int) {
        notificationManager.cancel(notificationId)
    }
    
    fun cancelarTodasLasNotificaciones() {
        notificationManager.cancelAll()
    }
    
    fun hasNotificationPermission(): Boolean {
        return notificationManager.areNotificationsEnabled()
    }
}