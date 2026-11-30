pluginManagement {
    val pluginVersion = providers.gradleProperty("kensaPluginVersion")
    val optIn = listOf("kensaLocal", "kensaVersion", "kensaPluginVersion").any { providers.gradleProperty(it).isPresent }

    repositories {
        gradlePluginPortal()
        if (optIn) {
            mavenLocal()
            maven("https://central.sonatype.com/repository/maven-snapshots/") { mavenContent { snapshotsOnly() } }
        }
    }
    resolutionStrategy {
        eachPlugin {
            if (requested.id.id == "dev.kensa.gradle-plugin" && pluginVersion.isPresent) {
                useVersion(pluginVersion.get())
            }
        }
    }
}

val useLocalKensa = listOf("kensaLocal", "kensaVersion", "kensaPluginVersion")
    .any { providers.gradleProperty(it).isPresent }

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        if (useLocalKensa) {
            mavenLocal()
            maven("https://central.sonatype.com/repository/maven-snapshots/") { mavenContent { snapshotsOnly() } }
        }
    }
}

rootProject.name = "example-forked-tests"
