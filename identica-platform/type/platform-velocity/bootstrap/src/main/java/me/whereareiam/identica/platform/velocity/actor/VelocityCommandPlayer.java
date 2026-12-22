package me.whereareiam.identica.platform.velocity.actor;

import com.velocitypowered.api.proxy.Player;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.audience.Audience;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public class VelocityCommandPlayer extends Identity {
	private final Player player;
	private final TextService texts;

	public VelocityCommandPlayer(@NotNull Player player, @NotNull TextService texts) {
		this(null, player, texts, player.getUsername(), null);
	}

	public VelocityCommandPlayer(
			@Nullable UUID accountUniqueId,
			@NotNull Player player,
			@NotNull TextService texts,
			@NotNull String username,
			@Nullable Origin origin
	) {
		super(player.getUniqueId(), accountUniqueId, username, resolveIp(player), origin);
		this.player = player;
		this.texts = texts;
	}

	public Player getSource() {
		return player;
	}

	@Override
	public void send(@NotNull Message message) {
		texts.messenger().send(this, message);
	}

	@Override
	public void disconnect(@NotNull List<Message> reasons) {
		player.disconnect(texts.reason(this, reasons));
	}

	@Override
	public boolean hasPermission(@NotNull String permission) {
		if (permission.isBlank()) return true;
		return player.hasPermission(permission);
	}

	@Override
	public @NotNull Optional<Locale> getLanguage() {
		return Optional.ofNullable(player.getEffectiveLocale());
	}

	@Override
	public @NotNull Audience getAudience() {
		return player;
	}

	private static String resolveIp(@NotNull Player player) {
		if (player.getRemoteAddress() == null) return null;
		if (player.getRemoteAddress().getAddress() != null)
			return player.getRemoteAddress().getAddress().getHostAddress();

		return player.getRemoteAddress().getHostString();
	}
}
