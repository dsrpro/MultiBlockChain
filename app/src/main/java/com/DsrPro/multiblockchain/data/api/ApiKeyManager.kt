package com.DsrPro.multiblockchain.data.api

import android.content.SharedPreferences
import com.google.gson.Gson
import timber.log.Timber
import java.security.MessageDigest

/**
 * Gestionnaire de clés API Covalent avec rotation automatique
 * et gestion des rate limits (erreurs 429)
 */
class ApiKeyManager(
    private val sharedPreferences: SharedPreferences
) {
    companion object {
        private const val PREF_KEYS = "covalent_api_keys"
        private const val PREF_CURRENT_INDEX = "covalent_current_index"
        private const val PREF_RATE_LIMITED = "covalent_rate_limited"
        
        // Temps d'attente avant de réutiliser une clé limitée (en ms)
        private const val RATE_LIMIT_COOLDOWN = 60_000L // 1 minute
    }
    
    private val gson = Gson()
    
    /**
     * Liste des clés API disponibles
     */
    var apiKeys: List<String>
        get() {
            val json = sharedPreferences.getString(PREF_KEYS, null) ?: return emptyList()
            return try {
                gson.fromJson(json, Array<String>::class.java).toList()
            } catch (e: Exception) {
                emptyList()
            }
        }
        set(value) {
            val json = gson.toJson(value)
            sharedPreferences.edit().putString(PREF_KEYS, json).apply()
        }
    
    /**
     * Index de la clé actuellement utilisée
     */
    private var currentIndex: Int
        get() = sharedPreferences.getInt(PREF_CURRENT_INDEX, 0)
        set(value) = sharedPreferences.edit().putInt(PREF_CURRENT_INDEX, value).apply()
    
    /**
     * Ensemble des clés temporairement limitées (rate-limited)
     */
    private val rateLimitedKeys: MutableMap<String, Long>
        get() {
            val json = sharedPreferences.getString(PREF_RATE_LIMITED, null) ?: return mutableMapOf()
            return try {
                val type = object : com.google.gson.reflect.TypeToken<Map<String, Long>>() {}.type
                gson.fromJson(json, type) as? MutableMap<String, Long> ?: mutableMapOf()
            } catch (e: Exception) {
                mutableMapOf()
            }
        }
        set(value) {
            val json = gson.toJson(value)
            sharedPreferences.edit().putString(PREF_RATE_LIMITED, json).apply()
        }
    
    /**
     * Obtenir la prochaine clé API disponible
     * Gère automatiquement la rotation et le rate limiting
     */
    fun getNextAvailableKey(): String? {
        val keys = apiKeys
        if (keys.isEmpty()) return null
        
        val now = System.currentTimeMillis()
        val limitedKeys = rateLimitedKeys
        
        // Nettoyer les clés expirées
        val expiredKeys = limitedKeys.filterValues { it < now }.keys
        if (expiredKeys.isNotEmpty()) {
            val updatedLimitedKeys = limitedKeys.toMutableMap()
            expiredKeys.forEach { updatedLimitedKeys.remove(it) }
            this.rateLimitedKeys = updatedLimitedKeys
        }
        
        // Chercher la prochaine clé non limitée
        val startIndex = currentIndex
        var attempts = 0
        
        while (attempts < keys.size) {
            val index = (startIndex + attempts) % keys.size
            val key = keys[index]
            
            if (!limitedKeys.containsKey(key)) {
                currentIndex = index
                Timber.d("Using API key index $index")
                return key
            }
            
            attempts++
        }
        
        // Toutes les clés sont limitées
        Timber.w("All API keys are rate-limited")
        return null
    }
    
    /**
     * Marquer une clé comme limitée (rate-limited)
     * @param key La clé API à marquer
     * @param cooldownMs Durée pendant laquelle la clé sera limitée (par défaut 1 minute)
     */
    fun markKeyAsRateLimited(key: String, cooldownMs: Long = RATE_LIMIT_COOLDOWN) {
        val limitedKeys = rateLimitedKeys.toMutableMap()
        limitedKeys[key] = System.currentTimeMillis() + cooldownMs
        rateLimitedKeys = limitedKeys
        Timber.w("API key rate-limited: ${key.take(8)}... (cooldown: ${cooldownMs}ms)")
        
        // Passer à la clé suivante
        currentIndex = (currentIndex + 1) % apiKeys.size
    }
    
    /**
     * Ajouter une nouvelle clé API
     */
    fun addApiKey(key: String) {
        val keys = apiKeys.toMutableList()
        if (!keys.contains(key)) {
            keys.add(key)
            apiKeys = keys
            Timber.i("API key added: ${key.take(8)}...")
        }
    }
    
    /**
     * Supprimer une clé API
     */
    fun removeApiKey(key: String) {
        val keys = apiKeys.toMutableList()
        if (keys.remove(key)) {
            apiKeys = keys
            
            // Retirer des clés limitées si présente
            val limitedKeys = rateLimitedKeys.toMutableMap()
            limitedKeys.remove(key)
            rateLimitedKeys = limitedKeys
            
            Timber.i("API key removed: ${key.take(8)}...")
        }
    }
    
    /**
     * Vérifier s'il reste des clés utilisables
     */
    fun hasAvailableKeys(): Boolean {
        return getNextAvailableKey() != null
    }
    
    /**
     * Réinitialiser toutes les limitations
     */
    fun resetRateLimits() {
        rateLimitedKeys = mutableMapOf()
        Timber.i("All rate limits reset")
    }
    
    /**
     * Hasher une clé pour l'affichage sécurisé
     */
    private fun hashKey(key: String): String {
        return try {
            val bytes = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            bytes.joinToString("") { "%02x".format(it) }.take(16)
        } catch (e: Exception) {
            key.take(8) + "***"
        }
    }
}
