import java.util.Properties

val localProperties = Properties().also { props ->
    rootDir.resolve("local.properties").takeIf { it.exists() }?.inputStream()?.use { props.load(it) }
}

pluginManagement {
    val mavenCentralMirror: String by settings
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        maven(mavenCentralMirror)
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    val mavenCentralMirror: String by settings
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven(mavenCentralMirror)
        mavenCentral()
        // karoo-ext from GitHub Packages (public but always requires authentication)
        maven {
            url = uri("https://maven.pkg.github.com/hammerheadnav/karoo-ext")
            credentials {
                username = localProperties["gpr.user"] as? String ?: System.getenv("USERNAME")
                password = localProperties["gpr.key"] as? String ?: System.getenv("TOKEN")
            }
        }
        // karoo-headwind's client library for its weather service, same credentials
        maven {
            url = uri("https://maven.pkg.github.com/timklge/karoo-headwind")
            credentials {
                username = localProperties["gpr.user"] as? String ?: System.getenv("USERNAME")
                password = localProperties["gpr.key"] as? String ?: System.getenv("TOKEN")
            }
        }

        // karoo-ext-testing, test-only
        exclusiveContent {
            forRepository { maven("https://jitpack.io") }
            filter { includeGroup("com.github.nikosavola.karoo-ext-testing") }
        }
    }
}

rootProject.name = "barberfish"
include(":app")
