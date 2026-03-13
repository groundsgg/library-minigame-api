plugins {
    id("java-library")
    kotlin("jvm")
}

repositories {
    mavenCentral()
}

tasks.withType<JavaCompile> { options.release.set(21) }

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21) }
}

dependencies {
    api("net.kyori:adventure-api:4.21.0")

    testImplementation(kotlin("test"))
}
