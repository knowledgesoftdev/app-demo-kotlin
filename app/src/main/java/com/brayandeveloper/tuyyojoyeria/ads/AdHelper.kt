package com.brayandeveloper.tuyyojoyeria.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.rewarded.RewardItem
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Clase helper para facilitar la integración de anuncios en la aplicación
 * Proporciona métodos de conveniencia para mostrar anuncios intersticiales y de recompensa
 */
@Singleton
class AdHelper @Inject constructor(
    private val interstitialAdManager: InterstitialAdManager,
    private val rewardAdManager: RewardAdManager
) {
    
    companion object {
        private const val TAG = "AdHelper"
    }
    
    /**
     * Inicializa los anuncios cargando tanto intersticiales como de recompensa
     */
    fun initializeAds(context: Context) {
        try {
            Log.d(TAG, "Inicializando anuncios")
            interstitialAdManager.loadInterstitialAd(context)
            rewardAdManager.loadRewardedAd(context)
        } catch (e: Exception) {
            Log.e(TAG, "Error al inicializar anuncios: ${e.message}", e)
            // Los anuncios fallarán silenciosamente pero la app continuará
        }
    }
    
    /**
     * Muestra un anuncio intersticial si está disponible
     * @param activity La actividad donde mostrar el anuncio
     * @param onAdClosed Callback opcional que se ejecuta cuando el anuncio se cierra
     * @return true si el anuncio se mostró, false si no estaba disponible
     */
    fun showInterstitialAd(activity: Activity, onAdClosed: (() -> Unit)? = null): Boolean {
        return interstitialAdManager.showInterstitialAd(activity, onAdClosed)
    }
    
    /**
     * Muestra un anuncio de recompensa si está disponible
     * @param activity La actividad donde mostrar el anuncio
     * @param onUserEarnedReward Callback que se ejecuta cuando el usuario gana la recompensa
     * @param onAdClosed Callback opcional que se ejecuta cuando el anuncio se cierra
     * @return true si el anuncio se mostró, false si no estaba disponible
     */
    fun showRewardedAd(
        activity: Activity,
        onUserEarnedReward: (rewardAmount: Int, rewardType: String) -> Unit,
        onAdClosed: (() -> Unit)? = null
    ): Boolean {
        return rewardAdManager.showRewardedAd(activity, onUserEarnedReward, onAdClosed)
    }
    
    /**
     * Verifica si hay un anuncio intersticial listo para mostrar
     */
    fun isInterstitialAdReady(): Boolean {
        return interstitialAdManager.isAdReady()
    }
    
    /**
     * Verifica si hay un anuncio de recompensa listo para mostrar
     */
    fun isRewardedAdReady(): Boolean {
        return rewardAdManager.isAdReady()
    }
    
    /**
     * Precarga los anuncios si no están disponibles
     */
    fun preloadAdsIfNeeded(context: Context) {
        if (!isInterstitialAdReady()) {
            interstitialAdManager.loadInterstitialAd(context)
        }
        if (!isRewardedAdReady()) {
            rewardAdManager.loadRewardedAd(context)
        }
    }
    
    /**
     * Método de conveniencia para mostrar anuncio intersticial en transiciones
     * Útil para mostrar anuncios entre pantallas o después de acciones importantes
     */
    fun showInterstitialOnTransition(
        activity: Activity,
        onContinue: () -> Unit
    ) {
        if (showInterstitialAd(activity) { onContinue() }) {
            Log.d(TAG, "Anuncio intersticial mostrado en transición")
        } else {
            // Si no hay anuncio disponible, continuar inmediatamente
            onContinue()
        }
    }
    
    /**
     * Método de conveniencia para mostrar anuncio de recompensa con recompensas predefinidas
     * Útil para dar monedas virtuales, vidas extra, etc.
     */
    fun showRewardedAdForCoins(
        activity: Activity,
        coinsToReward: Int = 100,
        onCoinsEarned: (coins: Int) -> Unit,
        onAdClosed: (() -> Unit)? = null
    ): Boolean {
        return showRewardedAd(
            activity = activity,
            onUserEarnedReward = { _, _ ->
                Log.d(TAG, "Usuario ganó $coinsToReward monedas")
                onCoinsEarned(coinsToReward)
            },
            onAdClosed = onAdClosed
        )
    }
}