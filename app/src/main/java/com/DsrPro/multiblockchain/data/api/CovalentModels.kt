package com.DsrPro.multiblockchain.data.api

import com.google.gson.annotations.SerializedName

/**
 * Réponse de l'API Covalent pour les soldes
 */
data class CovalentBalanceResponse(
    @SerializedName("data")
    val data: CovalentData?,
    @SerializedName("error")
    val error: Boolean = false,
    @SerializedName("error_message")
    val errorMessage: String? = null
)

data class CovalentData(
    @SerializedName("address")
    val address: String,
    @SerializedName("updated_at")
    val updatedAt: String,
    @SerializedName("next_update_at")
    val nextUpdateAt: String,
    @SerializedName("items")
    val items: List<CovalentItem>
)

data class CovalentItem(
    @SerializedName("contract_decimals")
    val contractDecimals: Int,
    @SerializedName("contract_name")
    val contractName: String?,
    @SerializedName("contract_ticker_symbol")
    val contractTickerSymbol: String?,
    @SerializedName("contract_address")
    val contractAddress: String?,
    @SerializedName("supports_erc")
    val supportsErc: List<String>?,
    @SerializedName("logo_url")
    val logoUrl: String?,
    @SerializedName("last_transferred_at")
    val lastTransferredAt: String?,
    @SerializedName("native_token")
    val nativeToken: Boolean = false,
    @SerializedName("type")
    val type: String, // "native", "erc20", "bep20", "nft"
    @SerializedName("balance")
    val balance: String, // Balance brute (à diviser par 10^decimals)
    @SerializedName("balance_24h")
    val balance24h: String?,
    @SerializedName("quote_rate")
    val quoteRate: Double?, // Taux en USD
    @SerializedName("quote_rate_24h")
    val quoteRate24h: Double?,
    @SerializedName("quote")
    val quote: Double?, // Valeur totale en USD
    @SerializedName("pretty_quote")
    val prettyQuote: String?,
    @SerializedName("protocol_id")
    val protocolId: Int?
)
