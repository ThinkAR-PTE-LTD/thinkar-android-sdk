// The ThinkARKit sample app. It resolves ThinkARKit from maven.thinkar.com, as your app does.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
        maven {
            url = uri("https://maven.thinkar.com")
            content { includeGroup("com.thinkar") }
        }
    }
}

rootProject.name = "thinkar-android-sample"
