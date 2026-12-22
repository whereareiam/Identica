package me.whereareiam.identica.adapter.command.executor.admin.base;

import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.util.UniqueIdUtil;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.BiFunction;

/**
 * A command on the account a sender names by username or unique id.
 */
public abstract class AdminCommand {
	private final @NotNull AccountService accountService;
	private final @NotNull CommandMessages messages;

	protected AdminCommand(@NotNull AccountService accountService, @NotNull CommandMessages messages) {
		this.accountService = accountService;
		this.messages = messages;
	}

	protected @NotNull AccountService accountService() {
		return accountService;
	}

	/**
	 * Finds the account a sender means. When none or several match, the sender is told so instead.
	 *
	 * @param sender who ran the command
	 * @param target what the sender typed
	 * @param pick   makes an account of several clickable, so a click runs the command for it
	 * @return the account, or {@code null} when it is not settled
	 */
	protected @Nullable Account resolveTarget(
			@NotNull Actor sender,
			@NotNull String target,
			@NotNull BiFunction<Value, String, Value> pick
	) {
		UUID parsed = UniqueIdUtil.parseUniqueId(target);
		List<Account> matches = parsed != null
				? accountService.find(parsed).stream().toList()
				: accountService.find(target);
		if (matches.isEmpty()) {
			sender.send(messages.accountNotFound(target));
			return null;
		}

		if (matches.size() > 1) {
			sender.send(AccountMatches.list(messages, target, matches, pick));
			return null;
		}

		return matches.getFirst();
	}
}
