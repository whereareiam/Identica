import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import java.util.zip.ZipFile

// A provider's jar: Identica loads it from its providers directory and hands it the API, the features and the
// database contracts, so the jar carries only the provider's own modules. A copy of Identica's modules would also
// bring their default texts, which would then hide the ones an administrator changed.
plugins {
    id("packaging-shaded-jar")
}

/** The folder of the provider's modules, such as identica-provider/provider-credential. */
val family = projectDir.parentFile

configurations.named("runtimeClasspath") {
    rootProject.subprojects
        .filter { it.name.startsWith("identica-") || it.name.startsWith("feature-") }
        .forEach { exclude(module = it.name) }
}

/** Identica's modules the provider is compiled against, whatever they are named. */
val provided = configurations.named("compileClasspath").map { classpath ->
    classpath.incoming.artifactView {
        componentFilter { it is ProjectComponentIdentifier && !rootProject.project(it.projectPath).projectDir.startsWith(family) }
    }.files
}

tasks.named<ShadowJar>("shadowJar").configure {
    inputs.files(provided).withPropertyName("identicaModules")

    doLast {
        val identica = provided.get().flatMap { module ->
            if (module.isDirectory) module.walk().filter { it.isFile }.map { it.relativeTo(module).invariantSeparatorsPath }.toList()
            else ZipFile(module).use { jar -> jar.entries().asSequence().map { it.name }.toList() }
        }.filter { it.endsWith(".class") }.toSet()

        val packed = ZipFile(archiveFile.get().asFile).use { jar -> jar.entries().asSequence().map { it.name }.filter(identica::contains).toList() }
        if (packed.isNotEmpty())
            throw GradleException("${archiveFileName.get()} carries ${packed.size} classes of Identica's own modules, such as ${packed.first()}; a provider gets them from Identica")
    }
}
