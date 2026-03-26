package com.DsrPro.multiblockchain.utils

import timber.log.Timber
import wallet.core.java.HDWallet
import wallet.core.java.PrivateKey

/**
 * Utilitaires pour valider les secrets (mnémoniques et clés privées)
 */
object SecretValidator {
    
    /**
     * Résultat de validation
     */
    sealed class ValidationResult {
        object Valid : ValidationResult()
        data class Invalid(val reason: String) : ValidationResult()
    }
    
    /**
     * Détecter le type d'un secret
     */
    enum class SecretType {
        MNEMONIC,      // Phrase de récupération (12-24 mots)
        PRIVATE_KEY,   // Clé privée hexadécimale
        UNKNOWN
    }
    
    /**
     * Détecter le format d'une ligne
     */
    fun detectSecretType(line: String): SecretType {
        val trimmed = line.trim()
        
        // Vérifier si c'est un mnemonic (12 ou 24 mots)
        if (isMnemonicFormat(trimmed)) {
            return SecretType.MNEMONIC
        }
        
        // Vérifier si c'est une clé privée hexadécimale
        if (isPrivateKeyFormat(trimmed)) {
            return SecretType.PRIVATE_KEY
        }
        
        return SecretType.UNKNOWN
    }
    
    /**
     * Valider un mnemonic
     */
    fun validateMnemonic(mnemonic: String): ValidationResult {
        return try {
            val trimmed = mnemonic.trim().lowercase()
            
            // Vérifier le nombre de mots
            val words = trimmed.split("\\s+".toRegex()).filter { it.isNotEmpty() }
            if (words.size !in listOf(12, 15, 18, 21, 24)) {
                return ValidationResult.Invalid(
                    "Invalid mnemonic length: ${words.size} words (expected 12, 15, 18, 21, or 24)"
                )
            }
            
            // Valider avec Wallet Core
            if (!HDWallet.isValid(trimmed)) {
                return ValidationResult.Invalid("Invalid mnemonic checksum")
            }
            
            ValidationResult.Valid
        } catch (e: Exception) {
            Timber.e(e, "Error validating mnemonic")
            ValidationResult.Invalid("Invalid mnemonic format: ${e.message}")
        }
    }
    
    /**
     * Valider une clé privée
     */
    fun validatePrivateKey(privateKeyHex: String): ValidationResult {
        return try {
            val trimmed = privateKeyHex.trim()
                .removePrefix("0x")
                .removePrefix("0X")
                .lowercase()
            
            // Vérifier la longueur (64 caractères hex = 32 bytes)
            if (trimmed.length != 64) {
                return ValidationResult.Invalid(
                    "Invalid private key length: ${trimmed.length} (expected 64 hex characters)"
                )
            }
            
            // Vérifier que c'est bien hexadécimal
            if (!trimmed.matches(Regex("[0-9a-fA-F]+"))) {
                return ValidationResult.Invalid("Private key must be hexadecimal")
            }
            
            // Valider avec Wallet Core
            if (!PrivateKey.isValid(trimmed)) {
                return ValidationResult.Invalid("Invalid private key")
            }
            
            ValidationResult.Valid
        } catch (e: Exception) {
            Timber.e(e, "Error validating private key")
            ValidationResult.Invalid("Invalid private key: ${e.message}")
        }
    }
    
    /**
     * Vérifier si une chaîne est au format mnemonic
     */
    private fun isMnemonicFormat(text: String): Boolean {
        val words = text.split("\\s+".toRegex()).filter { it.isNotEmpty() }
        
        // Un mnemonic a typiquement 12-24 mots
        if (words.size !in 12..24) return false
        
        // Tous les mots doivent être alphanumériques (pas de caractères spéciaux)
        return words.all { word -> 
            word.matches(Regex("^[a-zA-Z0-9]+$")) && word.length in 2..20
        }
    }
    
    /**
     * Vérifier si une chaîne est au format de clé privée
     */
    private fun isPrivateKeyFormat(text: String): Boolean {
        val cleaned = text.removePrefix("0x").removePrefix("0X")
        
        // Une clé privée fait 64 caractères hex (ou 66 avec 0x)
        if (cleaned.length != 64) return false
        
        // Doit être hexadécimal
        return cleaned.matches(Regex("^[0-9a-fA-F]+$"))
    }
    
    /**
     * Normaliser un mnemonic
     */
    fun normalizeMnemonic(mnemonic: String): String {
        return mnemonic.trim()
            .lowercase()
            .split("\\s+".toRegex())
            .joinToString(" ") { it.trim() }
    }
    
    /**
     * Normaliser une clé privée
     */
    fun normalizePrivateKey(privateKeyHex: String): String {
        return privateKeyHex.trim()
            .removePrefix("0x")
            .removePrefix("0X")
            .lowercase()
    }
}
