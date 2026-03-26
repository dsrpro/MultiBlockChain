package com.DsrPro.multiblockchain.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.DsrPro.multiblockchain.data.api.ApiKeyManager
import com.DsrPro.multiblockchain.data.local.AddressEntry
import com.DsrPro.multiblockchain.data.repository.BalanceRepository
import com.DsrPro.multiblockchain.data.repository.SecretRepository
import com.DsrPro.multiblockchain.utils.ProgressTracker
import com.DsrPro.multiblockchain.worker.BalanceSyncWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * ViewModel principal pour l'écran d'accueil
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val secretRepository: SecretRepository,
    private val balanceRepository: BalanceRepository,
    private val apiKeyManager: ApiKeyManager,
    private val workManager: WorkManager
) : ViewModel() {
    
    // État de l'UI
    data class UiState(
        val entries: List<AddressEntry> = emptyList(),
        val isImporting: Boolean = false,
        val isSyncing: Boolean = false,
        val progress: Double = 0.0,
        val totalEntries: Int = 0,
        val entriesWithBalance: Int = 0,
        val errorMessage: String? = null
    )
    
    // Flux d'état
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    
    // Progression depuis le tracker
    private val progressTracker: StateFlow<ProgressTracker.ProgressState> = 
        flow {
            // Initialiser le tracker si nécessaire
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), ProgressTracker.ProgressState())
    
    init {
        // Observer les entrées
        viewModelScope.launch {
            secretRepository.getAllEntries()
                .catch { e ->
                    Timber.e(e, "Error loading entries")
                    _uiState.update { it.copy(errorMessage = e.message) }
                }
                .collect { entries ->
                    _uiState.update { 
                        it.copy(
                            entries = entries,
                            totalEntries = entries.size
                        ) 
                    }
                }
        }
        
        // Observer la progression
        viewModelScope.launch {
            // TODO: Implémenter le suivi de progression
        }
    }
    
    /**
     * Importer un fichier de secrets
     */
    fun importSecretsFromFile(context: Context, fileUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isImporting = true, errorMessage = null) }
            
            try {
                val count = secretRepository.importSecretsFromFile(context, fileUri)
                Timber.i("Successfully imported $count secrets")
                
                _uiState.update { 
                    it.copy(
                        isImporting = false,
                        totalEntries = it.totalEntries + count
                    ) 
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to import secrets")
                _uiState.update { 
                    it.copy(
                        isImporting = false,
                        errorMessage = "Échec de l'import: ${e.message}"
                    ) 
                }
            }
        }
    }
    
    /**
     * Démarrer la synchronisation des soldes
     */
    fun syncBalances() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        
        val syncRequest = OneTimeWorkRequestBuilder<BalanceSyncWorker>()
            .setConstraints(constraints)
            .build()
        
        workManager.enqueueUniqueWork(
            BalanceSyncWorker.WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            syncRequest
        )
        
        _uiState.update { it.copy(isSyncing = true) }
        
        Timber.d("Balance sync started")
    }
    
    /**
     * Ajouter une clé API Covalent
     */
    fun addApiKey(apiKey: String) {
        apiKeyManager.addApiKey(apiKey)
        Timber.i("API key added: ${apiKey.take(8)}...")
    }
    
    /**
     * Vérifier s'il y a des clés API disponibles
     */
    fun hasApiKeys(): Boolean {
        return apiKeyManager.hasAvailableKeys()
    }
    
    /**
     * Effacer l'erreur courante
     */
    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
    
    /**
     * Supprimer une entrée
     */
    fun deleteEntry(entry: AddressEntry) {
        viewModelScope.launch {
            try {
                secretRepository.deleteEntry(entry)
                Timber.d("Entry deleted: ${entry.secretHash.take(8)}...")
            } catch (e: Exception) {
                Timber.e(e, "Failed to delete entry")
            }
        }
    }
}
