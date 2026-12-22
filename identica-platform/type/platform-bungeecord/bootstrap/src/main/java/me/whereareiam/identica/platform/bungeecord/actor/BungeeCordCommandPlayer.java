package me.whereareiam.identica.platform.bungeecord.actor;

import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.platform.bungeecord.util.BaseComponentMapper;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

public class BungeeCordCommandPlayer extends Identity {
	private final ProxiedPlayer player;
	private final Audience audience;
	private final TextService texts;

	public BungeeCordCommandPlayer(@NotNull ProxiedPlayer player, @NotNull Audience audience, @NotNull TextService texts) {
		this(null, player, audience, texts, player.getName(), null);
	}

	public BungeeCordCommandPlayer(
			@Nullable UUID accountUniqueId,
			@NotNull ProxiedPlayer player,
			@NotNull Audience audience,
			@NotNull TextService texts,
			@NotNull String username,
			@Nullable Origin origin
	) {
		super(player.getUniqueId(), accountUniqueId, username, resolveIp(player), origin);
		this.player = player;
		this.audience = audience;
		this.texts = texts;
	}

	public ProxiedPlayer getSource() {
		return player;
	}

	@Override
	public void send(@NotNull Message message) {
		texts.messenger().send(this, message);
	}

	@Override
	public void disconnect(@NotNull List<Message> reasons) {
		Component reason = texts.reason(this, reasons);
		audience.sendMessage(reason);
		player.disconnect(BaseComponentMapper.map(reason));
	}

	@Override
	public boolean hasPermission(@NotNull String permission) {
		if (permission.isBlank()) return true;
		return player.hasPermission(permission);
	}

	@Override
	public @NotNull Optional<Locale> getLanguage() {
		return Optional.ofNullable(player.getLocale());
	}

	@Override
	public @NotNull Audience getAudience() {
		return audience;
	}

	private static String resolveIp(@NotNull ProxiedPlayer player) {
		SocketAddress address = player.getSocketAddress();
		if (!(address instanceof InetSocketAddress inetSocketAddress))
			return null;

		if (inetSocketAddress.getAddress() != null)
			return inetSocketAddress.getAddress().getHostAddress();

		return inetSocketAddress.getHostString();
	}
}
