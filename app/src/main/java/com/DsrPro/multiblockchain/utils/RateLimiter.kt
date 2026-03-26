package com.DsrPro.multiblockchain.utils

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber

/**
 * Semaphore simplifié pour limiter les requêtes simultanées
 */
class RateLimiter(
    private val maxConcurrent: Int = 4,
    private val delayBetweenRequests: Long = 250L // 4 requêtes par seconde
) {
    
    private val mutex = Mutex()
    private var activeCount = 0
    
    /**
     * Exécuter une opération avec limitation de débit
     */
    suspend fun <T> execute(operation: suspend () -> T): T {
        // Attendre qu'il y ait une place disponible
        mutex.withLock {
            while (activeCount >= maxConcurrent) {
                kotlinx.coroutines.delay(delayBetweenRequests)
            }
            activeCount++
        }
        
        try {
            Timber.d("Executing operation ($activeCount/$maxConcurrent)")
            return operation()
        } finally {
            mutex.withLock {
                activeCount--
            }
        }
    }
    
    /**
     * Exécuter plusieurs opérations en parallèle avec limitation
     */
    suspend fun <T> executeAll(
        items: List<T>,
        operation: suspend (T) -> Unit
    ) {
        val jobs = items.map { item ->
            kotlinx.coroutines.launch {
                execute { operation(item) }
            }
        }
        
        // Attendre que toutes les opérations soient terminées
        jobs.forEach { it.join() }
    }
}
