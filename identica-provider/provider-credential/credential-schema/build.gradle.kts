plugins {
    id("module-java")
    id("packaging-publication")
}

group = "me.whereareiam.identica"

dependencies {
    api(projects.identicaAdapterDatabaseApi)

    // The tables are Dialectica entities and their history Strata migrations; Identica provides both at runtime.
    compileOnlyApi(libs.dialectica)
    compileOnlyApi(libs.strata.adapter.database)
    compileOnlyApi(libs.strata.adapter.database.dialectica)

    annotationProcessor(libs.dialectica.processor)

    // The databases the schema is tested on, and the credential tables earlier versions of Identica left.
    testImplementation(testFixtures(projects.identicaAdapterDatabaseCommon))
    testImplementation(testFixtures(projects.providerCredentialDatabase))
}

toolkitPublish {
    artifactId.set("credential-schema")

    pom {
        description.set("The Credential provider's tables: their entities and the Strata stream that installs and upgrades them")
        name.set("Identica Credential Schema")
    }
}
