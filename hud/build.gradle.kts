plugins {
    id("java-library")
    kotlin("jvm")
}

repositories { mavenCentral() }

tasks.withType<JavaCompile> { options.release.set(21) }

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile> {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21) }
}

dependencies {
    compileOnlyApi("net.kyori:adventure-api:5.2.0")
    implementation("com.google.code.gson:gson:2.15.0")
    testImplementation("net.kyori:adventure-api:5.2.0")
    testImplementation(kotlin("test"))
}

tasks.processResources { from("contract/metrics-v1.json") { into("gg/grounds/hud") } }
