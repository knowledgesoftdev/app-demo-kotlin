package com.brayandeveloper.tuyyojoyeria.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.OnUserEarnedRewardListener
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RewardAdManager @Inject constructor() {
    
    companion object {
        private const val TAG = "RewardAdManager"
        private const val MAX_LOAD_ATTEMPTS = 3
    }
    
    private var rewardedAd: RewardedAd? = null
    private var isLoading = false
    private var loadAttempts = 0
    private val adUnitId = "ca-app-pub-3940256099942544/5224354917" // Test ad unit ID
    
    fun loadRewardedAd(context: Context) {
        if (isLoading || rewardedAd != null || loadAttempts >= MAX_LOAD_ATTEMPTS) return
        
        isLoading = true
        loadAttempts++
        val adRequest = AdRequest.Builder().build()
        
        Log.d(TAG, "Cargando anuncio de recompensa (intento $loadAttempts/$MAX_LOAD_ATTEMPTS)")
        
        RewardedAd.load(
            context,
            adUnitId,
            adRequest,
            object : RewardedAdLoadCallback() {
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    isLoading = false
                    rewardedAd = null
                    Log.e(TAG, "Error al cargar anuncio de recompensa: ${adError.message}")
                    
                    // Reintentar después de un delay si no se ha alcanzado el máximo
                    if (loadAttempts < MAX_LOAD_ATTEMPTS) {
                        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                            loadRewardedAd(context)
                        }, 5000) // 5 segundos de delay
                    }
                }
                
                override fun onAdLoaded(ad: RewardedAd) {
                    isLoading = false
                    rewardedAd = ad
                    loadAttempts = 0 // Reset counter on success
                    Log.d(TAG, "Anuncio de recompensa cargado exitosamente")
                    
                    rewardedAd?.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdClicked() {
                            Log.d("RewardAdManager", "Rewarded ad was clicked")
                        }
                        
                        override fun onAdDismissedFullScreenContent() {
                            Log.d("RewardAdManager", "Rewarded ad dismissed full screen content")
                            rewardedAd = null
                        }
                        
                        override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                            Log.d("RewardAdManager", "Rewarded ad failed to show full screen content: ${adError.message}")
                            rewardedAd = null
                        }
                        
                        override fun onAdImpression() {
                            Log.d("RewardAdManager", "Rewarded ad recorded an impression")
                        }
                        
                        override fun onAdShowedFullScreenContent() {
                            Log.d("RewardAdManager", "Rewarded ad showed full screen content")
                        }
                    }
                }
            }
        )
    }
    
    fun showRewardedAd(
        activity: Activity,
        onUserEarnedReward: (rewardAmount: Int, rewardType: String) -> Unit,
        onAdClosed: (() -> Unit)? = null
    ): Boolean {
        return if (rewardedAd != null) {
            // Configurar callback personalizado si se proporciona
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
                    
                    // Delegar otros métodos al callback original
                    override fun onAdClicked() = originalCallback?.onAdClicked() ?: Unit
                    override fun onAdImpression() = originalCallback?.onAdImpression() ?: Unit
                    override fun onAdShowedFullScreenContent() = originalCallback?.onAdShowedFullScreenContent() ?: Unit
                }
            }
            
            rewardedAd?.let { ad ->
                ad.show(activity) { rewardItem ->
                    val rewardAmount = rewardItem.amount
                    val rewardType = rewardItem.type
                    Log.d(TAG, "Usuario ganó recompensa: $rewardAmount $rewardType")
                    onUserEarnedReward(rewardAmount, rewardType)
                }
            }
            Log.d(TAG, "Anuncio de recompensa mostrado")
            true
        } else {
            Log.d(TAG, "Anuncio de recompensa no disponible")
            // No ad available, load a new one
            loadRewardedAd(activity)
            onAdClosed?.invoke()
            false
        }
    }
    
    fun isAdReady(): Boolean {
        return rewardedAd != null
    }
}