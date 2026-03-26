# 🚀 Multi-Blockchain Wallet - Android

Un portefeuille Android multi-adresses et multi-blockchains utilisant l'API Covalent et Wallet Core.

## 📋 Vue d'ensemble

Cette application permet :
- ✅ L'import de clés privées et phrases de récupération (mnémoniques) en masse
- ✅ La dérivation automatique d'adresses sur 9+ blockchains
- ✅ La récupération des soldes (pièces natives + tokens ERC20/BEP20) via Covalent
- ✅ La rotation automatique des clés API pour éviter les rate limits
- ✅ Le traitement en arrière-plan avec WorkManager
- ✅ Le stockage sécurisé des secrets avec EncryptedSharedPreferences
- ✅ Une architecture MVVM propre avec Hilt (DI)

## 🏗️ Architecture

L'application suit une architecture **MVVM (Clean Architecture)** :

```
├── UI Layer (Compose)
│   ├── MainActivity
│   └── Screens (HomeScreen, ImportScreen, BalanceScreen...)
│
├── ViewModel Layer
│   └── ViewModels avec Hilt
│
├── Domain Layer
│   ├── Use Cases
│   └── Models métier
│
├── Data Layer
│   ├── Repositories (SecretRepository, BalanceRepository)
│   ├── Data Sources
│   │   ├── Local (Room Database)
│   │   └── Remote (Covalent API)
│   └── Models (AddressEntry, BalanceEntry)
│
└── Core/Utils
    ├── SecurityManager
    ├── SecretValidator
    ├── ApiKeyManager
    └── ProgressTracker
```

## 🔧 Technologies utilisées

### Dépendances principales
- **Kotlin** - Langage principal
- **Jetpack Compose** - UI moderne
- **Hilt** - Injection de dépendances
- **Room** - Base de données locale
- **Retrofit** - Client HTTP pour Covalent API
- **WorkManager** - Traitement en arrière-plan
- **Wallet Core** - Dérivation d'adresses (Trust Wallet)
- **EncryptedSharedPreferences** - Stockage sécurisé
- **Coroutines & Flow** - Programmation asynchrone

### Blockchains supportées (via Covalent)
1. Ethereum (Chain ID: 1)
2. BNB Smart Chain (Chain ID: 56)
3. Polygon (Chain ID: 137)
4. Avalanche C-Chain (Chain ID: 43114)
5. Optimism (Chain ID: 10)
6. Fantom Opera (Chain ID: 250)
7. Arbitrum One (Chain ID: 42161)
8. Cronos (Chain ID: 25)
9. Harmony One (Chain ID: 1666600000)

## 📦 Installation et Configuration

### 1. Cloner le projet

```bash
git clone <repository-url>
cd MultiBlockchain
```

### 2. Configurer Wallet Core

Wallet Core est distribué via GitHub Packages. Vous devez :

1. Créer un token GitHub dans vos paramètres de compte
2. Ajouter vos identifiants dans `settings.gradle.kts` :

```kotlin
maven {
    url = uri("https://github.com/trustwallet/wallet-core/packages")
    credentials {
        username = "YOUR_USERNAME"
        password = "YOUR_GITHUB_TOKEN"
    }
}
```

### 3. Obtenir une clé API Covalent

1. Inscrivez-vous sur [Covalent](https://www.covalenthq.com/)
2. Obtenez votre clé API gratuite
3. Ajoutez-la dans l'application (via l'UI ou directement dans les SharedPreferences)

### 4. Builder l'application

```bash
./gradlew assembleDebug
```

## 🎯 Fonctionnalités principales

### Phase 1 - Architecture & Configuration ✅
- [x] Configuration du projet avec minSdk 23
- [x] Intégration de toutes les dépendances
- [x] Mise en place de Hilt pour le DI
- [x] Création de `ApiKeyManager` avec rotation automatique

### Phase 2 - Chargement & Dérivation des Adresses ✅
- [x] Structure pour l'import de fichiers (Storage Access Framework)
- [x] Validation des mnémoniques (HDWallet.isValid)
- [x] Validation des clés privées (PrivateKey.isValid)
- [x] Dérivation d'adresses avec Wallet Core
- [x] Stockage sécurisé avec EncryptedSharedPreferences
- [x] Modèle Room `AddressEntry` avec hash SHA-256

### Phase 3 - Récupération des Soldes ✅
- [x] Service Retrofit pour Covalent API
- [x] Support multi-chaînes (9 blockchains)
- [x] Traitement des réponses (natif + ERC20 + BEP20)
- [x] Conversion des balances avec décimales
- [x] Modèle Room `BalanceEntry` avec timestamp
- [x] WorkManager pour le traitement en arrière-plan
- [x] Gestion des erreurs 429 (rate limit) avec rotation de clés
- [x] `ProgressTracker` pour suivre l'avancement

### Phase 4 - Transfert (À venir)
- [ ] Formulaire de transfert
- [ ] Récupération des paramètres réseau (nonce, gas price)
- [ ] Signature avec Wallet Core
- [ ] Envoi de transaction

### Phase 5 - Sécurité ✅
- [x] EncryptedSharedPreferences pour les secrets
- [x] Hash SHA-256 pour l'identification
- [x] Permissions réseau et stockage
- [x] Timber pour le logging sécurisé

### Phase 6 - Optimisations ✅
- [x] WorkManager avec reprise sur interruption
- [x] ProgressTracker avec DataStore
- [x] Structure pour pagination UI

### Phase 7 - Tests (À venir)
- [ ] Tests unitaires (ApiKeyManager, SecretValidator)
- [ ] Tests d'intégration avec WireMock
- [ ] Documentation utilisateur

## 📱 Comment utiliser l'application

### 1. Importer des secrets

1. Cliquez sur "Importer" dans l'écran d'accueil
2. Sélectionnez un fichier texte contenant :
   - Soit des mnémoniques (12-24 mots)
   - Soit des clés privées (64 caractères hex)
3. Chaque ligne est traitée automatiquement

### 2. Synchroniser les soldes

1. Cliquez sur "Synchroniser"
2. Le WorkManager traite les adresses en arrière-plan
3. La progression est affichée en temps réel

### 3. Consulter les soldes

Les soldes sont triés par valeur USD décroissante.
Filtrage possible pour n'afficher que les adresses avec solde > 0.

## 🔐 Sécurité

- **Les secrets ne sont JAMAIS stockés en clair**
- Utilisation d'EncryptedSharedPreferences (AES256-GCM)
- Hash SHA-256 pour l'identification unique
- Les clés privées sont effacées de la mémoire après usage
- Pas de logging des données sensibles

## 🧪 Tests

Le projet inclut :
- Tests unitaires pour les validateurs
- Tests d'intégration pour les repositories
- Mock des APIs avec WireMock

## 📄 License

Ce projet est open-source et distribué sous license MIT.

## 🤝 Contribution

Les contributions sont les bienvenues ! Veuillez ouvrir une issue ou une PR.

## 📞 Support

Pour toute question ou problème, ouvrez une issue GitHub.

---

**Développé avec ❤️ par DsrPro**
