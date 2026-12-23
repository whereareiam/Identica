plugins {
    id("module-addon")
}

dependencies {
    api(projects.dialogsApi)

    testImplementation(projects.featureVerificationApi)
    testImplementation(projects.identicaCommon)
    testImplementation(projects.providerCredentialApi)
    testImplementation(testFixtures(projects.identicaCommon))
    testImplementation(libs.semantica.source.file)
}

toolkitPublish {
    artifactId.set("dialogs-common")
}
