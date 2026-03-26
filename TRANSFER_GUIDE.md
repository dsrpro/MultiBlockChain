# 💸 Guide des Transferts - Phase 4

## Vue d'ensemble

La Phase 4 ajoute la capacité d'envoyer des transactions depuis les adresses avec solde vers n'importe quelle adresse sur les blockchains supportées.

---

## Fonctionnalités Implémentées

### ✅ Ce qui est disponible

1. **Modèle de Transaction** (`TransactionEntry`)
   - Suivi complet des transactions
   - Statuts: PENDING, SIGNING, SENDING, CONFIRMED, FAILED
   - Historique avec timestamps

2. **Repository de Transaction**
   - Création de transactions
   - Signature avec Wallet Core
   - Envoi via RPC
   - Récupération des paramètres réseau (nonce, gas price)

3. **Interface Utilisateur**
   - Écran de transfert ergonomique
   - Validation en temps réel
   - Estimation des frais de gaz
   - Bouton MAX pour envoyer tout le solde

4. **Signature Sécurisée**
   - Utilisation de Wallet Core
   - Clés privées déchiffrées temporairement
   - Support natif + ERC20/BEP20

---

## Comment Utiliser les Transferts

### Étape 1: Accéder à l'écran de transfert

1. Depuis l'écran principal, sélectionnez une adresse
2. Cliquez sur "Transférer" si le solde > 0
3. L'écran de transfert s'ouvre avec les informations de l'actif

### Étape 2: Remplir le formulaire

**Adresse de destination**:
- Doit être une adresse Ethereum valide (0x...)
- Validation automatique du format
- Attention: Les transactions sont irréversibles !

**Montant**:
- Saisissez le montant à envoyer
- Cliquez sur "MAX" pour envoyer tout le solde
- Tenez compte des frais de gaz

**Frais estimés**:
- Affichés en USD
- Variables selon la congestion du réseau
- Déduits automatiquement du solde

### Étape 3: Envoyer la transaction

1. Vérifiez toutes les informations
2. Cliquez sur "Envoyer"
3. La transaction est:
   - Créée localement
   - Signée avec votre clé privée
   - Envoyée au réseau blockchain

### Étape 4: Suivre la confirmation

- Hash de transaction affiché après envoi
- Statut mis à jour en temps réel
- Confirmation par le réseau (quelques secondes à minutes)

---

## Architecture Technique

### Flux de Transaction

```
Utilisateur remplit formulaire
        ↓
Validation des champs (ViewModel)
        ↓
Création TransactionEntry (Room)
        ↓
Récupération paramètres réseau (RPC)
  - Nonce
  - Gas Price
  - Gas Limit
        ↓
Construction transaction (Wallet Core)
        ↓
Signature avec clé privée
        ↓
Encodage en hex
        ↓
Envoi via RPC (eth_sendRawTransaction)
        ↓
Réception du hash de transaction
        ↓
Mise à jour du statut en DB
        ↓
Affichage du succès/échec
```

### Composants

#### 1. TransactionRepository

```kotlin
// Créer une transaction
val result = transactionRepository.createTransaction(
    secretHash = "...",
    chainId = 1,
    fromAddress = "0x...",
    toAddress = "0x...",
    amount = "1.5",
    tokenSymbol = "ETH"
)

// Signer la transaction
val signedTx = transactionRepository.signTransaction(
    transactionId = 123,
    secretHash = "..."
)

// Envoyer la transaction
val txHash = transactionRepository.sendTransaction(
    transactionId = 123,
    signedTxHex = "0x..."
)
```

#### 2. TransactionSigner

```kotlin
// Signer un transfert natif (ETH, BNB, etc.)
val result = TransactionSigner.signEthereumTransaction(
    privateKeyHex = "...",
    chainId = 1,
    nonce = 42,
    gasPrice = 20_000_000_000, // 20 Gwei
    gasLimit = 21_000,
    toAddress = "0x...",
    amount = BigInteger("1500000000000000000") // 1.5 ETH
)

// Signer un transfert ERC20
val erc20Result = TransactionSigner.signERC20Transfer(
    privateKeyHex = "...",
    chainId = 1,
    nonce = 42,
    gasPrice = 20_000_000_000,
    gasLimit = 100_000,
    tokenContractAddress = "0xdAC17F958D2ee523a2206206994597C13D831ec7",
    toAddress = "0x...",
    amount = BigInteger("1000000"), // 1 USDT (6 decimals)
    decimals = 6
)
```

---

## Gestion des Erreurs

### Erreurs courantes et solutions

#### 1. "Insufficient funds"

**Cause**: Solde insuffisant pour couvrir le montant + frais

**Solution**:
- Réduire le montant
- Vérifier qu'il reste assez pour les frais de gaz

#### 2. "Invalid address"

