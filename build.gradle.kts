import proguard.gradle.ProGuardTask
import net.fabricmc.loom.task.RemapJarTask
import org.gradle.jvm.tasks.Jar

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

// ProGuard runs on the named (development) JAR first. Loom then remaps
// that obfuscated JAR to Fabric's intermediary namespace.
val namedObfuscatedJar = layout.buildDirectory.file(
    "tmp/${archivesBaseName}-${project.version}-obfuscated-named.jar"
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
        dependsOn("jar")

        // Obfuscate the named JAR so its references match compileClasspath.
        injars(named<Jar>("jar").get().archiveFile)
        outjars(namedObfuscatedJar.get().asFile)

        // Compile dependencies are in the same named namespace as the input JAR.
        libraryjars(configurations.compileClasspath.get())

        // Java 21 core APIs (Object, String, Enum, Class, java.util, etc.).
        // Pass the JMOD as a File so ProGuard receives the actual module path.
        // The JMOD filter syntax previously used caused ProGuard to miss these classes.
        libraryjars(file("${System.getProperty("java.home")}/jmods/java.base.jmod"))

                configuration(file("proguard-rules.pro"))
    }

    // Remap the ProGuard output to Fabric intermediary namespace.
    register<RemapJarTask>("remapObfuscatedJar") {
        dependsOn("obfuscateJar")

        inputFile.set(namedObfuscatedJar)
        archiveClassifier.set("obfuscated")
    }

    // Make the normal build produce the obfuscated JAR too.
    build {
        dependsOn("remapObfuscatedJar")
    }
}
