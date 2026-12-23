plugins {
    id("module-java")
}

dependencies {
    implementation(projects.socialCommon)

    compileOnly(projects.identicaApi)
    compileOnly(libs.bungeecord)
}

tasks.named<ProcessResources>("processResources") {
    val version = project.version.toString()
    inputs.property("version", version)
    filesMatching("bungee.yml") {
        expand("version" to version)
    }
}
