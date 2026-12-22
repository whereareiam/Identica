package me.whereareiam.identica.platform.velocity;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import com.velocitypowered.api.proxy.ProxyServer;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.text.MessengerFactory;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.platform.LanguageOptions;
import me.whereareiam.keystone.platform.velocity.VelocityKeystone;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Starts Identica's messenger through Keystone's Velocity platform.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class VelocityMessengerFactory implements MessengerFactory {
	private final ProxyServer server;
	private final VelocityIdentica plugin;
	private final Logger logger;

	@Override
	public @NotNull Messenger<Actor, Component> create(
			@NotNull Semantica semantica,
			@NotNull TagPolicy tags,
			@NotNull Consumer<LanguageOptions> languages,
			@NotNull Function<Actor, Recipient> recipients
	) {
		return VelocityKeystone.messenger(server, plugin, logger, recipients)
				.semantica(semantica)
				.policy(tags)
				.languages(languages)
				.build();
	}
}
