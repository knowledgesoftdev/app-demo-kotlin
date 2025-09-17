package com.brayandeveloper.tuyyojoyeria.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.*
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gestor centralizado de anuncios AdMob para la aplicación
 * Maneja anuncios intersticiales y de recompensa con las mejores prácticas 2024
 */
@Singleton
class AdManager @Inject constructor() {
    
    companion object {
        private const val TAG = "AdManager"
        
        // IDs de prueba de AdMob - Cambiar por IDs reales en producción
        private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
        private const val REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
        
        // Configuración de frecuencia de anuncios
        private const val INTERSTITIAL_SHOW_INTERVAL_MS = 60000L // 1 minuto
        private const val MAX_INTERSTITIAL_ATTEMPTS = 3
    }
    
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    
    private var lastInterstitialShowTime = 0L
    private var interstitialLoadAttempts = 0
    private var rewardedLoadAttempts = 0
    
    private var isInitialized = false
    
    /**
     * Inicializa AdMob SDK
     */
    fun initialize(context: Context) {
        if (isInitialized) return
        
        MobileAds.initialize(context) { initializationStatus ->
            Log.d(TAG, "AdMob inicializado: ${initializationStatus.adapterStatusMap}")
            isInitialized = true
            
            // Pre-cargar anuncios después de la inicialización
            loadInterstitialAd(context)
            loadRewardedAd(context)
        }
    }
    
