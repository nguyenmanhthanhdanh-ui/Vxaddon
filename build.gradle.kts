
plugins {
    alias(libs.plugins.fabric.loom)
}

val archivesBaseName = providers.gradleProperty("archives_base_name").get()
val mavenGroup = providers.gradleProperty("maven_group").get()

base {
    archivesName = archivesBaseName
}

version = libs.versions.mod.version.get()
group = mavenGroup

repositories {
    maven {
        name = "meteor-maven"
        url = uri("https://maven.meteordev.org/releases")
    }

    maven {
        name = "meteor-maven-snapshots"
        url = uri("https://maven.meteordev.org/snapshots")
    }
}

dependencies {
    // Minecraft
    minecraft(libs.minecraft)

    // Mojang Mappings
    mappings(loom.officialMojangMappings())

    // Fabric Loader
    modImplementation(libs.fabric.loader)

    // Meteor Client
    modImplementation(libs.meteor.client)
}

java {
    toolchain {
        languageVersion.set(
            JavaLanguageVersion.of(libs.versions.jdk.get().toInt())
        )
    }
}

fun toMinecraftCompat(version: String): String {
    val stable = Regex("""^(\d+)\.(\d+)(?:\.(\d+))?$""")

    stable.matchEntire(version)?.let {
        val (major, minor, patch) = it.destructured

        return if (patch.isNotEmpty()) {
            "~$major.$minor.$patch"
        } else {
            "~$major.$minor"
        }
    }

    return version
}

tasks {
    processResources {
        val propertyMap = mapOf(
            "version" to project.version,
            "minecraft_version" to toMinecraftCompat(
                libs.versions.minecraft.get()
            ),
            "jdk_version" to libs.versions.jdk.get()
        )

        inputs.properties(propertyMap)

        filesMatching("fabric.mod.json") {
            expand(propertyMap)
        }
    }

    jar {
        inputs.property("archivesName", archivesBaseName)

        val licenseName = "LICENSE_$archivesBaseName"

        from("LICENSE") {
            rename("LICENSE", licenseName)
        }
    }

    withType<JavaCompile>().configureEach {
        options.compilerArgs.addAll(
            listOf(
                "-Xlint:deprecation",
                "-Xlint:unchecked"
            )
        )
    }
}
