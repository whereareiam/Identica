package me.whereareiam.identica.common.text;

import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.platform.LanguageOptions;
import me.whereareiam.semantica.common.Semantica;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Starts Identica's messenger through the Keystone of the platform it runs on.
 */
public interface MessengerFactory {
	/**
	 * Builds a messenger to Identica's actors.
	 *
	 * @param semantica  the texts
	 * @param languages  the languages of a recipient, asked each time a text is sent
	 * @param recipients returns how Keystone sees an actor
	 * @return the messenger
	 */
	@NotNull Messenger<Actor, Component> create(
			@NotNull Semantica semantica,
			@NotNull Consumer<LanguageOptions> languages,
			@NotNull Function<Actor, Recipient> recipients
	);
}
