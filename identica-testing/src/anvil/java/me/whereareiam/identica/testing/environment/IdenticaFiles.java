package me.whereareiam.identica.testing.environment;

import me.whereareiam.anvil.api.process.ProcessFiles;
import me.whereareiam.anvil.api.scenario.ScenarioContext;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * The files in Identica's data directory of a running proxy, wherever Anvil keeps the proxy's workspace. Paths are
 * relative to the data directory and separated by {@code /}, such as {@code providers/providers.yml}.
 */
public final class IdenticaFiles {
	private final ProcessFiles files;
	private final String directory;

	private IdenticaFiles(ProcessFiles files, String directory) {
		this.files = files;
		this.directory = directory;
	}

	/**
	 * Returns Identica's files of a proxy of a running network.
	 *
	 * @param anvil running network
	 * @param proxy name of the proxy
	 */
	public static IdenticaFiles of(ScenarioContext anvil, String proxy) {
		return new IdenticaFiles(anvil.processes().proxy(proxy).files(), Platform.of(anvil, proxy).getData());
	}

	/**
	 * Returns an addon's files of a proxy of a running network.
	 *
	 * @param anvil running network
	 * @param proxy name of the proxy
	 * @param addon addon whose files they are
	 */
	public static IdenticaFiles of(ScenarioContext anvil, String proxy, Addon addon) {
		return new IdenticaFiles(anvil.processes().proxy(proxy).files(), addon.on(Platform.of(anvil, proxy)).dataDirectory());
	}

	/**
	 * Returns whether the proxy has a file at a path.
	 */
	public boolean exists(String path) {
		try {
			return files.exists(resolve(path));
		} catch (IOException failure) {
			throw new UncheckedIOException("Could not look for " + describe(path), failure);
		}
	}

	/**
	 * Lists the names of the entries of a directory, in name order. A directory the proxy does not have is empty.
	 */
	public List<String> list(String directory) {
		if (!exists(directory)) return List.of();

		try {
			return files.list(resolve(directory));
		} catch (IOException failure) {
			throw new UncheckedIOException("Could not list " + describe(directory), failure);
		}
	}

	/**
	 * Reads a text file as the proxy left it.
	 */
	public String read(String path) {
		try {
			return files.read(resolve(path));
		} catch (IOException failure) {
			throw new UncheckedIOException("Could not read " + describe(path), failure);
		}
	}

	/**
	 * Reads a file as the proxy left it, whatever it holds, such as its SQLite database.
	 */
	public byte[] readBytes(String path) {
		try {
			return files.readBytes(resolve(path));
		} catch (IOException failure) {
			throw new UncheckedIOException("Could not read " + describe(path), failure);
		}
	}

	/**
	 * Replaces a text file, as an administrator edits it.
	 */
	public void write(String path, String content) {
		try {
			files.write(resolve(path), content);
		} catch (IOException failure) {
			throw new UncheckedIOException("Could not write " + describe(path), failure);
		}
	}

	/**
	 * Deletes a file, as an administrator does.
	 */
	public void delete(String path) {
		try {
			if (!files.delete(resolve(path))) throw new IllegalStateException("There is no " + describe(path));
		} catch (IOException failure) {
			throw new UncheckedIOException("Could not delete " + describe(path), failure);
		}
	}

	private String resolve(String path) {
		return directory + "/" + path;
	}

	private String describe(String path) {
		return resolve(path) + " in " + files.location();
	}
}
