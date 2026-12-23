package me.whereareiam.identica.common.text;

import me.whereareiam.identica.command.CommandService;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.identity.IdentityDetachedEvent;
import me.whereareiam.identica.event.scenario.ScenarioResolvedEvent;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.prompt.PromptPresenter;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.keystone.Messenger;
import me.whereareiam.keystone.Showing;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("Default Prompt Service")
class DefaultPromptServiceTest {
	private static final Prompt PASSWORD = Prompt.builder()
			.id("test:password")
			.field(Prompt.Field.of("password", Prompt.FieldType.SECRET))
			.command("login")
			.build();
	private static final Prompt CODE = Prompt.builder().id("test:code").command("confirm").build();

	private final SessionMessages messages = new GeneratedSessionMessages();
	private final UUID connection = UUID.randomUUID();
	private final Identity identity = mock(Identity.class);
	private final CommandService commands = mock(CommandService.class);
	private final List<String> events = new ArrayList<>();
	private DefaultPromptService prompts;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void connectedPlayer() {
		when(identity.getUniqueId()).thenReturn(connection);
		Messenger<Actor, Component> messenger = mock(Messenger.class);
		when(messenger.send(any(Actor.class), any(Message.class))).thenAnswer(call -> shows(call.<Message>getArgument(1).getKey()));
		when(messenger.send(any(Actor.class), any(Display.class))).thenAnswer(call ->
				shows(call.<Display>getArgument(1).getValues().get("name").plain()));
		TextService texts = mock(TextService.class);
		when(texts.messenger()).thenReturn(messenger);
		prompts = new DefaultPromptService(texts, () -> commands, mock(EventManager.class));
	}

	@DisplayName("Takes the previous prompt's texts down only after the next prompt's are shown")
	@Test
	void replacesAPrompt() {
		prompts.open(identity, PASSWORD, List.of(messages.required()));
		prompts.open(identity, CODE, List.of(messages.playerOnly()));

		assertEquals(List.of("show login.session.required", "show login.session.player-only", "close login.session.required"), events);
		assertEquals(Optional.of(CODE), prompts.find(connection));
	}

	@DisplayName("Ends the open prompt only when its owner names it")
	@Test
	void endsAPromptByItsOwner() {
		prompts.open(identity, PASSWORD, List.of(messages.required()));

		prompts.end(connection, CODE);
		assertEquals(Optional.of(PASSWORD), prompts.find(connection));

		prompts.end(connection, PASSWORD);
		assertEquals(Optional.empty(), prompts.find(connection));
		assertEquals(List.of("show login.session.required", "close login.session.required"), events);
	}

	@DisplayName("Ends the open prompt when its journey resolves")
	@Test
	void endsWithTheJourney() {
		prompts.open(identity, PASSWORD, List.of(messages.required()));
		ScenarioResolvedEvent resolved = mock(ScenarioResolvedEvent.class);
		when(resolved.getConnectionUniqueId()).thenReturn(connection);

		prompts.onScenarioResolved(resolved);

		assertTrue(prompts.find(connection).isEmpty());
		assertTrue(events.contains("close login.session.required"));
	}

	@DisplayName("Ends the open prompt when the player leaves")
	@Test
	void endsWithTheConnection() {
		prompts.open(identity, PASSWORD, List.of(messages.required()));

		prompts.onIdentityDetached(new IdentityDetachedEvent(connection));

		assertTrue(prompts.find(connection).isEmpty());
		assertTrue(events.contains("close login.session.required"));
	}

	@DisplayName("Builds the command line that answers a prompt from the command as a player types it")
	@Test
	void answersAPrompt() {
		when(commands.commandLine("login")).thenReturn(Optional.of("l"));

		assertEquals(Optional.of("l hunter2"), prompts.answer(PASSWORD, Map.of("password", "hunter2")));
		assertTrue(prompts.answer(CODE, Map.of()).isEmpty());
	}

	@DisplayName("Shows a question as one display of the presenter registered last that has one")
	@Test
	void showsAWholeQuestionThroughAPresenter() {
		PromptPresenter earlier = (player, prompt, asked) -> Optional.of(display("earlier"));
		PromptPresenter later = (player, prompt, asked) -> prompt == PASSWORD ? Optional.of(display("later " + asked.size())) : Optional.empty();
		prompts.presenters().register(earlier);
		prompts.presenters().register(later);

		prompts.open(identity, PASSWORD, List.of(messages.required(), messages.playerOnly()));
		prompts.open(identity, CODE, List.of(messages.playerOnly()));
		prompts.end(connection, CODE);

		assertEquals(List.of("show later 2", "show earlier", "close later 2", "close earlier"), events);
		assertEquals(List.of(later, earlier), List.copyOf(prompts.presenters().values()));
	}

	@DisplayName("Sends the texts of a question no presenter shows, and again once a presenter is gone")
	@Test
	void sendsTheTextsWithoutAPresenter() {
		PromptPresenter none = (player, prompt, asked) -> Optional.empty();
		PromptPresenter dialogs = (player, prompt, asked) -> Optional.of(display("dialog"));
		prompts.presenters().register(none);
		prompts.open(identity, PASSWORD, List.of(messages.required(), messages.playerOnly()));
		prompts.presenters().register(dialogs);
		prompts.presenters().unregister(dialogs);
		prompts.open(identity, CODE, List.of(messages.required()));

		assertEquals(List.of(
				"show login.session.required", "show login.session.player-only", "show login.session.required",
				"close login.session.required", "close login.session.player-only"
		), events);
	}

	private static Display display(String name) {
		return Display.chat(Content.of("{name}")).with("name", name);
	}

	private Showing shows(String name) {
		events.add("show " + name);
		Showing showing = mock(Showing.class);
		doAnswer(closed -> events.add("close " + name)).when(showing).close();

		return showing;
	}
}
