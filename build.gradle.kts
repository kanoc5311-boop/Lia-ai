// AGP 9 compiles Kotlin itself, so org.jetbrains.kotlin.android is deliberately not applied.
// The Compose compiler plugin version must match the Kotlin version bundled with AGP.
plugins {
    id("com.android.application") version "9.0.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}
