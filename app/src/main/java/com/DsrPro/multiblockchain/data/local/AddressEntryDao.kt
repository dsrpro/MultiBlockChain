package com.DsrPro.multiblockchain.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AddressEntryDao {
    @Query("SELECT * FROM address_entries ORDER BY createdAt DESC")
    fun getAllEntries(): Flow<List<AddressEntry>>
    
    @Query("SELECT * FROM address_entries WHERE secretHash = :secretHash")
    suspend fun getEntryBySecretHash(secretHash: String): AddressEntry?
    
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntry(entry: AddressEntry): Long
    
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEntries(entries: List<AddressEntry>): List<Long>
    
    @Update
    suspend fun updateEntry(entry: AddressEntry)
    
    @Delete
    suspend fun deleteEntry(entry: AddressEntry)
    
    @Query("DELETE FROM address_entries")
    suspend fun deleteAll()
}
