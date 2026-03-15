import org.jetbrains.kotlin.gradle.dsl.ExplicitApiMode

plugins {
    alias(libs.plugins.kotlin.jvm)
}

group = "com.grappenmaker.jasm-runtime"
version = "0.1"

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.jasm)
    implementation(libs.asm)
}

kotlin {
    jvmToolchain(11)
    compilerOptions {
        explicitApi = ExplicitApiMode.Warning
    }
}