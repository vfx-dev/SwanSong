import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import com.gtnewhorizons.retrofuturagradle.MinecraftExtension
import com.gtnewhorizons.retrofuturagradle.mcp.JSTTransformerTask
import com.gtnewhorizons.retrofuturagradle.mcp.ReobfuscatedJar
import com.gtnewhorizons.retrofuturagradle.minecraft.RunMinecraftTask
import xyz.wagyourtail.jvmdg.gradle.task.DowngradeJar
import xyz.wagyourtail.jvmdg.gradle.task.ShadeJar

plugins {
    java
}

apply<com.gtnewhorizons.retrofuturagradle.UserDevPlugin>()
apply(plugin = "xyz.wagyourtail.jvmdowngrader")
apply(plugin = "com.gradleup.shadow")

base {
    archivesName = "swansong-mc1.12.2"
}

configure<MinecraftExtension> {
    mcVersion = "1.12.2"
    mcpMappingChannel = "stable"
    mcpMappingVersion = "39"
    username = "Developer"
}

val applem = System.getProperty("os.name").startsWith("Mac") && System.getProperty("os.arch") == "aarch64"

java.toolchain {
    languageVersion = JavaLanguageVersion.of(8)
    if (applem) {
        vendor = JvmVendorSpec.AZUL
    }
}

if (applem) {
    repositories {
        exclusiveContent {
            forRepository {
                ivy("https://github.com/MinecraftMachina/Java-Objective-C-Bridge/releases/download/") {
                    patternLayout { artifact("[revision]/[module]-1.1.[ext]") }
                    metadataSources { artifact() }
                }
            }
            filter { includeVersion("ca.weblite", "java-objc-bridge", "1.1.0-mmachina.1") }
        }
    }
    configurations.configureEach {
        resolutionStrategy.dependencySubstitution {
            substitute(module("net.java.dev.jna:jna")).using(module("net.java.dev.jna:jna:5.13.0"))
            substitute(module("ca.weblite:java-objc-bridge")).using(module("ca.weblite:java-objc-bridge:1.1.0-mmachina.1"))
        }
    }
}

repositories {
    maven("https://maven.cleanroommc.com") {
        content { includeGroup("zone.rong") }
    }
    maven("https://maven.wagyourtail.xyz/releases") {
        content { includeModule("xyz.wagyourtail.jvmdowngrader", "jvmdowngrader-java-api") }
    }
}

val embed = configurations.create("embed") {
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
    }
}

dependencies {
    embed(project(":gl"))
    embed("org.joml:joml:1.10.8") { isTransitive = false }
    embed("it.unimi.dsi:fastutil-core:8.5.16")
    compileOnly(project(":gl"))
    compileOnly("org.jetbrains:annotations:26.1.0")
    compileOnly("org.joml:joml:1.10.8")
    implementation("zone.rong:mixinbooter:10.5")
    annotationProcessor("zone.rong:mixinbooter:10.5") { isTransitive = false }
    annotationProcessor("org.ow2.asm:asm-debug-all:5.2")
    annotationProcessor("com.google.guava:guava:24.1.1-jre")
    annotationProcessor("com.google.code.gson:gson:2.8.6")
}

val mixinDir = layout.buildDirectory.dir("tmp/mixins")
val mixinSrg = mixinDir.map { it.file("mixins.srg") }
val mixinRefMap = mixinDir.map { it.file("mixins.swansong.refmap.json") }

tasks.named<JSTTransformerTask>("applyJST") {
    accessTransformerFiles.from("src/main/resources/META-INF/swansong_at.cfg")
}

tasks.compileJava {
    javaCompiler = javaToolchains.compilerFor { languageVersion = JavaLanguageVersion.of(25) }
    options.release = 25
    outputs.dir(mixinDir)
    val reobfSrg = tasks.named<ReobfuscatedJar>("reobfJar").flatMap { it.srg }
    val outSrg = mixinSrg
    val refMap = mixinRefMap
    options.compilerArgumentProviders.add(CommandLineArgumentProvider {
        listOf("-AreobfSrgFile=${reobfSrg.get().asFile}",
               "-AoutSrgFile=${outSrg.get().asFile}",
               "-AoutRefMapFile=${refMap.get().asFile}")
    })
}

tasks.jar {
    manifest {
        attributes["FMLCorePlugin"] = "com.ventooth.swansong.forge1122.SwanSongCore"
        attributes["FMLCorePluginContainsFMLMod"] = "true"
        attributes["ForceLoadAsMod"] = "true"
        attributes["FMLAT"] = "swansong_at.cfg"
    }
}

val shadowJar = tasks.named<ShadowJar>("shadowJar") {
    configurations = setOf(embed)
    relocate("it.unimi.dsi.fastutil", "com.ventooth.swansong.forge1122.fastutil")
    exclude("module-info.class", "META-INF/versions/**", "META-INF/maven/**", "META-INF/*.kotlin_module")
}

tasks.named<DowngradeJar>("downgradeJar") {
    inputFile = shadowJar.flatMap { it.archiveFile }
}

val shadeDowngradedApi = tasks.named<ShadeJar>("shadeDowngradedApi") {
    shadePath = "com/ventooth/swansong/forge1122/jvmdg"
}

tasks.named<ReobfuscatedJar>("reobfJar") {
    extraSrgFiles.from(mixinSrg)
    @Suppress("UNCHECKED_CAST")
    setInputJarFromTask(shadeDowngradedApi as TaskProvider<org.gradle.jvm.tasks.Jar>)
}

afterEvaluate {
    tasks.withType<RunMinecraftTask>().matching { !it.name.contains("Obf") }.configureEach {
        classpath = classpath.minus(files(tasks.jar, shadowJar))
        classpath(shadeDowngradedApi)
        jvmArgs("-Dmixin.env.disableRefMap=true")
    }
}

tasks.processResources {
    dependsOn(tasks.compileJava)
    from(mixinRefMap)
    val modVersion = project.version.toString()
    inputs.property("version", modVersion)
    filesMatching("mcmod.info") {
        expand("modVersion" to modVersion)
    }
}
