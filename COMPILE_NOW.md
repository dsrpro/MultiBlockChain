# 🚀 Commandes pour Compiler le Projet

## ⚡ Démarrage Rapide

### 1. Vérifier Java

```powershell
java -version
```

Si erreur, définissez JAVA_HOME :
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
```

### 2. Nettoyer le projet

```powershell
gradlew clean
```

### 3. Synchroniser les dépendances

```powershell
gradlew --refresh-dependencies
```

### 4. Compiler en debug

```powershell
gradlew assembleDebug
```

### 5. Installer sur l'appareil

```powershell
gradlew installDebug
```

---

## 📋 Checklist Avant Compilation

- [ ] JDK 17+ installé
- [ ] JAVA_HOME défini
- [ ] Android SDK 34 installé
- [ ] Token GitHub configuré (pour Wallet Core)
- [ ] Connexion Internet active
- [ ] Espace disque suffisant (5 GB+)

---

## 🔧 Configuration Requise

### Variables d'Environnement

```powershell
# À ajouter dans les variables système
JAVA_HOME = C:\Program Files\Java\jdk-17
ANDROID_HOME = C:\Users\VotreNom\AppData\Local\Android\Sdk
```

### PATH

```powershell
%JAVA_HOME%\bin
%ANDROID_HOME%\platform-tools
%ANDROID_HOME%\tools
```

---

## 🛠️ Commandes Détaillées

### Build Debug

```powershell
# Nettoyage complet
gradlew clean

# Build debug
gradlew assembleDebug

# L'APK sera généré ici :
# app/build/outputs/apk/debug/app-debug.apk
```

### Build Release

```powershell
# Build release (nécessite signature)
gradlew assembleRelease
```

### Tests

```powershell
# Exécuter tous les tests
gradlew test

# Voir les résultats
start app\build\reports\tests\test\debug\index.html
```

### Installation

```powershell
# Installer sur l'appareil connecté
gradlew installDebug

# Si plusieurs appareils, spécifier le device
adb devices
gradlew installDebug -Pandroid.injected.invoked.from.ide=false
```

---

## 🔍 Résolution de Problèmes

### Erreur: "Could not resolve wallet-core"

**Solution** : Vérifiez `settings.gradle.kts`

```kotlin
maven {
    url = uri("https://github.com/trustwallet/wallet-core/packages")
    credentials {
        username = "VOTRE_USERNAME_GITHUB"
        password = "VOTRE_TOKEN_GITHUB"
    }
}
```

### Erreur: "Build failed with exception"

**Solution** : Nettoyer complètement

```powershell
gradlew clean --refresh-dependencies
rm -r .gradle
rm -r build
rm -r app/build
```

Puis réimporter dans Android Studio.

### Erreur: "Room Database version conflict"

**Solution** : Effacer les données de l'app

```powershell
adb shell pm clear com.DsrPro.multiblockchain
```

---

## 📊 Statut du Build

### Vérifier les dépendances

```powershell
# Voir l'arbre des dépendances
gradlew app:dependencies --configuration debugCompileClasspath
```

### Informations système

```powershell
# Version Gradle
gradlew --version

# Tâches disponibles
gradlew tasks
```

---

## ✅ Validation Finale

Après compilation, vérifiez :

```powershell
# L'APK existe-t-il ?
Test-Path app/build/outputs/apk/debug/app-debug.apk

# Taille de l'APK
(Get-Item app/build/outputs/apk/debug/app-debug.apk).Length / 1MB
```

Doit afficher ~30-50 MB.

---

## 🎯 Prochaines Étapes

1. ✅ Compiler : `gradlew assembleDebug`
2. ✅ Installer : `gradlew installDebug`
3. ✅ Tester l'application
4. ✅ Importer des clés
5. ✅ Synchroniser les soldes
6. ✅ Effectuer des transferts

---

**🎉 Bonne compilation !** 🚀

Pour plus de détails, consultez `BUILD_GUIDE.md` et `CORRECTIONS.md`.
