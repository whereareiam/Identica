plugins {
    id("packaging-platform-jar")
    alias(libs.plugins.attache)
}

platform {
    name.set("VELOCITY")
    descriptors.add("velocity-plugin.json")
}

dependencies {
    testImplementation(libs.jdbi.core)
    testImplementation(libs.jdbi.sqlobject)
    testImplementation(libs.dialectica.bundle)
    testImplementation(libs.dialectica.adapter.jdbi)
    testImplementation(projects.identicaAdapterDatabaseApi)
    testImplementation(libs.commandant)
    testImplementation(libs.semantica.configura)
    testImplementation(libs.semantica.source.file)
    testImplementation(libs.keystone.platform.velocity)
    testImplementation(libs.velocity)
    testImplementation(libs.cloud.velocity)
    // Identica keeps the version of each configuration migration stream through Strata's Configura feature.
    testImplementation(libs.strata.adapter.configura)

    implementation(projects.platformVelocityApi)
    implementation(libs.statistica.platform.velocity) {
        capabilities { requireCapability("me.whereareiam:statistica-platform-velocity-bstats") }
    }
    implementation(libs.statistica.platform.velocity) {
        capabilities { requireCapability("me.whereareiam:statistica-platform-velocity-faststats") }
    }
    implementation(libs.attache.velocity)

    compileOnly(libs.keystone.platform.velocity)
    compileOnly(libs.semantica.common)
    compileOnly(libs.velocity)
    annotationProcessor(libs.velocity)

    testRuntimeOnly(libs.strata)
    testRuntimeOnly(libs.strata.adapter.configura)
    testRuntimeOnly(libs.strata.adapter.database)
    testRuntimeOnly(libs.strata.adapter.database.dialectica)
    testRuntimeOnly(libs.jedis)
    testRuntimeOnly(libs.hikaricp)
}

// The bundle jar carries the descriptors of every platform, so each platform loads its own libraries as a group.
attache {
    group("velocity") {
        library(libs.cloud.velocity)
        library(libs.keystone.platform.velocity)
    }
}
