package me.whereareiam.identica.addon.social.platform.bungeecord;

import me.whereareiam.identica.IdenticaAPI;
import me.whereareiam.identica.addon.social.SocialAddon;
import net.md_5.bungee.api.plugin.Plugin;

/**
 * The social addon on BungeeCord. It needs Identica and starts once Identica is ready.
 */
public final class BungeeCordSocial extends Plugin {
	@Override
	public void onEnable() {
		IdenticaAPI.whenReady(identica -> SocialAddon.start(identica, getDataFolder().toPath()));
	}
}
