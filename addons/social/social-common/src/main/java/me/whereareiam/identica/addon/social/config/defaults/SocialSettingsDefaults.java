package me.whereareiam.identica.addon.social.config.defaults;

import me.whereareiam.configura.merge.defaults.DefaultsProvider;
import me.whereareiam.identica.addon.social.config.SocialSettings;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The shipped settings, with which the addon connects to nothing.
 */
public class SocialSettingsDefaults implements DefaultsProvider<SocialSettings> {
	@Override
	public SocialSettings supply(SocialSettings settings) {
		settings.setPlatforms(new LinkedHashMap<>(Map.of("discord", discord())));
		settings.setLink(link());
		settings.setPasswordReset(passwordReset());

		return settings;
	}

	private static SocialSettings.Platform discord() {
		SocialSettings.Platform discord = new SocialSettings.Platform();
		discord.setName("Discord");
		discord.setNetworkName("Identica");
		discord.setEnabled(false);
		discord.setUrl("https://bot.example.com/identica");
		discord.setNetwork("network");
		discord.setKey("");
		discord.setAllowUnencrypted(false);

		return discord;
	}

	private static SocialSettings.Link link() {
		SocialSettings.Link link = new SocialSettings.Link();
		link.setCodeLifetime(Duration.ofMinutes(5));
		link.setAccountsPerMember(1);

		return link;
	}

	private static SocialSettings.PasswordReset passwordReset() {
		SocialSettings.PasswordReset reset = new SocialSettings.PasswordReset();
		reset.setEnabled(true);
		reset.setCodeLifetime(Duration.ofMinutes(10));

		return reset;
	}
}
