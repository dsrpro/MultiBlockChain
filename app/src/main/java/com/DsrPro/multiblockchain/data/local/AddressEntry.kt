package com.DsrPro.multiblockchain.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "address_entries")
data class AddressEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val secretHash: String, // Hash SHA-256 du secret (mnemonic/private key)
    val addresses: String, // JSON map: chainId -> address
    val createdAt: Long = System.currentTimeMillis()
)
