plugins {
    id("module-java")
    id("packaging-publication")
}

group = "me.whereareiam.identica"

dependencies {
    api(projects.identicaAdapterDatabaseApi)

    // The tables are Dialectica entities, their history Strata migrations, and the installer runs them on a Jdbi;
    // Identica provides all of them at runtime.
    compileOnlyApi(libs.dialectica)
    compileOnlyApi(libs.strata)
    compileOnlyApi(libs.strata.adapter.database)
    compileOnlyApi(libs.strata.adapter.database.dialectica)
    compileOnlyApi(libs.strata.adapter.database.jdbi)
    compileOnlyApi(libs.jdbi.core)

    annotationProcessor(libs.dialectica.processor)

    // The databases the schema is tested on, and the layouts earlier versions of Identica left.
    testImplementation(testFixtures(projects.identicaAdapterDatabaseCommon))
}

toolkitPublish {
    artifactId.set("database-schema")

    pom {
        description.set("Identica's core tables, their entities and Strata stream, and the installer that runs a schema's stream on a database")
        name.set("Identica Database Schema")
    }
}
