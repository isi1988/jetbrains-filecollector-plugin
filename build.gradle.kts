plugins {
    id("org.jetbrains.intellij") version "1.17.4"
    kotlin("jvm") version "1.9.24"
    id("java")
}

group = "uk.team21"
version = "1.0.0"

repositories {
    mavenCentral()
}

intellij {
    type.set("IC")
    version.set("2024.1")
    plugins.set(listOf())
}

kotlin {
    jvmToolchain(17)
}

tasks {
    patchPluginXml {
        sinceBuild.set("241")
        untilBuild.set("252.*")
        changeNotes.set("v1.3.0: Fixed file chooser dialog not showing up for directory selection")
    }
}
