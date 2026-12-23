plugins {
    id("module-java")
}

dependencies {
    implementation(projects.socialCommon)

    compileOnly(projects.identicaApi)
    compileOnly(libs.velocity)

    annotationProcessor(libs.velocity)
}
