package me.whereareiam.identica.adapter.command.executor.admin.base;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.function.BiFunction;

/**
 * Lists the accounts that share a username, for the sender to pick one.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class AccountMatches {
	/**
	 * Lists accounts.
	 *
	 * @param messages the commands' texts
	 * @param target   the username the sender typed
	 * @param matches  the accounts
	 * @param pick     makes an account, given its text and unique id, clickable
	 * @return the list
	 */
	public static @NotNull Message list(
			@NotNull CommandMessages messages,
			@NotNull String target,
			@NotNull List<Account> matches,
			@NotNull BiFunction<Value, String, Value> pick
	) {
		List<Value> accounts = matches.stream()
				.map(account -> {
					String uniqueId = account.getUniqueId().toString();
					return pick.apply(Value.nested(messages.matches().account(uniqueId, account.getUsername())), uniqueId);
				})
				.toList();

		return messages.matches().list(matches.size(), target, CommandLinks.lines(accounts));
	}
}