**Cause**: Adresse de destination mal formatée

**Solution**:
- Vérifier le format (0x + 40 caractères hex)
- Copier-coller l'adresse depuis un explorateur

#### 3. "Nonce too low"

**Cause**: Une transaction avec un nonce inférieur a déjà été envoyée

**Solution**:
- Attendre la confirmation des transactions en attente
- Le repository gère automatiquement le nonce

#### 4. "Gas price too low"

**Cause**: Prix du gaz insuffisant pour la congestion actuelle

**Solution**:
- Augmenter le gas price manuellement
- Attendre une période moins chargée

#### 5. "Transaction failed"

**Cause**: Exécution de la transaction a échoué (smart contract)

**Solution**:
- Vérifier les logs d'exécution
- Contacter le support de la blockchain

---

## Sécurité

### Bonnes pratiques implémentées

✅ **Clés privées chiffrées**:
- Stockées dans EncryptedSharedPreferences
- Déchiffrées uniquement pendant la signature
- Effacées de la mémoire immédiatement après

✅ **Validation stricte**:
- Format des adresses vérifié
- Montants validés (pas de négatif, décimales limitées)
- Double validation avant envoi

✅ **Confirmation utilisateur**:
- Résumé clair avant envoi
- Hash affiché après transaction
- Historique complet

### ⚠️ Avertissements importants

1. **Irréversible**: Une fois envoyée, impossible d'annuler
2. **Vérifiez l'adresse**: Une erreur = fonds perdus
3. **Testez avec petits montants**: Pour les gros transferts
4. **Notez le hash**: Preuve de transaction

---

## Frais de Réseau (Gas Fees)

### Comment ça marche

**Pour les pièces natives**:
```
Frais totaux = gasPrice × gasLimit
Exemple: 20 Gwei × 21,000 = 0.00042 ETH
```

**Pour les tokens ERC20**:
```
Frais totaux = gasPrice × gasLimit (plus élevé)
Exemple: 20 Gwei × 100,000 = 0.002 ETH
```

### Optimisation des frais

Le repository récupère automatiquement:
- **Gas Price**: Depuis le réseau via `eth_gasPrice`
- **Gas Limit**: Estimé selon le type de transaction
- **Nonce**: Depuis `eth_getTransactionCount`

---

## Blockchains Supportées

| Blockchain | RPC URL | Support |
|------------|---------|---------|
| Ethereum | Infura/Mainnet | ✅ Complet |
| BSC | bsc-dataseed.binance.org | ✅ Complet |
| Polygon | polygon-rpc.com | ✅ Complet |
| Avalanche | api.avax.network | ✅ Complet |
| Optimism | mainnet.optimism.io | ✅ Complet |
| Fantom | rpc.ftm.tools | ✅ Complet |
| Arbitrum | arb1.arbitrum.io/rpc | ✅ Complet |
| Cronos | evm.cronos.org | ✅ Complet |
| Harmony | api.harmony.one | ✅ Complet |

---

## Tests et Debugging

### Tester en mode développement

```kotlin
// Dans TransferViewModel
fun sendTransaction(...) {
    if (BuildConfig.DEBUG) {
        // Utiliser un testnet ou mock
        Timber.d("Transaction would be sent:")
        Timber.d("From: $fromAddress")
        Timber.d("To: $toAddress")
        Timber.d("Amount: $amount")
        return
    }
    
    // Envoyer réellement
}
```

### Logs de transaction

```bash
# Voir les logs de transaction
adb logcat -s Transaction:D

# Filtrer par hash
adb logcat | grep "0xYOUR_TX_HASH"
```

---

## Améliorations Futures

### Court terme
- [ ] Ajustement manuel du gas price
- [ ] Support EIP-1559 (type 2 transactions)
- [ ] QR code scanner pour l'adresse
- [ ] Historique des transactions complètes

### Moyen terme
- [ ] Transactions par lots (batch)
- [ ] DApp browser intégré
- [ ] Swap de tokens
- [ ] Bridge inter-chaînes

### Long terme
- [ ] Smart contract deployment
- [ ] NFT transfers
- [ ] Staking intégré
- [ ] Governance voting

---

## Ressources

### Documentation technique
- [Ethereum Transaction Format](https://ethereum.org/en/developers/docs/transactions/)
- [Wallet Core Documentation](https://developer.trustwallet.com/wallet-core)
- [JSON-RPC Specification](https://eth.wiki/json-rpc/API)

### Outils
- [Etherscan](https://etherscan.io/) - Explorer Ethereum
- [BscScan](https://bscscan.com/) - Explorer BSC
- [PolygonScan](https://polygonscan.com/) - Explorer Polygon

---

**Phase 4 implémentée avec succès ! 🎉**

Les transferts sont maintenant fonctionnels pour toutes les blockchains supportées.
