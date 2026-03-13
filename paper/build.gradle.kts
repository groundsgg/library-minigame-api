plugins { id("gg.grounds.paper-conventions") }

// paper-conventions disables the regular jar in favor of shadowJar.
// For a library consumed by other projects, we need the regular jar for compilation.
tasks.named<Jar>("jar") { enabled = true }

tasks.named<com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar>("shadowJar") {
    archiveClassifier.set("all")
}

dependencies { api(project(":core")) }
