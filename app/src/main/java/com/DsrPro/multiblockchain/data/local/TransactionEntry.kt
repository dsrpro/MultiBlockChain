package com.DsrPro.multiblockchain.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Modèle pour représenter une transaction
 */
@Entity(tableName = "transactions")
data class TransactionEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val secretHash: String, // Référence à l'adresse source
    val chainId: Int,
    val fromAddress: String,
    val toAddress: String,
    val amount: String, // Montant en unités décimales
    val tokenAddress: String?, // Null pour les pièces natives
    val tokenSymbol: String,
    val transactionHash: String?, // Hash après envoi
    val status: TransactionStatus = TransactionStatus.PENDING,
    val gasPrice: String? = null,
    val gasLimit: String? = null,
    val nonce: Int? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val errorMessage: String? = null
)

enum class TransactionStatus {
    PENDING,      // En attente de signature
    SIGNING,      // En cours de signature
    SENDING,      // Envoi au réseau
    CONFIRMED,    // Confirmée par le réseau
    FAILED        // Échec
}
