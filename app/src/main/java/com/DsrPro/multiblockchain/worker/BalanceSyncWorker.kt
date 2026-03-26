package com.DsrPro.multiblockchain.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.DsrPro.multiblockchain.data.api.ApiKeyManager
import com.DsrPro.multiblockchain.data.local.AddressEntryDao
import com.DsrPro.multiblockchain.data.repository.BalanceRepository
import com.DsrPro.multiblockchain.utils.ProgressTracker
import com.DsrPro.multiblockchain.utils.SecurityManager
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import timber.log.Timber

/**
 * Worker pour traiter les soldes en arrière-plan avec WorkManager
 */
@HiltWorker
class BalanceSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val addressEntryDao: AddressEntryDao,
    private val balanceRepository: BalanceRepository,
    private val apiKeyManager: ApiKeyManager,
    private val securityManager: SecurityManager
) : CoroutineWorker(context, workerParams) {
    
    companion object {
        const val WORK_NAME = "balance_sync_worker"
    }
    
    override suspend fun doWork(): Result {
        Timber.d("Starting balance sync worker")
        
        return try {
            // Initialiser le suivi de progression
            val progressTracker = ProgressTracker(applicationContext)
            
            // Obtenir toutes les entrées
            val entries = addressEntryDao.getAllEntries().first()
            
            if (entries.isEmpty()) {
                Timber.d("No entries to process")
                return Result.success()
            }
            
            // Initialiser la progression
            progressTracker.initialize(entries.size)
            
            // Traiter chaque entrée
            entries.forEachIndexed { index, entry ->
                if (isStopped) {
                    Timber.w("Worker stopped at index $index")
                    return Result.failure()
                }
                
                try {
                    // Mettre à jour la progression
                    progressTracker.updateCurrentItem(entry.secretHash)
                    
                    // Récupérer les soldes
                    balanceRepository.fetchBalancesForEntry(entry, progressTracker)
                    
                    Timber.d("Processed ${index + 1}/${entries.size}: ${entry.secretHash.take(8)}...")
                } catch (e: Exception) {
                    Timber.e(e, "Error processing entry at index $index")
                    // Continuer avec l'entrée suivante
                }
            }
            
            // Marquer comme terminé
            progressTracker.markAsCompleted()
            
            Timber.i("Balance sync completed successfully")
            Result.success()
            
        } catch (e: Exception) {
            Timber.e(e, "Balance sync failed")
            Result.failure()
        }
    }
}
