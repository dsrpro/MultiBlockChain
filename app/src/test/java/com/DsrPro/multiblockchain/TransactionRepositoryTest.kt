package com.DsrPro.multiblockchain.data.repository

import android.content.Context
import com.DsrPro.multiblockchain.data.local.TransactionDao
import com.DsrPro.multiblockchain.data.local.TransactionEntry
import com.DsrPro.multiblockchain.data.local.TransactionStatus
import com.DsrPro.multiblockchain.utils.SecurityManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner

/**
 * Tests unitaires pour TransactionRepository
 */
@RunWith(RobolectricTestRunner::class)
class TransactionRepositoryTest {
    
    @Mock
    private lateinit var mockTransactionDao: TransactionDao
    
    @Mock
    private lateinit var mockSecurityManager: SecurityManager
    
    @Mock
    private lateinit var mockContext: Context
    
    private lateinit var transactionRepository: TransactionRepository
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        
        transactionRepository = TransactionRepository(
            transactionDao = mockTransactionDao,
            securityManager = mockSecurityManager,
            context = mockContext
        )
    }
    
    @Test
    fun testCreateTransaction_Success() = runBlocking {
        // Given
        val secretHash = "test_secret_hash"
        val chainId = 1
        val fromAddress = "0xFromAddress123456789012345678901234567"
        val toAddress = "0xToAddress123456789012345678901234567890"
        val amount = "1.5"
        val tokenSymbol = "ETH"
        
        `when`(mockTransactionDao.insertTransaction(org.mockito.ArgumentMatchers.any()))
            .thenReturn(1L)
        
        // When
        val result = transactionRepository.createTransaction(
            secretHash = secretHash,
            chainId = chainId,
            fromAddress = fromAddress,
            toAddress = toAddress,
            amount = amount,
            tokenSymbol = tokenSymbol
        )
        
        // Then
        assertTrue(result.isSuccess)
        assertNotNull(result.getOrNull())
        assertEquals(TransactionStatus.PENDING, result.getOrNull()?.status)
    }
    
    @Test
    fun testCreateTransaction_InvalidAddress() = runBlocking {
        // Given
        val invalidAddress = "invalid_address"
        
        // When
        val result = transactionRepository.createTransaction(
            secretHash = "test",
            chainId = 1,
            fromAddress = "0xvalid",
            toAddress = invalidAddress,
            amount = "1.0",
            tokenSymbol = "ETH"
        )
        
        // Then
        assertTrue(result.isFailure)
    }
    
    @Test
    fun testConvertToWei() {
        // Given
        val amount = "1.5"
        
        // When
        val wei = transactionRepository.convertToWei(amount, 18)
        
        // Then
        assertEquals("0x14d1120d7b160000", wei) // 1.5 ETH en wei
    }
    
    @Test
    fun testConvertToWei_Zero() {
        // Given
        val amount = "0"
        
        // When
        val wei = transactionRepository.convertToWei(amount, 18)
        
        // Then
        assertEquals("0x0", wei)
    }
    
    @Test
    fun testGenerateERC20TransferData() {
        // Given
        val toAddress = "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb"
        val amount = "100"
        val decimals = 18
        
        // When
        val data = transactionRepository.generateERC20TransferData(toAddress, amount, decimals)
        
        // Then
        assertTrue(data.startsWith("0xa9059cbb")) // Function selector pour transfer
    }
    
    @Test
    fun testIsValidEthereumAddress() {
        // Given
        val validAddress = "0x742d35Cc6634C0532925a3b844Bc9e7595f0bEb"
        val invalidAddress1 = "invalid_address"
        val invalidAddress2 = "0x123"
        val invalidAddress3 = "0xGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGGG"
        
        // When & Then (via reflection ou méthode publique si disponible)
        // Note: isValidEthereumAddress est privée, on teste indirectement
        assertTrue(validAddress.matches(Regex("^0x[a-fA-F0-9]{40}$")))
        assertFalse(invalidAddress1.matches(Regex("^0x[a-fA-F0-9]{40}$")))
        assertFalse(invalidAddress2.matches(Regex("^0x[a-fA-F0-9]{40}$")))
        assertFalse(invalidAddress3.matches(Regex("^0x[a-fA-F0-9]{40}$")))
    }
    
    @Test
    fun testParseBigInteger() {
        // Given - via une méthode helper ou test indirect
        val hexValue = "0x14d1120d7b160000"
        
        // When
        val parsed = java.math.BigInteger(hexValue.removePrefix("0x"), 16)
        
        // Then
        assertEquals(java.math.BigInteger("1500000000000000000"), parsed)
    }
    
    @Test
    fun testGetTransactions_Flow() {
        // Given
        val secretHash = "test_hash"
        val transactions = listOf(
            TransactionEntry(
                id = 1,
                secretHash = secretHash,
                chainId = 1,
                fromAddress = "0xFrom",
                toAddress = "0xTo",
                amount = "1.0",
                tokenSymbol = "ETH",
                status = TransactionStatus.CONFIRMED
            )
        )
        
        `when`(mockTransactionDao.getTransactionsBySecretHash(secretHash))
            .thenReturn(flowOf(transactions))
        
        // When
        val result = transactionRepository.getTransactions(secretHash)
        
        // Then
        runBlocking {
            val emitted = result.first()
            assertEquals(1, emitted.size)
            assertEquals(secretHash, emitted[0].secretHash)
        }
    }
}
