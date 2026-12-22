package me.whereareiam.identica.adapter.command.executor.admin;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.executor.admin.base.AdminCommand;
import me.whereareiam.identica.adapter.command.suggestion.CrossPlayerSuggestions;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.adapter.command.text.UsernameCommandMessages;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.identity.UsernameChangedEvent;
import me.whereareiam.identica.identity.account.AccountService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.model.identity.provider.AccountProviderLink;
import me.whereareiam.identica.model.identity.username.AccountUsernameDuplicate;
import me.whereareiam.identica.model.identity.username.AccountUsernameHistoryEntry;
import me.whereareiam.identica.model.identity.username.UsernameWriteResult;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.persistence.username.AccountUsernameDuplicatePersistenceService;
import me.whereareiam.identica.persistence.username.AccountUsernamePersistenceService;
import me.whereareiam.identica.type.identity.AccountUsernameSource;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Manages usernames by hand: lists the usernames that several accounts share without regard to case, so that an
 * administrator can leave each of them to one account, and renames an account. A name set by hand is never changed
 * by Identica afterwards.
 */
@Singleton
public class UsernameCommand extends AdminCommand {
	private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
	private static final String NONE = "-";
	private static final String RENAME = "admin-username-rename";

	private final UsernameCommandMessages messages;
	private final CommandLinks links;
	private final AccountUsernameDuplicatePersistenceService duplicatePersistenceService;
	private final AccountUsernamePersistenceService usernamePersistenceService;
	private final ProviderLinkPersistenceService providerLinkPersistenceService;
	private final EventManager eventManager;

	@Inject
	public UsernameCommand(
			@NotNull AccountService accountService,
			@NotNull CommandMessages messages,
			@NotNull CommandLinks links,
			@NotNull AccountUsernameDuplicatePersistenceService duplicatePersistenceService,
			@NotNull AccountUsernamePersistenceService usernamePersistenceService,
			@NotNull ProviderLinkPersistenceService providerLinkPersistenceService,
			@NotNull EventManager eventManager
	) {
		super(accountService, messages);
		this.messages = messages.username();
		this.links = links;
		this.duplicatePersistenceService = duplicatePersistenceService;
		this.usernamePersistenceService = usernamePersistenceService;
		this.providerLinkPersistenceService = providerLinkPersistenceService;
		this.eventManager = eventManager;
	}

	@Definition(RENAME)
	@Command("identica admin username rename <target> <username>")
	public void rename(
			@NotNull Actor sender,
			@Argument(value = "target", suggestions = CrossPlayerSuggestions.KEY) String target,
			@Argument("username") String username
	) {
		if (!USERNAME.matcher(username).matches()) {
			sender.send(messages.invalid(username));
			return;
		}

		Account account = resolveTarget(sender, target, (match, uniqueId) -> links.suggest(match, RENAME, uniqueId));
		if (account == null) return;

		AccountUsernameHistoryEntry change = AccountUsernameHistoryEntry.builder()
				.uniqueId(account.getUniqueId())
				.oldUsername(account.getUsername())
				.newUsername(username)
				.source(AccountUsernameSource.MANUAL)
				.changedAt(System.currentTimeMillis())
				.build();
		UsernameWriteResult result = usernamePersistenceService.rename(change);
		if (!result.isWritten()) {
			sender.send(messages.taken(String.valueOf(result.getHolderUniqueId()), username));
			return;
		}

		eventManager.call(new UsernameChangedEvent(account.getUniqueId(), account.getUsername(), username, null));
		sender.send(messages.renamed(account.getUsername(), username, account.getUniqueId().toString()));
	}

	@Definition("admin-username-duplicates")
	@Command("identica admin username duplicates")
	public void duplicates(@NotNull Actor sender) {
		List<AccountUsernameDuplicate> duplicates = duplicatePersistenceService.findAll();
		if (duplicates.isEmpty()) {
			sender.send(messages.noDuplicates());
			return;
		}

		List<Value> lines = new ArrayList<>();
		for (AccountUsernameDuplicate duplicate : duplicates) {
			lines.add(Value.nested(messages.duplicate(duplicate.getUsername(), duplicate.getAccounts().size())));
			for (Account account : duplicate.getAccounts())
				lines.add(Value.nested(holder(account)));
		}

		sender.send(messages.duplicates(duplicates.size(), CommandLinks.lines(lines)));
	}

	private @NotNull Message holder(@NotNull Account account) {
		String uniqueId = account.getUniqueId().toString();
		Value shown = links.suggest(Value.text(uniqueId), RENAME, uniqueId);
		if (account.getLastSeenAt() <= 0) return messages.unseenHolder(shown, account.getUsername(), providers(account));

		return messages.holder(shown, account.getUsername(), providers(account), new Date(account.getLastSeenAt()));
	}

	private @NotNull String providers(@NotNull Account account) {
		String providers = providerLinkPersistenceService.findByUniqueId(account.getUniqueId()).stream()
				.map(AccountProviderLink::getProviderId)
				.collect(Collectors.joining(", "));

		return providers.isEmpty() ? NONE : providers;
	}
}
