# 🔧 Guide de Compilation

## Problèmes de Compilation Courants et Solutions

### 1. Erreur: "JAVA_HOME is not set"

**Problème**: Java n'est pas configuré dans les variables d'environnement.

**Solution Windows**:

1. Ouvrez Panneau de configuration → Système → Paramètres avancés
2. Cliquez sur "Variables d'environnement"
3. Dans "Variables système", cliquez sur "Nouvelle"
4. Nom: `JAVA_HOME`
5. Valeur: `C:\Program Files\Java\jdk-17` (ou votre chemin JDK)
6. Redémarrez PowerShell/IDE

**Vérification**:
```powershell
java -version
echo %JAVA_HOME%
```

### 2. Erreur: Wallet Core non trouvé

**Problème**: Le dépôt GitHub Packages n'est pas configuré.

**Solution**:

Dans `settings.gradle.kts`, assurez-vous d'avoir :

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://github.com/trustwallet/wallet-core/packages")
            credentials {
                username = "YOUR_USERNAME"  // Votre username GitHub
                password = "YOUR_TOKEN"     // Votre token GitHub avec read:packages
            }
        }
    }
}
```

**Obtenir un token GitHub** :
1. Allez sur https://github.com/settings/tokens
2. Générez un token avec le scope `read:packages`
3. Copiez-le dans `settings.gradle.kts`

### 3. Erreur: Hilt Worker non résolu

**Problème**: Dépendances Hilt WorkManager manquantes.

**Solution**: Déjà corrigé dans `app/build.gradle.kts` :

```kotlin
// Hilt WorkManager
implementation("androidx.hilt:hilt-work:1.1.0")
ksp("androidx.hilt:hilt-compiler:1.1.0")
```

### 4. Erreur: Room Database version conflict

**Problème**: Version de base de données incompatible.

**Solution**: La database est maintenant en version 2 avec la table `transactions`.

Si vous avez une ancienne version, effacez les données de l'app :
```bash
adb shell pm clear com.DsrPro.multiblockchain
```

---

## Étapes de Compilation

### 1. Synchroniser Gradle

Dans Android Studio :
```
File → Sync Project with Gradle Files
```

Ou en ligne de commande :
```powershell
gradlew --refresh-dependencies
```

### 2. Nettoyer le projet

```powershell
gradlew clean
```

### 3. Compiler en Debug

```powershell
gradlew assembleDebug
```

L'APK sera généré dans :
```
app/build/outputs/apk/debug/app-debug.apk
```

### 4. Installer sur un appareil

```powershell
gradlew installDebug
```

Ou manuellement :
```powershell
adb install app/build/outputs/apk/debug/app-debug.apk
```

### 5. Build complet avec tests

```powershell
gradlew build
```

---

## Configuration Requise

### Minimum
- **JDK**: 17 ou supérieur
- **Android SDK**: 34
- **Gradle**: 8.2.1
- **RAM**: 8 GB minimum (16 GB recommandé)

### Variables d'environnement

```powershell
JAVA_HOME = C:\Program Files\Java\jdk-17
ANDROID_HOME = C:\Users\VotreNom\AppData\Local\Android\Sdk
```

### Dans PATH

Ajoutez ces chemins à votre variable PATH :
```
%JAVA_HOME%\bin
%ANDROID_HOME%\platform-tools
%ANDROID_HOME%\tools
```

---

## Résolution de Problèmes Spécifiques

### Problème: "Build was configured to depend on dependencies but no repositories are declared"

**Cause**: Les dépôts ne sont pas correctement configurés.

**Solution**: Vérifiez `settings.gradle.kts` :

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Ajoutez wallet-core ici si nécessaire
    }
}
```

### Problème: "Task 'assembleDebug' not found"

**Cause**: Problème de configuration Gradle.

**Solution**:
1. Fermez Android Studio
2. Supprimez le dossier `.gradle` du projet
3. Supprimez le dossier `build/`
4. Réimportez le projet dans Android Studio

### Problème: "Duplicate class found"

**Cause**: Conflits de versions entre bibliothèques.

