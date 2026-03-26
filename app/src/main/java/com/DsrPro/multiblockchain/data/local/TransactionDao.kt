package com.DsrPro.multiblockchain.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE secretHash = :secretHash ORDER BY timestamp DESC")
    fun getTransactionsBySecretHash(secretHash: String): Flow<List<TransactionEntry>>
    
    @Query("SELECT * FROM transactions WHERE transactionHash = :txHash")
    suspend fun getTransactionByHash(txHash: String): TransactionEntry?
    
    @Query("SELECT * FROM transactions WHERE status = 'PENDING' OR status = 'SENDING'")
    fun getPendingTransactions(): Flow<List<TransactionEntry>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntry): Long
    
    @Update
    suspend fun updateTransaction(transaction: TransactionEntry)
    
    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntry)
    
    @Query("DELETE FROM transactions WHERE secretHash = :secretHash")
    suspend fun deleteBySecretHash(secretHash: String)
}
