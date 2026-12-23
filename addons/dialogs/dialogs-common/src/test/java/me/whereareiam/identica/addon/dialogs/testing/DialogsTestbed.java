package me.whereareiam.identica.addon.dialogs.testing;

import lombok.Getter;
import me.whereareiam.configura.Config;
import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.IdenticaAPI;
import me.whereareiam.identica.Registry;
import me.whereareiam.identica.Reloadable;
import me.whereareiam.identica.addon.dialogs.DialogsAddon;
import me.whereareiam.identica.addon.dialogs.presentation.DialogClicks;
import me.whereareiam.identica.checkpoint.Checkpoint;
import me.whereareiam.identica.checkpoint.CheckpointStop;
import me.whereareiam.identica.checkpoint.Checkpoints;
import me.whereareiam.identica.command.CommandService;
import me.whereareiam.identica.common.event.EventController;
import me.whereareiam.identica.common.text.DefaultPromptService;
import me.whereareiam.identica.common.text.testing.TestPlayer;
import me.whereareiam.identica.common.text.testing.TestTexts;
import me.whereareiam.identica.event.connection.ServerJoinedEvent;
import me.whereareiam.identica.event.connection.ServerSwitchingEvent;
import me.whereareiam.identica.event.lifecycle.IdenticaShutdownEvent;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.pipeline.PendingScenarioService;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import org.jetbrains.annotations.NotNull;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The started addon on Identica's real texts, prompts and events, without a proxy. Alice's client shows dialogs, and
 * she is still logging in until {@link #enterWorld()}.
 */
@Getter
public final class DialogsTestbed implements AutoCloseable {
	public static final Prompt PASSWORD = prompt("credential:password");
	/** A prompt no shipped rule names. */
	public static final Prompt UNKNOWN = prompt("example:passphrase");
	public static final CredentialMessages CREDENTIAL = new GeneratedCredentialMessages();

	private final RecordingPlatform platform = new RecordingPlatform();
	private final EventController events = new EventController();
	private final Checkpoints checkpoints = mock(Checkpoints.class);
	private final TestTexts texts;
	private final DefaultPromptService prompts;
	private final TestPlayer alice;

	/**
	 * Starts the addon on a data folder.
	 *
	 * @param folder where Identica and the addon keep their files
	 * @param files  files of the addon an administrator wrote before, by their path in the addon's folder
	 */
	public DialogsTestbed(@NotNull Path folder, @NotNull Map<String, String> files) throws IOException {
		Path dialogs = folder.resolve("dialogs-addon");
		for (Map.Entry<String, String> file : files.entrySet()) {
			Path path = dialogs.resolve(file.getKey());
			Files.createDirectories(path.getParent());
			Files.writeString(path, file.getValue());
		}

		texts = new TestTexts(folder);
		texts.getService().add("credential", CredentialMessages.class, folder.resolve("credential"));
		prompts = new DefaultPromptService(texts.getService(), DialogsTestbed::commands, events);
		alice = texts.connect("Alice");
		platform.getSupported().add(alice.getUniqueId());
		DialogsAddon.start(identica(), platform, dialogs);
	}

	/**
	 * Has Alice's client enter a server's world, as Identica reports it.
	 */
	public void enterWorld() {
		events.call(new ServerJoinedEvent(alice, "lobby"));
		texts.enterWorld(alice);
	}

	/**
	 * Has Alice's client leave its world for another server's.
	 */
	public void switchServer() {
		events.call(new ServerSwitchingEvent(alice));
		texts.switchServer(alice);
	}

	/**
	 * Holds Alice at the addon's checkpoint.
	 *
	 * @param stop where she is held
	 */
	public void hold(@NotNull CheckpointStop stop) {
		ArgumentCaptor<Checkpoint> checkpoint = ArgumentCaptor.forClass(Checkpoint.class);
		verify(checkpoints).register(checkpoint.capture());
		checkpoint.getValue().arrived(stop);
	}

	/**
	 * Has Alice press a command or answer button.
	 *
	 * @param dialog   the dialog the click names
	 * @param button   the button's index, or {@link DialogClicks#EXIT}
	 * @param password what she typed
	 */
	public void press(@NotNull String dialog, @NotNull String button, @NotNull String password) {
		Map<String, String> values = new HashMap<>(DialogClicks.button(dialog, button));
		values.put("password", password);
		platform.click(alice.getUniqueId(), DialogClicks.COMMAND, values);
	}

	/**
	 * Stops Identica, and the addon with it.
	 */
	@Override
	public void close() {
		events.call(new IdenticaShutdownEvent());
	}

	private static Prompt prompt(String id) {
		return Prompt.builder().id(id).field(Prompt.Field.of("password", Prompt.FieldType.SECRET)).command("login").build();
	}

	private static CommandService commands() {
		CommandService commands = mock(CommandService.class);
		when(commands.commandLine(anyString())).thenAnswer(call -> Optional.of(call.getArgument(0)));

		return commands;
	}

	@SuppressWarnings("unchecked")
	private IdenticaAPI identica() {
		IdentityService identities = mock(IdentityService.class);
		when(identities.findByConnectionUniqueId(alice.getUniqueId())).thenReturn(Optional.of(alice));
		PendingScenarioService scenarios = mock(PendingScenarioService.class);
		when(scenarios.find(any())).thenReturn(Optional.empty());

		IdenticaAPI identica = mock(IdenticaAPI.class);
		when(identica.getConfigura()).thenReturn(Config.builder().format(Format.YAML).build());
		when(identica.getEventManager()).thenReturn(events);
		when(identica.getTextService()).thenReturn(texts.getService());
		when(identica.getPromptService()).thenReturn(prompts);
		when(identica.getIdentityService()).thenReturn(identities);
		when(identica.getPendingScenarioService()).thenReturn(scenarios);
		when(identica.getCheckpoints()).thenReturn(checkpoints);
		when(identica.getReloadables()).thenReturn((Registry<Reloadable>) mock(Registry.class));

		return identica;
	}
}