    /**
     * Carga un anuncio intersticial
     */
    private fun loadInterstitialAd(context: Context) {
        if (interstitialAd != null || interstitialLoadAttempts >= MAX_INTERSTITIAL_ATTEMPTS) {
            return
        }
        
        interstitialLoadAttempts++
        
        val adRequest = AdRequest.Builder().build()
        
        InterstitialAd.load(
            context,
            INTERSTITIAL_AD_UNIT_ID,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.e(TAG, "Error al cargar anuncio intersticial: ${adError.message}")
                    interstitialAd = null
                    
                    // Reintentar después de un delay si no se ha alcanzado el máximo
                    if (interstitialLoadAttempts < MAX_INTERSTITIAL_ATTEMPTS) {
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            loadInterstitialAd(context)
                        }, 5000) // 5 segundos de delay
                    }
                }
                
                override fun onAdLoaded(ad: InterstitialAd) {
                    Log.d(TAG, "Anuncio intersticial cargado exitosamente")
                    interstitialAd = ad
                    interstitialLoadAttempts = 0 // Reset counter on success
                    
                    // Configurar callbacks del anuncio
                    setupInterstitialCallbacks(context)
                }
            }
        )
    }
    
    /**
     * Configura los callbacks del anuncio intersticial
     */
    private fun setupInterstitialCallbacks(context: Context) {
        interstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdClicked() {
                Log.d(TAG, "Anuncio intersticial clickeado")
            }
            
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Anuncio intersticial cerrado")
                interstitialAd = null
                
                // Pre-cargar el siguiente anuncio
                loadInterstitialAd(context)
            }
            
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.e(TAG, "Error al mostrar anuncio intersticial: ${adError.message}")
                interstitialAd = null
            }
            
            override fun onAdImpression() {
                Log.d(TAG, "Impresión de anuncio intersticial registrada")
            }
            
            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Anuncio intersticial mostrado")
            }
        }
    }
    
    /**
     * Muestra un anuncio intersticial si está disponible y ha pasado el tiempo mínimo
     */
    fun showInterstitialAd(activity: Activity, onAdClosed: (() -> Unit)? = null): Boolean {
        val currentTime = System.currentTimeMillis()
        
        // Verificar si ha pasado suficiente tiempo desde el último anuncio
        if (currentTime - lastInterstitialShowTime < INTERSTITIAL_SHOW_INTERVAL_MS) {
            Log.d(TAG, "Anuncio intersticial no mostrado - intervalo de tiempo no cumplido")
            onAdClosed?.invoke()
            return false
        }
        
        return if (interstitialAd != null) {
            // Configurar callback personalizado si se proporciona
            if (onAdClosed != null) {
                val originalCallback = interstitialAd?.fullScreenContentCallback
                interstitialAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() {
                        originalCallback?.onAdDismissedFullScreenContent()
                        onAdClosed.invoke()
                    }
                    
                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        originalCallback?.onAdFailedToShowFullScreenContent(adError)
                        onAdClosed.invoke()
                    }
                    
                    // Delegar otros métodos al callback original
                    override fun onAdClicked() = originalCallback?.onAdClicked() ?: Unit
                    override fun onAdImpression() = originalCallback?.onAdImpression() ?: Unit
                    override fun onAdShowedFullScreenContent() = originalCallback?.onAdShowedFullScreenContent() ?: Unit
                }
            }
            
            interstitialAd?.show(activity)
            lastInterstitialShowTime = currentTime
            true
        } else {
            Log.d(TAG, "Anuncio intersticial no disponible")
            // Intentar cargar uno nuevo si no hay ninguno
            loadInterstitialAd(activity)
            onAdClosed?.invoke()
            false
        }
    }
    
    /**
     * Carga un anuncio de recompensa
     */
    private fun loadRewardedAd(context: Context) {
        if (rewardedAd != null || rewardedLoadAttempts >= MAX_INTERSTITIAL_ATTEMPTS) {
            return
        }
        
        rewardedLoadAttempts++
        
        val adRequest = AdRequest.Builder().build()
        
        RewardedAd.load(
            context,
            REWARDED_AD_UNIT_ID,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Log.e(TAG, "Error al cargar anuncio de recompensa: ${adError.message}")
                    rewardedAd = null
                    
                    // Reintentar después de un delay
                    if (rewardedLoadAttempts < MAX_INTERSTITIAL_ATTEMPTS) {
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            loadRewardedAd(context)
                        }, 5000)
                    }
                }
                
                override fun onAdLoaded(ad: RewardedAd) {
                    Log.d(TAG, "Anuncio de recompensa cargado exitosamente")
                    rewardedAd = ad
                    rewardedLoadAttempts = 0
                    
                    setupRewardedCallbacks(context)
                }
            }
        )
    }
    
    /**
     * Configura los callbacks del anuncio de recompensa
     */
    private fun setupRewardedCallbacks(context: Context) {
        rewardedAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdClicked() {
                Log.d(TAG, "Anuncio de recompensa clickeado")
            }
            
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Anuncio de recompensa cerrado")
                rewardedAd = null
                
                // Pre-cargar el siguiente anuncio
                loadRewardedAd(context)
            }
            
            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.e(TAG, "Error al mostrar anuncio de recompensa: ${adError.message}")
                rewardedAd = null
            }
            
            override fun onAdImpression() {
                Log.d(TAG, "Impresión de anuncio de recompensa registrada")
            }
            
            override fun onAdShowedFullScreenContent() {
                Log.d(TAG, "Anuncio de recompensa mostrado")
            }
        }
    }
    
    /**
     * Muestra un anuncio de recompensa
     */
    fun showRewardedAd(
        activity: Activity,
        onUserEarnedReward: (rewardAmount: Int, rewardType: String) -> Unit,
        onAdClosed: (() -> Unit)? = null
    ): Boolean {
        return if (rewardedAd != null) {
            rewardedAd?.show(activity) { rewardItem ->
                Log.d(TAG, "Usuario ganó recompensa: ${rewardItem.amount} ${rewardItem.type}")
                onUserEarnedReward(rewardItem.amount, rewardItem.type)
            }
            
            // Configurar callback de cierre si se proporciona
            if (onAdClosed != null) {
                val originalCallback = rewardedAd?.fullScreenContentCallback
                rewardedAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdDismissedFullScreenContent() {
                        originalCallback?.onAdDismissedFullScreenContent()
                        onAdClosed.invoke()
                    }
                    
                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        originalCallback?.onAdFailedToShowFullScreenContent(adError)
                        onAdClosed.invoke()
                    }
                    
                    // Delegar otros métodos
                    override fun onAdClicked() = originalCallback?.onAdClicked() ?: Unit
                    override fun onAdImpression() = originalCallback?.onAdImpression() ?: Unit
                    override fun onAdShowedFullScreenContent() = originalCallback?.onAdShowedFullScreenContent() ?: Unit
                }
            }
            
            true
        } else {
            Log.d(TAG, "Anuncio de recompensa no disponible")
            loadRewardedAd(activity)
            onAdClosed?.invoke()
            false
        }
    }
    
    /**
     * Verifica si hay un anuncio intersticial disponible
     */
    fun isInterstitialAdAvailable(): Boolean {
        return interstitialAd != null
    }
    
    /**
     * Verifica si hay un anuncio de recompensa disponible
     */
    fun isRewardedAdAvailable(): Boolean {
        return rewardedAd != null
    }
    
    /**
     * Pre-carga anuncios (útil para llamar en momentos apropiados)
     */
    fun preloadAds(context: Context) {
        if (isInitialized) {
            loadInterstitialAd(context)
            loadRewardedAd(context)
        }
    }
}