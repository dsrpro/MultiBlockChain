package com.DsrPro.multiblockchain.utils

import timber.log.Timber
import wallet.core.java.*
import java.math.BigInteger

/**
 * Utilitaire pour construire et signer des transactions avec Wallet Core
 */
object TransactionSigner {
    
    /**
     * Signer une transaction Ethereum
     */
    fun signEthereumTransaction(
        privateKeyHex: String,
        chainId: Int,
        nonce: Long,
        gasPrice: Long,
        gasLimit: Long,
        toAddress: String,
        amount: BigInteger,
        data: String = ""
    ): Result<String> {
        return try {
            // Créer la clé privée
            val privateKeyData = privateKeyHex.hexStringToByteArray()
            val privateKey = PrivateKey(privateKeyData)
            
            // Créer l'adresse de destination
            val to = AnyAddress(toAddress, CoinType.ETHEREUM)
            
            // Construire la transaction
            val transaction = Ethereum.Transaction.Builder().apply {
                this.chainId = BigInteger.valueOf(chainId).toByteArray()
                this.nonce = BigInteger.valueOf(nonce).toByteArray()
                this.gasPrice = BigInteger.valueOf(gasPrice).toByteArray()
                this.gasLimit = BigInteger.valueOf(gasLimit).toByteArray()
                this.to = to.description()
                this.amount = amount.toByteArray()
                
                if (data.isNotEmpty()) {
                    this.payload = data.removePrefix("0x").hexStringToByteArray()
                }
            }.build()
            
            // Encoder la transaction pour la signature
            val preImageHash = TransactionEncoder.preImageHash(transaction, chainId)
            
            // Signer avec la clé privée
            val signature = privateKey.sign(preImageHash, Curve.SECP256K1)
            
            // Encoder la transaction signée
            val signedTx = TransactionEncoder.encodeSigned(transaction, signature, chainId)
            
            val txHex = "0x" + signedTx.toHexString()
            Timber.d("Transaction signed: ${txHex.take(40)}...")
            
            Result.success(txHex)
        } catch (e: Exception) {
            Timber.e(e, "Error signing Ethereum transaction")
            Result.failure(e)
        }
    }
    
    /**
     * Signer un transfert de token ERC20
     */
    fun signERC20Transfer(
        privateKeyHex: String,
        chainId: Int,
        nonce: Long,
        gasPrice: Long,
        gasLimit: Long,
        tokenContractAddress: String,
        toAddress: String,
        amount: BigInteger,
        decimals: Int = 18
    ): Result<String> {
        return try {
            // Générer les données d'appel au contrat
            val transferData = generateTransferFunctionData(toAddress, amount)
            
            // Signer la transaction (appel de contrat)
            signEthereumTransaction(
                privateKeyHex = privateKeyHex,
                chainId = chainId,
                nonce = nonce,
                gasPrice = gasPrice,
                gasLimit = gasLimit,
                toAddress = tokenContractAddress,
                amount = BigInteger.ZERO, // Pas d'ETH envoyé pour un transfert ERC20
                data = transferData
            )
        } catch (e: Exception) {
            Timber.e(e, "Error signing ERC20 transfer")
            Result.failure(e)
        }
    }
    
    /**
     * Générer les données pour la fonction transfer(address,uint256)
     */
    private fun generateTransferFunctionData(toAddress: String, amount: BigInteger): String {
        // Signature de la fonction: transfer(address,uint256)
        val functionSelector = "a9059cbb"
        
        // Padding de l'adresse (32 bytes)
        val cleanAddress = toAddress.removePrefix("0x").padStart(64, '0')
        
        // Padding du montant (32 bytes)
        val amountHex = amount.toString(16).padStart(64, '0')
        
        return "0x$functionSelector$cleanAddress$amountHex"
    }
    
    /**
     * Convertir une chaîne hex en bytes
     */
    private fun String.hexStringToByteArray(): ByteArray {
        val cleaned = removePrefix("0x").removePrefix("0X")
        val result = ByteArray(cleaned.length / 2)
        for (i in indices step 2) {
            result[i / 2] = cleaned.substring(i, i + 2).toInt(16).toByte()
        }
        return result
    }
    
    /**
     * Convertir des bytes en hex
     */
    private fun ByteArray.toHexString(): String {
        return joinToString("") { "%02x".format(it) }
    }
}
