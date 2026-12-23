package me.whereareiam.identica.adapter.database.integration;

import com.zaxxer.hikari.HikariDataSource;
import me.whereareiam.identica.adapter.database.connection.DataSourceFactory;
import me.whereareiam.identica.adapter.database.testing.DatabaseContainers;
import me.whereareiam.identica.model.config.persistence.external.MysqlPersistence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.testcontainers.containers.Container.ExecResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.nio.file.Path;
import java.sql.Connection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Signs in to a MySQL that still has its default login, {@code caching_sha2_password}. Such a server remembers a
 * password once it has seen it, and Testcontainers signs in before the test does, so each test makes the server
 * forget: only then does the driver have to ask for the server's key, as after every restart of the server.
 */
@Testcontainers(disabledWithoutDocker = true)
@DisplayName("MySQL default login")
@Tag("integration")
class MysqlLoginIntegrationTest {
	@Container
	static MySQLContainer mysql = DatabaseContainers.mysql("mysql:8.4");

	@TempDir
	Path dataPath;

	@BeforeEach
	void forgetPasswords() throws Exception {
		ExecResult result = mysql.execInContainer("mysql", "-uroot", "-p" + mysql.getPassword(), "-e", "FLUSH PRIVILEGES");
		assertEquals(0, result.getExitCode(), result.getStderr());
	}

	@DisplayName("Signs in with the default settings, also when the database name carries the option admins had to add before")
	@ParameterizedTest
	@ValueSource(strings = {"", "?allowPublicKeyRetrieval=true"})
	void signsIn(String options) throws Exception {
		MysqlPersistence persistence = new MysqlPersistence();
		persistence.setHost(mysql.getHost());
		persistence.setPort(mysql.getMappedPort(3306));
		persistence.setDatabase(mysql.getDatabaseName() + options);
		persistence.setUsername(mysql.getUsername());
		persistence.setPassword(mysql.getPassword());
		persistence.getHikari().setConnectionTimeout(5000);

		try (HikariDataSource dataSource = (HikariDataSource) DataSourceFactory.create(persistence, dataPath);
			 Connection connection = dataSource.getConnection()) {
			assertTrue(connection.isValid(5));
		}
	}
}
