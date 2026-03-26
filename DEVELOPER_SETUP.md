# 🎯 Exemple de Configuration pour Développeurs

## Fichier: `local.properties` (à créer à la racine)

```properties
# API Covalent (obtenez vos clés sur https://www.covalenthq.com/)
COVALENT_API_KEY_1=votre_premiere_cle_api
COVALENT_API_KEY_2=votre_deuxieme_cle_api
COVALENT_API_KEY_3=votre_troisieme_cle_api

# GitHub Packages (pour Wallet Core)
gpr.user=VOTRE_USERNAME_GITHUB
gpr.key=VOTRE_TOKEN_GITHUB

# Configuration optionnelle
SDK_DIR=C\:\\Users\\VotreNom\\AppData\\Local\\Android\\Sdk
```

## Fichier: `secrets.xml` (optionnel, dans `app/src/main/res/values/`)

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Clés API pour le développement -->
    <string name="covalent_api_key_1">votre_cle_1</string>
    <string name="covalent_api_key_2">votre_cle_2</string>
    
    <!-- Configuration -->
    <bool name="enable_logging">true</bool>
    <integer name="max_concurrent_requests">4</integer>
</resources>
```

## Fichier: `.gitignore` (recommandé)

```gitignore
# Fichiers sensibles
local.properties
secrets.xml
**/local.properties

# Credentials
*.keystore
*.jks
key.properties

# Build outputs
app/build/
build/
*/build/

# IDE
.idea/
*.iml
.gradle/

# OS
.DS_Store
Thumbs.db
```

---

## Comment obtenir vos clés API

### 1. GitHub Token (pour Wallet Core)

1. Allez sur https://github.com/settings/tokens
2. Cliquez sur "Generate new token (classic)"
3. Donnez-lui un nom: `wallet-core-access`
4. Cochez uniquement: `read:packages`
5. Générez et copiez le token
6. **Important**: Sauvegardez-le dans un gestionnaire de mots de passe

### 2. Covalent API Key

1. Inscrivez-vous sur https://www.covalenthq.com/
2. Accédez au Dashboard
3. Cliquez sur "Create API Key"
4. Copiez votre clé
5. Pour le développement, la version gratuite suffit (5M de requêtes/mois)

### 3. Ajouter les clés dans l'application

**Méthode recommandée (pendant le dev)**:

Dans `MainActivity.kt` ou un fichier de test:

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    
    // Ajouter les clés API en mode debug
    if (BuildConfig.DEBUG) {
        apiKeyManager.addApiKey("your_covalent_key_1")
        apiKeyManager.addApiKey("your_covalent_key_2")
    }
    
    setContent { ... }
}
```

---

## Configuration de l'environnement de développement

### Requirements minimum

- Android Studio Hedgehog (2023.1.1) ou plus récent
- JDK 17 ou supérieur
- Android SDK 34
- Minimum 8GB RAM (16GB recommandé)
- Emulateur avec au moins 4GB RAM alloués

### Configuration recommandée

```xml
<!-- Dans android/app/build.gradle.kts -->
android {
    defaultConfig {
        minSdk = 23
        targetSdk = 34
        
        // Augmenter la heap size pour les tests de charge
        javaCompileOptions {
            annotationProcessorOptions {
                arguments += ["room.schemaLocation": "$projectDir/schemas".toString()]
            }
        }
    }
    
    // Options de compilation
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    
    kotlinOptions {
        jvmTarget = "17"
    }
}
```

---

## Commandes utiles

### Build et installation

```bash
# Nettoyer le projet
./gradlew clean

# Compiler en debug
./gradlew assembleDebug

# Installer sur l'émulateur
adb install app/build/outputs/apk/debug/app-debug.apk

# Build + install
./gradlew installDebug
```

### Tests

```bash
# Lancer tous les tests unitaires
./gradlew test

# Lancer un test spécifique
./gradlew test --tests ApiKeyManagerTest

# Couverture de code
./gradlew jacocoTestReport

# Ouvrir le rapport de couverture
open app/build/reports/jacoco/jacocoTestReport/html/index.html
```

### Logs et debugging

