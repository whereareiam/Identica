import org.gradle.jvm.tasks.Jar

plugins {
    id("packaging-provider-jar")
}

dependencies {
    implementation(projects.providerPremiumApi)
    implementation(projects.providerPremiumPlatformBungeecord)
    implementation(projects.providerPremiumPlatformVelocity)

    compileOnly(projects.featureRecognitionApi)
    compileOnly(projects.featureVerificationApi)

    testImplementation(projects.featureRecognitionApi)
    testImplementation(projects.featureVerificationApi)
    testImplementation(projects.providerPremiumApi)
    testImplementation(projects.providerPremiumPlatformBungeecord)
    testImplementation(projects.providerPremiumPlatformVelocity)
    testImplementation(projects.identicaCommon)
    testImplementation(testFixtures(projects.identicaCommon))
}

tasks.named<Jar>("shadowJar").configure {
    archiveBaseName.set("Premium")
    archiveClassifier.set("")
}