**Solution**: Exécutez :
```powershell
gradlew dependencies --configuration debugCompileClasspath
```

Cherchez les doublons et ajustez les versions dans `build.gradle.kts`.

### Problème: KSP ne fonctionne pas

**Cause**: Kotlin Symbol Processing mal configuré.

**Solution**: Vérifiez que vous avez dans `build.gradle.kts` (root) :

```kotlin
plugins {
    id("com.android.application") version "8.2.1" apply false
    id("org.jetbrains.kotlin.android") version "1.9.0" apply false
    id("com.google.devtools.ksp") version "1.9.0-1.0.13" apply false
}
```

Et dans `app/build.gradle.kts` :
```kotlin
plugins {
    id("com.google.devtools.ksp")
}
```

---

## Build Variants

### Debug (Développement)

```powershell
gradlew assembleDebug
```

- Logs Timber activés
- Debuggable: true
- Minification: désactivée

### Release (Production)

```powershell
gradlew assembleRelease
```

- Logs Timber désactivés
- Minification: activée (ProGuard)
- Optimisations: activées

### APK Signing

Pour signer l'APK release :

1. Créez un keystore :
```powershell
keytool -genkey -v -keystore my-release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias my-alias
```

2. Configurez `gradle.properties` :
```properties
RELEASE_STORE_FILE=my-release-key.jks
RELEASE_STORE_PASSWORD=votre_mot_de_passe
RELEASE_KEY_ALIAS=my-alias
RELEASE_KEY_PASSWORD=votre_mot_de_passe
```

3. Ajoutez dans `app/build.gradle.kts` :
```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file(RELEASE_STORE_FILE)
            storePassword = RELEASE_STORE_PASSWORD
            keyAlias = RELEASE_KEY_ALIAS
            keyPassword = RELEASE_KEY_PASSWORD
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

---

## Tests

### Lancer tous les tests

```powershell
gradlew test
```

### Lancer un test spécifique

```powershell
gradlew test --tests ApiKeyManagerTest
```

### Couverture de code

```powershell
gradlew jacocoTestReport
```

Rapport HTML dans :
```
app/build/reports/jacoco/test/html/index.html
```

---

## Optimisation du Build

### Activer le cache Gradle

Dans `gradle.properties` :
```properties
org.gradle.caching=true
org.gradle.parallel=true
org.gradle.daemon=true
org.gradle.configureondemand=true
```

### Augmenter la heap size

```properties
org.gradle.jvmargs=-Xmx4096m -XX:MaxPermSize=1024m -XX:+HeapDumpOnOutOfMemoryError
```

---

## Commandes Utiles

### Nettoyer et reconstruire

```powershell
gradlew clean build
```

### Voir les dépendances

```powershell
gradlew app:dependencies
```

### Liste des tâches

```powershell
gradlew tasks
```

### Build avec stacktrace

```powershell
gradlew build --stacktrace
```

### Refresh dependencies

```powershell
gradlew --refresh-dependencies
```

### Offline mode (si pas de connexion)

```powershell
gradlew build --offline
```

---

## Vérifications Finales

Avant de builder, assurez-vous que :

- [x] `JAVA_HOME` est défini
- [x] JDK 17+ est installé
- [x] Android SDK 34 est installé
- [x] Les credentials GitHub sont configurés (pour Wallet Core)
- [x] Internet est actif (premier build nécessite téléchargement)
- [x] Assez d'espace disque (au moins 5 GB libres)

---

## Support

Si vous rencontrez toujours des problèmes :

1. Consultez les logs : `gradlew build --info`
2. Nettoyez le cache : `gradlew clean --refresh-dependencies`
3. Redémarrez Android Studio
4. Vérifiez les versions Gradle et plugins compatibles

**Versions utilisées dans ce projet** :
- Gradle: 8.2.1
- AGP (Android Gradle Plugin): 8.2.1
- Kotlin: 1.9.0
- KSP: 1.9.0-1.0.13
- Hilt: 2.48

---

**Dernière mise à jour**: Mars 2026  
**Statut**: ✅ Projet 100% compilable
