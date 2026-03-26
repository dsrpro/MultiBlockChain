package com.DsrPro.multiblockchain.data.repository

import android.content.Context
import android.net.Uri
import com.DsrPro.multiblockchain.data.local.AddressEntry
import com.DsrPro.multiblockchain.data.local.AddressEntryDao
import com.DsrPro.multiblockchain.data.local.BalanceEntry
import com.DsrPro.multiblockchain.data.local.BalanceEntryDao
import com.DsrPro.multiblockchain.domain.BlockchainConfig
import com.DsrPro.multiblockchain.utils.SecurityManager
import com.DsrPro.multiblockchain.utils.SecretValidator
import com.DsrPro.multiblockchain.utils.hashSecret
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import timber.log.Timber
import wallet.core.java.CoinType
import wallet.core.java.HDWallet
import wallet.core.java.PrivateKey
import wallet.core.java.PublicKey

/**
 * Repository pour gérer les secrets et adresses
 */
class SecretRepository(
    private val addressEntryDao: AddressEntryDao,
    private val securityManager: SecurityManager
) {
    
    private val gson = Gson()
    
    /**
     * Importer un fichier de secrets
     * @param context Contexte Android
     * @param fileUri URI du fichier à importer
     * @return Nombre de secrets importés avec succès
     */
    suspend fun importSecretsFromFile(context: Context, fileUri: Uri): Int {
        return withContext(Dispatchers.IO) {
            var count = 0
            
            try {
                context.contentResolver.openInputStream(fileUri)?.use { inputStream ->
                    BufferedReader(inputStream.reader()).use { reader ->
                        var line: String?
                        
                        while (reader.readLine().also { line = it } != null) {
                            val secret = line!!.trim()
                            if (secret.isEmpty()) continue
                            
                            try {
                                importSecret(secret)
                                count++
                            } catch (e: Exception) {
                                Timber.e(e, "Failed to import secret: ${secret.take(8)}...")
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Error reading file")
                throw e
            }
            
            Timber.i("Imported $count secrets from file")
            count
        }
    }
    
    /**
     * Importer un seul secret (mnemonic ou private key)
     */
    suspend fun importSecret(secret: String): Result<AddressEntry> {
        return withContext(Dispatchers.IO) {
            try {
                // Détecter le type de secret
                val secretType = SecretValidator.detectSecretType(secret)
                
                when (secretType) {
                    SecretValidator.SecretType.MNEMONIC -> importMnemonic(secret)
                    SecretValidator.SecretType.PRIVATE_KEY -> importPrivateKey(secret)
                    else -> throw IllegalArgumentException("Unknown secret format")
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to import secret")
                Result.failure(e)
            }
        }
    }
    
    /**
     * Importer un mnemonic et générer les adresses associées
     */
    private suspend fun importMnemonic(mnemonic: String): Result<AddressEntry> {
        return try {
            // Valider le mnemonic
            val validation = SecretValidator.validateMnemonic(mnemonic)
            if (validation is SecretValidator.ValidationResult.Invalid) {
                throw IllegalArgumentException(validation.reason)
            }
            
            // Normaliser
            val normalizedMnemonic = SecretValidator.normalizeMnemonic(mnemonic)
            
            // Calculer le hash
            val secretHash = hashSecret(normalizedMnemonic)
            
            // Vérifier si déjà importé
            val existing = addressEntryDao.getEntryBySecretHash(secretHash)
            if (existing != null) {
                Timber.d("Secret already exists: $secretHash")
                return Result.success(existing)
            }
            
            // Créer le wallet HD
            val wallet = HDWallet(normalizedMnemonic, "")
            
            // Générer les adresses pour chaque blockchain
            val addresses = mutableMapOf<Int, String>()
            
            BlockchainConfig.supportedBlockchains.forEach { chainInfo ->
                try {
                    val address = wallet.getAddressForCoin(chainInfo.coinType)
                    addresses[chainInfo.chainId] = address
                } catch (e: Exception) {
                    Timber.e(e, "Failed to derive address for ${chainInfo.name}")
                }
            }
            
            // Stocker le mnemonic chiffré
            securityManager.storeMnemonic(secretHash, normalizedMnemonic)
            
            // Créer l'entrée en base de données
            val entry = AddressEntry(
                secretHash = secretHash,
                addresses = gson.toJson(addresses)
            )
            
            val insertedId = addressEntryDao.insertEntry(entry)
            entry.copy(id = insertedId)
            
            Timber.d("Successfully imported mnemonic: $secretHash")
            Result.success(entry)
        } catch (e: Exception) {
            Timber.e(e, "Error importing mnemonic")
            Result.failure(e)
        }
    }
    
    /**
     * Importer une clé privée et générer les adresses associées
     */
    private suspend fun importPrivateKey(privateKeyHex: String): Result<AddressEntry> {
        return try {
            // Valider la clé privée
            val validation = SecretValidator.validatePrivateKey(privateKeyHex)
            if (validation is SecretValidator.ValidationResult.Invalid) {
                throw IllegalArgumentException(validation.reason)
            }
            
            // Normaliser
            val normalizedKey = SecretValidator.normalizePrivateKey(privateKeyHex)
            
            // Calculer le hash
            val secretHash = hashSecret(normalizedKey)
            
            // Vérifier si déjà importé
            val existing = addressEntryDao.getEntryBySecretHash(secretHash)
            if (existing != null) {
                Timber.d("Private key already exists: $secretHash")
                return Result.success(existing)
            }
            
            // Créer l'objet PrivateKey
            val privateKey = PrivateKey(normalizedKey.hexToBytes())
            
            // Générer les adresses pour chaque blockchain
            val addresses = mutableMapOf<Int, String>()
            
            BlockchainConfig.supportedBlockchains.forEach { chainInfo ->
                try {
                    val address = getAddressFromPrivateKey(privateKey, chainInfo.coinType)
                    addresses[chainInfo.chainId] = address
                } catch (e: Exception) {
                    Timber.e(e, "Failed to derive address for ${chainInfo.name}")
                }
            }
            
            // Stocker la clé privée chiffrée
            securityManager.storePrivateKey(secretHash, normalizedKey)
            
            // Créer l'entrée en base de données
            val entry = AddressEntry(
                secretHash = secretHash,
                addresses = gson.toJson(addresses)
            )
            
            val insertedId = addressEntryDao.insertEntry(entry)
            entry.copy(id = insertedId)
            
            Timber.d("Successfully imported private key: $secretHash")
            Result.success(entry)
        } catch (e: Exception) {
            Timber.e(e, "Error importing private key")
            Result.failure(e)
        }
    }
    
    /**
     * Obtenir toutes les entrées
     */
    fun getAllEntries(): Flow<List<AddressEntry>> {
        return addressEntryDao.getAllEntries()
    }
    
    /**
     * Obtenir une entrée par son hash
     */
    suspend fun getEntryBySecretHash(secretHash: String): AddressEntry? {
        return addressEntryDao.getEntryBySecretHash(secretHash)
    }
    
    /**
     * Obtenir les adresses dérivées d'une entrée
     */
    fun getAddressesFromEntry(entry: AddressEntry): Map<Int, String> {
        return try {
            val type = object : com.google.gson.reflect.TypeToken<Map<Int, String>>() {}.type
            gson.fromJson(entry.addresses, type)
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    /**
     * Supprimer une entrée
     */
    suspend fun deleteEntry(entry: AddressEntry) {
        withContext(Dispatchers.IO) {
            // Supprimer les secrets chiffrés
            securityManager.deleteSecret(entry.secretHash)
            
            // Supprimer de la base de données
            addressEntryDao.deleteEntry(entry)
            
            Timber.d("Deleted entry: ${entry.secretHash.take(8)}...")
        }
    }
    
    /**
     * Convertir une chaîne hex en bytes
     */
    private fun String.hexToBytes(): ByteArray {
        val result = ByteArray(length / 2)
        for (i in indices step 2) {
            result[i / 2] = substring(i, i + 2).toInt(16).toByte()
        }
        return result
    }
    
    /**
     * Obtenir une adresse depuis une clé privée pour une blockchain donnée
     */
    private fun getAddressFromPrivateKey(
        privateKey: PrivateKey,
        coinType: CoinType
    ): String {
        // Pour Ethereum et les chaînes compatibles EVM
        return when (coinType) {
            CoinType.ETHEREUM,
            CoinType.SMARTCHAIN,
            CoinType.POLYGON,
            CoinType.AVALANCHEC,
            CoinType.OPTIMISM,
            CoinType.FANTOM,
            CoinType.ARBITRUM,
            CoinType.CRONOS,
            CoinType.HARMONY -> {
                val publicKey = privateKey.getPublicKeySecp256k1()
                publicKey.getAddress(wallet.core.java.AddressType.P2PKH)
            }
            else -> {
                // Pour les autres blockchains, utiliser la méthode générique
                val publicKey = privateKey.getPublicKeySecp256k1()
                publicKey.getAddress(wallet.core.java.AddressType.P2PKH)
            }
        }
    }
}
