package me.whereareiam.identica.addon.social.platform.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.event.PostOrder;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Dependency;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import me.whereareiam.identica.IdenticaAPI;
import me.whereareiam.identica.addon.social.SocialAddon;
import me.whereareiam.identica.Constants;

import java.nio.file.Path;

/**
 * The social addon on Velocity. It needs Identica and starts once Identica is ready.
 */
@Plugin(
		id = "identica-social",
		name = "Identica-Social",
		version = Constants.VERSION,
		description = "Links Identica accounts to Discord",
		authors = {"whereareiam"},
		dependencies = @Dependency(id = "identica")
)
public final class VelocitySocial {
	private final Path folder;

	@Inject
	public VelocitySocial(@DataDirectory Path folder) {
		this.folder = folder;
	}

	@Subscribe(order = PostOrder.LAST)
	public void onInitialize(ProxyInitializeEvent event) {
		IdenticaAPI.whenReady(identica -> SocialAddon.start(identica, folder));
	}
}
