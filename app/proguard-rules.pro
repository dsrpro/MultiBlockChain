# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.

# Pour plus de détails, consultez
# http://developer.android.com/guide/developing/tools/proguard.html

# Si votre projet utilise WebView, décommentez ce qui suit:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Pour les projets utilisant des bibliothèques tierces, consultez
# https://github.com/KeepSafe/ProGuard

# Wallet Core - Garder les classes natives
-keep class wallet.core.java.** { *; }
-keep class com.trustwallet.core.** { *; }
-dontwarn wallet.core.java.**

# Covalent API - Garder les modèles de données
-keep class com.DsrPro.multiblockchain.data.api.** { *; }
-keepclassmembers class com.DsrPro.multiblockchain.data.api.** { *; }

# Gson - Garder les champs pour la sérialisation
-keepAttributes Signature
-keepAttributes *Annotation*
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# Room - Garder les entités et DAOs
-keep class com.DsrPro.multiblockchain.data.local.** { *; }
-keepclassmembers class com.DsrPro.multiblockchain.data.local.** { *; }

# Hilt - Injection de dépendances
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ComponentSupplier { *; }

# Kotlin Coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# Timber - Logging
-keep class timber.log.** { *; }

# EncryptedSharedPreferences
-keep class androidx.security.crypto.** { *; }

# WorkManager
-keep class androidx.work.** { *; }

# Retrofit
-keepattributes RuntimeVisibleAnnotations
-keep class retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

# Kotlin
-keep class kotlin.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings {
    <fields>;
}
-keepclassmembers class kotlin.Metadata {
    public <methods>;
}

# Conserver les identifiants stables pour Room
-keepclassmembers,allowobfuscation,allowshrinking class * extends androidx.room.RoomDatabase {
    <methods>;
}

# Empêcher l'obfuscation des méthodes générées par KSP
-keep class **$$Companion { *; }
-keepclassmembers class ** {
    public static ** Companion;
}
