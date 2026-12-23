package me.whereareiam.identica.addon.social.player;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.pipeline.PendingScenarioService;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

/**
 * The players on this proxy. A network without Redis knows of no others, so whatever is done to a player is done by
 * the proxy they are on.
 */
@RequiredArgsConstructor
public final class OnlinePlayers {
	private final @NotNull IdentityService identities;
	private final @NotNull PendingScenarioService pending;

	/**
	 * Finds whoever is connected as an account, also when they have not logged in yet.
	 *
	 * @param account the account
	 * @return the connection, or empty when there is none on this proxy
	 */
	public @NotNull Optional<Identity> connected(@NotNull UUID account) {
		return identities.findByAccountUniqueId(account);
	}

	/**
	 * Finds the player who is logged in to an account. Someone who only joined with its name does not count.
	 *
	 * @param account the account
	 * @return the player, or empty when nobody on this proxy is logged in to it
	 */
	public @NotNull Optional<Identity> loggedIn(@NotNull UUID account) {
		return connected(account).filter(this::isLoggedIn);
	}

	public boolean isLoggedIn(@NotNull Identity identity) {
		return identity.getAccountUniqueId() != null && !pending.isPending(identity.getUniqueId());
	}
}
