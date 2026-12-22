package me.whereareiam.identica.testing.journey;

import me.whereareiam.anvil.api.process.ProcessConsole;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.adapter.command.text.AccountCommandMessages;
import me.whereareiam.identica.adapter.command.text.MigrationCommandMessages;
import me.whereareiam.identica.adapter.command.text.SessionCommandMessages;
import me.whereareiam.identica.adapter.command.text.UsernameCommandMessages;
import me.whereareiam.identica.testing.environment.IdenticaFiles;
import me.whereareiam.identica.testing.environment.IdenticaNetwork;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * An administrator at one proxy's console. Every command waits for the answer Identica is configured to give,
 * so the next step starts after the proxy has acted.
 */
public final class Administrator {
	private static final Duration TIMEOUT = Duration.ofSeconds(15);

	private final ProcessConsole console;
	private final IdenticaMessages identica = new IdenticaMessages(() -> "Console");
	private final ProxyTexts texts;
	/** What the proxy printed since the previous command was sent, or since it started before the first one. */
	private ConsoleLines sinceCommand;

	private Administrator(ScenarioContext anvil, String proxy) {
		this.console = anvil.processes().proxy(proxy).console();
		this.texts = new ProxyTexts(IdenticaFiles.of(anvil, proxy));
		this.sinceCommand = ConsoleLines.fromStart(console);
	}

	/**
	 * Returns the administrator of one proxy.
	 */
	public static Administrator at(ScenarioContext anvil, String proxy) {
		return new Administrator(anvil, proxy);
	}

	/**
	 * Deletes an account and confirms the deletion.
	 */
	public Administrator deletes(String username) {
		requestsDeletionOf(username);
		run("identica admin delete confirm", delete().done(identica.any("uniqueId")));
		return this;
	}

	/**
	 * Asks to delete an account and leaves the request waiting for confirmation.
	 */
	public Administrator requestsDeletionOf(String username) {
		run("identica admin delete " + username, delete().request(username, identica.any("uniqueId"), Value.nested(delete().confirm()), Value.nested(delete().cancel())));
		return this;
	}

	public Administrator cancelsDeletion() {
		run("identica admin delete cancel", delete().cancelled());
		return this;
	}

	/**
	 * Confirms a deletion requested longer ago than the confirmation window, which deletes nothing.
	 */
	public Administrator confirmsExpiredDeletion() {
		run("identica admin delete confirm", delete().expired());
		return this;
	}

	public Administrator findsNoDeletionToConfirm() {
		run("identica admin delete confirm", delete().noPending());
		return this;
	}

	/**
	 * Ends the session of an online player.
	 */
	public Administrator endsSessionOf(String username) {
		run("identica admin session end " + username, sessions().ended(Value.text(username), identica.any("uniqueId")));
		return this;
	}

	/**
	 * Asks for a player's session and expects the proxy to describe one.
	 */
	public Administrator findsSessionOf(String username) {
		run("identica admin session info " + username, session(username, identica.anyValue("server")));
		return this;
	}

	/**
	 * Asks for a player's session and expects the proxy to find none.
	 */
	public Administrator findsNoSessionOf(String username) {
		run("identica admin session info " + username, sessions().notFound(username));
		return this;
	}

	/**
	 * Asks for a player's session and expects the proxy to describe the one held by the named proxy, and none
	 * held by another.
	 *
	 * @param proxy proxy holding the account's connection
	 */
	public Administrator findsSessionOf(String username, String proxy) {
		runHeldBy("identica admin session info " + username,
				server -> session(username, server), proxy);
		return this;
	}

	/**
	 * Lists the sessions and expects exactly the ones held by the named proxies.
	 */
	public Administrator listsSessionsHeldBy(String... proxies) {
		runHeldBy("identica admin session list",
				server -> sessions().entry(identica.anyValue("uniqueId"), identica.anyValue("provider"), identica.anyValue("username"), server), proxies);
		return this;
	}

	/**
	 * Clears an account's provider data and confirms it.
	 */
	/**
	 * Resets the two-step verification of an account, by username or unique id, as {@code /identica admin 2fa reset}.
	 */
	public Administrator resetsVerificationOf(String target) {
		run("identica admin 2fa reset " + target, identica.verification().reset().completed(target));
		return this;
	}

