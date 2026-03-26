package com.DsrPro.multiblockchain.utils

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import timber.log.Timber
import java.security.MessageDigest
import javax.crypto.Cipher

/**
 * Gestionnaire de sécurité pour le chiffrement des secrets
 */
class SecurityManager(private val context: Context) {
    
    companion object {
        private const val MASTER_KEY_ALIAS = "multiblockchain_master_key"
        private const val PREF_NAME = "encrypted_secrets"
        
        // Constantes pour les Shared Preferences chiffrées
        private const val ENCRYPTED_PREF_KEY = "encrypted_private_keys"
        private const val ENCRYPTED_MNEMONIC_KEY = "encrypted_mnemonics"
    }
    
    // Création de la clé maîtresse pour EncryptedSharedPreferences
    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context, MASTER_KEY_ALIAS)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }
    
    // EncryptedSharedPreferences pour stocker les secrets chiffrés
    private val encryptedPrefs by lazy {
        EncryptedSharedPreferences.create(
            context,
            PREF_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    
    /**
     * Stocker une clé privée chiffrée
     * @param secretHash Hash du secret (pour l'identification)
     * @param privateKey Clé privée à stocker
     */
    fun storePrivateKey(secretHash: String, privateKey: String) {
        encryptedPrefs.edit()
            .putString("${ENCRYPTED_PREF_KEY}_$secretHash", privateKey)
            .apply()
        Timber.d("Private key stored for hash: ${secretHash.take(8)}...")
    }
    
    /**
     * Récupérer une clé privée déchiffrée
     * @param secretHash Hash du secret
     * @return La clé privée ou null si non trouvée
     */
    fun getPrivateKey(secretHash: String): String? {
        return encryptedPrefs.getString("${ENCRYPTED_PREF_KEY}_$secretHash", null)
    }
    
    /**
     * Stocker un mnemonic chiffré
     * @param secretHash Hash du mnemonic
     * @param mnemonic Phrase de récupération
     */
    fun storeMnemonic(secretHash: String, mnemonic: String) {
        encryptedPrefs.edit()
            .putString("${ENCRYPTED_MNEMONIC_KEY}_$secretHash", mnemonic)
            .apply()
        Timber.d("Mnemonic stored for hash: ${secretHash.take(8)}...")
    }
    
    /**
     * Récupérer un mnemonic déchiffré
     * @param secretHash Hash du secret
     * @return Le mnemonic ou null si non trouvé
     */
    fun getMnemonic(secretHash: String): String? {
        return encryptedPrefs.getString("${ENCRYPTED_MNEMONIC_KEY}_$secretHash", null)
    }
    
    /**
     * Supprimer un secret
     */
    fun deleteSecret(secretHash: String) {
        encryptedPrefs.edit()
            .remove("${ENCRYPTED_PREF_KEY}_$secretHash")
            .remove("${ENCRYPTED_MNEMONIC_KEY}_$secretHash")
            .apply()
        Timber.d("Secret deleted for hash: ${secretHash.take(8)}...")
    }
    
    /**
     * Vider tous les secrets
     */
    fun clearAllSecrets() {
        encryptedPrefs.edit().clear().apply()
        Timber.w("All secrets cleared")
    }
}

/**
 * Calculer le hash SHA-256 d'une chaîne
 */
fun hashSecret(secret: String): String {
    return try {
        val bytes = MessageDigest.getInstance("SHA-256").digest(secret.toByteArray())
        bytes.joinToString("") { "%02x".format(it) }
    } catch (e: Exception) {
        Timber.e(e, "Error hashing secret")
        ""
    }
}
