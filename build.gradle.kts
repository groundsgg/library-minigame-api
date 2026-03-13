plugins { id("gg.grounds.base-conventions") version "0.3.2" }

allprojects {
    group = "gg.grounds"
    version = findProperty("versionOverride")?.toString() ?: "0.1.0-SNAPSHOT"
}

subprojects {
    afterEvaluate {
        if (!pluginManager.hasPlugin("maven-publish")) {
            apply(plugin = "maven-publish")
        }

        configure<PublishingExtension> {
            repositories {
                maven {
                    name = "GitHubPackages"
                    url = uri("https://maven.pkg.github.com/groundsgg/${rootProject.name}")
                    credentials {
                        username = System.getenv("GITHUB_ACTOR")
                        password = System.getenv("GITHUB_TOKEN")
                    }
                }
            }

            if (publications.findByName("java") == null) {
                publications {
                    create<MavenPublication>("java") {
                        from(components["java"])
                        artifactId = rootProject.name + "-" + project.name
                    }
                }
            } else {
                publications.withType<MavenPublication> {
                    artifactId = rootProject.name + "-" + project.name
                }
            }
        }
    }
}
