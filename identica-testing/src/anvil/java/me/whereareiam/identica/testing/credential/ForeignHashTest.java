package me.whereareiam.identica.testing.credential;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Platform;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.fixture.Accounts;
import me.whereareiam.identica.testing.journey.Journey;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * An account was brought over from AuthMe with the hash AuthMe made of its password. The player logs in with the
 * password they had there, and the login moves the hash to the configured algorithm.
 */
@Tag("account")
class ForeignHashTest {
	private static final String ACCOUNTS = "identica_provider_credential_accounts";
	private static final String AUTHME_PASSWORD = "password";
	private static final String AUTHME_HASH = "11aa0706173d7272$dbba96681c2ae4e0bfdf226d70fbbc5e4ee3d8071faa613bc533fe8a64817d10";

	@Test
	@Identica(providers = Provider.CREDENTIAL)
	void logsInWithAnAuthMeHashAndMovesToTheConfiguredAlgorithm(ScenarioContext anvil) throws SQLException {
		Accounts.credentialByAdmin(anvil, "Alice", "Secret-123");
		Path database = Platform.dataDirectory(anvil, PROXY).resolve("identica.db");
		try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
			storeHash(connection, AUTHME_HASH, "double-sha256");
		}

		Journey alice = Journey.offline(anvil, "Alice");
		logsIn(alice.join());
		try (Connection connection = DriverManager.getConnection("jdbc:sqlite:" + database)) {
			assertEquals("bcrypt", hashingMethod(connection));
		}

		logsIn(alice.rejoin());
	}

	private static void logsIn(Journey player) {
		player.on(AUTH)
				.sees(m -> m.credential().getScenario().getAuthentication().getPrompt())
				.login(AUTHME_PASSWORD)
				.on(LOBBY)
				.leave();
	}

	private static void storeHash(Connection connection, String hash, String method) throws SQLException {
		try (PreparedStatement update = connection.prepareStatement(
				"UPDATE " + ACCOUNTS + " SET password_hash = ?, hashing_method = ?"
		)) {
			update.setString(1, hash);
			update.setString(2, method);
			assertEquals(1, update.executeUpdate());
		}
	}

	private static String hashingMethod(Connection connection) throws SQLException {
		try (ResultSet rows = connection.createStatement().executeQuery("SELECT hashing_method FROM " + ACCOUNTS)) {
			rows.next();
			return rows.getString(1);
		}
	}
}
