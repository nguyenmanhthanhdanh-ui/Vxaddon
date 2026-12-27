import proguard.gradle.ProGuardTask

buildscript {
    repositories {
        mavenCentral()
    }
    dependencies {
        classpath("com.guardsquare:proguard-gradle:7.7.0")
    }
}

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
    mavenCentral()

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
    minecraft(libs.minecraft)
    mappings(loom.officialMojangMappings())
    modImplementation(libs.fabric.loader)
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

val obfuscatedJar = layout.buildDirectory.file(
    "libs/${archivesBaseName}-${project.version}-obfuscated.jar"
)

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

    register<ProGuardTask>("obfuscateJar") {
        dependsOn("remapJar")

        injars(named("remapJar").get().outputs.files)
        outjars(obfuscatedJar.get().asFile)

        // ProGuard must see Minecraft, Fabric, Meteor and Java APIs as libraries.
        libraryjars(configurations.compileClasspath.get())

        // Load Java API modules, but exclude module-info.class from every JMOD.
        // Tooling modules are omitted to avoid duplicate internal JDK classes.
        val jmods = fileTree("${System.getProperty("java.home")}/jmods") {
            include("java.*.jmod")
            include("jdk.unsupported.jmod")
        }
        jmods.files.sortedBy { it.name }.forEach { jmod ->
            libraryjars("${jmod.absolutePath}(!**.jar;!module-info.class)")
        }

        configuration(file("proguard-rules.pro"))
    }

    named("build") {
        dependsOn("obfuscateJar")
    }
}
