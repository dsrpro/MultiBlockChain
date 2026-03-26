package com.DsrPro.multiblockchain.data.repository

import android.content.Context
import com.DsrPro.multiblockchain.data.api.ApiKeyManager
import com.DsrPro.multiblockchain.data.api.CovalentApiService
import com.DsrPro.multiblockchain.data.api.CovalentItem
import com.DsrPro.multiblockchain.data.local.AddressEntry
import com.DsrPro.multiblockchain.data.local.AddressEntryDao
import com.DsrPro.multiblockchain.data.local.BalanceEntry
import com.DsrPro.multiblockchain.data.local.BalanceEntryDao
import com.DsrPro.multiblockchain.domain.BlockchainConfig
import com.DsrPro.multiblockchain.utils.ProgressTracker
import com.DsrPro.multiblockchain.utils.hashSecret
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import timber.log.Timber
import java.io.IOException
import kotlin.math.pow

/**
 * Repository pour gérer la récupération et le stockage des soldes
 */
class BalanceRepository(
    private val balanceDao: BalanceEntryDao,
    private val addressEntryDao: AddressEntryDao,
    private val covalentApi: CovalentApiService,
    private val apiKeyManager: ApiKeyManager,
    private val context: Context
) {
    
    companion object {
        // Limite de requêtes simultanées pour éviter de surcharger l'API
        private const val MAX_CONCURRENT_REQUESTS = 4
        
        // Taille des lots pour le traitement
        private const val BATCH_SIZE = 500
    }
    
    /**
     * Récupérer les soldes pour toutes les adresses d'une entrée
     * avec gestion du rate limiting et progression
     */
    suspend fun fetchBalancesForEntry(
        entry: AddressEntry,
        progressTracker: ProgressTracker
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val addresses = getAddressesFromEntry(entry)
                
                if (addresses.isEmpty()) {
                    return@withContext Result.failure(Exception("No addresses found"))
                }
                
                Timber.d("Fetching balances for ${addresses.size} chains")
                
                // Traiter chaque chaîne
                addresses.forEach { (chainId, address) ->
                    try {
                        fetchAndStoreBalance(entry.secretHash, chainId, address)
                        
                        // Mettre à jour la progression
                        progressTracker.incrementProcessed()
                    } catch (e: Exception) {
                        Timber.e(e, "Error fetching balance for chain $chainId")
                        // Continuer avec la chaîne suivante
                    }
                }
                
                Result.success(Unit)
            } catch (e: Exception) {
                Timber.e(e, "Failed to fetch balances")
                Result.failure(e)
            }
        }
    }
    
    /**
     * Récupérer et stocker un solde pour une adresse spécifique
     */
    private suspend fun fetchAndStoreBalance(
        secretHash: String,
        chainId: Int,
        address: String
    ) {
        var retryCount = 0
        val maxRetries = 3
        
        while (retryCount < maxRetries) {
            try {
                // Appeler l'API Covalent
                val response = covalentApi.getBalances(chainId, address)
                
                // Vérifier les erreurs
                if (response.error) {
                    throw IOException("Covalent API error: ${response.errorMessage}")
                }
                
                // Traiter les résultats
                val items = response.data?.items ?: emptyList()
                
                if (items.isEmpty()) {
                    Timber.d("No balances for $address on chain $chainId")
                    return
                }
                
                // Filtrer et convertir les soldes
                val balanceEntries = items
                    .filter { shouldIncludeItemType(it.type) }
                    .mapNotNull { item -> 
                        convertToBalanceEntry(secretHash, chainId, address, item) 
                    }
                
                // Stocker en base de données
                if (balanceEntries.isNotEmpty()) {
                    balanceDao.insertBalances(balanceEntries)
                    Timber.d("Stored ${balanceEntries.size} balances for $address on chain $chainId")
                }
                
                return // Succès, sortir de la boucle de retry
                
            } catch (e: HttpException) {
                when (e.code()) {
                    429 -> {
                        // Rate limit atteint
                        Timber.w("Rate limit hit on attempt ${retryCount + 1}")
                        apiKeyManager.markKeyAsRateLimited(getCurrentApiKey())
                        retryCount++
                        
                        // Attendre avant de réessayer
                        kotlinx.coroutines.delay(2000L * (retryCount + 1))
                    }
                    403, 401 -> {
                        // Problème d'authentification
                        Timber.e(e, "Authentication error: ${e.message}")
                        throw e
                    }
                    else -> {
                        Timber.e(e, "HTTP error: ${e.code()}")
                        throw e
                    }
                }
            } catch (e: IOException) {
                Timber.e(e, "Network error: ${e.message}")
                retryCount++
                kotlinx.coroutines.delay(1000L * retryCount)
            } catch (e: Exception) {
                Timber.e(e, "Unexpected error: ${e.message}")
                throw e
            }
        }
        
        throw IOException("Max retries exceeded")
    }
    
    /**
     * Déterminer si un type d'élément doit être inclus
     */
    private fun shouldIncludeItemType(type: String): Boolean {
        return type in listOf("native", "erc20", "bep20", "token")
    }
    
    /**
     * Convertir un élément Covalent en BalanceEntry
     */
    private fun convertToBalanceEntry(
        secretHash: String,
        chainId: Int,
        address: String,
        item: CovalentItem
    ): BalanceEntry? {
        return try {
            // Calculer le solde en unités décimales
            val balanceDecimal = if (item.contractDecimals > 0) {
                item.balance.toBigDecimalOrNull()?.divide(
                    10.0.pow(item.contractDecimals).toBigDecimal(),
                    item.contractDecimals,
                    java.math.RoundingMode.HALF_UP
                )?.toString() ?: item.balance
            } else {
                item.balance
            }
            
            BalanceEntry(
                secretHash = secretHash,
                chainId = chainId,
                address = address,
                contractAddress = item.contractAddress,
                symbol = item.contractTickerSymbol ?: "UNKNOWN",
                name = item.contractName ?: "Unknown Token",
                balance = balanceDecimal,
                decimals = item.contractDecimals,
                quote = item.quote,
                type = normalizeType(item.type)
            )
        } catch (e: Exception) {
            Timber.e(e, "Error converting balance item")
            null
        }
    }
    
    /**
     * Normaliser le type d'élément
     */
    private fun normalizeType(type: String): String {
        return when (type.lowercase()) {
            "native" -> "native"
            "erc20" -> "erc20"
            "bep20" -> "bep20"
            "token" -> "token"
            else -> "unknown"
        }
    }
    
    /**
     * Obtenir les soldes pour une entrée
     */
    fun getBalancesForEntry(secretHash: String): Flow<List<BalanceEntry>> {
        return balanceDao.getBalancesBySecretHash(secretHash)
    }
    
    /**
     * Obtenir les entrées avec des soldes positifs
     */
    fun getSecretHashesWithBalance(): Flow<List<String>> {
        return balanceDao.getSecretHashesWithBalance()
    }
    
    /**
     * Nettoyer les anciens soldes (plus vieux que 24h)
     */
    suspend fun cleanupOldBalances(maxAgeHours: Long = 24) {
        withContext(Dispatchers.IO) {
            // TODO: Implémenter dans le DAO
            Timber.d("Cleaning up balances older than $maxAgeHours hours")
        }
    }
    
    /**
     * Obtenir les adresses depuis une entrée
     */
    private fun getAddressesFromEntry(entry: AddressEntry): Map<Int, String> {
        return try {
            val gson = com.google.gson.Gson()
            val type = object : com.google.gson.reflect.TypeToken<Map<Int, String>>() {}.type
            gson.fromJson(entry.addresses, type)
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    /**
     * Obtenir la clé API actuelle (pour le logging)
     */
    private fun getCurrentApiKey(): String {
        return apiKeyManager.getNextAvailableKey() ?: ""
    }
}
