package me.whereareiam.identica.platform.bungeecord;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.text.MessengerFactory;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.platform.LanguageOptions;
import me.whereareiam.keystone.platform.bungeecord.BungeeKeystone;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.format.adventure.TagPolicy;
import net.kyori.adventure.platform.bungeecord.BungeeAudiences;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Starts Identica's messenger through Keystone's BungeeCord platform.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class BungeeCordMessengerFactory implements MessengerFactory {
	private final BungeeCordIdentica plugin;
	private final BungeeAudiences audiences;

	@Override
	public @NotNull Messenger<Actor, Component> create(
			@NotNull Semantica semantica,
			@NotNull TagPolicy tags,
			@NotNull Consumer<LanguageOptions> languages,
			@NotNull Function<Actor, Recipient> recipients
	) {
		return BungeeKeystone.messenger(plugin, audiences, recipients)
				.semantica(semantica)
				.policy(tags)
				.languages(languages)
				.build();
	}
}
