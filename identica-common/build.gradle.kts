import me.whereareiam.attache.plugin.gradle.extension.AttacheExtension

plugins {
    id("module-java")
    `java-test-fixtures`
    alias(libs.plugins.attache)
}

dependencies {
    implementation(libs.attache.standalone)
    attache(libs.guice)
    attache(libs.configura)
    attache(libs.configura.feature.extension)
    attache(libs.configura.feature.postprocess)
    attache(libs.configura.feature.polymorphic)
    attache(libs.commandant)
    attache(libs.keystone.common)
    attache(libs.semantica.common)
    attache(libs.semantica.configura)
    attache(libs.semantica.syntax.icu)
    attache(libs.semantica.source.file)
    attache(libs.strata)
    attache(libs.strata.adapter.configura)

    compileOnly(projects.identicaAdapterDatabaseApi)
    compileOnly(libs.keystone.common)
    compileOnly(libs.keystone.platform.common)
    compileOnly(libs.semantica.common)
    compileOnly(libs.semantica.configura)
    compileOnly(libs.semantica.syntax.icu)
    compileOnly(libs.semantica.source.file)
    compileOnly(libs.strata)
    compileOnly(libs.strata.adapter.configura)

    // A data directory under test, and the configuration directories earlier versions of Identica left, for the
    // configuration migrations of the core and of the features. Identica's texts without a proxy.
    testFixturesApi(projects.identicaApi)
    testFixturesApi(libs.annotations)
    testFixturesApi(libs.bundles.adventure)
    testFixturesApi(libs.configura)
    testFixturesApi(libs.keystone.api)
    testFixturesApi(libs.semantica.api)
    testFixturesApi(libs.strata)
    testFixturesApi(libs.strata.adapter.configura)
    testFixturesImplementation(libs.commandant)
    testFixturesImplementation(libs.guice)
    testFixturesImplementation(libs.keystone.common)
    testFixturesImplementation(libs.keystone.platform.common)
    testFixturesImplementation(libs.mockito.core)
    testFixturesImplementation(libs.semantica.common)
    testFixturesImplementation(libs.semantica.format.adventure.v4)
    testFixturesImplementation(libs.semantica.source.file)
    testFixturesImplementation(libs.semantica.syntax.icu)

    testImplementation(projects.identicaAdapterDatabaseApi)
    testImplementation(libs.semantica.configura)
    testImplementation(libs.semantica.source.file)
    testImplementation(libs.commandant)
    testImplementation(libs.strata)
    testImplementation(libs.strata.adapter.configura)
}

extensions.configure<AttacheExtension>("attache") {
    // The bundle shades Jackson and SnakeYAML under these names, so every library refers to them by them.
    relocate("com{}fasterxml{}jackson", "me.whereareiam.identica.library.jackson")
    relocate("org{}yaml{}snakeyaml", "me.whereareiam.identica.library.snakeyaml")

    library(libs.guice) {
        relocate("com{}google{}inject", "me.whereareiam.identica.library.guice")
        relocate("com{}google{}common", "me.whereareiam.identica.library.guava")
    }
}
