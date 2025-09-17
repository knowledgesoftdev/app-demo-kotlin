package com.brayandeveloper.tuyyojoyeria.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InterstitialAdManager @Inject constructor() {
    
    companion object {
        private const val TAG = "InterstitialAdManager"
        private const val SHOW_INTERVAL_MS = 60000L // 1 minuto entre anuncios
        private const val MAX_LOAD_ATTEMPTS = 3
    }
    
    private var interstitialAd: InterstitialAd? = null
    private var isLoading = false
    private var loadAttempts = 0
    private var lastShowTime = 0L
    
    // Test interstitial ad unit ID
    private val adUnitId = "ca-app-pub-3940256099942544/1033173712"
    
    fun loadInterstitialAd(context: Context) {
        if (isLoading || interstitialAd != null || loadAttempts >= MAX_LOAD_ATTEMPTS) return
        
        isLoading = true
        loadAttempts++
        val adRequest = AdRequest.Builder().build()
        
        android.util.Log.d(TAG, "Cargando anuncio intersticial (intento $loadAttempts/$MAX_LOAD_ATTEMPTS)")
        
        InterstitialAd.load(
            context,
            adUnitId,
            adRequest,
            object : InterstitialAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    isLoading = false
                    interstitialAd = null
                    android.util.Log.e(TAG, "Error al cargar anuncio intersticial: ${adError.message}")
                    
                    // Reintentar después de un delay si no se ha alcanzado el máximo
                    if (loadAttempts < MAX_LOAD_ATTEMPTS) {
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            loadInterstitialAd(context)
                        }, 5000) // 5 segundos de delay
                    }
                }
                
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoading = false
                    interstitialAd = ad
                    loadAttempts = 0 // Reset counter on success
                    android.util.Log.d(TAG, "Anuncio intersticial cargado exitosamente")
                    
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdClicked() {
                            // Called when a click is recorded for an ad.
                        }
                        
                        override fun onAdDismissedFullScreenContent() {
                            // Called when ad is dismissed.
                            interstitialAd = null
                            // Load a new ad for next time
                            loadInterstitialAd(context)
                        }
                        
                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            // Called when ad fails to show.
                            interstitialAd = null
                        }
                        
                        override fun onAdImpression() {
                            // Called when an impression is recorded for an ad.
                        }
                        
                        override fun onAdShowedFullScreenContent() {
                            // Called when ad is shown.
                        }
                    }
                }
            }
        )
    }
    
    fun showInterstitialAd(activity: Activity, onAdClosed: (() -> Unit)? = null): Boolean {
        val currentTime = System.currentTimeMillis()
        
        // Verificar si ha pasado suficiente tiempo desde el último anuncio
        if (currentTime - lastShowTime < SHOW_INTERVAL_MS) {
            android.util.Log.d(TAG, "Anuncio intersticial no mostrado - intervalo de tiempo no cumplido")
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
            lastShowTime = currentTime
            android.util.Log.d(TAG, "Anuncio intersticial mostrado")
            true
        } else {
            android.util.Log.d(TAG, "Anuncio intersticial no disponible")
            // Load a new ad if none is available
            loadInterstitialAd(activity)
            onAdClosed?.invoke()
            false
        }
    }
    
    fun isAdReady(): Boolean {
        return interstitialAd != null
    }
}