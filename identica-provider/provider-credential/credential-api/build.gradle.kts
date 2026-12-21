plugins {
    id("module-api")
}

group = "me.whereareiam.identica.provider"

dependencies {
    api(projects.featureVerificationApi)
    api(projects.identicaApi)
}

toolkitPublish {
    artifactId.set("credential-api")
}
