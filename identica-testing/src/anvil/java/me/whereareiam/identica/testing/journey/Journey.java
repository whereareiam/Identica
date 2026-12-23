package me.whereareiam.identica.testing.journey;

import me.whereareiam.anvil.api.player.SimulatedPlayer;
import me.whereareiam.anvil.api.player.config.PlayerOptions;
import me.whereareiam.anvil.api.player.model.PlayerProfile;
import me.whereareiam.anvil.api.player.model.SessionIdentity;
import me.whereareiam.anvil.api.player.type.DisconnectCause;
import me.whereareiam.anvil.api.process.RunningProcess;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.anvil.capability.commands.Commands;
import me.whereareiam.anvil.capability.commands.type.CommandCheck;
import me.whereareiam.anvil.capability.dialogs.DialogWatch;
import me.whereareiam.anvil.capability.dialogs.Dialogs;
import me.whereareiam.anvil.capability.dialogs.input.model.DialogInputValue;
import me.whereareiam.anvil.capability.dialogs.model.DialogButton;
import me.whereareiam.anvil.capability.messages.MessageWatch;
import me.whereareiam.anvil.capability.messages.Messages;
import me.whereareiam.anvil.capability.players.PlayerWatch;
import me.whereareiam.anvil.capability.players.Players;
import me.whereareiam.anvil.capability.session.Session;
import me.whereareiam.anvil.player.api.text.model.Text;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogAction;
import me.whereareiam.identica.testing.console.ConsoleLines;
import me.whereareiam.identica.testing.environment.Addon;
import me.whereareiam.identica.testing.environment.IdenticaFiles;
import me.whereareiam.identica.testing.environment.Platform;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.semantica.Message;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * One player's journey through the network. Every expectation checks what the player's client receives and, for
 * connections and server changes, what the proxy itself reports on its console, so a journey fails when either
 * Identica or the platform behaves differently.
 *
 * <p>Message expectations follow what the player's chat shows, as a vanilla client's chat does: a message that
 * reaches the client before it joined a server's world, such as while it still configures, is never seen. They only
 * consider messages shown since the previous expectation, so a prompt repeated after a reconnect is not satisfied by
 * its earlier occurrence.</p>
 */
public final class Journey {
	private static final Duration TIMEOUT = Duration.ofSeconds(20);
	private static final Duration SETTLE = Duration.ofSeconds(3);

	private final String name;
	private final String source;
	private final SimulatedPlayer player;
	private final ProxyReports reports;
	private final Session session;
	private final Messages messages;
	private final Commands commands;
	/** Messages the player's chat shows from the journey's start; each expectation continues after the previous one. */
	private final MessageWatch chat;
	private final Players proxyPlayers;
	/** The player joining the proxy and the backends it connects the player to, as the proxy reports it. */
	private final PlayerWatch routes;
	/** The player joining each backend, as the backend itself reports it. */
	private final Map<String, PlayerWatch> arrivals;
	private final Map<String, Players> backends;
	/** What the proxy prints from the journey's start on. */
	private final ConsoleLines proxy;
	private final IdenticaMessages identica;
	private final ProxyTexts texts;
	private final AddonDialogs addonDialogs;

	private String playedAs;
	/** Backend the player was last expected on. */
	private String backend;
	/** Proxy console lines up to and including the one the previous expectation matched. */
	private int console;
	/** Proxy console lines printed before the latest connection began. */
	private int attempted;
	private int connections;
	/** Whether the proxy has named the player of the current connection on its console. */
	private boolean named;
	private String matched = "";
	private MessageText matchedMessage;
	/** Dialogs the player is shown from the journey's start, or from the latest press; empty for a client before dialogs. */
	private DialogWatch dialogsShown;
	private me.whereareiam.anvil.capability.dialogs.model.Dialog shownDialog;
	private Dialog configuredDialog;