	public Administrator clears(String username) {
		requestsClearOf(username);
		run("identica admin clear confirm", clear().done(identica.any("uniqueId")));
		return this;
	}

	/**
	 * Asks to clear an account and leaves the request waiting for confirmation.
	 */
	public Administrator requestsClearOf(String username) {
		run("identica admin clear " + username, clear().request(username, identica.any("uniqueId"), Value.nested(clear().confirm()), Value.nested(clear().cancel())));
		return this;
	}

	public Administrator cancelsClear() {
		run("identica admin clear cancel", clear().cancelled());
		return this;
	}

	public Administrator findsNoClearToConfirm() {
		run("identica admin clear confirm", clear().noPending());
		return this;
	}

	/**
	 * Reserves a UUID for a username, so the account registered under that username gets it.
	 */
	public Administrator reserves(String username, UUID uniqueId) {
		run("identica admin reservation set " + username + " " + uniqueId,
				reservation().set(username, uniqueId.toString()));
		return this;
	}

	/**
	 * Asks for a username's reservation and expects the proxy to name the reserved UUID.
	 */
	public Administrator findsReservation(String username, UUID uniqueId) {
		run("identica admin reservation info " + username,
				reservation().info(username, uniqueId.toString()));
		return this;
	}

	/**
	 * Asks for a username's reservation and expects the proxy to find none.
	 */
	public Administrator findsNoReservation(String username) {
		run("identica admin reservation info " + username, reservation().notFound(username));
		return this;
	}

	/**
	 * Removes a username's reservation.
	 */
	public Administrator deletesReservation(String username) {
		run("identica admin reservation delete " + username, reservation().deleted(username));
		return this;
	}

	/**
	 * Lists the usernames several accounts share and expects the proxy to name the given one, in lower case.
	 */
	public Administrator findsDuplicateUsername(String username) {
		run("identica admin username duplicates", usernames().duplicate(username, 0).with("count", identica.any("count")));
		return this;
	}

	/**
	 * Lists the usernames several accounts share and expects the proxy to find none.
	 */
	public Administrator findsNoDuplicateUsernames() {
		run("identica admin username duplicates", usernames().noDuplicates());
		return this;
	}

	/**
	 * Renames an account by hand and expects the proxy to confirm the new username.
	 */
	public Administrator renamesUsername(String target, String username) {
		run("identica admin username rename " + target + " " + username, usernames().renamed(identica.any("previous"), username, identica.any("uniqueId")));
		return this;
	}

	/**
	 * Tries to rename an account by hand to a username another account holds, and expects the proxy to refuse.
	 */
	public Administrator cannotRenameUsernameTo(String target, String username) {
		run("identica admin username rename " + target + " " + username, usernames().taken(identica.any("holder"), username));
		return this;
	}

	private AccountCommandMessages.Delete delete() {
		return identica.commands().account().delete();
	}

	private AccountCommandMessages.Clear clear() {
		return identica.commands().account().clear();
	}

	private AccountCommandMessages.Reservation reservation() {
		return identica.commands().account().reservation();
	}

	private UsernameCommandMessages usernames() {
		return identica.commands().username();
	}

	private SessionCommandMessages sessions() {
		return identica.commands().session();
	}

	/**
	 * Returns the description of a player's session that names the proxy holding it.
	 */
	private Message session(String username, Value server) {
		return sessions().info(
				Value.text(username),
				identica.any("uniqueId"),
				identica.anyValue("subject"),
				identica.anyValue("session"),
				identica.anyValue("provider"),
				identica.anyValue("ip"),
				server,
				identica.anyValue("connection"),
				identica.anyTime(),
				identica.anyValue("original"),
				identica.anyValue("effective")
		);
	}

	/**
	 * Registers a Credential account for a player who has never joined, as an operator moving accounts from another
	 * plugin does.
	 */
	public Administrator registersCredential(String username, String password) {
		run("identica credential register " + username + " " + password, identica.credential().admin().registered());
		return this;
	}

