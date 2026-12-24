plugins {
    id("taerra.java-conventions")
    `java-library`
    alias(libs.plugins.fabric.loom)
}

base {
    archivesName = "taerra-core"
}

loom { serverOnlyMinecraftJar() }

configurations.consumable("pluginBundle") {
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named("taerra-plugin-bundle"))
    }
    outgoing {
        artifact(tasks.compileJava.flatMap { it.destinationDirectory })
        artifact(tasks.processResources.map { it.destinationDir })
    }
}

configurations.consumable("testSupport") {
    attributes {
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named("taerra-test-support"))
    }
    outgoing { artifact(tasks.compileTestJava.flatMap { it.destinationDirectory }) }
}

dependencies {
    minecraft(libs.minecraft)
    compileOnly(libs.adventure.api)
    compileOnly(libs.adventure.plain)
    compileOnly(libs.jetbrains.annotations)
    compileOnly(libs.worldedit.core) { isTransitive = false }
    compileOnlyApi(libs.chunky.common) { isTransitive = false }
    compileOnlyApi(libs.chunkyborder.common) { isTransitive = false }
    compileOnlyApi(libs.luckperms.api)
    implementation(libs.caffeine)
    implementation(libs.jackson.databind)
    implementation(libs.javalin.core)
    implementation(libs.snakeyaml)
    implementation(libs.sadu.datasource)
    implementation(libs.sadu.queries)
    implementation(libs.sadu.mariadb)
    implementation(libs.mariadb.client)
    testImplementation(libs.adventure.api)
    testImplementation(libs.adventure.plain)
    testCompileOnly(libs.jetbrains.annotations)
    testImplementation(libs.junit.launcher)
    testImplementation(libs.testcontainers.mariadb)
    testImplementation(libs.testcontainers.mysql)
    testImplementation(libs.testcontainers.junit)
    testRuntimeOnly(libs.mysql.connector)
}

val webInstall =
    tasks.register<Exec>("webInstall") {
        description = "Installs the tools that lint and test the web map"
        inputs
            .files("package.json", "package-lock.json")
            .withPathSensitivity(PathSensitivity.RELATIVE)
        outputs.dir("node_modules")
        commandLine("npm", "ci", "--no-audit", "--no-fund")
    }

val webCheck =
    tasks.register<Exec>("webCheck") {
        group = "verification"
        description = "Lints the web map and runs its tests"
        dependsOn(webInstall)
        inputs
            .files(
                fileTree("src/main/resources/web/js"),
                fileTree("src/test/js"),
                fileTree("src/test/resources/contracts"),
                "eslint.config.js",
                "package.json",
            )
            .withPathSensitivity(PathSensitivity.RELATIVE)
        val passed = layout.buildDirectory.file("web-check/passed")
        outputs.file(passed)
        commandLine("npm", "run", "check")
        doLast { passed.get().asFile.writeText("") }
    }

tasks {
    check { dependsOn(webCheck) }

    test {
        inputs
            .dir(rootProject.layout.projectDirectory.dir("mod/src/main/java"))
            .withPropertyName("modSources")
            .withPathSensitivity(PathSensitivity.RELATIVE)
    }
}
