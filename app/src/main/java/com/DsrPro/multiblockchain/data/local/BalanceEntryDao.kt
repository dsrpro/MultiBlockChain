package com.DsrPro.multiblockchain.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BalanceEntryDao {
    @Query("SELECT * FROM balances WHERE secretHash = :secretHash ORDER BY quote DESC")
    fun getBalancesBySecretHash(secretHash: String): Flow<List<BalanceEntry>>
    
    @Query("SELECT * FROM balances WHERE secretHash = :secretHash AND chainId = :chainId")
    suspend fun getBalancesByChain(secretHash: String, chainId: Int): List<BalanceEntry>
    
    @Query("SELECT DISTINCT secretHash FROM balances WHERE quote > 0")
    fun getSecretHashesWithBalance(): Flow<List<String>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBalance(balance: BalanceEntry)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBalances(balances: List<BalanceEntry>)
    
    @Query("DELETE FROM balances WHERE secretHash = :secretHash")
    suspend fun deleteBySecretHash(secretHash: String)
    
    @Query("DELETE FROM balances")
    suspend fun deleteAll()
}
