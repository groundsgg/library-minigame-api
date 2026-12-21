plugins { id("gg.grounds.minestom-conventions") }

// minestom-conventions targets a shadowed plugin distribution and provides Minestom
// (compileOnly — the host server supplies it at runtime). This module is consumed as a
// library, so re-enable the plain jar for downstream compilation, mirroring the paper module.
tasks.named<Jar>("jar") { enabled = true }

dependencies {
    api(project(":core"))
    compileOnly("net.minestom:minestom:2026.12.17a-26.4.1")
    implementation(project(":hud"))

    testImplementation(kotlin("test"))
    // Minestom is compileOnly via the convention, so the test source set needs it
    // explicitly to construct a standalone Scheduler.
    testImplementation("net.minestom:minestom:2026.12.17a-26.4.1")
}