	private Journey(ScenarioContext anvil, SimulatedPlayer player, String name, String address, String proxy) {
		this.name = name;
		this.player = player;
		this.source = address != null ? "/" + address + ":" : "";
		this.playedAs = name;
		this.reports = ProxyReports.of(Platform.of(anvil, proxy));
		this.session = player.capability(Session.class);
		this.messages = player.capability(Messages.class);
		this.commands = player.capability(Commands.class);
		this.chat = messages.watch();
		this.proxyPlayers = anvil.processes().proxy(proxy).capability(Players.class);
		this.routes = proxyPlayers.watch();
		this.backends = anvil.processes().servers().stream()
				.collect(Collectors.toUnmodifiableMap(RunningProcess::name, server -> server.capability(Players.class)));
		this.arrivals = backends.entrySet().stream()
				.collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, entry -> entry.getValue().watch()));
		this.proxy = ConsoleLines.from(anvil.processes().proxy(proxy).console());
		this.identica = new IdenticaMessages(() -> playedAs);
		this.texts = ProxyTexts.of(anvil, proxy);
		this.addonDialogs = new AddonDialogs(IdenticaFiles.of(anvil, proxy, Addon.DIALOGS));
		this.dialogsShown = player.hasCapability(Dialogs.class) ? dialogs().watch() : null;
	}

	/**
	 * Creates a player that has not connected yet and joins with the described client.
	 *
	 * <pre>{@code
	 * Journey.of(anvil, Client.offline("Alice").through(LOBBY_HOST)).join().on(AUTH);
	 * }</pre>
	 */
	public static Journey of(ScenarioContext anvil, Client client) {
		SimulatedPlayer player = anvil.players().create(PlayerOptions.builder()
				.name(client.playerName())
				.login(client.login())
				.connection(client.connection())
				.build());
		String proxy = client.getProxy() != null ? client.getProxy() : anvil.definition().entrypoint();
		return new Journey(anvil, player, client.getUsername(), client.getAddress(), proxy);
	}

	/**
	 * Creates an offline player that has not connected yet.
	 */
	public static Journey offline(ScenarioContext anvil, String name) {
		return of(anvil, Client.offline(name));
	}

	/**
	 * Creates an offline client that has not connected yet and joins through one proxy of a cluster. Several
	 * clients may use one username, each through its own proxy.
	 */
	public static Journey offline(ScenarioContext anvil, String name, String proxy) {
		return of(anvil, Client.offline(name).at(proxy));
	}

	/**
	 * Creates a player that owns a premium account registered with the network's stand-in for Mojang and has not connected
	 * yet. It authenticates when the proxy asks for it, as a premium client does.
	 */
	public static Journey premium(ScenarioContext anvil, SessionIdentity account) {
		return of(anvil, Client.premium(account));
	}

	/**
	 * Connects without expecting an outcome, for joins the proxy may refuse.
	 */
	public Journey attempt() {
		attempted = proxy.lines().size();
		named = false;
		session.connect();
		return this;
	}

	/**
	 * Connects and expects a checkpoint to hold the player on the loading screen: the proxy accepts the connection,
	 * while the client enters no server's world.
	 */
	public Journey joinsHeld() {
		attempt();
		routes.joined(player, TIMEOUT);
		return isHeld();
	}

	/**
	 * Reconnects without expecting an outcome, for joins the proxy may refuse.
	 */
	public Journey attemptAgain() {
		attempted = proxy.lines().size();
		named = false;
		session.rejoin();
		return this;
	}

	/**
	 * Connects and expects the proxy to accept the connection.
	 */
	public Journey join() {
		attempted = proxy.lines().size();
		named = false;
		session.connect();
		return accepted();
	}

	/**
	 * Reconnects after a disconnect or kick and expects the proxy to accept the connection. Dialog expectations then
	 * only consider dialogs of the new connection.
	 */
	public Journey rejoin() {
		attempted = proxy.lines().size();
		named = false;
		if (dialogsShown != null) dialogsShown = dialogs().watch();
		shownDialog = null;
		session.rejoin();
		return accepted();
	}

	/**
	 * Disconnects and expects the proxy to report it.
	 */
	public Journey leave() {
		session.disconnect();
		session.disconnected(TIMEOUT);
		reported(reports.disconnected(playedAs, source), playedAs + " has disconnected");
		return this;
	}

	/**
	 * Expects the proxy to connect the player to a backend: reported by the proxy's agent and on its console, and
	 * observed by that server's agent.
	 */
	public Journey on(String backend) {
		routes.joined(player, backend, TIMEOUT);
		arrival(backend).joined(player, TIMEOUT);
		reported(reports.connected(playedAs, backend), playedAs + " has connected to " + backend);
		this.backend = backend;
		named = true;
		return this;
	}

	/**
	 * Expects the proxy to hold the player on the loading screen, as a checkpoint does: the proxy knows the player,
	 * and for a while their client enters no server's world and no backend has the player in its world. On
	 * BungeeCord, a backend configures the held client meanwhile.
	 */
	public Journey isHeld() {
		return staysHeld(SETTLE);
	}

	/**
	 * Expects the proxy to keep holding the player on the loading screen for as long as given, such as past the
	 * proxy's read timeout, which closes a connection whose client sends nothing.
	 *
	 * @see #isHeld()
	 */
	public Journey staysHeld(Duration duration) {
		Instant deadline = Instant.now().plus(duration);
		do {
			assertTrue(proxyPlayers.profile(player).isPresent(), name + " must be on the proxy");
			assertFalse(session.state().connected(), name + " must be held on the loading screen");
			sleep(Duration.ofMillis(100));
		} while (Instant.now().isBefore(deadline));
		for (String backend : backends.keySet())
			assertTrue(players(backend).profile(player).isEmpty(), backend + " must not have " + name + " in its world");
		return this;
	}

	/**
	 * Expects that the player never joined a backend since the journey began, after giving the proxy time to send
	 * them there, however briefly they would have stayed.
	 */
	public Journey neverJoins(String backend) {
		arrival(backend).neverJoined(player, SETTLE);
		return this;
	}

	/**
	 * Expects the player to stay on a backend for a while, without the proxy connecting it anywhere else. A
	 * connection another server refused, which the proxy reports as connected and then disconnected, is no move.
	 */
	public Journey remainsOn(String backend) {
		routes.neverJoined(player, SETTLE);
		assertEquals(Optional.of(backend), proxyPlayers.backend(player), name + " must stay on " + backend);
		assertTrue(players(backend).profile(player).isPresent(), backend + " must still see " + name);
		List<String> lines = proxy.after(console);
		List<String> moves = new ArrayList<>();
		for (int index = 0; index < lines.size(); index++) {
			String line = lines.get(index);
			String target = reports.connectedTo(line, playedAs);
			if (target == null) continue;

			boolean refused = lines.subList(index + 1, lines.size()).stream()
					.anyMatch(later -> reports.disconnectedFrom(later, playedAs, target));
			if (!refused)
				moves.add(line);
		}
		assertEquals(List.of(), moves, name + " must stay on " + backend);
		assertTrue(session.state().connected(), name + " must stay connected");
		return this;
	}

	/**
	 * Expects the player to be let in nowhere else: for a while they stay on a backend, or the proxy disconnects them
	 * for a reason. For the loser of a race whom the winner may still push out.
	 */
	public Journey remainsOnOrIsKickedWith(String backend, Function<IdenticaMessages, Message> reason) {
		routes.neverJoined(player, SETTLE);

		return session.state().connected() ? remainsOn(backend) : kickedWith(reason);
	}

	/**
	 * Expects the proxy not to have connected the player to a backend since the latest connection began, not even for
	 * a moment on the way to another one. Call it once the player has arrived where it was sent.
	 */
	public Journey bypasses(String backend) {
		List<String> visits = proxy.after(attempted).stream()
				.filter(reports.connected(playedAs, backend))
				.toList();
		assertEquals(List.of(), visits, name + " must not pass through " + backend);
		return this;
	}

	/**
	 * Lets a duration the test configured pass, such as a lockout or a validity window, before the next step.
	 * It never stands in for waiting until the proxy has acted; the other steps wait for that themselves.
	 *
	 * @param configured duration taken from the network's configuration
	 */
	public Journey waits(Duration configured) {
		sleep(configured);
		return this;
	}

	/**
	 * Expects a message, arrived after the previous expectation, that contains every line of one of Identica's
	 * messages.
	 *
	 * <pre>{@code
	 * player.sees(m -> m.credential().registration().prompt());
	 * }</pre>
	 *
	 * @param message selects the message, worded with the texts of the proxy
	 */
	public Journey sees(Function<IdenticaMessages, Message> message) {
		MessageText expected = text(message);
		matched = receive(expected::in, List.of(expected));
		matchedMessage = expected;
		return this;
	}

	/**
	 * Returns what a value the journey did not know holds in the message matched by the previous {@link #sees}, as the player reads
	 * it, such as a secret or codes the message hands out.
	 *
	 * <pre>{@code
	 * String secret = player.sees(m -> m.verification().totp().setup(m.any("secret"), m.anyValue("qrCode"))).reads("secret");
	 * }</pre>
	 *
	 * @param name name the expectation gave the value with {@link IdenticaMessages#any(String)}
	 */
	public String reads(String name) {
		if (matchedMessage == null) throw new IllegalStateException(this.name + " has not seen a message to read from");
		return matchedMessage.value(matched, name);
	}

	/**
	 * Expects the message matched by the previous {@link #sees} to contain another message as well.
	 */
	public Journey with(Function<IdenticaMessages, Message> message) {
		MessageText expected = text(message);
		assertTrue(expected.in(matched), name + " must also read " + expected + " in: " + matched);
		return this;
	}

	/**
	 * Expects the message matched by the previous {@link #sees} not to contain another message.
	 */
	public Journey without(Function<IdenticaMessages, Message> message) {
		MessageText unexpected = text(message);
		assertFalse(unexpected.in(matched), name + " must not read " + unexpected + " in: " + matched);
		return this;
	}

	/**
	 * Waits for the first of several alternative messages, arrived after the previous expectation.
	 *
	 * @return position of the alternative that arrived, starting at zero
	 */
	@SafeVarargs
	public final int seesAnyOf(Function<IdenticaMessages, Message>... alternatives) {
		List<MessageText> expected = Arrays.stream(alternatives).map(this::text).toList();
		String message = receive(received -> expected.stream().anyMatch(alternative -> alternative.in(received)), expected);
		for (int index = 0; index < expected.size(); index++)
			if (expected.get(index).in(message)) return index;

		throw new IllegalStateException("No alternative matches the received message: " + message);
	}

	/**
	 * Waits for whichever comes first: one of several alternative messages, arrived after the previous expectation,
	 * or the proxy disconnecting the player, which must then give one of the expected reasons. For a race whose loser
	 * is either answered or disconnected, depending on how the race went.
	 *
	 * <pre>{@code
	 * int outcome = player.seesAnyOfOrIsKickedWith(List.of(m -> m.sessions().concurrentChange()),
	 *         m -> m.verification().invalidCode());
	 * }</pre>
	 *
	 * @param reasons reasons the proxy may give when it disconnects the player first
	 * @return position of the alternative that arrived, starting at zero, or the number of alternatives when the
	 * player was disconnected
	 */
	@SafeVarargs
	public final int seesAnyOfOrIsKickedWith(List<Function<IdenticaMessages, Message>> reasons, Function<IdenticaMessages, Message>... alternatives) {
		List<MessageText> expected = Arrays.stream(alternatives).map(this::text).toList();
		Predicate<String> matcher = received -> expected.stream().anyMatch(alternative -> alternative.in(received));
		int first;
		try {
			first = player.awaitFirst(TIMEOUT, chat.expectReceived(matcher), session.expectKicked());
		} catch (IllegalStateException timeout) {
			return fail(name + " neither received " + expected + " nor was disconnected; new messages: " + unread(), timeout);
		}
		if (first == 0) return seesAnyOf(alternatives);

		kickedWithAny(reasons.stream().map(this::text).toList());

		return alternatives.length;
	}

	/**
	 * Returns the messages received since the previous expectation, without consuming them.
	 */
	public List<String> unread() {
		return chat.unread().stream().map(Text::plain).toList();
	}

	/**
	 * Expects that a message has not arrived since the previous expectation, after giving it time to.
	 */
	public Journey doesNotSee(Function<IdenticaMessages, Message> message) {
		MessageText unexpected = text(message);
		chat.neverReceived(unexpected::in, SETTLE);
		return this;
	}

	/**
	 * Expects the proxy to demand online authentication that this offline player cannot give: the client ends
	 * disconnected for that cause, and the proxy reports the closed initial connection without ever reporting
	 * this client as connected. Connections of another client with the same username before this journey
	 * started are not counted, and neither are later ones when this client connects from an address of its own.
	 * On a platform that reports neither, the client alone tells.
	 */
	public Journey authenticationRequired() {
		Predicate<String> refused = reports.refused(source);
		if (refused != null)
			reported(refused, "the initial connection of " + name + " has disconnected");
		session.kicked(TIMEOUT);
		assertEquals(DisconnectCause.AUTHENTICATION_REQUIRED, session.state().disconnectCause());
		assertFalse(session.state().connected(), name + " must not be connected");

		Predicate<String> accepted = reports.accepted(playedAs, source);
		if (accepted == null) return this;

		List<String> acceptedLines = proxy.lines().stream()
				.filter(accepted)
				.toList();
		assertEquals(connections, acceptedLines.size(), "The proxy must not accept " + name + "; console: " + acceptedLines);
		return this;
	}

	/**
	 * Expects the proxy to name the player differently from the client from the next connection on, as when the
	 * player gets a renamed or a temporary username. The proxy reports the player's connections under that name.
	 *
	 * @param username the username the proxy gives the player
	 */
	public Journey named(String username) {
		playedAs = username;
		return this;
	}

	/**
	 * Expects the player's current backend to see the player under a username.
	 */
	public Journey playsAs(String username) {
		assertEquals(username, profile().username(), name + " must play as " + username);
		return this;
	}

	/**
	 * Expects a dialog of the dialogs addon, shown after the previous dialog expectation, with the configured
	 * dialog's title, or none when the configured title is empty, and every line of text of its body; a line that only holds a placeholder, such as
	 * {@code {message}}, matches anything.
	 *
	 * <pre>{@code
	 * player.seesDialog("register").presses(dialog -> dialog.getActions().getFirst(), Map.of("password", PASSWORD));
	 * }</pre>
	 *
	 * @param id the dialog's ID, the name of its file in the addon's {@code dialogs/}
	 */
	public Journey seesDialog(String id) {
		Dialog expected = addonDialogs.dialog(id);
		Predicate<String> title = expected.getTitle().isBlank() ? String::isBlank : texts.content(List.of(expected.getTitle()))::in;
		MessageText body = texts.content(expected.getBody());
		try {
			shownDialog = dialogsShown().shown(dialog -> title.test(dialog.title()) && body.in(String.join("\n", dialog.body())), TIMEOUT);
			configuredDialog = expected;
		} catch (IllegalStateException timeout) {
			fail(name + " was not shown the dialog " + id + "; " + receivedDialogs()
					+ dialogs().confirmation().map(confirmation -> "; a confirmation screen is open: " + confirmation).orElse(""), timeout);
		}
		return this;
	}

	/**
	 * Expects the dialog matched by the previous {@link #seesDialog} to have been shown on the loading screen, while
	 * the client was still configuring, before it entered any server's world.
	 */
	public Journey onLoadingScreen() {
		assertTrue(openDialog().configuration(), name + " must see the dialog on the loading screen");
		return this;
	}

	/**
	 * Expects the dialog matched by the previous {@link #seesDialog} to show its own text for the message it shows,
	 * such as its text for a wrong password.
	 *
	 * @param message selects the message
	 */
	public Journey dialogShowsAnswer(Function<IdenticaMessages, Message> message) {
		String key = message.apply(identica).getKey();
		String configured = configuredDialog.getAnswers().get(key);
		assertNotNull(configured, "the dialog " + configuredDialog.getId() + " has no text for the message " + key);

		MessageText expected = texts.content(List.of(configured));
		String body = String.join("\n", openDialog().body());
		assertTrue(expected.in(body), name + " must read " + expected + " in the dialog: " + body + "; " + receivedDialogs());
		return this;
	}

	/**
	 * Fills text inputs of the dialog matched by the previous {@link #seesDialog} and presses one of its buttons, named
	 * through the configured dialog. The next dialog expectation only considers dialogs shown after the press, so a
	 * dialog the proxy showed again before it cannot satisfy the expectation.
	 *
	 * @param button selects the button from the configured dialog
	 * @param inputs values by input key
	 */
	public Journey presses(Function<Dialog, DialogAction> button, Map<String, String> inputs) {
		var shown = openDialog();
		MessageText label = texts.content(List.of(button.apply(configuredDialog).getLabel()));
		String pressed = shown.buttons().stream()
				.map(DialogButton::label)
				.filter(label::in)
				.findFirst()
				.orElseGet(() -> fail(name + "'s dialog has no button " + label + "; buttons: " + shown.buttons()));
		dialogsShown = dialogs().watch();
		Map<String, DialogInputValue> typed = new HashMap<>();
		inputs.forEach((key, value) -> typed.put(key, DialogInputValue.text(value)));
		try {
			dialogs().press(pressed, typed);
		} catch (IllegalStateException refused) {
			fail(name + " could not press " + pressed + "; " + receivedDialogs(), refused);
		}
		return this;
	}

	/**
	 * Presses a button of the dialog matched by the previous {@link #seesDialog} with every input at its initial
	 * value.
	 */
	public Journey presses(Function<Dialog, DialogAction> button) {
		return presses(button, Map.of());
	}

	/**
	 * Expects the proxy to disconnect the player through a disconnect button of the dialog matched by the previous
	 * {@link #seesDialog}, with the button's text as the reason the client shows.
	 *
	 * @param button selects the disconnect button from the configured dialog
	 */
	public Journey disconnectedBy(Function<Dialog, DialogAction> button) {
		MessageText reason = texts.content(List.of(button.apply(configuredDialog).getValue()));
		String received = session.kicked(TIMEOUT);
		assertFalse(session.state().connected(), name + " must be disconnected");
		assertEquals(DisconnectCause.SERVER, session.state().disconnectCause());
		assertTrue(reason.in(received), name + " was disconnected with: " + received);
		return this;
	}

	/**
	 * Expects that the player has no dialog open, after giving the proxy time to close it.
	 */
	public Journey hasNoDialog() {
		dialogs().closed(TIMEOUT);
		return this;
	}

	/**
	 * Expects that no dialog has been shown since the previous dialog expectation, after giving it time to.
	 */
	public Journey seesNoDialog() {
		try {
			dialogsShown().neverShown(dialog -> true, SETTLE);
		} catch (IllegalStateException shown) {
			fail(name + " was shown a dialog; " + receivedDialogs(), shown);
		}
		return this;
	}

	/**
	 * Lists every dialog the client received since the journey began, oldest first, for the message of a failure.
	 */
	private String receivedDialogs() {
		return dialogs().history().stream()
				.map(dialog -> "'" + dialog.title() + "' " + dialog.body() + (dialog.configuration() ? " on the loading screen" : ""))
				.collect(Collectors.joining("; ", "received dialogs: ", ""));
	}

	private Dialogs dialogs() {
		return player.capability(Dialogs.class);
	}

	private DialogWatch dialogsShown() {
		if (dialogsShown == null) throw new IllegalStateException(name + "'s client is older than dialogs");
		return dialogsShown;
	}

	private me.whereareiam.anvil.capability.dialogs.model.Dialog openDialog() {
		if (shownDialog == null) throw new IllegalStateException(name + " has not seen a dialog yet");
		return shownDialog;
	}

	/**
	 * Returns when the proxy connected this player to a backend since the journey began, as the times of its console
	 * lines. A connection the backend refused counts as well, so this tells how often the proxy tried.
	 */
	public List<LocalTime> connectionsTo(String backend) {
		return proxy.lines().stream()
				.filter(reports.connected(playedAs, backend))
				.map(reports::time)
				.toList();
	}

	/**
	 * Returns the profile the backend the player was last expected {@link #on} reports for the player.
	 */
	public PlayerProfile profile() {
		if (backend == null) throw new IllegalStateException(this.name + " has not been expected on a backend");
		return players(backend).profile(player)
				.orElseThrow(() -> new AssertionError(backend + " does not see " + name));
	}

	/**
	 * Describes the connection state and unread messages, for diagnostics.
	 */
	public String describe() {
		return "connected=" + session.state().connected() + " kick=" + session.state().kickReason() + " unread=" + unread();
	}

	public Journey enroll(Provider provider) {
		return command("identica enroll " + provider.getId());
	}

	/**
	 * Completes Credential's two registration steps.
	 */
	public Journey register(String password) {
		command("pass " + password);
		sees(m -> m.credential().registration().repeatPrompt());
		return command("passconfirm " + password);
	}

	public Journey login(String password) {
		return command("login " + password);
	}

	public Journey command(String command) {
		messages.command(command);
		return this;
	}

	/**
	 * Expects the command tree the player's client holds to accept a command, so the client completes it and runs it
	 * from a dialog button or a clicked message without asking the player first. It waits for a tree with the
	 * command's root, because the tree comes with the backend's own and may reach the client after a prompt.
	 */
	public Journey canRun(String command) {
		String root = command.split(" ", 2)[0];
		commands.tree(tree -> tree.literal(root).isPresent(), TIMEOUT);
		assertEquals(CommandCheck.NO_ISSUES, commands.check(command),
				() -> describe() + " holds a command tree that does not accept /" + command);
		return this;
	}

	/**
	 * Sends a chat message, as the player types it without a leading slash.
	 */
	public Journey chat(String message) {
		messages.chat(message);
		return this;
	}

	/**
	 * Expects a message, arrived after the previous expectation, that contains a text, for messages that are
	 * not Identica's own, such as an addon's or a chat message.
	 */
	public Journey seesText(String text) {
		matched = receive(received -> received.contains(text), List.of(new MessageText(List.of(text))));
		matchedMessage = null;
		return this;
	}

	/**
	 * Expects that no message containing a text has arrived since the previous expectation, after giving it time to.
	 */
	public Journey doesNotSeeText(String text) {
		chat.neverReceived(received -> received.contains(text), SETTLE);
		return this;
	}

	/**
	 * Expects the proxy to refuse the connection before accepting it, with the given message.
	 */
	public Journey refusedWith(Function<IdenticaMessages, Message> message) {
		MessageText reason = text(message);
		Predicate<String> refused = reports.refused(source);
		if (refused != null)
			reported(refused, "the initial connection of " + name + " has disconnected");

		String received = session.kicked(TIMEOUT);
		assertFalse(session.state().connected(), name + " must not be connected");
		assertEquals(DisconnectCause.SERVER, session.state().disconnectCause());
		assertTrue(reason.in(received), name + " was refused with: " + received);
		return this;
	}

	/**
	 * Expects the proxy to disconnect the player for a reason. Velocity reports the disconnect and the reason, on
	 * the same console line for a single-line reason and on the following lines otherwise; BungeeCord reports the
	 * reason first, and nothing about a player it never named. The client receives the same reason, unless the
	 * proxy closed the connection while the client was switching protocol state: such a client only sees the
	 * connection end, so the reason is compared whenever the client attributes the disconnect to the server.
	 */
	public Journey kickedWith(Function<IdenticaMessages, Message> message) {
		return kickedWithAny(List.of(text(message)));
	}

	/**
	 * Expects the proxy to refuse an attempt while the player is still logging in, once it knows who is joining,
	 * with the given message, which the client receives as the reason. The proxy never sends the player to a
	 * backend, and no message, such as a prompt, reaches the player before the refusal.
	 */
	public Journey refusedAtLoginWith(Function<IdenticaMessages, Message> message) {
		kickedWith(message);
		assertEquals(DisconnectCause.SERVER, session.state().disconnectCause(), name + " must be refused by the proxy");
		List<String> routed = proxy.after(attempted).stream()
				.filter(line -> reports.connectedTo(line, name) != null)
				.toList();
		assertEquals(List.of(), routed, name + " must be refused before reaching a backend");
		assertEquals(List.of(), unread(), name + " must be refused before receiving a message");
		return this;
	}

	/**
	 * Expects the proxy to refuse the login with one of the game's own messages, which the client translates
	 * itself, so it arrives as its translation key.
	 *
	 * @param translationKey key of the game's message, such as {@code multiplayer.disconnect.authservers_down}
	 */
	public Journey refusedWith(String translationKey) {
		String received = session.kicked(TIMEOUT);
		assertFalse(session.state().connected(), name + " must not be connected");
		assertEquals(DisconnectCause.SERVER, session.state().disconnectCause());
		assertTrue(received.contains(translationKey), name + " was refused with: " + received);
		return this;
	}

	/**
	 * Expects the proxy to disconnect the player, whatever reason it gives or does not give.
	 */
	public Journey disconnected() {
		session.disconnected(TIMEOUT);
		if (reports.namesLogins() || named)
			reported(reports.disconnected(playedAs, source), playedAs + " has disconnected");
		assertFalse(session.state().connected(), name + " must be disconnected");
		return this;
	}

	private Journey kickedWithAny(List<MessageText> reasons) {
		if (reports.namesLogins() || named)
			reportedKick(reasons);

		String received = session.kicked(TIMEOUT);
		assertFalse(session.state().connected(), name + " must be disconnected");
		if (session.state().disconnectCause() == DisconnectCause.SERVER)
			assertTrue(reasons.stream().anyMatch(reason -> reason.in(received)), name + " was disconnected with: " + received);
		return this;
	}

	private void reportedKick(List<MessageText> reasons) {
		List<String> signatures = reasons.stream().map(MessageText::signature).toList();
		Predicate<String> reason = line -> signatures.stream().anyMatch(line::contains);
		String reasonDescription = String.join("\" or \"", signatures);
		Predicate<String> disconnected = reports.disconnected(playedAs, source);
		String description = playedAs + " has disconnected";
		if (!reports.reasonFollows()) {
			reported(reason, reasonDescription);
			reported(disconnected, description);
			return;
		}

		String disconnect = reported(disconnected, description);
		if (!reason.test(disconnect))
			reported(reason, reasonDescription);
	}

	private MessageText text(Function<IdenticaMessages, Message> message) {
		return texts.text(message.apply(identica));
	}

	/**
	 * Waits for a message after the previous expectation and moves this journey's position behind it.
	 */
	private String receive(Predicate<String> matcher, List<MessageText> expected) {
		try {
			return chat.received(matcher, TIMEOUT).plain();
		} catch (IllegalStateException timeout) {
			return fail(name + " did not see " + expected + "; new messages: " + unread(), timeout);
		}
	}

	private Journey accepted() {
		session.connected(Duration.ofSeconds(30));
		Predicate<String> accepted = reports.accepted(playedAs, source);
		if (accepted != null) {
			reported(accepted, playedAs + " has connected");
			named = true;
		}
		connections++;
		return this;
	}

	/**
	 * Waits for a proxy console line after the last one this journey matched and returns it.
	 *
	 * @param report matches the line
	 * @param description what the line reports, for the failure message
	 */
	private String reported(Predicate<String> report, String description) {
		Instant deadline = Instant.now().plus(TIMEOUT);
		while (true) {
			List<String> lines = proxy.after(console);
			for (int index = 0; index < lines.size(); index++) {
				String line = lines.get(index);
				if (!report.test(line)) continue;

				console += index + 1;
				return line;
			}

			if (Instant.now().isAfter(deadline))
				fail("The proxy did not report \"" + description + "\"; console: " + lines);
			sleep(Duration.ofMillis(100));
		}
	}

	private Players players(String backend) {
		Players players = backends.get(backend);
		if (players == null) throw new IllegalArgumentException("No running backend is named " + backend);
		return players;
	}

	private PlayerWatch arrival(String backend) {
		PlayerWatch arrival = arrivals.get(backend);
		if (arrival == null) throw new IllegalArgumentException("No running backend is named " + backend);
		return arrival;
	}

	private static void sleep(Duration duration) {
		try {
			Thread.sleep(duration);
		} catch (InterruptedException interrupted) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted during a journey", interrupted);
		}
	}
}
