package me.whereareiam.identica.addon.social.database;

import lombok.RequiredArgsConstructor;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.identica.adapter.database.DefaultDatabaseService;
import me.whereareiam.identica.adapter.database.testing.schema.TestDatabase;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * A database with Identica's accounts and the addon's tables, for one test.
 */
@RequiredArgsConstructor
public final class SocialDatabase implements AutoCloseable {
	private final DefaultDatabaseService service;

	public static @NotNull SocialDatabase open(@NotNull TestDatabase database) {
		database.reset();
		DefaultDatabaseService service = database.open();
		service.getSchemaInstaller().install(new SocialSchema());

		return new SocialDatabase(service);
	}

	public <T> @NotNull EntityAccess<T> access(@NotNull Class<T> entity) {
		return service.access(entity);
	}

	public @NotNull UUID account() {
		UUID uniqueId = UUID.randomUUID();
		execute("INSERT INTO identica_accounts (unique_id, created_at, last_seen_at) VALUES (:uniqueId, 1, 1)", uniqueId);

		return uniqueId;
	}

	public void deleteAccount(@NotNull UUID uniqueId) {
		execute("DELETE FROM identica_accounts WHERE unique_id = :uniqueId", uniqueId);
	}

	@Override
	public void close() {
		TestDatabase.close(service);
	}

	private void execute(String sql, UUID uniqueId) {
		service.getJdbi().useHandle(handle -> handle.createUpdate(sql).bind("uniqueId", uniqueId).execute());
	}
}
