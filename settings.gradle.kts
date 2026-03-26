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
        maven {
            url = uri("https://github.com/trustwallet/wallet-core/packages")
            credentials {
                username = "YOUR_USERNAME"
                password = "YOUR_GITHUB_TOKEN"
            }
        }
    }
}

rootProject.name = "MultiBlockchain"
include(":app")
 