import java.io.IOException
import java.net.Socket
import java.time.Duration

plugins {
    id("taerra.java-conventions")
    alias(libs.plugins.fabric.loom)
}

base {
    archivesName = "taerra-fabric"
}

tasks.withType<AbstractArchiveTask>().configureEach {
    archiveVersion = project.extra["jarVersion"] as String
}

repositories {
    maven("https://maven.terraformersmc.com/releases/")
    maven("https://api.modrinth.com/maven") { mavenContent { includeGroup("maven.modrinth") } }
}

loom {
    accessWidenerPath = file("src/main/resources/taerra.classtweaker")
    mods {
        register("taerra") {
            sourceSet(sourceSets.main.get())
            sourceSet("main", project(":core"))
            dependency(dependencies.create(project(":api")))
        }
    }
}

val bundled =
    configurations.create("bundled") {
        isCanBeConsumed = false
        attributes {
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named("taerra-plugin-bundle"))
        }
    }

val serverLibraries =
    configurations.create("serverLibraries") {
        isCanBeConsumed = false
        attributes { attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME)) }
        exclude("org.slf4j")
        exclude("org.ow2.asm")
        exclude("com.google.code.gson")
        exclude("org.jetbrains", "annotations")
        exclude("org.jspecify")
        exclude("com.google.errorprone")
    }

dependencies {
    minecraft(libs.minecraft)
    implementation(libs.fabric.loader)
    implementation(libs.fabric.api)
    compileOnly(libs.modmenu)
    compileOnly(libs.vanish.fabric)
    compileOnly(libs.worldedit.fabric)
    localRuntime(libs.modmenu)
    implementation(project(":core"))
    bundled(project(":api"))
    bundled(project(":core"))
    implementation(libs.adventure.api)
    implementation(libs.adventure.plain)
    implementation(libs.adventure.gson)
    serverLibraries(project(":core"))
    serverLibraries(libs.adventure.api)
    serverLibraries(libs.adventure.plain)
    serverLibraries(libs.adventure.gson)
}

configurations.named("include") {
    dependencies.addAllLater(
        provider {
            serverLibraries.incoming.artifacts.artifacts
                .map { it.id.componentIdentifier }
                .filterIsInstance<ModuleComponentIdentifier>()
                .map { project.dependencies.create("${it.group}:${it.module}:${it.version}") }
        }
    )
}

tasks.jar { from(bundled) }

tasks.test {
    inputs
        .dir(rootProject.layout.projectDirectory.dir("core/src/test/resources/contracts"))
        .withPropertyName("contracts")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.processResources {
    val version = project.version.toString()
    val minecraft = libs.versions.minecraft.get()
    inputs.property("version", version)
    inputs.property("minecraft", minecraft)
    filesMatching("fabric.mod.json") {
        expand("version" to version, "minecraft" to minecraft)
    }
}

if (gradle.startParameter.taskNames.any { it.removePrefix(":") == "runDev" }) {
    tasks.named<JavaExec>("runClient") {
        args("--quickPlayMultiplayer", "localhost:25565", "--username", "TaerraDev")
        doFirst {
            val deadline = System.nanoTime() + Duration.ofMinutes(5).toNanos()
            while (System.nanoTime() < deadline) {
                try {
                    Socket("localhost", 25565).close()
                    return@doFirst
                } catch (_: IOException) {
                    Thread.sleep(1000)
                }
            }
        }
    }
}