	/**
	 * Tries to register a Credential account for a username an account holds already, and expects the proxy to
	 * refuse and name that account.
	 *
	 * @param holder         the username of the account that holds it
	 * @param holderUniqueId the UUID of that account
	 */
	public Administrator cannotRegisterCredential(String username, String password, String holder, UUID holderUniqueId) {
		run("identica credential register " + username + " " + password,
				identica.credential().admin().accountExists(username, holder, holderUniqueId.toString()));
		return this;
	}

	/**
	 * Sets a new password for a player's Credential account.
	 */
	public Administrator setsPassword(String username, String password) {
		run("identica credential setpassword " + username + " " + password, identica.credential().admin().passwordSet());
		return this;
	}

	/**
	 * Restricts new joins through a provider to the players its configured signals allow.
	 */
	public Administrator restrictsJoins(Provider provider) {
		run("identica admin provider restriction join enable " + provider.getId(), identica.joinRestriction().enabled(provider.getDisplayName(), provider.getId(), identica.anyValue("allow")));
		return this;
	}

	/**
	 * Tries to restrict joins through a provider whose join restriction is not configured, and expects Identica to
	 * refuse.
	 */
	public Administrator cannotRestrictJoins(Provider provider) {
		run("identica admin provider restriction join enable " + provider.getId(), identica.joinRestriction().enableFailed(provider.getId()));
		return this;
	}

	/**
	 * Moves a player's account to another provider and expects the move to start. An online player is disconnected
	 * and meets the move when joining again.
	 */
	public Administrator startsMigrationOf(String username, Provider provider) {
		run("identica migration start " + username + " " + provider.getId(),
				migration().started(username, provider.getId()));
		return this;
	}

	/**
	 * Tries to move a player's account to another provider and expects Identica to find a move already started.
	 */
	public Administrator findsMigrationAlreadyStartedOf(String username, Provider provider) {
		run("identica migration start " + username + " " + provider.getId(),
				migration().pendingExists(username));
		return this;
	}

	/**
	 * Cancels a player's started move and expects Identica to confirm it.
	 */
	public Administrator cancelsMigrationOf(String username) {
		run("identica migration cancel " + username, migration().cancelled(username));
		return this;
	}

	/**
	 * Tries to cancel a player's move and expects Identica to find none.
	 */
	public Administrator findsNoMigrationToCancelOf(String username) {
		run("identica migration cancel " + username, migration().noPending(username));
		return this;
	}

	/**
	 * Lists the provider links of an account and expects each provider in it, the primary one marked as such.
	 */
	public Administrator listsLinksOf(String username, Provider primary, Provider... others) {
		run("identica migration list " + username, migration().list(username, identica.anyValue("links")));
		seesOnConsole(primary.getId(), "primary");
		for (Provider other : others)
			seesOnConsole(other.getId());

		return this;
	}

	public Administrator makesPrimary(String username, Provider provider) {
		run("identica migration primary " + username + " " + provider.getId(),
				migration().primarySet(provider.getId(), username));
		return this;
	}

	public Administrator findsAlreadyPrimary(String username, Provider provider) {
		run("identica migration primary " + username + " " + provider.getId(),
				migration().alreadyPrimary(provider.getId(), username));
		return this;
	}

	public Administrator dropsLink(String username, Provider provider) {
		run("identica migration drop " + username + " " + provider.getId(),
				migration().dropped(provider.getId(), username));
		return this;
	}

	public Administrator cannotDropPrimaryLink(String username, Provider provider) {
		run("identica migration drop " + username + " " + provider.getId(), migration().primaryDropDenied());
		return this;
	}

	public Administrator findsNoLink(String username, Provider provider) {
		run("identica migration drop " + username + " " + provider.getId(),
				migration().notLinked(provider.getId(), username));
		return this;
	}

	private MigrationCommandMessages migration() {
		return identica.commands().migration();
	}

	/**
	 * Reloads Identica's configuration and expects it to succeed.
	 */
	public Administrator reloads() {
		run("identica admin reload", identica.commands().reload().done());
		return this;
	}

	/**
	 * Reloads Identica's configuration and expects it to fail with the configured error answer.
	 */
	public Administrator failsToReload() {
		run("identica admin reload", identica.commands().reload().failed(identica.any("error")));
		return this;
	}

