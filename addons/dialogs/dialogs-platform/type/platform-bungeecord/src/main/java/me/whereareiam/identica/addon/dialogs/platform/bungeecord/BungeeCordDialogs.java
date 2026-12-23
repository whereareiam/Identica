package me.whereareiam.identica.addon.dialogs.platform.bungeecord;

import me.whereareiam.identica.IdenticaAPI;
import me.whereareiam.identica.addon.dialogs.DialogsAddon;
import net.md_5.bungee.api.plugin.Plugin;

/**
 * The dialogs addon on BungeeCord, whose API shows dialogs itself. It needs Identica and starts once Identica is
 * ready.
 */
public final class BungeeCordDialogs extends Plugin {
	@Override
	public void onEnable() {
		IdenticaAPI.whenReady(identica -> DialogsAddon.start(identica, new BungeeCordDialogPlatform(this), getDataFolder().toPath()));
	}
}
