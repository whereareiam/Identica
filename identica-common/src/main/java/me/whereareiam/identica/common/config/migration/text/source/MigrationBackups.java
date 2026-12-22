package me.whereareiam.identica.common.config.migration.text.source;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.configura.Configura;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The files Strata keeps in {@code .strata/backup/<stream>/v<version>/}, as they were before a migration changed them.
 */
@RequiredArgsConstructor
public final class MigrationBackups {
	/** Version of the migration for language files. */
	private static final int VERSION = 2;
	private static final String DIRECTORY = ".strata/backup";

	private final @NotNull Configura configura;
	/** The folder the migrations run on. */
	private final @NotNull Path folder;
	/** The stream of the migration for language files. */
	private final @NotNull String stream;
	/** The stream that moved and dropped texts before it. */
	private final @NotNull String layouts;

	/**
	 * Returns where a file is kept that the migration for language files changes.
	 *
	 * @param file the file, relative to the folder
	 * @return the backup
	 */
	public @NotNull Path own(@NotNull String file) {
		return directory(stream).resolve("v" + VERSION).resolve(file);
	}

	/**
	 * Reads a file as it was before the first migration changed it.
	 *
	 * @param file the file, relative to the folder
	 * @return the backup with its content, empty when no migration before changed the file
	 */
	public @NotNull Optional<Map.Entry<Path, JsonNode>> earliest(@NotNull String file) {
		Path directory = directory(layouts);
		if (!Files.isDirectory(directory)) return Optional.empty();

		try (Stream<Path> versions = Files.list(directory)) {
			return versions
					.sorted(Comparator.comparingInt(version -> Integer.parseInt(version.getFileName().toString().substring(1))))
					.map(version -> version.resolve(file))
					.filter(Files::isRegularFile)
					.findFirst()
					.map(backup -> Map.entry(backup, configura.readNode(backup)));
		} catch (IOException failure) {
			throw new UncheckedIOException("Cannot read the backups in " + directory, failure);
		}
	}

	private Path directory(String stream) {
		return folder.resolve(DIRECTORY).resolve(stream.replace('/', '.'));
	}
}
