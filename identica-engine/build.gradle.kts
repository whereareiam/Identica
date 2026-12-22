plugins {
    id("module-java")
}

dependencies {
    testImplementation(projects.identicaCommon)
    testImplementation(testFixtures(projects.identicaCommon))
}
