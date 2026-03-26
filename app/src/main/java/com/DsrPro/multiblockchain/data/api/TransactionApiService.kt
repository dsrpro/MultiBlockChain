package com.DsrPro.multiblockchain.data.api

import retrofit2.http.*

/**
 * Interface pour l'envoi de transactions via RPC ou API
 */
interface TransactionApiService {
    
    /**
     * Envoyer une transaction signée (hex)
     */
    @POST("/")
    @Headers("Content-Type: application/json")
    suspend fun sendRawTransaction(
        @Body request: RpcRequest
    ): RpcResponse
    
    /**
     * Obtenir le nonce d'une adresse
     */
    @POST("/")
    @Headers("Content-Type: application/json")
    suspend fun getTransactionCount(
        @Body request: RpcRequest
    ): RpcResponse
    
    /**
     * Obtenir le gas price actuel
     */
    @POST("/")
    @Headers("Content-Type: application/json")
    suspend fun getGasPrice(
        @Body request: RpcRequest
    ): RpcResponse
    
    /**
     * Estimer le gaz pour une transaction
     */
    @POST("/")
    @Headers("Content-Type: application/json")
    suspend fun estimateGas(
        @Body request: RpcRequest
    ): RpcResponse
    
    /**
     * Obtenir le solde d'une adresse
     */
    @POST("/")
    @Headers("Content-Type: application/json")
    suspend fun getBalance(
        @Body request: RpcRequest
    ): RpcResponse
}

// Requête RPC standard
data class RpcRequest(
    val jsonrpc: String = "2.0",
    val method: String,
    val params: List<Any>,
    val id: Int = System.currentTimeMillis().toInt()
)
