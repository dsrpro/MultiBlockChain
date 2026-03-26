package com.DsrPro.multiblockchain.data.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

/**
 * Interface Retrofit pour l'API Covalent
 */
interface CovalentApiService {
    
    /**
     * Récupérer les soldes d'une adresse pour une chaîne donnée
     */
    @GET("v1/{chainId}/address/{address}/balances_v2/")
    suspend fun getBalances(
        @Path("chainId") chainId: Int,
        @Path("address") address: String
    ): CovalentBalanceResponse
    
    /**
     * Récupérer les détails d'une transaction
     */
    @GET("v1/{chainId}/transaction_v2/{txHash}/")
    suspend fun getTransactionDetails(
        @Path("chainId") chainId: Int,
        @Path("txHash") txHash: String
    ): CovalentBalanceResponse
}

/**
 * Classe de configuration pour créer l'instance Retrofit
 */
class CovalentApiClient {
    
    companion object {
        private const val BASE_URL = "https://api.covalenthq.com/"
        
        @Volatile
        private var INSTANCE: CovalentApiService? = null
        
        fun createService(apiKeyManager: ApiKeyManager): CovalentApiService {
            return INSTANCE ?: synchronized(this) {
                val instance = buildService(apiKeyManager)
                INSTANCE = instance
                instance
            }
        }
        
        private fun buildService(apiKeyManager: ApiKeyManager): CovalentApiService {
            // Logging interceptor
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
            
            // Interceptor pour ajouter la clé API dynamiquement
            val apiKeyInterceptor = object : okhttp3.Interceptor {
                override fun intercept(chain: Interceptor.Chain): okhttp3.Response {
                    val originalRequest = chain.request()
                    
                    // Obtenir une clé API disponible
                    val apiKey = apiKeyManager.getNextAvailableKey()
                        ?: throw IllegalStateException("No available API key")
                    
                    // Ajouter la clé à l'URL
                    val newUrl = originalRequest.url.newBuilder()
                        .addQueryParameter("key", apiKey)
                        .build()
                    
                    val newRequest = originalRequest.newBuilder()
                        .url(newUrl)
                        .method(originalRequest.method, originalRequest.body)
                        .build()
                    
                    return chain.proceed(newRequest)
                }
            }
            
            val client = OkHttpClient.Builder()
                .addInterceptor(loggingInterceptor)
                .addInterceptor(apiKeyInterceptor)
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build()
            
            val retrofit = Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
            
            return retrofit.create(CovalentApiService::class.java)
        }
    }
}
