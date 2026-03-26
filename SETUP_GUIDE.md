# 🛠️ Guide de Configuration Rapide

## Étape 1 : Configurer Wallet Core

Wallet Core nécessite un accès via GitHub Packages.

### Obtenir un token GitHub :

1. Allez sur https://github.com/settings/tokens
2. Cliquez sur "Generate new token" (classic)
3. Cochez la permission `read:packages`
4. Générez le token et copiez-le

### Mettre à jour `settings.gradle.kts` :

```kotlin
maven {
    url = uri("https://github.com/trustwallet/wallet-core/packages")
    credentials {
        username = "VOTRE_USERNAME_GITHUB"
        password = "VOTRE_TOKEN_GITHUB"
    }
}
```

## Étape 2 : Configurer l'API Covalent

### Obtenir une clé API :

1. Inscrivez-vous sur https://www.covalenthq.com/
2. Accédez à votre dashboard
3. Copiez votre clé API (gratuite pour commencer)

### Ajouter des clés dans l'application :

**Méthode 1 : Via l'interface (recommandé)**
- Ouvrez l'application
- Allez dans Paramètres > Clés API
- Ajoutez vos clés Covalent

**Méthode 2 : Directement dans le code (pour testing)**

Dans `MainActivity.kt` ou un fichier de configuration :

```kotlin
apiKeyManager.addApiKey("votre_clé_api_covalent")
```

## Étape 3 : Créer un fichier de test

Pour tester l'import, créez un fichier texte avec :

### Exemple avec des mnémoniques :

```
witch collapse practice feed shame open despair creek road again ice least
ocean hidden kidney oxygen vivid roof bounce glory vacuum client brand pupil
```

### Exemple avec des clés privées :

```
0x4c0883a69102937d6231471b5dbb6204fe512961708279f8c5d3b0d3b3e3c3a1
0x7c852118294e51e6537b9a8195551a5a3a5c6a6b7c8d9e0f1a2b3c4d5e6f7a8b
```

**Format :**
- Une ligne = un secret
- Lignes vides sont ignorées
- Détection automatique du format

## Étape 4 : Builder et lancer

```bash
# Nettoyer le projet
./gradlew clean

# Builder en mode debug
./gradlew assembleDebug

# Installer sur l'émulateur/périphérique
adb install app/build/outputs/apk/debug/app-debug.apk

# Ou directement depuis Android Studio
# Bouton "Run" (Shift+F10)
```

## Étape 5 : Tester les fonctionnalités

### Test 1 : Import de fichier
1. Lancez l'application
2. Cliquez sur "Importer"
3. Sélectionnez votre fichier de test
4. Vérifiez que les adresses sont générées

### Test 2 : Synchronisation
1. Cliquez sur "Synchroniser"
2. Observez la progression
3. Vérifiez les logs avec `adb logcat`

### Test 3 : Rotation des clés API
1. Ajoutez plusieurs clés API
2. Simulez un rate limit (erreur 429)
3. Vérifiez que la clé suivante est utilisée

## Logs et Debugging

### Voir les logs :

```bash
adb logcat -s MultiBlockchain
```

### Filtrer par tag :

```bash
# Timber logs
adb logcat -s Timber

# Worker logs
adb logcat -s WMWorker
```

## Résolution de problèmes

### Problème : Wallet Core ne se compile pas

**Solution :**
- Vérifiez que vos credentials GitHub sont corrects
- Essayez de sync Gradle : File > Sync Project with Gradle Files

### Problème : Erreur 401/403 avec Covalent

**Solution :**
- Vérifiez que votre clé API est valide
- Attendez quelques minutes après la création d'une nouvelle clé

### Problème : WorkManager ne démarre pas

**Solution :**
- Vérifiez les permissions dans AndroidManifest.xml
- Assurez-vous que la connexion réseau est active

## Prochaines étapes

Une fois la configuration terminée :

1. ✅ Importez vos premiers secrets
2. ✅ Ajoutez vos clés Covalent
3. ✅ Lancez la synchronisation
4. ✅ Consultez les soldes
5. 🔄 Implémentez les transferts (Phase 4)

---

**Besoin d'aide ?** Consultez le README.md principal ou ouvrez une issue.
