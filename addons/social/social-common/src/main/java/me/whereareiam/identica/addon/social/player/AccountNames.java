package me.whereareiam.identica.addon.social.player;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.document.AccountDocument;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.model.identity.Account;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * Names accounts for the bot.
 */
@RequiredArgsConstructor
public final class AccountNames {
	private final @NotNull AccountService accounts;

	/**
	 * Names an account, by its id when it has no name.
	 *
	 * @param account the account
	 * @return the account's id and name
	 */
	public @NotNull AccountDocument of(@NotNull UUID account) {
		return AccountDocument.of(account, accounts.find(account).map(Account::getUsername).orElse(account.toString()));
	}
}
