package me.whereareiam.identica.testing.upgrade;

import com.fasterxml.jackson.databind.JsonNode;
import me.whereareiam.anvil.api.process.ProcessConsole;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.adapter.database.testing.schema.EarlierInstallation;
import me.whereareiam.identica.common.config.testing.EarlierConfiguration;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.model.config.provider.Providers;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.IdenticaFiles;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.journey.Administrator;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.identica.type.DatabaseType;
import me.whereareiam.identica.type.pipeline.journey.JourneyChoice;
import me.whereareiam.identica.type.session.SessionConcurrencyPolicy;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;
import static org.junit.jupiter.api.Assertions.*;

/**
 * A proxy starts on what an installation of Identica 2.2.1 left, upgrades it, and its players keep their accounts:
 * the SQLite database, with the configuration files of this version, and then the database together with the
 * configuration directory of a 2.2.1 installation whose operator changed its settings. Upgrade journeys run through
 * {@code anvilUpgradeTest}, not with the other journeys.
 */
@Tag("upgrade")
class Release221UpgradeTest {
	/** The password the 2.2.1 database holds a bcrypt hash of for Upgrader. */
	private static final String PASSWORD = "Upgrade-221";

	/** The passphrase of the example provider, which the 2.2.1 database links Dave and dave to. */
	private static final String PASSPHRASE = "OpenSesame";

	/** The line the customised 2.2.1 directory adds to each of its messages. */
	private static final String CUSTOMISED = "[customised]";

