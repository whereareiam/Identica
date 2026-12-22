package me.whereareiam.identica.platform.bungeecord.actor;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.audience.Audience;
import net.md_5.bungee.api.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
public class BungeeCordCommandConsole implements Actor {
	@Getter
	private final CommandSender source;
	private final Audience audience;
	private final TextService texts;

	@Override
	public @NotNull UUID getUniqueId() {
		return new UUID(0L, 0L);
	}

	@Override
	public @NotNull String getUsername() {
		return "Console";
	}

	@Override
	public void send(@NotNull Message message) {
		texts.messenger().send(this, message);
	}

	@Override
	public boolean hasPermission(@NotNull String permission) {
		if (permission.isBlank()) return true;
		return source.hasPermission(permission);
	}

	@Override
	public @NotNull Optional<Locale> getLanguage() {
		return Optional.empty();
	}

	@Override
	public @NotNull Audience getAudience() {
		return audience;
	}

	@Override
	public boolean isConsole() {
		return true;
	}
}