	/**
	 * Expects the console to show a line containing every text since the previous command was sent, or since the
	 * proxy started before the first one, such as what an addon logs when it starts or reacts to a command.
	 */
	public Administrator seesOnConsole(String... texts) {
		List<String> expected = List.of(texts);
		Instant deadline = Instant.now().plus(TIMEOUT);
		while (true) {
			List<String> lines = sinceCommand.lines();
			if (lines.stream().anyMatch(line -> expected.stream().allMatch(line::contains))) return this;
			if (Instant.now().isAfter(deadline))
				fail("The console did not show a line with " + expected + "; console: " + lines);

			pause(100);
		}
	}

	/**
	 * Tries to reset the two-step verification of an account that does not exist and is told it was not found.
	 */
	public Administrator findsNoVerificationToResetOf(String target) {
		run("identica admin 2fa reset " + target, identica.verification().reset().targetNotFound(target));
		return this;
	}

	/**
	 * Asks for the command help and expects every given text in the answer, such as the commands it lists.
	 */
	public Administrator readsHelpWith(String... texts) {
		run("identica help", identica.commandant().help().title("Identica"));
		return seesOnConsole(texts);
	}

	/**
	 * Lifts the join restriction of a provider.
	 */
	public Administrator liftsJoinRestriction(Provider provider) {
		run("identica admin provider restriction join disable " + provider.getId(), identica.joinRestriction().disabled(provider.getDisplayName(), provider.getId()));
		return this;
	}

	/**
	 * Answers the waiting step of a player the example addon's checkpoints hold, through the provider's own command,
	 * from the console, and waits until a checkpoint ran it. A checkpoint on the step's server holds the player a
	 * moment after they entered its world, so the console asks again while no checkpoint holds the player yet.
	 *
	 * @param username the held player
	 * @param command the command to run as the player, without its slash
	 */
	public Administrator answersFor(String username, String command) {
		String answered = "Example checkpoint answered for " + username + ": true";
		String notHeld = "Example checkpoint holds no " + username;
		Instant deadline = Instant.now().plus(TIMEOUT);
		while (true) {
			ConsoleLines output = ConsoleLines.from(console);
			sinceCommand = output;
			console.sendCommand("examplehold " + username + " " + command);
			while (true) {
				String lines = String.join("\n", output.lines());
				if (lines.contains(answered)) return this;
				if (lines.contains(notHeld)) break;
				if (Instant.now().isAfter(deadline))
					fail("The example checkpoint did not answer for " + username + "; console: " + output.lines());

				pause(100);
			}
			if (Instant.now().isAfter(deadline))
				fail("No example checkpoint held " + username + "; console: " + output.lines());

			pause(250);
		}
	}

	/**
	 * Sends a command until its answer shows a message once for each named proxy and for no other proxy of the
	 * cluster. The message names the proxy holding a session. The command is repeated because a session ends a moment after its player's disconnect is reported.
	 */
	private void runHeldBy(String command, Function<Value, Message> message, String... proxies) {
		Set<String> holding = Set.of(proxies);
		Instant deadline = Instant.now().plus(TIMEOUT);
		while (true) {
			ConsoleLines output = ConsoleLines.from(console);
			console.sendCommand(command);
			pause(500);

			String answer = String.join("\n", output.lines());
			boolean exact = true;
			for (String proxy : List.of(IdenticaNetwork.PROXY_A, IdenticaNetwork.PROXY_B))
				exact &= texts.text(message.apply(Value.text(proxy))).in(answer) == holding.contains(proxy);
			if (exact) return;
			if (Instant.now().isAfter(deadline))
				fail("The proxy did not answer \"" + command + "\" with sessions held by exactly " + holding + "; console: " + answer);
		}
	}

	private static void pause(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while waiting for the console", interrupted);
		}
	}

	/**
	 * Sends a command and waits until the console shows the answer.
	 */
	private void run(String command, Message answer) {
		MessageText expected = texts.text(answer);
		ConsoleLines output = ConsoleLines.from(console);
		sinceCommand = output;
		console.sendCommand(command);

		Instant deadline = Instant.now().plus(TIMEOUT);
		while (true) {
			List<String> lines = output.lines();
			if (expected.in(String.join("\n", lines))) return;
			if (Instant.now().isAfter(deadline))
				fail("The proxy did not answer \"" + command + "\" with " + expected + "; console: " + lines);

			pause(100);
		}
	}
}
