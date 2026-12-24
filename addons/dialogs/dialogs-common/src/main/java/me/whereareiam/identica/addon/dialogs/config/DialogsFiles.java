package me.whereareiam.identica.addon.dialogs.config;

import me.whereareiam.configura.Configura;
import me.whereareiam.configura.exception.ConfigException;
import me.whereareiam.identica.Reloadable;
import me.whereareiam.identica.addon.dialogs.config.document.DialogDocument;
import me.whereareiam.identica.addon.dialogs.config.document.SettingsDocument;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.LoadingScreenRule;
import me.whereareiam.identica.logging.Logger;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * The addon's files in its data folder: {@code settings}, and one file per dialog anywhere below {@code dialogs/}, whose
 * path there is the dialog's ID. The shipped dialogs are written once, when {@code dialogs/} does not exist yet, so a
 * dialog an administrator deleted stays deleted. Reloading Identica reads the files again.
 */
public final class DialogsFiles implements Reloadable {
	private static final List<String> SHIPPED =
			List.of("credential/login", "credential/register", "credential/repeat-password", "verification");

	private final Configura configura;
	private final Path folder;
	private volatile LoadingScreenRule loadingScreen = LoadingScreenRule.builder().enabled(false).build();
	private volatile Map<String, Dialog> dialogs = Map.of();

	/**
	 * Reads the files, writing the shipped ones on the first start.
	 *
	 * @param configura Identica's configuration reader and writer
	 * @param folder the addon's data folder
	 */
	public DialogsFiles(@NotNull Configura configura, @NotNull Path folder) {
		this.configura = configura;
		this.folder = folder;
		reload();
	}

	@Override
	public void reload() {
		Path dialogsFolder = folder.resolve("dialogs");
		try {
			if (Files.notExists(dialogsFolder)) writeShipped(dialogsFolder);

			loadingScreen = readLoadingScreen();
			dialogs = readDialogs(dialogsFolder);
		} catch (IOException failure) {
			throw new UncheckedIOException("Could not read the files in " + folder, failure);
		}
	}

	/**
	 * Returns whether and for which connections players are asked on the loading screen.
	 *
	 * @return the rule
	 */
	public @NotNull LoadingScreenRule loadingScreen() {
		return loadingScreen;
	}

	/**
	 * Returns the dialogs.
	 *
	 * @return the dialogs by ID, in its order
	 */
	public @NotNull Map<String, Dialog> dialogs() {
		return dialogs;
	}

	private LoadingScreenRule readLoadingScreen() {
		SettingsDocument settings = configura.withDefaults(SettingsDefaults.class).update(folder.resolve("settings"), SettingsDocument.class);
		try {
			return settings.toLoadingScreen();
		} catch (IllegalArgumentException invalid) {
			Logger.warn("Nobody is asked on the loading screen, because of loadingScreen in the settings of the dialogs: %s", invalid.getMessage());

			return LoadingScreenRule.builder().enabled(false).build();
		}
	}

	private void writeShipped(Path dialogsFolder) throws IOException {
		for (String id : SHIPPED) {
			Path file = dialogsFolder.resolve(id + configura.extension());
			Files.createDirectories(file.getParent());
			try (InputStream shipped = DialogsFiles.class.getResourceAsStream("shipped/" + id + ".json")) {
				configura.writeNode(file, configura.readNode(shipped));
			}
		}
	}

	private Map<String, Dialog> readDialogs(Path dialogsFolder) throws IOException {
		Map<String, Dialog> read = new LinkedHashMap<>();
		for (String id : ids(dialogsFolder)) {
			Path file = dialogsFolder.resolve(id + configura.extension());
			try {
				read.put(id, configura.read(file, DialogDocument.class).toDialog(id));
			} catch (IllegalArgumentException invalid) {
				Logger.warn("The dialog in %s is left out: %s", file, invalid.getMessage());
			} catch (ConfigException unreadable) {
				Logger.warn("The dialog in %s is left out, it cannot be read: %s", file,
						unreadable.getCause() == null ? unreadable.getMessage() : unreadable.getCause().getMessage());
			}
		}

		return Collections.unmodifiableMap(read);
	}

	private List<String> ids(Path dialogsFolder) throws IOException {
		String extension = configura.extension();
		try (Stream<Path> files = Files.walk(dialogsFolder)) {
			return files.filter(Files::isRegularFile)
					.map(file -> dialogsFolder.relativize(file).toString().replace('\\', '/'))
					.filter(path -> path.endsWith(extension))
					.map(path -> path.substring(0, path.length() - extension.length()))
					.sorted()
					.toList();
		}
	}
}
