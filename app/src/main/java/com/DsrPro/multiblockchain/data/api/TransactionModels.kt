package com.DsrPro.multiblockchain.data.api

import com.google.gson.annotations.SerializedName

/**
 * Modèles pour la construction et l'envoi de transactions
 */

data class TransactionRequest(
    val from: String,
    val to: String,
    val value: String, // Montant en wei ou unité native
    val data: String = "0x", // Données pour les tokens ERC20
    val gasPrice: String? = null,
    val gasLimit: String? = null,
    val nonce: Int? = null
)

data class TransactionResponse(
    @SerializedName("txid")
    val txid: String?,
    @SerializedName("hash")
    val hash: String?,
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("message")
    val message: String?
)

// Réponse RPC standard (Etherscan, Infura, etc.)
data class RpcResponse(
    val jsonrpc: String,
    val id: Int,
    val result: String?,
    val error: RpcError?
)

data class RpcError(
    val code: Int,
    val message: String
)

// Estimation de gaz
data class GasEstimate(
    val gasPrice: String,
    val gasLimit: String,
    val estimatedFee: String // En USD
)
