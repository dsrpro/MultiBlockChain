package com.DsrPro.multiblockchain.di

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.work.Configuration
import androidx.work.WorkManager
import com.DsrPro.multiblockchain.data.api.ApiKeyManager
import com.DsrPro.multiblockchain.data.api.CovalentApiClient
import com.DsrPro.multiblockchain.data.local.AddressEntryDao
import com.DsrPro.multiblockchain.data.local.AppDatabase
import com.DsrPro.multiblockchain.data.local.BalanceEntryDao
import com.DsrPro.multiblockchain.data.local.TransactionDao
import com.DsrPro.multiblockchain.data.repository.BalanceRepository
import com.DsrPro.multiblockchain.data.repository.SecretRepository
import com.DsrPro.multiblockchain.data.repository.TransactionRepository
import com.DsrPro.multiblockchain.utils.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getDatabase(context)
    }
    
    @Provides
    @Singleton
    fun provideAddressEntryDao(database: AppDatabase): AddressEntryDao {
        return database.addressEntryDao()
    }
    
    @Provides
    @Singleton
    fun provideBalanceEntryDao(database: AppDatabase): BalanceEntryDao {
        return database.balanceEntryDao()
    }
    
    @Provides
    @Singleton
    fun provideTransactionDao(database: AppDatabase): TransactionDao {
        return database.transactionDao()
    }
    
    @Provides
    @Singleton
    fun provideSecurityManager(@ApplicationContext context: Context): SecurityManager {
        return SecurityManager(context)
    }
    
    @Provides
    @Singleton
    fun provideApiKeyManager(@ApplicationContext context: Context): ApiKeyManager {
        val prefs = EncryptedSharedPreferences.create(
            context,
            "api_key_prefs",
            MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
        return ApiKeyManager(prefs)
    }
    
    @Provides
    @Singleton
    fun provideCovalentApiService(apiKeyManager: ApiKeyManager) {
        CovalentApiClient.createService(apiKeyManager)
    }
    
    @Provides
    @Singleton
    fun provideSecretRepository(
        addressEntryDao: AddressEntryDao,
        securityManager: SecurityManager
    ): SecretRepository {
        return SecretRepository(addressEntryDao, securityManager)
    }
    
    @Provides
    @Singleton
    fun provideBalanceRepository(
        balanceDao: BalanceEntryDao,
        addressEntryDao: AddressEntryDao,
        covalentApi: com.DsrPro.multiblockchain.data.api.CovalentApiService,
        apiKeyManager: ApiKeyManager,
        @ApplicationContext context: Context
    ): BalanceRepository {
        return BalanceRepository(
            balanceDao,
            addressEntryDao,
            covalentApi,
            apiKeyManager,
            context
        )
    }
    
    @Provides
    @Singleton
    fun provideTransactionRepository(
        transactionDao: TransactionDao,
        securityManager: SecurityManager,
        @ApplicationContext context: Context
    ): TransactionRepository {
        return TransactionRepository(
            transactionDao,
            securityManager,
            context
        )
    }
    
    @Provides
    @Singleton
    fun provideWorkManager(@ApplicationContext context: Context): WorkManager {
        return WorkManager.getInstance(context)
    }
    
    @Provides
    @Singleton
    fun provideBalanceCacheManager(@ApplicationContext context: Context) = BalanceCacheManager(context)
    
    @Provides
    @Singleton
    fun provideRateLimiter() = RateLimiter(maxConcurrent = 4, delayBetweenRequests = 250L)
}
