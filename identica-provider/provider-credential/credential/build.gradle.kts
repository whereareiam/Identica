import org.gradle.jvm.tasks.Jar

plugins {
    id("packaging-provider-jar")
}

dependencies {
    implementation(projects.providerCredentialApi)
    implementation(projects.providerCredentialCommon)
    implementation(projects.providerCredentialCryptographyArgon2)
    implementation(projects.providerCredentialCryptographyBcrypt)
    implementation(projects.providerCredentialCryptographyCommon)
    implementation(projects.providerCredentialCryptographySha)
    implementation(projects.providerCredentialDatabase)

    compileOnly(projects.featureRecognitionApi)
    compileOnly(projects.featureSentinelApi)
    compileOnly(projects.featureVerificationApi)

    testImplementation(projects.featureRecognitionApi)
    testImplementation(projects.featureSentinelApi)
    testImplementation(projects.featureVerificationApi)
    testImplementation(projects.providerCredentialApi)
    testImplementation(projects.identicaCommon)
    testImplementation(testFixtures(projects.identicaCommon))
}

tasks.named<Jar>("shadowJar").configure {
    archiveBaseName.set("Credential")
    archiveClassifier.set("")
}