	/** What the operator wrote into Credential's login prompt, and what 2.2.1 had there. */
	private static final String WELCOME = "Welcome back to the oldest server around.";
	private static final String DEFAULT_WELCOME = "Welcome back to our server.";
	private static final String CREDENTIAL_FOLDER = Provider.CREDENTIAL.getDirectory() + "/";

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Release221Database.class)
	void logsInWithThePasswordOf221AlsoInAnotherCase(ScenarioContext anvil) {
		// The usernames move to their own tables, and the migration history 2.x kept for the credential tables goes.
		ProcessConsole console = anvil.processes().proxy(PROXY).console();
		console.watchFromStart().printed("Database schema identica/account: applied 1 username-layout", Duration.ofSeconds(5));
		console.watchFromStart().printed("Database schema identica/account: applied 2 username-table", Duration.ofSeconds(5));
		console.watchFromStart().printed("Database schema identica/provider/credential: applied 2 legacy-migration-history", Duration.ofSeconds(5));

		Journey.offline(anvil, "Upgrader").join()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()))
				.leave();

		// Usernames are compared without regard to case: in another case it is the same player and the same account.
		Journey.offline(anvil, "upgrader").join()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Release221Directory.class)
	void startsOnACustomised221DirectoryWithItsSettings(ScenarioContext anvil) {
		// The operator's settings reached their places: its timeouts, and its completion server.
		Engine engine = ProxyConfiguration.generated(anvil, "engine.yml", Engine.class);
		assertEquals(Duration.ofMinutes(7), engine.getBehavior().getHandshakeInstructionTtl());
		assertEquals(Duration.ofMinutes(9), engine.getBehavior().getBridgeTtl());
		VerificationSettings verification = ProxyConfiguration.generated(anvil, "features/verification/settings.yml", VerificationSettings.class);
		assertEquals(8, verification.getTotp().getDigits());
		// One session per account: the provider's ALLOW_MULTIPLE of 2.2.1 lets the newest login take over instead.
		Providers providers = ProxyConfiguration.generated(anvil, "providers/providers.yml", Providers.class);
		assertEquals(SessionConcurrencyPolicy.REPLACE_EXISTING, providers.getProviders().stream()
				.filter(entry -> entry.getId().equals(Provider.CREDENTIAL.getId()))
				.findFirst()
				.orElseThrow()
				.getSession()
				.getConcurrencyPolicy());
		// The files that held the texts are kept as they were, out of the way of those Identica reads.
		IdenticaFiles files = IdenticaFiles.of(anvil, PROXY);
		for (String folder : List.of("", CREDENTIAL_FOLDER)) assertFalse(files.exists(folder + "messages.yml"));
		JsonNode messages = ProxyConfiguration.generated(anvil, ".strata/backup/identica.texts/v2/messages.yml");
		assertTrue(messages.path("prefix").asText().endsWith(CUSTOMISED));
		assertTrue(files.read(CREDENTIAL_FOLDER + ".strata/backup/identica.provider.credential.texts/v2/messages.yml").contains(WELCOME));

		// The player reads the operator's own login prompt, and the operator's prefix in front of a message.
		Journey.offline(anvil, "Upgrader").join()
				.on(AUTH)
				.seesText(WELCOME)
				.login("Wrong-456")
				.seesText(CUSTOMISED + "Invalid password.")
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication().message(m.player()))
				.leave();

		// The registration scenario selects the only provider on its own, as the operator set in 2.2.1.
		Journey.offline(anvil, "Newcomer").join()
				.on(AUTH)
				.sees(m -> m.credential().registration().prompt());
	}

	/**
	 * The 2.2.1 database holds Dave and dave, two accounts of one username in two cases. Dave, the older, holds the
	 * username; both go on logging in through their own provider links, and the console names them at every start.
	 */
	@Test
	@Identica(choice = JourneyChoice.PROMPTED, providers = Provider.EXAMPLE, configure = Release221Database.class)
	void keepsLoggingInBothAccountsOfAUsername221HeldInTwoCases(ScenarioContext anvil) {
		ProcessConsole console = anvil.processes().proxy(PROXY).console();
		console.watchFromStart().printed("Duplicate usernames: dave", Duration.ofSeconds(5));

		for (String username : List.of("Dave", "dave"))
			Journey.offline(anvil, username).join()
					.on(AUTH)
					.sees(m -> m.example().prompt())
					.command("passphrase " + PASSPHRASE)
					.on(LOBBY)
					.leave();

		Administrator.at(anvil, PROXY).findsDuplicateUsername("dave");
	}

	/**
	 * Builds the SQLite database of a 2.2.1 installation from the layouts schema tests upgrade.
	 */
	private static Path release221Database() {
		try {
			Path directory = Files.createTempDirectory("identica-2.2.1-");
			directory.toFile().deleteOnExit();
			Path database = directory.resolve("identica.db");
			database.toFile().deleteOnExit();
			try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
				for (String owner : List.of("account", "verification", "credential"))
					EarlierInstallation.create(connection, DatabaseType.SQLITE, "identica-2.2.1/" + owner);
			}

			return database;
		} catch (IOException failure) {
			throw new UncheckedIOException(failure);
		} catch (SQLException failure) {
			throw new IllegalStateException("Could not build the 2.2.1 database", failure);
		}
	}

	/**
	 * Places the SQLite database of a 2.2.1 installation in the proxy's data directory.
	 */
	private static final class Release221Database implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			proxy.seed("identica.db", release221Database());
		}
	}

	/**
	 * Places the database and the configuration directory of a customised 2.2.1 installation in the proxy's data
	 * directory, in place of the files this version's test network writes.
	 */
	private static final class Release221Directory implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			proxy.seed("identica.db", release221Database());
			try {
				Path directory = Files.createTempDirectory("identica-2.2.1-config-");
				directory.toFile().deleteOnExit();
				EarlierConfiguration.copy(EarlierConfiguration.RELEASE_221_CUSTOMISED, directory);
				Path credential = directory.resolve(CREDENTIAL_FOLDER + "messages.yml");
				Files.writeString(credential, Files.readString(credential).replace(DEFAULT_WELCOME, WELCOME));
				for (String file : EarlierConfiguration.files(EarlierConfiguration.RELEASE_221_CUSTOMISED)) {
					proxy.omit(file);
					proxy.seed(file, directory.resolve(file));
				}
			} catch (IOException failure) {
				throw new UncheckedIOException(failure);
			}
			for (String file : List.of("engine.yml", "routing.yml"))
				proxy.omit(file);
		}
	}
}
