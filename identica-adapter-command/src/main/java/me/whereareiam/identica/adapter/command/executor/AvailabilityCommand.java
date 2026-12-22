package me.whereareiam.identica.adapter.command.executor;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.persistence.AccountPersistenceService;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class AvailabilityCommand {
	private final AccountPersistenceService accountPersistenceService;
	private final CommandMessages messages;

	@Definition("availability-username")
	@Command("identica availability username <username>")
	public void availability(
			@NotNull Actor sender,
			@Argument("username") String username
	) {
		sender.send(isTaken(username)
				? messages.availability().taken(username)
				: messages.availability().free(username));
	}

	private boolean isTaken(@NotNull String username) {
		List<Account> accounts = accountPersistenceService.findByUsername(username);
		if (accounts.isEmpty()) return false;

		for (Account account : accounts) {
			if (account == null) continue;
			if (username.equalsIgnoreCase(account.getUsername()))
				return true;
		}

		return false;
	}
}
