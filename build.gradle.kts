import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.gradle.api.tasks.compile.JavaCompile
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JavaLauncher
import org.gradle.api.provider.Provider
import java.time.LocalDate
import java.time.format.DateTimeFormatter

plugins {
    alias(libs.plugins.fabric.loom)
}

val modId: Provider<String> = providers.gradleProperty("mod_id")
val modName: Provider<String> = providers.gradleProperty("mod_name")
val modVersion: Provider<String> = providers.gradleProperty("mod_version")
val archivesBaseName: Provider<String> = providers.gradleProperty("archives_base_name")

val javaVersion: Int = libs.versions.java.get().toInt()
val javaLanguageVersion: JavaLanguageVersion = JavaLanguageVersion.of(javaVersion)

val projectJavaLauncher: Provider<JavaLauncher> = javaToolchains.launcherFor {
    languageVersion.set(javaLanguageVersion)
}

val loaderVersion: String = libs.versions.fabric.loader.get()
val minecraftDependency: String = libs.versions.minecraft.dependency.get()

val discordRpcDependency: String = "dev.firstdark:discord-rpc:${libs.versions.discord.rpc.get()}"
val mediaPlayerInfoDependency: String = "dev.redstones.mediaplayerinfo:media-player-info:${libs.versions.media.player.info.get()}"

version = modVersion.get()

base {
    archivesName.set(archivesBaseName)
}

repositories {
    mavenCentral()
    maven("https://maven.fabricmc.net/")
    flatDir {
        dirs("libs")
    }
}

loom {
    accessWidenerPath.set(file("src/main/resources/lookstar.accesswidener"))

    mods {
        create(modId.get()) {
            sourceSet(sourceSets.main.get())
        }
    }
}

dependencies {
    add("minecraft", "com.mojang:minecraft:${libs.versions.minecraft.version.get()}")
    add("mappings", loom.officialMojangMappings())
    add("modImplementation", libs.fabric.loader)

    implementation(discordRpcDependency)
    include(discordRpcDependency)

    implementation(mediaPlayerInfoDependency)
    include(mediaPlayerInfoDependency)

    compileOnly(libs.jetbrains.annotations)
}

java {
    toolchain {
        languageVersion.set(javaLanguageVersion)
    }
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    javaCompiler.set(
        javaToolchains.compilerFor {
            languageVersion.set(javaLanguageVersion)
        }
    )

    options.encoding = "UTF-8"
    options.release.set(javaVersion)

    options.isFork = true
    options.forkOptions.executable =
        javaToolchains.compilerFor {
            languageVersion.set(javaLanguageVersion)
        }.get().executablePath.asFile.absolutePath
}

tasks.withType<JavaExec>().configureEach {
    javaLauncher.set(projectJavaLauncher)
}

tasks.processResources {
    val props: Map<String, String> = mapOf(
        "mod_id" to modId.get(),
        "mod_name" to modName.get(),
        "version" to version.toString(),
        "loader_version" to loaderVersion,
        "minecraft_dependency" to minecraftDependency,
        "java_version" to libs.versions.java.get()
    )

    inputs.properties(props)
    filteringCharset = "UTF-8"

    filesMatching("fabric.mod.json") {
        expand(props)
    }
}

tasks.withType<JavaCompile>().configureEach {
    doFirst {
        val date = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
        val javaDirs = sourceSets.main.get().java.srcDirs

        javaDirs.forEach { dir ->
            if (dir.exists()) {
                fileTree(dir) {
                    include("**/*.java")
                }.forEach { file: File ->
                    val content = file.readText()
                    if (content.contains("@DATE@")) {
                        file.writeText(content.replace("@DATE@", date))
                    }
                }
            }
        }
    }
}

tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.jar {
    from(layout.projectDirectory.file("LICENSE.txt")) {
        rename { "${it}_${archivesBaseName.get()}" }
    }
}