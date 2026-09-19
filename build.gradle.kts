plugins {
    alias(libs.plugins.fabric.loom)
}

val modId: String = providers.gradleProperty("mod_id").get()
val modName: String = providers.gradleProperty("mod_name").get()

version = providers.gradleProperty("mod_version").get()

base {
    archivesName.set(providers.gradleProperty("archives_base_name"))
}

repositories {
    mavenCentral()
    flatDir {
        dirs("libs")
    }
}

loom {
    accessWidenerPath.set(file("src/main/resources/lookstar.accesswidener"))

    mods {
        create(modId) {
            sourceSet(sourceSets.main.get())
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:${libs.versions.minecraft.version.get()}")
    mappings(loom.officialMojangMappings())
    modImplementation(libs.fabric.loader)

    implementation(libs.discord.rpc)
    include(libs.discord.rpc)

    implementation(libs.media.player.info)
    include(libs.media.player.info)

    compileOnly(libs.jetbrains.annotations)
}

java {
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(libs.versions.java.get().toInt())
}

tasks.processResources {
    val props = mapOf(
        "mod_id" to modId,
        "mod_name" to modName,
        "version" to version.toString(),
        "loader_version" to libs.versions.fabric.loader.get(),
        "minecraft_dependency" to libs.versions.minecraft.dependency.get(),
        "java_version" to libs.versions.java.get()
    )

    inputs.properties(props)
    filteringCharset = "UTF-8"

    filesMatching("fabric.mod.json") {
        expand(props)
    }
}

tasks.jar {
    from(layout.projectDirectory.file("LICENSE.txt")) {
        rename { "${it}_${project.name}" }
    }
}