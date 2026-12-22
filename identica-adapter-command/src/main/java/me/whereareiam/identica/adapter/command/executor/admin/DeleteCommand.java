package me.whereareiam.identica.adapter.command.executor.admin;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.executor.admin.base.ConfirmableAdminCommand;
import me.whereareiam.identica.adapter.command.suggestion.CrossPlayerSuggestions;
import me.whereareiam.identica.adapter.command.text.AccountCommandMessages;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.model.config.Commands;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.model.identity.AccountOperationRequest;
import me.whereareiam.identica.text.AccountMessages;
import me.whereareiam.semantica.Value;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

@Singleton
public class DeleteCommand extends ConfirmableAdminCommand<Account> {
	private final AccountCommandMessages.Delete messages;
	private final AccountMessages accountMessages;
	private final CommandLinks links;

	@Inject
	public DeleteCommand(
			@NotNull Provider<Commands> commandsProvider,
			@NotNull CommandMessages messages,
			@NotNull AccountMessages accountMessages,
			@NotNull CommandLinks links,
			@NotNull AccountService accountService
	) {
		super(commandsProvider, accountService, messages);
		this.messages = messages.account().delete();
		this.accountMessages = accountMessages;
		this.links = links;
	}

	@Definition("admin-delete")
	@Command("identica admin delete <target>")
	public void delete(
			@NotNull Actor sender,
			@Argument(value = "target", suggestions = CrossPlayerSuggestions.KEY) String target
	) {
		Account resolved = resolveTarget(sender, target, (account, uniqueId) -> links.run(account, "admin-delete", uniqueId));
		if (resolved == null) return;

		request(sender, resolved);
		sender.send(messages.request(
				target,
				resolved.getUniqueId().toString(),
				links.run(Value.nested(messages.confirm()), "admin-delete-confirm"),
				links.run(Value.nested(messages.cancel()), "admin-delete-cancel")
		));
	}

	@Definition("admin-delete-confirm")
	@Command("identica admin delete confirm")
	public void confirmDelete(@NotNull Actor sender) {
		Confirmation<Account> confirmation = confirm(sender);
		if (confirmation.status() == ConfirmationStatus.NO_PENDING) {
			sender.send(messages.noPending());
			return;
		}
		if (confirmation.status() == ConfirmationStatus.EXPIRED) {
			sender.send(messages.expired());
			return;
		}

		Account account = confirmation.value();
		if (account == null) return;

		try {
			accountService().delete(AccountOperationRequest.builder()
					.account(account)
					.disconnect(true)
					.disconnectMessage(accountMessages.deleted())
					.reason("admin-delete")
					.build());

			sender.send(messages.done(account.getUniqueId().toString()));
		} catch (Exception e) {
			sender.send(messages.failed(String.valueOf(e.getMessage())));
		}
	}

	@Definition("admin-delete-cancel")
	@Command("identica admin delete cancel")
	public void cancelDelete(@NotNull Actor sender) {
		sender.send(cancel(sender) ? messages.cancelled() : messages.noPending());
	}
}
