package com.DsrPro.multiblockchain.domain

/**
 * Configuration des blockchains supportées par Covalent
 */
object BlockchainConfig {
    
    data class BlockchainInfo(
        val chainId: Int,
        val name: String,
        val shortName: String,
        val symbol: String,
        val coinType: wallet.core.java.CoinType
    )
    
    // Liste des blockchains supportées
    val supportedBlockchains = listOf(
        BlockchainInfo(
            chainId = 1,
            name = "Ethereum",
            shortName = "ETH",
            symbol = "ETH",
            coinType = wallet.core.java.CoinType.ETHEREUM
        ),
        BlockchainInfo(
            chainId = 56,
            name = "BNB Smart Chain",
            shortName = "BSC",
            symbol = "BNB",
            coinType = wallet.core.java.CoinType.SMARTCHAIN
        ),
        BlockchainInfo(
            chainId = 137,
            name = "Polygon",
            shortName = "MATIC",
            symbol = "MATIC",
            coinType = wallet.core.java.CoinType.POLYGON
        ),
        BlockchainInfo(
            chainId = 43114,
            name = "Avalanche C-Chain",
            shortName = "AVAX",
            symbol = "AVAX",
            coinType = wallet.core.java.CoinType.AVALANCHEC
        ),
        BlockchainInfo(
            chainId = 10,
            name = "Optimism",
            shortName = "OP",
            symbol = "ETH",
            coinType = wallet.core.java.CoinType.OPTIMISM
        ),
        BlockchainInfo(
            chainId = 250,
            name = "Fantom Opera",
            shortName = "FTM",
            symbol = "FTM",
            coinType = wallet.core.java.CoinType.FANTOM
        ),
        BlockchainInfo(
            chainId = 42161,
            name = "Arbitrum One",
            shortName = "ARB",
            symbol = "ETH",
            coinType = wallet.core.java.CoinType.ARBITRUM
        ),
        BlockchainInfo(
            chainId = 25,
            name = "Cronos",
            shortName = "CRO",
            symbol = "CRO",
            coinType = wallet.core.java.CoinType.CRONOS
        ),
        BlockchainInfo(
            chainId = 1666600000,
            name = "Harmony One Shard 0",
            shortName = "ONE",
            symbol = "ONE",
            coinType = wallet.core.java.CoinType.HARMONY
        )
    )
    
    /**
     * Obtenir les infos d'une blockchain par son chainId
     */
    fun getBlockchainByChainId(chainId: Int): BlockchainInfo? {
        return supportedBlockchains.find { it.chainId == chainId }
    }
    
    /**
     * Obtenir la liste des chainIds supportés
     */
    fun getSupportedChainIds(): List<Int> {
        return supportedBlockchains.map { it.chainId }
    }
}
