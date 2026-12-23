import me.whereareiam.anvil.integration.junit.gradle.AnvilTest

plugins {
	java
	alias(libs.plugins.freefair.lombok)
	alias(libs.plugins.anvil)
	alias(libs.plugins.anvil.junit)
	alias(libs.plugins.anvil.capability.default)
	alias(libs.plugins.anvil.platform.paper)
	alias(libs.plugins.anvil.platform.velocity)
	alias(libs.plugins.anvil.platform.bungeecord)
}

description = "Live player journeys against packaged Identica artifacts"

java {
	toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

dependencies {
	// Identica's configuration models and defaults, to build and read the proxy's files through them, and its messages.
	anvilImplementation(projects.dialogsCommon)
	anvilImplementation(projects.identicaApi)
	anvilImplementation(projects.identicaAdapterCommand)
	anvilImplementation(projects.exampleProvider)
	anvilImplementation(projects.identicaCommon)
	// What Identica prints about its startup, by which a network tells whether it started.
	anvilImplementation(projects.identicaPlatform.common)
	// The configuration directories and databases earlier versions of Identica left, which upgrade journeys start from,
	// and Identica's text service, which words the messages a journey expects.
	anvilImplementation(testFixtures(projects.identicaCommon))
	anvilImplementation(testFixtures(projects.identicaAdapterDatabaseCommon))
	anvilImplementation(testFixtures(projects.providerCredentialDatabase))
	anvilImplementation(testFixtures(projects.featureVerificationDatabase))
	anvilImplementation(projects.featureRecognitionCommon)
	anvilImplementation(projects.featureRestrictionJoinCommon)
	anvilImplementation(projects.featureSentinelApi)
	anvilImplementation(projects.featureSentinelCommon)
	anvilImplementation(projects.featureVerificationApi)
	anvilImplementation(projects.featureVerificationCommon)
	anvilImplementation(projects.providerCredentialApi)
	anvilImplementation(projects.providerCredentialCommon)
	anvilImplementation(projects.providerPremiumApi)
	anvilImplementation(projects.providerPremiumRuntime)
	anvilImplementation(projects.socialCommon)
	anvilImplementation(testFixtures(projects.socialCommon))
	anvilImplementation(libs.anvil.yggdrasil.mock)
	anvilImplementation(libs.commandant)
	anvilImplementation(libs.configura)
	anvilImplementation(libs.semantica.common)
	anvilImplementation(libs.semantica.source.file)
	anvilImplementation(libs.semantica.syntax.icu)
	anvilImplementation(libs.testcontainers.mariadb)
	anvilImplementation(libs.testcontainers.postgresql)
	anvilImplementation(libs.testcontainers.redis)

	anvilRuntimeOnly(libs.anvil.protocol.mcprotocol)
	// Testcontainers waits for a MariaDB container through its JDBC driver.
	anvilRuntimeOnly(libs.mariadb)

	testImplementation(libs.junit.jupiter)

	testRuntimeOnly(libs.junit.platform)
}

/**
 * The packaged jar of a plugin or provider project, built before the tests that install it.
 */
fun pluginJar(project: ProjectDependency): Configuration =
	configurations.detachedConfiguration(dependencies.project(project.path, "shadowRuntimeElements"))
		.apply { isTransitive = false }

/**
 * The plain jar of a project that bundles nothing, such as the example addon.
 */
fun projectJar(project: ProjectDependency): Configuration =
	configurations.detachedConfiguration(dependencies.project(project.path, "runtimeElements"))
		.apply { isTransitive = false }

/**
 * PacketEvents' Velocity plugin, which the dialogs addon needs on Velocity: a GitHub release asset, not a Maven
 * artifact.
 */
val packetEventsVelocity: Configuration = configurations.detachedConfiguration(
	dependencies.create(libs.packetevents.velocity.plugin.get().toString()) {
		(this as ExternalModuleDependency).artifact {
			name = "packetevents-velocity"
			type = "jar"
			extension = "jar"
		}
	}
).apply { isTransitive = false }

/**
 * Journeys that run at once. Each one has its own network, so the default leaves four processors to every
 * network; a machine with fewer than eight runs one journey after another.
 */
val journeyParallelism = providers.gradleProperty("identica.journeys.parallelism").map(String::toInt)
	.orElse((Runtime.getRuntime().availableProcessors() / 4).coerceIn(1, 4))

/**
 * Suites the journeys are split into, each a JUnit tag: getting a player in, what happens to an account once
 * it exists, usernames and unique ids, what administrators do, two proxies sharing a database, starting
 * from what an earlier version of Identica left, proxies other than Velocity, and the dialogs addon.
 */
val journeySuites = listOf("join", "account", "identity", "operations", "cluster", "upgrade", "platform", "dialogs")

anvil {
	acceptEula()
	engine {
		protocolLibrary("mcprotocol")
		// A server sizes its thread pools from the processors it sees; all of them at once stall the machine.
		processors.set(4)
		// Lets the test processes yield to whatever else the machine is doing. Windows has no nice.
		if (!System.getProperty("os.name").lowercase().contains("win")) processPriority.set("low")
	}

	artifact("identica", pluginJar(projects.identicaPlatform.bundle))
	artifact("credential", pluginJar(projects.providerCredentialRuntime))
	artifact("premium", pluginJar(projects.providerPremiumRuntime))
	artifact("example-provider", pluginJar(projects.exampleProvider))
	artifact("example-addon", projectJar(projects.exampleAddon))
	artifact("social", pluginJar(projects.socialPlatformBundle))
	artifact("dialogs", pluginJar(projects.dialogsPlatformBundle))
	artifact("packetevents", packetEventsVelocity)

	// Each suite runs the journeys of its tag in anvil<Suite>Test, such as anvilJoinTest.
	suites {
		journeySuites.forEach { suite ->
			register(suite) {
				includeTags(suite)
			}
		}
	}
}

// Left with what no suite claims, anvilTest checks that every journey belongs to exactly one suite, and the default texts.
tasks.named<AnvilTest>("anvilTest") {
	systemProperty("identica.journeys.suites", journeySuites.joinToString(","))
}

tasks.named<Test>("test") {
	useJUnitPlatform()
}

tasks.withType<AnvilTest>().configureEach {
	systemProperty("junit.jupiter.execution.parallel.enabled", "true")
	systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
	systemProperty("junit.jupiter.execution.parallel.config.strategy", "fixed")
	systemProperty("junit.jupiter.execution.parallel.config.fixed.parallelism", journeyParallelism.get())
	systemProperty("junit.jupiter.execution.parallel.config.fixed.max-pool-size", journeyParallelism.get())
}
