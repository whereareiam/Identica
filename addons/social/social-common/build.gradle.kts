plugins {
    id("module-addon")
    `java-test-fixtures`
}

// Identica supplies its API and the libraries behind it at runtime: the addon compiles against them and never ships
// them.
dependencies {
    compileOnlyApi(projects.featureVerificationApi)
    compileOnlyApi(projects.identicaAdapterDatabaseApi)
    compileOnlyApi(projects.identicaApi)

    compileOnly(libs.cloud.annotations)
    compileOnly(libs.dialectica)
    compileOnly(libs.dialectica.adapter.jdbi)
    compileOnly(libs.strata.adapter.database)

    annotationProcessor(libs.dialectica.processor)

    // A bot that speaks the protocol, for these tests and the live ones.
    testFixturesImplementation(projects.identicaApi)

    testImplementation(projects.featureVerificationApi)
    testImplementation(projects.identicaAdapterDatabaseCommon)
    testImplementation(testFixtures(projects.identicaAdapterDatabaseCommon))
    testImplementation(projects.identicaCommon)
    testImplementation(testFixtures(projects.identicaCommon))
    testImplementation(libs.dialectica)
    testImplementation(libs.dialectica.adapter.jdbi)
    testImplementation(libs.jdbi.core)
}

toolkitPublish {
    artifactId.set("social-common")
}
