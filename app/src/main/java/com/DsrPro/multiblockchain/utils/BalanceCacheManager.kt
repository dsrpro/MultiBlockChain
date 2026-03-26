package com.DsrPro.multiblockchain.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import timber.log.Timber

/**
 * Gestionnaire de cache pour les soldes
 */
class BalanceCacheManager(private val context: Context) {
    
    companion object {
        private const val CACHE_PREF_NAME = "balance_cache"
        
        private val KEY_LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
        private val KEY_CACHE_EXPIRY = longPreferencesKey("cache_expiry")
        
        // Durée de validité du cache (5 minutes)
        private const val CACHE_VALIDITY_MS = 5 * 60 * 1000L
    }
    
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = CACHE_PREF_NAME)
    
    /**
     * Vérifier si le cache est valide
     */
    suspend fun isCacheValid(): Boolean {
        return context.dataStore.data.map { prefs ->
            val lastSyncTime = prefs[KEY_LAST_SYNC_TIME] ?: 0L
            val currentTime = System.currentTimeMillis()
            val isValid = (currentTime - lastSyncTime) < CACHE_VALIDITY_MS
            
            Timber.d("Cache valid: $isValid (last sync: ${lastSyncTime}, age: ${currentTime - lastSyncTime}ms)")
            isValid
        }.first()
    }
    
    /**
     * Mettre à jour le timestamp du cache
     */
    suspend fun updateCacheTimestamp() {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_SYNC_TIME] = System.currentTimeMillis()
        }
        Timber.d("Cache timestamp updated")
    }
    
    /**
     * Obtenir le dernier timestamp de synchronisation
     */
    val lastSyncTime: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_SYNC_TIME] ?: 0L
    }
    
    /**
     * Effacer le cache
     */
    suspend fun clearCache() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_LAST_SYNC_TIME)
        }
        Timber.d("Cache cleared")
    }
    
    /**
     * Temps restant avant expiration du cache
     */
    suspend fun getCacheRemainingTime(): Long {
        return context.dataStore.data.map { prefs ->
            val lastSyncTime = prefs[KEY_LAST_SYNC_TIME] ?: 0L
            val elapsed = System.currentTimeMillis() - lastSyncTime
            maxOf(0, CACHE_VALIDITY_MS - elapsed)
        }.first()
    }
}
