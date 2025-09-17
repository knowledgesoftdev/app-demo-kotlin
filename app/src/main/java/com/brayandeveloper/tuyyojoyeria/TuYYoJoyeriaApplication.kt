package com.brayandeveloper.tuyyojoyeria

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.brayandeveloper.tuyyojoyeria.domain.worker.NotificationWorkManager
import com.brayandeveloper.tuyyojoyeria.ads.AdHelper
import com.google.android.gms.ads.MobileAds
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class TuYYoJoyeriaApplication : Application(), Configuration.Provider {
    
    @Inject
    lateinit var workerFactory: HiltWorkerFactory
    
    @Inject
    lateinit var notificationWorkManager: NotificationWorkManager
    
    @Inject
    lateinit var adHelper: AdHelper
    
    override fun onCreate() {
        super.onCreate()
        
        try {
            // Inicializar AdMob con manejo de errores
            MobileAds.initialize(this) { initializationStatus ->
                try {
                    android.util.Log.d("TuYYoJoyeriaApp", "AdMob inicializado correctamente")
                    // Una vez inicializado AdMob, cargar los anuncios
                    adHelper.initializeAds(this@TuYYoJoyeriaApplication)
                } catch (e: Exception) {
                    android.util.Log.e("TuYYoJoyeriaApp", "Error al inicializar anuncios: ${e.message}", e)
                    // La aplicación continúa funcionando sin anuncios
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("TuYYoJoyeriaApp", "Error al inicializar AdMob: ${e.message}", e)
            // La aplicación continúa funcionando sin AdMob
        }
        
        try {
            // Inicializar el sistema de notificaciones periódicas
            notificationWorkManager.schedulePeriodicNotificationCheck()
        } catch (e: Exception) {
            android.util.Log.e("TuYYoJoyeriaApp", "Error al inicializar notificaciones: ${e.message}", e)
            // La aplicación continúa funcionando sin notificaciones
        }
    }
    
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()
}