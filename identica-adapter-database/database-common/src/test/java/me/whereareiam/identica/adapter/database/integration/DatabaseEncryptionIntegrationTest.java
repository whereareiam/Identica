package me.whereareiam.identica.adapter.database.integration;

import com.zaxxer.hikari.HikariDataSource;
import me.whereareiam.attache.LibraryManager;
import me.whereareiam.identica.adapter.database.DefaultDatabaseService;
import me.whereareiam.identica.adapter.database.connection.DataSourceFactory;
import me.whereareiam.identica.adapter.database.connection.EncryptionRefusal;
import me.whereareiam.identica.adapter.database.testing.DatabaseContainers;
import me.whereareiam.identica.adapter.database.testing.ServerCertificate;
import me.whereareiam.identica.adapter.database.testing.TrustedServerCertificate;
import me.whereareiam.identica.model.config.persistence.external.ExternalPersistence;
import me.whereareiam.identica.model.config.persistence.external.MysqlPersistence;
import me.whereareiam.identica.model.config.persistence.external.PostgresPersistence;
import me.whereareiam.identica.type.DatabaseEncryption;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.testcontainers.containers.Container.ExecResult;
import org.testcontainers.containers.JdbcDatabaseContainer;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.lifecycle.Startables;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

/**
 * Connects to each kind of server with each value of {@code encryption}. Every server shows a certificate for
 * {@code localhost}, which Java trusts unless the server is named {@code UNTRUSTED}.
 */
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("Database encryption")
@Tag("integration")
class DatabaseEncryptionIntegrationTest {
	private static final String HOST = "localhost";
	private static final String OTHER_NAME_OF_HOST = "127.0.0.1";

	@TempDir
	static Path certificates;

	@TempDir
	Path dataPath;

	@BeforeAll
	static void startServers() throws Exception {
		ServerCertificate trusted = TrustedServerCertificate.get();
		ServerCertificate untrusted = ServerCertificate.create(certificates);

		for (Server server : Server.values()) server.container = server.create(server.untrusted ? untrusted : trusted);
		Startables.deepStart(Arrays.stream(Server.values()).map(server -> server.container)).join();
	}

	@AfterAll
	static void stopServers() {
		for (Server server : Server.values())
			if (server.container != null) server.container.stop();
	}

	@DisplayName("Encrypts the connection unless the value is NONE")
	@ParameterizedTest
	@CsvSource({
			"MYSQL, NONE, false", "MYSQL, UNVERIFIED, true", "MYSQL, VERIFIED, true",
			"MARIADB, NONE, false", "MARIADB, UNVERIFIED, true", "MARIADB, VERIFIED, true",
			"POSTGRES, NONE, false", "POSTGRES, UNVERIFIED, true", "POSTGRES, VERIFIED, true"
	})
	void encryptsAsConfigured(Server server, DatabaseEncryption encryption, boolean encrypted) throws SQLException {
		assertEquals(encrypted, isEncrypted(server.persistence(HOST, encryption)));
	}

	@DisplayName("Refuses a certificate for another host name only when the value is VERIFIED")
	@ParameterizedTest
	@EnumSource(value = Server.class, names = {"MYSQL", "MARIADB", "POSTGRES"})
	void verifiesTheHostName(Server server) throws SQLException {
		assertTrue(isEncrypted(server.persistence(OTHER_NAME_OF_HOST, DatabaseEncryption.UNVERIFIED)));
		assertThrows(SQLException.class, () -> isEncrypted(server.persistence(OTHER_NAME_OF_HOST, DatabaseEncryption.VERIFIED)));
	}

	@DisplayName("Refuses a certificate Java does not trust only when the value is VERIFIED")
	@ParameterizedTest
	@EnumSource(value = Server.class, names = {"UNTRUSTED_MYSQL", "UNTRUSTED_POSTGRES"})
	void verifiesTheIssuer(Server server) throws SQLException {
		assertTrue(isEncrypted(server.persistence(HOST, DatabaseEncryption.UNVERIFIED)));
		assertThrows(SQLException.class, () -> isEncrypted(server.persistence(HOST, DatabaseEncryption.VERIFIED)));
	}

	@DisplayName("An option written after the database name wins over the setting")
	@ParameterizedTest
	@CsvSource({"MYSQL, ?sslMode=trust", "MARIADB, ?sslMode=trust", "POSTGRES, ?sslmode=require"})
	void optionsOfTheDatabaseNameWin(Server server, String options) throws SQLException {
		ExternalPersistence persistence = server.persistence(HOST, DatabaseEncryption.NONE);
		persistence.setDatabase(persistence.getDatabase() + options);

		assertTrue(isEncrypted(persistence));
	}

	@DisplayName("Recognises a server that insists on encryption, and opens it once the connection is encrypted")
	@ParameterizedTest
	@EnumSource(value = Server.class, names = {"MYSQL", "MARIADB", "POSTGRES"})
	void recognisesAServerThatInsistsOnEncryption(Server server) throws Exception {
		server.insistOnEncryption(true);
		try {
			ExternalPersistence refused = server.persistence(HOST, DatabaseEncryption.NONE);
			RuntimeException failure = assertThrows(RuntimeException.class, () -> open(refused));
			assertTrue(EncryptionRefusal.isLikely(refused, failure), () -> String.valueOf(failure.getCause()));

			open(server.persistence(HOST, DatabaseEncryption.UNVERIFIED));
		} finally {
			server.insistOnEncryption(false);
		}
	}

