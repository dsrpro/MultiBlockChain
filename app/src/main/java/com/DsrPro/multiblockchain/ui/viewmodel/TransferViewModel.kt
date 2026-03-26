package com.DsrPro.multiblockchain.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.DsrPro.multiblockchain.data.local.TransactionEntry
import com.DsrPro.multiblockchain.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import timber.log.Timber
import java.math.BigDecimal
import javax.inject.Inject

/**
 * ViewModel pour l'écran de transfert
 */
@HiltViewModel
class TransferViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository
) : ViewModel() {
    
    data class UiState(
        val destinationAddress: String = "",
        val amount: String = "",
        val addressError: String? = null,
        val amountError: String? = null,
        val gasEstimate: String? = null,
        val isSending: Boolean = false,
        val isValid: Boolean = false,
        val transactionHash: String? = null,
        val errorMessage: String? = null
    )
    
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    
    init {
        // Valider les champs à chaque changement
        viewModelScope.launch {
            _uiState.collect { state ->
                val isValid = validateForm()
                _uiState.value = state.copy(isValid = isValid)
            }
        }
    }
    
    /**
     * Mettre à jour l'adresse de destination
     */
    fun updateDestinationAddress(address: String) {
        val trimmed = address.trim()
        _uiState.update { 
            it.copy(
                destinationAddress = trimmed,
                addressError = if (trimmed.isNotEmpty() && !isValidAddress(trimmed)) {
                    "Adresse invalide"
                } else null
            ) 
        }
    }
    
    /**
     * Mettre à jour le montant
     */
    fun updateAmount(amount: String) {
        _uiState.update { 
            it.copy(
                amount = amount,
                amountError = if (amount.isNotEmpty()) {
                    validateAmount(amount)
                } else null
            ) 
        }
    }
    
    /**
     * Définir le montant maximum
     */
    fun setMaxAmount(maxBalance: String) {
        _uiState.update { 
            it.copy(
                amount = maxBalance,
                amountError = null
            ) 
        }
    }
    
    /**
     * Envoyer la transaction
     */
    fun sendTransaction(
        chainId: Int,
        fromAddress: String,
        tokenAddress: String?
    ) {
        viewModelScope.launch {
            val currentState = _uiState.value
            
            // Validation finale
            if (!currentState.isValid) {
                _uiState.update { it.copy(errorMessage = "Formulaire invalide") }
                return@launch
            }
            
            try {
                _uiState.update { it.copy(isSending = true, errorMessage = null) }
                
                // Étape 1: Créer la transaction
                val createResult = transactionRepository.createTransaction(
                    secretHash = "PLACEHOLDER_SECRET_HASH", // TODO: Récupérer depuis les paramètres
                    chainId = chainId,
                    fromAddress = fromAddress,
                    toAddress = currentState.destinationAddress,
                    amount = currentState.amount,
                    tokenSymbol = "TOKEN", // TODO: Récupérer depuis balance
                    tokenAddress = tokenAddress
                )
                
                createResult.fold(
                    onSuccess = { transaction ->
                        Timber.d("Transaction created: ${transaction.id}")
                        
                        // Étape 2: Signer la transaction
                        // TODO: Implémenter la signature
                        // val signResult = transactionRepository.signTransaction(...)
                        
                        // Étape 3: Envoyer la transaction
                        // TODO: Implémenter l'envoi
                        
                        _uiState.update { 
                            it.copy(
                                isSending = false,
                                transactionHash = "0xTX_HASH_PLACEHOLDER"
                            ) 
                        }
                    },
                    onFailure = { error ->
                        Timber.e(error, "Failed to create transaction")
                        _uiState.update { 
                            it.copy(
                                isSending = false,
                                errorMessage = "Échec: ${error.message}"
                            ) 
                        }
                    }
                )
            } catch (e: Exception) {
                Timber.e(e, "Error sending transaction")
                _uiState.update { 
                    it.copy(
                        isSending = false,
                        errorMessage = "Erreur: ${e.message}"
                    ) 
                }
            }
        }
    }
    
    /**
     * Estimer les frais de gaz
     */
    private suspend fun estimateGas(chainId: Int): String? {
        return try {
            val params = transactionRepository.getNetworkParams(chainId, "")
            params.getOrNull()?.let { networkParams ->
                // Calcul simplifié
                val gasPriceGwei = networkParams.gasPrice.toLongOrNull(16)?.div(1_000_000_000) ?: 20
                val gasLimit = networkParams.gasLimit.toLongOrNull() ?: 21000
                val ethPrice = 2000.0 // TODO: Récupérer le prix réel
                
                val feeEth = (gasPriceGwei * gasLimit).toDouble() / 1_000_000_000
                val feeUsd = feeEth * ethPrice
                
                "%.2f".format(feeUsd)
            }
        } catch (e: Exception) {
            Timber.e(e, "Error estimating gas")
            null
        }
    }
    
    /**
     * Valider le formulaire
     */
    private fun validateForm(): Boolean {
        val state = _uiState.value
        return state.destinationAddress.isNotBlank() &&
               state.addressError == null &&
               state.amount.isNotBlank() &&
               state.amountError == null
    }
    
    /**
     * Valider une adresse Ethereum
     */
    private fun isValidAddress(address: String): Boolean {
        return address.matches(Regex("^0x[a-fA-F0-9]{40}$"))
    }
    
    /**
     * Valider un montant
     */
    private fun validateAmount(amount: String): String? {
        return try {
            val decimal = BigDecimal(amount)
            when {
                decimal <= BigDecimal.ZERO -> "Le montant doit être > 0"
                decimal.scale() > 18 -> "Trop de décimales"
                else -> null
            }
        } catch (e: Exception) {
            "Montant invalide"
        }
    }
}
