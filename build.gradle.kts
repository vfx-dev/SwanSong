plugins {
    id("com.falsepattern.fpgradle-mc") version "4.1.0" apply false
}

subprojects {
    group = "com.ventooth"
    if (name != "forge1710") {
        apply<com.falsepattern.fpgradle.module.git.GitPlugin>()
    }
}

listOf("uniforms", "shaderpack", "gl").forEach { module ->
    project(":$module") {
        apply(plugin = "java-library")
        apply(plugin = "maven-publish")
        apply<com.falsepattern.fpgradle.module.lombok.FPLombokPlugin>()

        configure<JavaPluginExtension> {
            withSourcesJar()
        }

        configure<PublishingExtension> {
            publications.create<MavenPublication>("maven") {
                artifactId = "swansong-$module"
                from(components["java"])
            }
            repositories.maven("https://mvn.ventooth.com/releases") {
                name = "venmaven"
                credentials {
                    username = System.getenv("MAVEN_DEPLOY_USER")
                    password = System.getenv("MAVEN_DEPLOY_PASSWORD")
                }
            }
        }
    }
}