	@DisplayName("Does not take a wrong password for a server that insists on encryption")
	@ParameterizedTest
	@EnumSource(value = Server.class, names = {"MYSQL", "MARIADB", "POSTGRES"})
	void aWrongPasswordIsNotAboutEncryption(Server server) {
		ExternalPersistence persistence = server.persistence(HOST, DatabaseEncryption.NONE);
		persistence.setPassword("wrong");

		RuntimeException failure = assertThrows(RuntimeException.class, () -> open(persistence));
		assertFalse(EncryptionRefusal.isLikely(persistence, failure));
	}

	private void open(ExternalPersistence persistence) {
		DefaultDatabaseService database = new DefaultDatabaseService(() -> persistence, dataPath, mock(LibraryManager.class));
		try {
			database.initialize();
		} finally {
			if (database.getDataSource() instanceof HikariDataSource pool) pool.close();
		}
	}

	private boolean isEncrypted(ExternalPersistence persistence) throws SQLException {
		String query = persistence instanceof PostgresPersistence
				? "SELECT CASE WHEN ssl THEN 'yes' ELSE '' END FROM pg_stat_ssl WHERE pid = pg_backend_pid()"
				: "SELECT VARIABLE_VALUE FROM " + statusTable(persistence) + " WHERE VARIABLE_NAME = 'Ssl_cipher'";
		try (HikariDataSource dataSource = (HikariDataSource) DataSourceFactory.create(persistence, dataPath);
			 Connection connection = dataSource.getConnection();
			 ResultSet rows = connection.createStatement().executeQuery(query)) {
			rows.next();
			return !rows.getString(1).isEmpty();
		}
	}

	private static String statusTable(ExternalPersistence persistence) {
		return persistence.getPort() == Server.MARIADB.port() ? "information_schema.SESSION_STATUS" : "performance_schema.session_status";
	}

	private enum Server {
		MYSQL(false, 3306),
		UNTRUSTED_MYSQL(true, 3306),
		MARIADB(false, 3306),
		POSTGRES(false, 5432),
		UNTRUSTED_POSTGRES(true, 5432);

		private static final String CERTIFICATE = "/etc/identica-server.crt";
		private static final String KEY = "/etc/identica-server.key";

		private final boolean untrusted;
		private final int internalPort;
		private JdbcDatabaseContainer<?> container;

		Server(boolean untrusted, int internalPort) {
			this.untrusted = untrusted;
			this.internalPort = internalPort;
		}

		private JdbcDatabaseContainer<?> create(ServerCertificate certificate) {
			JdbcDatabaseContainer<?> server = switch (this) {
				case MYSQL, UNTRUSTED_MYSQL -> DatabaseContainers.mysql("mysql:8.4");
				case MARIADB -> DatabaseContainers.mariadb("mariadb:12");
				case POSTGRES, UNTRUSTED_POSTGRES -> DatabaseContainers.postgres("postgres:18.1");
			};
			server.withCopyToContainer(Transferable.of(certificate.certificate()), CERTIFICATE);
			server.withCopyToContainer(Transferable.of(certificate.key()), KEY);
			if (isPostgres()) {
				// PostgreSQL takes only a key that belongs to its own user, who runs this script before the server opens.
				server.withCopyToContainer(Transferable.of("""
						cp %s "$PGDATA/server.crt"
						(umask 077 && cat %s > "$PGDATA/server.key")
						echo "ssl = on" >> "$PGDATA/postgresql.conf"
						""".formatted(CERTIFICATE, KEY)), "/docker-entrypoint-initdb.d/tls.sh");
				return server;
			}

			String options = " --ssl-cert=" + CERTIFICATE + " --ssl-key=" + KEY + " --ssl-ca=" + CERTIFICATE;
			server.setCommand(String.join(" ", server.getCommandParts()) + options);
			return server;
		}

		private boolean isPostgres() {
			return internalPort == 5432;
		}

		private int port() {
			return container.getMappedPort(internalPort);
		}

		private ExternalPersistence persistence(String host, DatabaseEncryption encryption) {
			ExternalPersistence persistence = isPostgres() ? new PostgresPersistence() : new MysqlPersistence();
			persistence.setHost(host);
			persistence.setPort(port());
			persistence.setDatabase(container.getDatabaseName());
			persistence.setUsername(container.getUsername());
			persistence.setPassword(container.getPassword());
			persistence.setEncryption(encryption);
			persistence.getHikari().setConnectionTimeout(3000);
			return persistence;
		}

		private void insistOnEncryption(boolean insist) throws Exception {
			ExecResult result = isPostgres()
					? container.execInContainer("su", "postgres", "-c", "sed -i 's/^host.* all all all/%s all all all/' \"$PGDATA/pg_hba.conf\" && pg_ctl reload"
							.formatted(insist ? "hostssl" : "host"))
					: container.execInContainer(this == MARIADB ? "mariadb" : "mysql", "-uroot", "-p" + container.getPassword(),
							"-e", "SET GLOBAL require_secure_transport = " + (insist ? "ON" : "OFF"));
			assertEquals(0, result.getExitCode(), result.getStderr());
		}
	}
}
