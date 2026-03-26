package com.DsrPro.multiblockchain.data.api

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.`when`
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner

/**
 * Tests unitaires pour ApiKeyManager
 */
@RunWith(RobolectricTestRunner::class)
class ApiKeyManagerTest {
    
    @Mock
    private lateinit var mockContext: Context
    
    @Mock
    private lateinit var mockSharedPreferences: SharedPreferences
    
    @Mock
    private lateinit var mockEditor: SharedPreferences.Editor
    
    private lateinit var apiKeyManager: ApiKeyManager
    
    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        
        // Configuration des mocks pour SharedPreferences
        `when`(mockContext.getSharedPreferences("api_key_prefs", Context.MODE_PRIVATE))
            .thenReturn(mockSharedPreferences)
        
        `when`(mockSharedPreferences.edit()).thenReturn(mockEditor)
        `when`(mockEditor.putString(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString()))
            .thenReturn(mockEditor)
        `when`(mockEditor.putInt(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyInt()))
            .thenReturn(mockEditor)
        `when`(mockEditor.apply()).thenAnswer { }
        
        apiKeyManager = ApiKeyManager(mockSharedPreferences)
    }
    
    @Test
    fun testAddApiKey() {
        // Given
        val testKey = "test_api_key_12345"
        
        // When
        apiKeyManager.addApiKey(testKey)
        
        // Then
        assertEquals(1, apiKeyManager.apiKeys.size)
        assertTrue(apiKeyManager.apiKeys.contains(testKey))
    }
    
    @Test
    fun testGetNextAvailableKey_WithSingleKey() {
        // Given
        val testKey = "test_api_key_12345"
        apiKeyManager.addApiKey(testKey)
        
        // When
        val result = apiKeyManager.getNextAvailableKey()
        
        // Then
        assertEquals(testKey, result)
    }
    
    @Test
    fun testGetNextAvailableKey_WithMultipleKeys() {
        // Given
        val key1 = "key_1"
        val key2 = "key_2"
        val key3 = "key_3"
        
        apiKeyManager.addApiKey(key1)
        apiKeyManager.addApiKey(key2)
        apiKeyManager.addApiKey(key3)
        
        // When - First call
        val result1 = apiKeyManager.getNextAvailableKey()
        
        // Then
        assertEquals(key1, result1)
        
        // When - Second call (should rotate)
        val result2 = apiKeyManager.getNextAvailableKey()
        
        // Then
        assertEquals(key2, result2)
    }
    
    @Test
    fun testMarkKeyAsRateLimited() {
        // Given
        val testKey = "test_key"
        apiKeyManager.addApiKey(testKey)
        
        // When
        apiKeyManager.markKeyAsRateLimited(testKey, 1000L) // 1 second cooldown
        
        // Then - Key should not be available
        val availableKey = apiKeyManager.getNextAvailableKey()
        assertNotEquals(testKey, availableKey)
    }
    
    @Test
    fun testHasAvailableKeys_WhenAllKeysLimited() {
        // Given
        val key1 = "key_1"
        val key2 = "key_2"
        
        apiKeyManager.addApiKey(key1)
        apiKeyManager.addApiKey(key2)
        
        // When - Mark all keys as rate limited
        apiKeyManager.markKeyAsRateLimited(key1, Long.MAX_VALUE)
        apiKeyManager.markKeyAsRateLimited(key2, Long.MAX_VALUE)
        
        // Then
        assertFalse(apiKeyManager.hasAvailableKeys())
    }
    
    @Test
    fun testResetRateLimits() {
        // Given
        val testKey = "test_key"
        apiKeyManager.addApiKey(testKey)
        apiKeyManager.markKeyAsRateLimited(testKey, Long.MAX_VALUE)
        
        // When
        apiKeyManager.resetRateLimits()
        
        // Then
        assertTrue(apiKeyManager.hasAvailableKeys())
    }
    
    @Test
    fun testRemoveApiKey() {
        // Given
        val testKey = "test_key"
        apiKeyManager.addApiKey(testKey)
        
        // When
        apiKeyManager.removeApiKey(testKey)
        
        // Then
        assertFalse(apiKeyManager.apiKeys.contains(testKey))
        assertEquals(0, apiKeyManager.apiKeys.size)
    }
}
