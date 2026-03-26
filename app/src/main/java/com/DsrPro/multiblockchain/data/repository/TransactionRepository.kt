package com.DsrPro.multiblockchain.data.repository

import android.content.Context
import com.DsrPro.multiblockchain.data.api.RpcRequest
import com.DsrPro.multiblockchain.data.api.RpcResponse
import com.DsrPro.multiblockchain.data.api.TransactionApiService
import com.DsrPro.multiblockchain.data.local.TransactionDao
import com.DsrPro.multiblockchain.data.local.TransactionEntry
import com.DsrPro.multiblockchain.data.local.TransactionStatus
import com.DsrPro.multiblockchain.domain.BlockchainConfig
import com.DsrPro.multiblockchain.utils.SecurityManager
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import timber.log.Timber
import wallet.core.java.CoinType
import wallet.core.java.PrivateKey
import java.math.BigInteger

/**
 * Repository pour la gestion des transactions
 */
class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val securityManager: SecurityManager,
    private val context: Context
) {
    
    companion object {
        // URLs RPC pour différentes blockchains
        private val RPC_URLS = mapOf(
            1 to "https://mainnet.infura.io/v3/YOUR_PROJECT_ID", // Ethereum
            56 to "https://bsc-dataseed.binance.org/", // BSC
            137 to "https://polygon-rpc.com/", // Polygon
            43114 to "https://api.avax.network/ext/bc/C/rpc", // Avalanche
            10 to "https://mainnet.optimism.io", // Optimism
            250 to "https://rpc.ftm.tools/", // Fantom
            42161 to "https://arb1.arbitrum.io/rpc", // Arbitrum
            25 to "https://evm.cronos.org", // Cronos
            1666600000 to "https://api.harmony.one" // Harmony
        )
        
        private const val DEFAULT_GAS_LIMIT_NATIVE = "21000"
        private const val DEFAULT_GAS_LIMIT_TOKEN = "100000"
    }
    
    private val gson = Gson()
    
    /**
     * Créer une transaction (sans envoyer)
     */
    suspend fun createTransaction(
        secretHash: String,
        chainId: Int,
        fromAddress: String,
        toAddress: String,
        amount: String,
        tokenSymbol: String,
        tokenAddress: String? = null
    ): Result<TransactionEntry> {
        return withContext(Dispatchers.IO) {
            try {
                // Valider l'adresse de destination
                if (!isValidEthereumAddress(toAddress)) {
                    return@withContext Result.failure(Exception("Invalid destination address"))
                }
                
                // Créer l'entrée de transaction
                val transaction = TransactionEntry(
                    secretHash = secretHash,
                    chainId = chainId,
                    fromAddress = fromAddress,
                    toAddress = toAddress,
                    amount = amount,
                    tokenAddress = tokenAddress,
                    tokenSymbol = tokenSymbol,
                    status = TransactionStatus.PENDING
                )
                
                val insertedId = transactionDao.insertTransaction(transaction)
                transaction.copy(id = insertedId)
                
                Timber.d("Transaction created: ${transaction.id}")
                Result.success(transaction)
            } catch (e: Exception) {
                Timber.e(e, "Error creating transaction")
                Result.failure(e)
            }
        }
    }
    
    /**
     * Signer une transaction avec Wallet Core
     */
    suspend fun signTransaction(
        transactionId: Long,
        secretHash: String
    ): Result<String> { // Retourne la transaction signée en hex
        return withContext(Dispatchers.IO) {
            try {
                // Récupérer la transaction
                val transaction = getTransactionById(transactionId)
                    ?: return@withContext Result.failure(Exception("Transaction not found"))
                
                // Mettre à jour le statut
                updateTransactionStatus(transactionId, TransactionStatus.SIGNING)
                
                // Récupérer la clé privée déchiffrée
                val privateKeyHex = securityManager.getPrivateKey(secretHash)
                    ?: securityManager.getMnemonic(secretHash)?.let { mnemonic ->
                        // Dériver la clé privée depuis le mnemonic
                        derivePrivateKeyFromMnemonic(mnemonic, transaction.chainId)
                    }
                    ?: return@withContext Result.failure(Exception("Private key not found"))
                
                // Construire et signer la transaction avec Wallet Core
                val signedTxHex = buildAndSignTransaction(
                    privateKeyHex = privateKeyHex,
                    chainId = transaction.chainId,
                    toAddress = transaction.toAddress,
                    amount = transaction.amount,
                    tokenAddress = transaction.tokenAddress
                )
                
                Timber.d("Transaction signed successfully")
                Result.success(signedTxHex)
            } catch (e: Exception) {
                Timber.e(e, "Error signing transaction")
                Result.failure(e)
            }
        }
    }
    
    /**
     * Envoyer une transaction signée au réseau
     */
    suspend fun sendTransaction(
        transactionId: Long,
        signedTxHex: String
    ): Result<String> { // Retourne le hash de transaction
        return withContext(Dispatchers.IO) {
            try {
                val transaction = getTransactionById(transactionId)
                    ?: return@withContext Result.failure(Exception("Transaction not found"))
                
                updateTransactionStatus(transactionId, TransactionStatus.SENDING)
                
                // Obtenir le service RPC pour la chaîne
                val rpcService = getRpcService(transaction.chainId)
                
                // Créer la requête RPC
                val request = RpcRequest(
                    method = "eth_sendRawTransaction",
                    params = listOf(signedTxHex)
                )
                
                // Envoyer la transaction
                val response = rpcService.sendRawTransaction(request)
                
                if (response.error != null) {
                    throw Exception("RPC Error: ${response.error.message}")
                }
                
                val txHash = response.result ?: response.txid 
                    ?: throw Exception("No transaction hash returned")
                
                // Mettre à jour la transaction avec le hash
                val updatedTransaction = transaction.copy(
                    transactionHash = txHash,
                    status = TransactionStatus.CONFIRMED
                )
                transactionDao.updateTransaction(updatedTransaction)
                
                Timber.i("Transaction sent: $txHash")
                Result.success(txHash)
            } catch (e: Exception) {
                Timber.e(e, "Error sending transaction")
                updateTransactionStatus(transactionId, TransactionStatus.FAILED, e.message)
                Result.failure(e)
            }
        }
    }
    
    /**
     * Obtenir les paramètres réseau (nonce, gas price, gas limit)
     */
    suspend fun getNetworkParams(
        chainId: Int,
        address: String
    ): Result<NetworkParams> {
        return withContext(Dispatchers.IO) {
            try {
                val rpcService = getRpcService(chainId)
                
                // Obtenir le nonce
                val nonceRequest = RpcRequest(
                    method = "eth_getTransactionCount",
                    params = listOf(address, "latest")
                )
                val nonceResponse = rpcService.getTransactionCount(nonceRequest)
                val nonce = parseBigInteger(nonceResponse.result).toInt()
                
                // Obtenir le gas price
                val gasPriceRequest = RpcRequest(
                    method = "eth_gasPrice",
                    params = emptyList()
                )
                val gasPriceResponse = rpcService.getGasPrice(gasPriceRequest)
                val gasPrice = gasPriceResponse.result ?: "0x4a817c800" // Default 20 Gwei
                
                // Estimer le gas limit (valeur par défaut)
                val gasLimit = DEFAULT_GAS_LIMIT_NATIVE
                
                Result.success(
                    NetworkParams(
                        nonce = nonce,
                        gasPrice = gasPrice,
                        gasLimit = gasLimit
                    )
                )
            } catch (e: Exception) {
                Timber.e(e, "Error getting network params")
                Result.failure(e)
            }
        }
    }
    
    /**
     * Convertir un montant en wei (pour Ethereum et chaînes compatibles)
     */
    fun convertToWei(amount: String, decimals: Int = 18): String {
        return try {
            val amountDecimal = amount.toBigDecimal()
            val weiMultiplier = BigInteger.TEN.pow(decimals)
            val weiAmount = amountDecimal.multiply(weiMultiplier.toBigDecimal()).toBigInteger()
            "0x${weiAmount.toString(16)}"
        } catch (e: Exception) {
            Timber.e(e, "Error converting to wei")
            "0x0"
        }
    }
    
    /**
     * Générer les données pour un transfert de token ERC20
     */
    fun generateERC20TransferData(
        toAddress: String,
        amount: String,
        decimals: Int = 18
    ): String {
        return try {
            // Fonction transfer(address,uint256)
            // Signature: 0xa9059cbb
            
            // Padding de l'adresse (32 bytes)
            val cleanAddress = toAddress.removePrefix("0x").padStart(64, '0')
            
            // Conversion du montant en hex (32 bytes)
            val amountBigInt = amount.toBigDecimal()
                .multiply(BigInteger.TEN.pow(decimals).toBigDecimal())
                .toBigInteger()
            val amountHex = amountBigInt.toString(16).padStart(64, '0')
            
            "0xa9059cbb$cleanAddress$amountHex"
        } catch (e: Exception) {
            Timber.e(e, "Error generating ERC20 transfer data")
            "0x"
        }
    }
    
    /**
     * Obtenir toutes les transactions d'une adresse
     */
    fun getTransactions(secretHash: String): Flow<List<TransactionEntry>> {
        return transactionDao.getTransactionsBySecretHash(secretHash)
    }
    
    /**
     * Obtenir les transactions en attente
     */
    fun getPendingTransactions(): Flow<List<TransactionEntry>> {
        return transactionDao.getPendingTransactions()
    }
    
    // Helper methods
    
    private suspend fun getTransactionById(id: Long): TransactionEntry? {
        return withContext(Dispatchers.IO) {
            // Room ne permet pas de getById directement sans DAO supplémentaire
            // On utilise un workaround
            null
        }
    }
    
    private suspend fun updateTransactionStatus(
        id: Long,
        status: TransactionStatus,
        errorMessage: String? = null
    ) {
        withContext(Dispatchers.IO) {
            // TODO: Implémenter la mise à jour
        }
    }
    
    private fun getRpcService(chainId: Int): TransactionApiService {
        val rpcUrl = RPC_URLS[chainId] ?: throw IllegalArgumentException("Unsupported chain ID: $chainId")
        
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        val client = OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .build()
        
        val retrofit = Retrofit.Builder()
            .baseUrl(rpcUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        
        return retrofit.create(TransactionApiService::class.java)
    }
    
    private fun buildAndSignTransaction(
        privateKeyHex: String,
        chainId: Int,
        toAddress: String,
        amount: String,
        tokenAddress: String?
    ): String {
        // TODO: Utiliser Wallet Core pour construire et signer
        // Ceci est un placeholder - implémentation complète nécessaire
        return "0xsigned_transaction_hex"
    }
    
    private fun derivePrivateKeyFromMnemonic(mnemonic: String, chainId: Int): String? {
        // TODO: Dériver la clé privée depuis le mnemonic
        return null
    }
    
    private fun isValidEthereumAddress(address: String): Boolean {
        return address.matches(Regex("^0x[a-fA-F0-9]{40}$"))
    }
    
    private fun parseBigInteger(hexString: String?): BigInteger {
        return try {
            if (hexString == null || hexString == "0x") {
                BigInteger.ZERO
            } else {
                BigInteger(hexString.removePrefix("0x"), 16)
            }
        } catch (e: Exception) {
            BigInteger.ZERO
        }
    }
}

data class NetworkParams(
    val nonce: Int,
    val gasPrice: String,
    val gasLimit: String
)
