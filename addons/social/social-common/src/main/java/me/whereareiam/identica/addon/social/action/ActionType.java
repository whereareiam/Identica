package me.whereareiam.identica.addon.social.action;

import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * What a bot can ask of a network.
 */
@RequiredArgsConstructor
public enum ActionType {
	REDEEM_CODE("link.redeem"),
	SHOW_ACCOUNTS("account.show"),
	KICK("account.kick"),
	BLOCK("account.block"),
	UNBLOCK("account.unblock"),
	UNLINK("account.unlink"),
	SET_NOTICES("notices.set"),
	SET_CONFIRMATION("confirmation.set"),
	RESET_PASSWORD("password.reset"),
	ANSWER_LOGIN("login.answer"),
	LOGIN_UNDELIVERED("login.undelivered"),
	LIST_LINKS("links.list");

	private static final Map<String, ActionType> BY_NAME = Arrays.stream(values())
			.collect(Collectors.toUnmodifiableMap(type -> type.name, Function.identity()));

	private final @NotNull String name;

	/**
	 * Finds a type by its name in the protocol.
	 *
	 * @param name the name, as the bot sent it
	 * @return the type, or empty when this version of the addon does not know it
	 */
	public static @NotNull Optional<ActionType> find(@Nullable String name) {
		return name == null ? Optional.empty() : Optional.ofNullable(BY_NAME.get(name));
	}
}
