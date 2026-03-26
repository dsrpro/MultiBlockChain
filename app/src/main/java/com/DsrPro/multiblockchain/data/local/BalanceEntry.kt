package com.DsrPro.multiblockchain.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "balances")
data class BalanceEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val secretHash: String,
    val chainId: Int,
    val address: String,
    val contractAddress: String?, // null pour les pièces natives
    val symbol: String,
    val name: String,
    val balance: String, // En unités décimales (ex: "1.5")
    val decimals: Int,
    val quote: Double?, // Valeur en USD
    val type: String, // "native", "erc20", "bep20"
    val timestamp: Long = System.currentTimeMillis()
)
