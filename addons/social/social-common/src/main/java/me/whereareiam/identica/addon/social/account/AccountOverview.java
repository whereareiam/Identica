package me.whereareiam.identica.addon.social.account;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.action.Action;
import me.whereareiam.identica.addon.social.action.ActionStatus;
import me.whereareiam.identica.addon.social.connection.document.AccountDocument;
import me.whereareiam.identica.addon.social.connection.document.BotMessage;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.password.PasswordCodes;
import me.whereareiam.identica.addon.social.player.OnlinePlayers;
import me.whereareiam.identica.addon.social.verification.LinkedMethod;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationState;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.SessionConnection;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Shows a member the accounts that are linked to them. Whether an account is online is what this proxy knows; the bot
 * asks every proxy.
 */
@RequiredArgsConstructor
public final class AccountOverview implements Action {
	private final @NotNull LinkStore links;
	private final @NotNull AccountService accounts;
	private final @NotNull OnlinePlayers players;
	private final @NotNull SessionService sessions;
	private final @NotNull ConfirmationState confirmation;
	private final @NotNull VerificationService verification;
	private final @NotNull ProviderLinkPersistenceService providers;
	private final @NotNull PasswordCodes passwords;

	@Override
	public @NotNull NetworkMessage.NetworkMessageBuilder run(@NotNull String platform, @NotNull BotMessage message) {
		List<LinkEntity> linked = message.getUser() == null ? List.of() : links.of(new Member(platform, message.getUser()));

		return ActionStatus.OK.result().accounts(linked.stream().map(this::describe).toList());
	}

	private AccountDocument describe(LinkEntity link) {
		UUID uniqueId = link.getUniqueId();
		Account account = accounts.find(uniqueId).orElse(null);
		Identity player = players.loggedIn(uniqueId).orElse(null);

		return AccountDocument.builder()
				.id(uniqueId.toString())
				.name(account != null ? account.getUsername() : uniqueId.toString())
				.online(player != null)
				.since(since(player, uniqueId))
				.lastSeen(account != null ? account.getLastSeenAt() : null)
				.blockedSince(link.getBlockedAt())
				.confirmation(confirmation.isOn(uniqueId))
				.confirmationAvailable(isConfirmationAvailable(uniqueId))
				.notices(link.isNotices())
				.passwordReset(passwords.isAvailable(uniqueId))
				.linkedAt(link.getLinkedAt())
				.build();
	}

	private @Nullable Long since(@Nullable Identity player, UUID account) {
		if (player == null) return null;

		return sessions.findByConnection(account, SessionConnection.of(player.getUniqueId())).join()
				.map(Session::getCreatedAt)
				.orElse(null);
	}

	private boolean isConfirmationAvailable(UUID account) {
		return providers.findByUniqueId(account).stream()
				.anyMatch(provider -> verification.isMethodAvailable(provider.getProviderId(), LinkedMethod.ID));
	}
}
