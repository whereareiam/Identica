package me.whereareiam.identica.adapter.database.connection;

import com.zaxxer.hikari.HikariDataSource;
import me.whereareiam.identica.adapter.database.testing.SimultaneousCalls;
import me.whereareiam.identica.model.config.persistence.SqlitePersistence;
import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("Data Source Factory")
class DataSourceFactoryTest {
	@DisplayName("Turns foreign keys on for every SQLite connection, so deletes cascade as on the other databases")
	@Test
	void sqliteConnectionsEnforceForeignKeys(@TempDir Path dataPath) throws Exception {
		SqlitePersistence persistence = new SqlitePersistence();
		persistence.setFile("identica.db");

		try (HikariDataSource dataSource = (HikariDataSource) DataSourceFactory.create(persistence, dataPath);
			 Connection connection = dataSource.getConnection();
			 ResultSet pragma = connection.createStatement().executeQuery("PRAGMA foreign_keys")) {
			pragma.next();
			assertEquals(1, pragma.getInt(1));
		}
	}

	@DisplayName("Lets simultaneous SQLite transactions that read and then write wait for each other, so none is refused or overwrites another")
	@Test
	void sqliteTransactionsThatReadAndThenWriteWaitForEachOther(@TempDir Path dataPath) {
		SqlitePersistence persistence = new SqlitePersistence();
		persistence.setFile("identica.db");
		int parties = 4;
		int transactions = 50;

		try (HikariDataSource dataSource = (HikariDataSource) DataSourceFactory.create(persistence, dataPath)) {
			Jdbi jdbi = Jdbi.create(dataSource);
			jdbi.useHandle(handle -> {
				handle.execute("CREATE TABLE counter (value INTEGER NOT NULL)");
				handle.execute("INSERT INTO counter (value) VALUES (0)");
			});

			SimultaneousCalls.run(parties, party -> {
				for (int transaction = 0; transaction < transactions; transaction++)
					jdbi.useTransaction(handle -> handle.execute("UPDATE counter SET value = ?", value(handle) + 1));

				return party;
			});

			assertEquals(parties * transactions, jdbi.withHandle(DataSourceFactoryTest::value));
		}
	}

	private static int value(Handle handle) {
		return handle.createQuery("SELECT value FROM counter").mapTo(Integer.class).one();
	}
}
