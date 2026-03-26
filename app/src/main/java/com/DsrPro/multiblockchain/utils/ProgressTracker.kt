package com.DsrPro.multiblockchain.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import timber.log.Timber

/**
 * Suivi de la progression des traitements de masse
 */
class ProgressTracker(private val context: Context) {
    
    companion object {
        private const val DATASTORE_NAME = "progress_tracking"
        
        private val KEY_TOTAL_ITEMS = intPreferencesKey("total_items")
        private val KEY_PROCESSED_ITEMS = intPreferencesKey("processed_items")
        private val KEY_CURRENT_SECRET_HASH = stringPreferencesKey("current_secret_hash")
        private val KEY_LAST_UPDATED = longPreferencesKey("last_updated")
        private val KEY_IS_PROCESSING = intPreferencesKey("is_processing")
    }
    
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = DATASTORE_NAME)
    
    /**
     * Initialiser le suivi de progression
     */
    suspend fun initialize(totalItems: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TOTAL_ITEMS] = totalItems
            prefs[KEY_PROCESSED_ITEMS] = 0
            prefs[KEY_LAST_UPDATED] = System.currentTimeMillis()
            prefs[KEY_IS_PROCESSING] = 1
        }
        Timber.d("Progress tracking initialized: $totalItems items")
    }
    
    /**
     * Incrémenter le nombre d'éléments traités
     */
    suspend fun incrementProcessed() {
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_PROCESSED_ITEMS] ?: 0
            prefs[KEY_PROCESSED_ITEMS] = current + 1
            prefs[KEY_LAST_UPDATED] = System.currentTimeMillis()
        }
    }
    
    /**
     * Mettre à jour l'élément en cours de traitement
     */
    suspend fun updateCurrentItem(secretHash: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CURRENT_SECRET_HASH] = secretHash
            prefs[KEY_LAST_UPDATED] = System.currentTimeMillis()
        }
    }
    
    /**
     * Obtenir la progression actuelle
     */
    val progress: Flow<ProgressState> = context.dataStore.data.map { prefs ->
        val total = prefs[KEY_TOTAL_ITEMS] ?: 0
        val processed = prefs[KEY_PROCESSED_ITEMS] ?: 0
        val currentHash = prefs[KEY_CURRENT_SECRET_HASH] ?: ""
        val isProcessing = (prefs[KEY_IS_PROCESSING] ?: 0) == 1
        
        ProgressState(
            totalItems = total,
            processedItems = processed,
            currentSecretHash = currentHash,
            isProcessing = isProcessing,
            percentage = if (total > 0) (processed * 100.0 / total) else 0.0
        )
    }
    
    /**
     * Marquer le traitement comme terminé
     */
    suspend fun markAsCompleted() {
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_PROCESSING] = 0
            prefs[KEY_LAST_UPDATED] = System.currentTimeMillis()
        }
        Timber.i("Processing completed")
    }
    
    /**
     * Réinitialiser le suivi
     */
    suspend fun reset() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
        Timber.d("Progress tracking reset")
    }
    
    /**
     * État de la progression
     */
    data class ProgressState(
        val totalItems: Int = 0,
        val processedItems: Int = 0,
        val currentSecretHash: String = "",
        val isProcessing: Boolean = false,
        val percentage: Double = 0.0
    )
}
