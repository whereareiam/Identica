package me.whereareiam.identica.common.config.migration.text;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.configura.Configura;
import me.whereareiam.identica.common.config.migration.ConfigMigrations;
import me.whereareiam.identica.common.config.migration.text.source.MigrationBackups;
import me.whereareiam.identica.text.EarlierTexts;
import me.whereareiam.strata.MigrationStream;
import me.whereareiam.strata.adapter.configura.ConfigContext;
import me.whereareiam.strata.adapter.configura.ConfiguraTarget;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.OptionalInt;

/**
 * The migrations that carry the texts of earlier versions into language files: one for the data directory, which
 * holds those of the core, the commands and the features, and one for the folder of each provider. A folder needs only
 * one, whoever its texts belong to, as the owners shared documents and a text may have moved from one to another; it
 * runs after the migrations that brought the documents into the last layout they had.
 * <p>
 * To add a migration, append it with the next number and never change or renumber one that was released.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class TextMigrations {
	/** Name under which Strata tracks the migrations of the data directory; it never changes. */
	public static final String ID = "identica/texts";

	private static final String SETTINGS = "settings";
	private static final String MESSAGES = "messages";
	private static final String COMMANDS = "commands";

	/**
	 * Declares the migrations of the data directory. The version is kept as {@code _version} at the top of the
	 * commands document, as the settings document keeps that of the core's other migrations.
	 *
	 * @param configura reads and writes the documents; it must have a {@code StrataFeature}
	 * @param dataPath  Identica's data directory
	 * @param owners    the earlier texts of everyone whose texts are in the directory
	 * @return migrations to run through Strata after every other one of the directory
	 */
	public static @NotNull MigrationStream<ConfigContext> on(
			@NotNull Configura configura,
			@NotNull Path dataPath,
			@NotNull Collection<EarlierTexts> owners
	) {
		return stream(configura, dataPath, ID, COMMANDS, owners);
	}

	/**
	 * Declares the migrations of a provider's folder. The version is kept in the provider's settings document.
	 *
	 * @param configura   reads and writes the documents; it must have a {@code StrataFeature}
	 * @param workingPath the provider's folder
	 * @param providerId  the provider's ID
	 * @param texts       the provider's earlier texts
	 * @return migrations to run through Strata before the provider's documents are read
	 */
	public static @NotNull MigrationStream<ConfigContext> onProvider(
			@NotNull Configura configura,
			@NotNull Path workingPath,
			@NotNull String providerId,
			@NotNull EarlierTexts texts
	) {
		return stream(configura, workingPath, "identica/provider/" + providerId + "/texts", SETTINGS, List.of(texts));
	}

	private static MigrationStream<ConfigContext> stream(
			Configura configura,
			Path folder,
			String id,
			String versionDocument,
			Collection<EarlierTexts> owners
	) {
		String extension = configura.extension();
		MigrationBackups backups = new MigrationBackups(configura, folder, id, ConfigMigrations.ID);

		return MigrationStream.<ConfigContext>builder()
				.id(id)
				.target(new ConfiguraTarget(configura, folder, versionDocument + extension))
				// A folder without settings and texts is new, and its language files are written with their defaults.
				.baseline((files, latest) -> files.exists(SETTINGS + extension) || files.exists(MESSAGES + extension)
						? OptionalInt.of(0)
						: OptionalInt.empty())
				// Changes nothing: 2.2.1 wrote version 1 into each of its documents.
				.migration(1, "initial-layout", files -> {})
				.migration(LanguageFilesMigration.VERSION, LanguageFilesMigration.NAME, new LanguageFilesMigration(extension, owners, backups))
				.build();
	}
}
