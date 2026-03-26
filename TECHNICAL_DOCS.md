# 📚 Documentation Technique - Multi-Blockchain Wallet

## Table des Matières

1. [Architecture](#architecture)
2. [Composants Principaux](#composants-principaux)
3. [Flux de Données](#flux-de-données)
4. [Sécurité](#sécurité)
5. [Tests](#tests)
6. [Dépannage](#dépannage)

---

## Architecture

### Vue d'ensemble

L'application suit une architecture **MVVM (Model-View-ViewModel)** avec une approche Clean Architecture :

```
┌─────────────────────────────────────────┐
│           Presentation Layer            │
│  ┌──────────┐  ┌──────────┐            │
│  │   UI     │  │ ViewModel│            │
│  │ (Compose)│  │  (Hilt)  │            │
│  └──────────┘  └──────────┘            │
└─────────────────────────────────────────┘
              ↕ (observe/call)
┌─────────────────────────────────────────┐
│             Domain Layer                │
│  ┌──────────┐  ┌──────────┐            │
│  │ Use Cases│  │ Models   │            │
│  └──────────┘  └──────────┘            │
└─────────────────────────────────────────┘
              ↕ (use/implement)
┌─────────────────────────────────────────┐
│              Data Layer                 │
│  ┌──────────┐  ┌──────────┐            │
│  │Repository│  │  Data    │            │
│  │          │  │  Sources │            │
│  └──────────┘  └──────────┘            │
│  ┌──────────┐  ┌──────────┐            │
│  │  Room    │  │ Retrofit │            │
│  │ (Local)  │  │ (Remote) │            │
│  └──────────┘  └──────────┘            │
└─────────────────────────────────────────┘
```

### Couches détaillées

#### 1. Presentation Layer
- **UI (Compose)**: Écrans et composants Jetpack Compose
- **ViewModel**: Gestion de l'état UI et logique métier liée à l'UI

#### 2. Domain Layer
- **Use Cases**: Cas d'utilisation métier (optionnel dans cette implémentation)
- **Models**: Modèles métier purs

#### 3. Data Layer
- **Repositories**: Point unique d'accès aux données
- **Data Sources**: 
  - Local: Room Database
  - Remote: Retrofit (Covalent API)

---

## Composants Principaux

### 1. ApiKeyManager

**Rôle**: Gérer la rotation des clés API Covalent

**Fonctionnalités**:
- Stockage sécurisé des clés multiples
- Rotation automatique en cas de rate limit (429)
- Cooldown configurable par clé
- Thread-safe avec SharedPreferences

**Utilisation**:
```kotlin
@Inject lateinit var apiKeyManager: ApiKeyManager

// Ajouter une clé
apiKeyManager.addApiKey("your_api_key")

// Obtenir une clé disponible
val key = apiKeyManager.getNextAvailableKey()

// Marquer comme limitée
apiKeyManager.markKeyAsRateLimited(key, cooldownMs = 60000L)
```

### 2. SecretRepository

**Rôle**: Gérer l'import et le stockage des secrets

**Fonctionnalités**:
- Import depuis fichier texte
- Détection automatique du format (mnemonic vs private key)
- Validation avec Wallet Core
- Dérivation d'adresses multi-chaînes
- Stockage chiffré avec EncryptedSharedPreferences

**Flux d'import**:
```
Fichier → Lecture ligne par ligne
        ↓
Détection du format (Mnemonic/PrivateKey)
        ↓
Validation (Wallet Core)
        ↓
Hash SHA-256 pour identification
        ↓
Dérivation des adresses (9 blockchains)
        ↓
Stockage:
  - Secret chiffré → EncryptedSharedPreferences
  - Hash + Adresses → Room Database
```

### 3. BalanceRepository

**Rôle**: Récupérer et stocker les soldes via Covalent

**Fonctionnalités**:
- Interrogation parallèle des blockchains
- Gestion des erreurs et retries
- Rate limiting avec Semaphore
- Conversion des balances (décimales)
- Stockage avec timestamp

**Optimisations**:
```kotlin
// Limite de requêtes simultanées
MAX_CONCURRENT_REQUESTS = 4

// Retry exponentiel en cas d'erreur
retryCount++
delay(2000L * (retryCount + 1))
```

### 4. BalanceSyncWorker

**Rôle**: Traiter les soldes en arrière-plan

**Configuration WorkManager**:
```kotlin
val constraints = Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)
    .build()

val request = OneTimeWorkRequestBuilder<BalanceSyncWorker>()
    .setConstraints(constraints)
    .build()

workManager.enqueueUniqueWork(
    "balance_sync_worker",
    ExistingWorkPolicy.REPLACE,
    request
)
```

### 5. SecurityManager

**Rôle**: Chiffrer/déchiffrer les secrets

**Implémentation**:
- Utilise `EncryptedSharedPreferences` (AES256-GCM)
- Clé maîtresse stockée dans Android Keystore
- Les secrets ne sont jamais en clair dans la DB

---

## Flux de Données

### Import de secrets

```mermaid
graph TB
    A[Utilisateur sélectionne fichier] --> B[MainActivity]
    B --> C[HomeViewModel.importSecretsFromFile]
    C --> D[SecretRepository.importSecretsFromFile]
    D --> E[Lecture ligne par ligne]
    E --> F{Format?}
    F -->|12-24 mots| G[Valider Mnemonic]
    F -->|64 chars hex| H[Valider Private Key]
    G --> I[Hash SHA-256]
    H --> I
    I --> J[Dériver adresses]
    J --> K[Stocker secret chiffré]
    K --> L[Stocker hash+adresses Room]
    L --> M[Mettre à jour UI]
```

### Synchronisation des soldes

```mermaid
graph TB
    A[Utilisateur clique Sync] --> B[HomeViewModel.syncBalances]
    B --> C[WorkManager.enqueue]
    C --> D[BalanceSyncWorker.doWork]
    D --> E[Récupérer entrées Room]
    E --> F[Pour chaque entrée]
    F --> G[Récupérer adresses]
    G --> H[Pour chaque chaîne]
    H --> I[RateLimiter.acquire]
    I --> J[Appel API Covalent]
    J --> K{Réponse?}
    K -->|200 OK| L[Traiter balances]
    K -->|429| M[Mark key as limited]
    M --> N[Réessayer avec autre clé]
    L --> O[Stocker dans Room]
    O --> P[Mettre à jour progression]
    P --> Q{Terminé?}
    Q -->|Non| F
    Q -->|Oui| R[Marquer comme terminé]
```

---

## Sécurité

### Stockage des secrets

#### EncryptedSharedPreferences
```kotlin
val masterKey = MasterKey.Builder(context)
    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
    .build()

val encryptedPrefs = EncryptedSharedPreferences.create(
    context,
    "encrypted_secrets",
    masterKey,
    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
)
```

#### Room Database
```kotlin
// SEULEMENT le hash est stocké en DB
@Entity(tableName = "address_entries")
data class AddressEntry(
    val secretHash: String, // SHA-256 du secret
    val addresses: String   // JSON des adresses
)
```

### Permissions

```xml
<!-- Internet requis pour Covalent API -->
<uses-permission android:name="android.permission.INTERNET" />

<!-- Lecture de fichiers pour l'import -->
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" 
    android:maxSdkVersion="32" />

<!-- Notifications pour WorkManager -->
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

### Bonnes pratiques

✅ **À FAIRE**:
- Utiliser Timber pour le logging (désactivé en production)
- Effacer les clés privées de la mémoire après usage
- Hasher les secrets avant stockage en DB
- Chiffrer avec EncryptedSharedPreferences

❌ **À NE PAS FAIRE**:
- Logger des secrets ou clés privées
- Stocker des secrets en clair
- Utiliser SharedPreferences non chiffré
- Exposer des clés API dans le code

---

## Tests

### Exécution des tests

```bash
# Tests unitaires locaux
./gradlew test

# Tests instrumentés (sur émulateur)
./gradlew connectedAndroidTest

# Couverture de code
./gradlew jacocoTestReport
```

### Structure des tests

```
src/test/
├── java/com/DsrPro/multiblockchain/
│   ├── ApiKeyManagerTest.kt      # Tests ApiKeyManager
│   ├── SecretValidatorTest.kt    # Tests validation
│   └── BalanceRepositoryTest.kt  # Tests repository
```

### Mock des dépendances

```kotlin
@Mock
private lateinit var mockApiService: CovalentApiService

@Mock
private lateinit var mockDao: BalanceEntryDao

@Before
fun setup() {
    MockitoAnnotations.openMocks(this)
}

@Test
fun testExample() {
    // Given
    `when`(mockApiService.getBalances(1, "0x..."))
        .thenReturn(CovalentBalanceResponse(...))
    
    // When
    val result = runBlocking { repository.fetchBalances(...) }
    
    // Then
    assertEquals(expected, result)
}
```

---

## Dépannage

### Problèmes courants

#### 1. Erreur: "No available API key"

**Cause**: Aucune clé API configurée ou toutes limitées

**Solution**:
```kotlin
// Vérifier les clés disponibles
if (!apiKeyManager.hasAvailableKeys()) {
    // Ajouter une nouvelle clé
    apiKeyManager.addApiKey("new_key")
    
    // Ou réinitialiser les limites
    apiKeyManager.resetRateLimits()
}
```

#### 2. Erreur: "Room cannot open the database"

**Cause**: Problème de migration ou permissions

**Solution**:
```kotlin
// Reconstruire la database
AppDatabase.getDatabase(context) // Recrée si nécessaire

// Ou clear data
context.deleteDatabase("blockchain_database")
```

#### 3. WorkManager ne démarre pas

**Cause**: Configuration incorrecte ou constraints trop stricts

**Solution**:
```kotlin
// Vérifier les constraints
val constraints = Constraints.Builder()
    .setRequiredNetworkType(NetworkType.NOT_REQUIRED) // Pour tester
    .build()

// Ou forcer l'exécution
WorkManager.getInstance(context).enqueue(workRequest)
```

#### 4. Wallet Core: "Invalid mnemonic"

**Cause**: Mnemonic avec checksum invalide

**Solution**:
```kotlin
// Valider avant d'importer
val validation = SecretValidator.validateMnemonic(mnemonic)
when (validation) {
    is ValidationResult.Valid -> // Continuer
    is ValidationResult.Invalid -> // Afficher erreur
}
```

### Logs et debugging

```bash
# Voir tous les logs
adb logcat

# Filtrer par tag Timber
adb logcat -s Timber

# Filtrer par application
adb logcat --pid=$(adb shell pidof -s com.DsrPro.multiblockchain)

# Worker logs
adb logcat -s WM-Worker

# Room logs
adb logcat -s Room
```

### Mode debug

Activer le logging détaillé dans `MultiBlockchainApplication.kt`:

```kotlin
if (BuildConfig.DEBUG) {
    Timber.plant(Timber.DebugTree())
    Timber.d("Debug mode enabled")
}
```

---

## Ressources

### Liens utiles

- [Documentation Covalent](https://www.covalenthq.com/docs/api/)
- [Wallet Core (Trust Wallet)](https://github.com/trustwallet/wallet-core)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Hilt](https://developer.android.com/training/dependency-injection/hilt-android)
- [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager)

### Support

Pour toute question ou problème:
1. Consulter ce document
2. Vérifier les logs
3. Ouvrir une issue GitHub

---

**Document mis à jour**: Mars 2026  
**Version**: 1.0.0
