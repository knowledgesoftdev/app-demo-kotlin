package com.brayandeveloper.tuyyojoyeria.domain.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.brayandeveloper.tuyyojoyeria.domain.repository.NotificationRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

@HiltWorker
class NotificationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val notificationRepository: NotificationRepository
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        const val WORK_NAME = "notification_check_work"
        const val TAG = "NotificationWorker"
        
        fun createPeriodicWorkRequest(): PeriodicWorkRequest {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                .setRequiresBatteryNotLow(false)
                .setRequiresCharging(false)
                .setRequiresDeviceIdle(false)
                .setRequiresStorageNotLow(false)
                .build()
            
            return PeriodicWorkRequestBuilder<NotificationWorker>(
                repeatInterval = 2, // Cada 2 horas
                repeatIntervalTimeUnit = TimeUnit.HOURS,
                flexTimeInterval = 30, // Con flexibilidad de 30 minutos
                flexTimeIntervalUnit = TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .addTag(TAG)
                .setBackoffCriteria(
                    BackoffPolicy.LINEAR,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()
        }
        
        fun createOneTimeWorkRequest(): OneTimeWorkRequest {
            return OneTimeWorkRequestBuilder<NotificationWorker>()
                .addTag(TAG)
                .setBackoffCriteria(
                    BackoffPolicy.LINEAR,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()
        }
    }
    
    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            try {
                // Verificar si hay alertas críticas
                val hayAlertasCriticas = notificationRepository.hayAlertasCriticas()
                
                if (hayAlertasCriticas) {
                    // Enviar notificaciones críticas
                    notificationRepository.enviarNotificacionesCriticas()
                    
                    // Registrar en los datos de salida para debugging
                    val outputData = workDataOf(
                        "alertas_enviadas" to true,
                        "timestamp" to System.currentTimeMillis()
                    )
                    
                    Result.success(outputData)
                } else {
                    // No hay alertas críticas
                    val outputData = workDataOf(
                        "alertas_enviadas" to false,
                        "timestamp" to System.currentTimeMillis()
                    )
                    
                    Result.success(outputData)
                }
                
            } catch (e: Exception) {
                // En caso de error, reintentar
                if (runAttemptCount < 3) {
                    Result.retry()
                } else {
                    val outputData = workDataOf(
                        "error" to e.message,
                        "timestamp" to System.currentTimeMillis()
                    )
                    Result.failure(outputData)
                }
            }
        }
    }
}

/**
 * Clase para gestionar el trabajo de notificaciones
 */
class NotificationWorkManager(private val workManager: WorkManager) {
    
    /**
     * Programa verificaciones periódicas de notificaciones
     */
    fun schedulePeriodicNotificationCheck() {
        val workRequest = NotificationWorker.createPeriodicWorkRequest()
        
        workManager.enqueueUniquePeriodicWork(
            NotificationWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP, // Mantener el trabajo existente si ya está programado
            workRequest
        )
    }
    
    /**
     * Ejecuta una verificación inmediata de notificaciones
     */
    fun executeImmediateNotificationCheck() {
        val workRequest = NotificationWorker.createOneTimeWorkRequest()
        
        workManager.enqueueUniqueWork(
            "immediate_notification_check",
            ExistingWorkPolicy.REPLACE,
            workRequest
        )
    }
    
    /**
     * Cancela todas las verificaciones programadas
     */
    fun cancelAllNotificationWork() {
        workManager.cancelUniqueWork(NotificationWorker.WORK_NAME)
        workManager.cancelAllWorkByTag(NotificationWorker.TAG)
    }
    
    /**
     * Obtiene el estado del trabajo de notificaciones
     */
    fun getNotificationWorkStatus() = workManager.getWorkInfosForUniqueWorkLiveData(NotificationWorker.WORK_NAME)
    
    /**
     * Reprograma el trabajo de notificaciones (útil después de actualizaciones)
     */
    fun rescheduleNotificationWork() {
        cancelAllNotificationWork()
        schedulePeriodicNotificationCheck()
    }
}