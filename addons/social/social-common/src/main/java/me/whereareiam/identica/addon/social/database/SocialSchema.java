package me.whereareiam.identica.addon.social.database;

import me.whereareiam.dialectica.Dialectica;
import me.whereareiam.dialectica.schema.Schema;
import me.whereareiam.identica.database.schema.DatabaseSchema;
import org.jetbrains.annotations.NotNull;

import java.util.Set;

/**
 * The addon's tables, which go when Identica deletes the account they belong to.
 */
public final class SocialSchema implements DatabaseSchema {
	/** Name Strata tracks the addon's tables under; it never changes. */
	public static final String STREAM = "identica/addon/social";

	@Override
	public @NotNull String stream() {
		return STREAM;
	}

	@Override
	public @NotNull Schema schema() {
		return Schema.of(
				Dialectica.entity(LinkEntity.class).table(),
				Dialectica.entity(LinkCodeEntity.class).table(),
				Dialectica.entity(PasswordResetEntity.class).table(),
				Dialectica.entity(AttemptEntity.class).table()
		);
	}

	@Override
	public @NotNull Set<String> requires() {
		return Set.of(ACCOUNT_STREAM);
	}
}
