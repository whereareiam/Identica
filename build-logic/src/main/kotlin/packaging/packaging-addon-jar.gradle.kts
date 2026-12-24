import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.gradle.jvm.tasks.Jar

// An addon's plugin jar: a plugin of its own that loads after Identica and uses Identica's classes, so it carries
// only the addon's modules. The classes that say how a config file is read name Jackson, which Identica loads under a
// name of its own, so that name is the only one changed; its platform annotations, such as Velocity's @Inject, have to
// keep their names.
plugins {
    id("module-java")
    id("com.gradleup.shadow")
}

configurations.named("runtimeClasspath") {
    exclude(group = "me.whereareiam", module = "attache-common")
}

tasks.withType<ShadowJar>().configureEach {
    archiveClassifier.set("")
    mergeServiceFiles()
    relocate("com.fasterxml.jackson", "me.whereareiam.identica.library.jackson")

    val defaultDestination = rootProject.layout.buildDirectory.dir("libs")
    if (providers.gradleProperty("output").isPresent) {
        destinationDirectory.set(file(providers.gradleProperty("output").get()))
    } else {
        destinationDirectory.set(defaultDestination)
    }
}

tasks.named<Jar>("jar").configure {
    dependsOn(tasks.named("shadowJar"))
}
