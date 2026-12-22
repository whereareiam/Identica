package me.whereareiam.identica.common.text;

import me.whereareiam.keystone.Recipient;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * A connection refused before it became a player: its client reported no language yet and is shown nothing but the
 * reason.
 */
final class ConnectingRecipient implements Recipient {
	@Override
	public @NotNull String name() {
		return "";
	}

	@Override
	public @NotNull Optional<UUID> uniqueId() {
		return Optional.empty();
	}

	@Override
	public @NotNull Optional<Locale> clientLanguage() {
		return Optional.empty();
	}

	@Override
	public @NotNull Audience audience() {
		return Audience.empty();
	}
}