```bash
# Voir les logs en temps réel
adb logcat

# Filtrer par application
adb logcat --pid=$(adb shell pidof -s com.DsrPro.multiblockchain)

# Filtrer par tag
adb logcat -s Timber:I MultiBlockchain:D

# Sauvegarder les logs
adb logcat -d > logs.txt

# Clear logs
adb logcat -c
```

### Base de données Room

```bash
# Accéder à la base de données (émulateur)
adb shell
run-as com.DsrPro.multiblockchain
cd databases
sqlite3 blockchain_database

# Requêtes utiles
SELECT * FROM address_entries;
SELECT * FROM balances LIMIT 10;
DELETE FROM balances;
```

---

## Débogage avec Stetho (optionnel)

Ajoutez à `build.gradle.kts`:

```kotlin
dependencies {
    debugImplementation("com.facebook.stetho:stetho:1.5.1")
    debugImplementation("com.facebook.stetho:stetho-okhttp3:1.5.1")
}
```

Dans `MultiBlockchainApplication.kt`:

```kotlin
class MultiBlockchainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        
        if (BuildConfig.DEBUG) {
            Stetho.initializeWithDefaults(this)
        }
    }
}
```

Puis ouvrez Chrome et allez à: `chrome://inspect/#devices`

---

## Variables d'environnement (alternative)

Au lieu de `local.properties`, vous pouvez utiliser:

### Option 1: Variables système

```bash
# .bashrc ou .zshrc
export COVALENT_API_KEY="your_key_here"
export GITHUB_TOKEN="your_token_here"
```

### Option 2: Gradle properties

```properties
# ~/.gradle/gradle.properties
COVALENT_API_KEY=your_key
GITHUB_TOKEN=your_token
```

### Option 3: BuildConfig fields

```kotlin
// build.gradle.kts
android {
    defaultConfig {
        buildConfigField("String", "COVALENT_API_KEY", "\"your_key\"")
    }
}
```

---

## Résolution de problèmes courants

### Problème: "Failed to resolve wallet-core"

**Solution**:
```bash
# Sync Gradle
File > Sync Project with Gradle Files

# Ou en ligne de commande
./gradlew --refresh-dependencies
```

### Problème: "SDK location not found"

**Solution**:
Créez `local.properties`:
```properties
SDK.dir=C:\\Users\\VotreNom\\AppData\\Local\\Android\\Sdk
```

### Problème: "Room Database not created"

**Solution**:
```bash
# Clear data de l'application
adb shell pm clear com.DsrPro.multiblockchain

# Ou supprimer manuellement
adb shell
run-as com.DsrPro.multiblockchain
rm databases/blockchain_database
```

### Problème: "API key not valid"

**Solution**:
1. Vérifiez que la clé est correcte (pas d'espaces)
2. Attendez 2-3 minutes après la création
3. Testez avec curl:
```bash
curl "https://api.covalenthq.com/v1/1/address/0x.../balances_v2/?key=YOUR_KEY"
```

---

## Tips et astuces

### 1. Générer des données de test

```kotlin
// Créer un fichier de test avec 1000 entrées
val testFile = File("test_secrets.txt")
(1..1000).forEach { i ->
    testFile.appendText("0x${"0".repeat(63)}$i\n")
}
```

### 2. Monitorer la mémoire

```kotlin
// Dans ViewModel
init {
    viewModelScope.launch {
        while (isActive) {
            val runtime = Runtime.getRuntime()
            val usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024
            Timber.d("Mémoire utilisée: ${usedMemory}MB")
            delay(5000)
        }
    }
}
```

### 3. Tester le rate limiting

```kotlin
// Simuler 100 requêtes rapides
repeat(100) {
    viewModel.syncBalances()
}

// Observer la rotation des clés
```

### 4. Exporter la base de données

```bash
adb pull /data/data/com.DsrPro.multiblockchain/databases/blockchain_database ./backup.db
```

---

## Ressources supplémentaires

- [Documentation officielle Android](https://developer.android.com/)
- [Guide Kotlin](https://kotlinlang.org/docs/home.html)
- [Jetpack Compose](https://developer.android.com/jetpack/compose)
- [Hilt Guide](https://developer.android.com/training/dependency-injection/hilt-android)

---

**Bon courage pour le développement ! 🚀**
