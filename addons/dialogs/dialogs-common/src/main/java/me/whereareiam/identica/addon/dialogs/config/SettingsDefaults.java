package me.whereareiam.identica.addon.dialogs.config;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.identica.addon.dialogs.config.document.SettingsDocument;

import java.util.Map;

/**
 * The shipped settings: everyone is asked on the loading screen where the player's proxy and client allow it.
 */
public class SettingsDefaults implements DefaultsProvider<SettingsDocument> {
	@Override
	public SettingsDocument supply(SettingsDocument settings) {
		SettingsDocument.LoadingScreen loadingScreen = new SettingsDocument.LoadingScreen();
		loadingScreen.setEnabled(true);
		loadingScreen.setWhen(Map.of());
		settings.setLoadingScreen(loadingScreen);

		return settings;
	}
}
