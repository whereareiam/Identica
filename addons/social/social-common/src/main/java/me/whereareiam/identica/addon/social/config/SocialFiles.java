package me.whereareiam.identica.addon.social.config;

import me.whereareiam.configura.Configura;
import me.whereareiam.identica.Reloadable;
import me.whereareiam.identica.addon.social.config.defaults.SocialCommandsDefaults;
import me.whereareiam.identica.addon.social.config.defaults.SocialSettingsDefaults;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;

/**
 * Reads the addon's files, writing the shipped ones on the first start. The settings are read again when Identica
 * reloads; the commands are registered once, at the start.
 */
public final class SocialFiles implements Reloadable {
	private final Configura configura;
	private final Path folder;
	private final Runnable reloaded;
	private volatile SocialSettings settings;

	/**
	 * Reads the settings.
	 *
	 * @param configura Identica's configuration reader and writer
	 * @param folder the addon's data folder
	 * @param reloaded told when the settings were read again
	 */
	public SocialFiles(@NotNull Configura configura, @NotNull Path folder, @NotNull Runnable reloaded) {
		this.configura = configura;
		this.folder = folder;
		this.reloaded = reloaded;
		this.settings = read();
	}

	public @NotNull SocialSettings settings() {
		return settings;
	}

	public @NotNull SocialCommands commands() {
		return configura.withDefaults(SocialCommandsDefaults.class).update(folder.resolve("commands"), SocialCommands.class);
	}

	@Override
	public void reload() {
		settings = read();
		reloaded.run();
	}

	private SocialSettings read() {
		return configura.withDefaults(SocialSettingsDefaults.class).update(folder.resolve("settings"), SocialSettings.class);
	}
}
