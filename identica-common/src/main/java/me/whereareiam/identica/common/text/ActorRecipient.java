package me.whereareiam.identica.common.text;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.keystone.Recipient;
import me.whereareiam.keystone.type.part.ActionBar;
import me.whereareiam.keystone.type.part.BossBar;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.keystone.type.part.Sound;
import me.whereareiam.keystone.type.part.Title;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * An actor as Keystone sees it. A player sees Keystone's own kinds of parts only in a server's world; a kind an addon
 * adds, such as a dialog, decides itself when a client shows it.
 */
@RequiredArgsConstructor
class ActorRecipient implements Recipient {
	private static final Set<Class<?>> WORLD_PARTS = Set.of(Chat.class, ActionBar.class, Title.class, BossBar.class, Sound.class);

	private final Actor actor;
	private final ClientWorlds worlds;

	@Override
	public @NotNull String name() {
		return actor.getUsername();
	}

	@Override
	public @NotNull Optional<UUID> uniqueId() {
		return actor instanceof Identity identity ? Optional.of(identity.getUniqueId()) : Optional.empty();
	}

	@Override
	public @NotNull Optional<Locale> clientLanguage() {
		return actor.getLanguage();
	}

	@Override
	public @NotNull Audience audience() {
		return actor.getAudience();
	}

	@Override
	public boolean isConsole() {
		return actor.isConsole();
	}

	@Override
	public boolean sees(@NotNull PartKind<?, ?> kind) {
		return !(actor instanceof Identity identity)
				|| !WORLD_PARTS.contains(kind.part())
				|| worlds.contains(identity.getUniqueId());
	}
}
