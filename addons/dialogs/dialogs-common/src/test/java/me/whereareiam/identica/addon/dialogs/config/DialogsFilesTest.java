package me.whereareiam.identica.addon.dialogs.config;

import me.whereareiam.configura.Config;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogCondition;
import me.whereareiam.identica.addon.dialogs.model.window.DialogButton;
import me.whereareiam.identica.addon.dialogs.model.window.DialogWindow;
import me.whereareiam.identica.addon.dialogs.type.ActionType;
import me.whereareiam.identica.addon.dialogs.type.AfterAction;
import me.whereareiam.identica.addon.dialogs.type.ConditionType;
import me.whereareiam.identica.addon.dialogs.type.DialogType;
import me.whereareiam.identica.addon.dialogs.type.FieldType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogsFilesTest {
	private static final Set<String> SHIPPED = Set.of("credential/login", "credential/register", "credential/repeat-password", "verification");

	private final Configura configura = Config.builder().format(Format.YAML).build();

	@TempDir
	private Path folder;

	@ParameterizedTest
	@EnumSource(value = Format.class, names = {"YAML", "JSON"})
	void writesTheShippedFilesOnTheFirstStart(Format format) {
		DialogsFiles files = new DialogsFiles(Config.builder().format(format).build(), folder);

		assertEquals(SHIPPED, files.dialogs().keySet());
		assertTrue(files.loadingScreen().isEnabled());
		assertEquals(List.of(), files.loadingScreen().getConditions());

		Dialog register = files.dialogs().get("credential/register");
		assertEquals("dialogs.credential.register", register.textKey());
		assertEquals(List.of(new DialogCondition(ConditionType.PROMPT, List.of("credential:new-password"))), register.getQuestion().getConditions());
		assertEquals(Map.of(
				"repeat", List.of("credential.registration", "credential.migration"),
				"password", List.of("credential.password")
		), register.getQuestion().getErrors());

		DialogWindow window = register.getWindow();
		assertEquals(List.of(new DialogButton("submit", ActionType.ANSWER, "")), window.actions());
		assertEquals(Optional.of(new DialogButton("leave", ActionType.DISCONNECT, "")), window.exit());
		assertEquals("password", window.getFields().getFirst().getName());
		assertEquals(64, window.getFields().getFirst().getMaxLength());
		assertEquals(AfterAction.NONE, window.getAfterAction());
		assertFalse(window.isCloseWithEscape());
	}

	@Test
	void keepsADeletedShippedDialogDeletedAndReadsAnAdministratorsOwnFromAnyFolder() throws IOException {
		DialogsFiles files = new DialogsFiles(configura, folder);
		Files.delete(folder.resolve("dialogs/verification.yml"));
		write("events/spring/login", """
				# My notes
				question:
				  prompt: [credential:password, credential:old-password]
				  host: event.example.net
				window:
				  fields:
				    password: TEXT
				    realm: { type: SINGLE_OPTION, options: [east, west], initial: west }
				  buttons:
				    submit: ANSWER
				    shop:
				      type: URL
				      value: "https://example.net"
				""");
		String written = Files.readString(folder.resolve("dialogs/events/spring/login.yml"));

		files.reload();

		assertEquals(Set.of("credential/login", "credential/register", "credential/repeat-password", "events/spring/login"), files.dialogs().keySet());
		Dialog login = files.dialogs().get("events/spring/login");
		assertEquals(List.of(
				new DialogCondition(ConditionType.PROMPT, List.of("credential:password", "credential:old-password")),
				new DialogCondition(ConditionType.HOST, List.of("event.example.net"))
		), login.getQuestion().getConditions());
		assertEquals(DialogType.MULTI_ACTION, login.getWindow().getType());
		assertEquals(List.of(FieldType.TEXT, FieldType.SINGLE_OPTION), login.getWindow().getFields().stream().map(field -> field.getType()).toList());
		assertEquals(List.of("east", "west"), login.getWindow().getFields().getLast().getOptions());
		assertEquals(new DialogButton("shop", ActionType.URL, "https://example.net"), login.getWindow().getButtons().getLast());
		assertEquals(Optional.empty(), login.getWindow().exit(), "a last button that does not leave the dialog is one like the others");
		assertEquals(written, Files.readString(folder.resolve("dialogs/events/spring/login.yml")), "an administrator's file stays as they wrote it");
	}

	/**
	 * One file with a mistake leaves the other dialogs working.
	 */
	@Test
	void leavesOutADialogItCannotShow() throws IOException {
		DialogsFiles files = new DialogsFiles(configura, folder);
		write("no-window", "question:\n  prompt: credential:password\n");
		write("no-buttons", "window:\n  type: MULTI_ACTION\n");
		write("one-button", "window:\n  type: CONFIRMATION\n  buttons:\n    yes: CLOSE\n");
		write("unknown-condition", "question:\n  hosts: example.net\nwindow:\n  type: NOTICE\n");
		write("unknown-type", "window:\n  type: PARTY\n");
		write("unknown-button", "window:\n  buttons:\n    yes: PARTY\n");
		write("field-name", "window:\n  type: NOTICE\n  fields:\n    real-name: TEXT\n");
		write("no.name", "window:\n  type: NOTICE\n");
		write("not-yaml", "window: [\n");
		write("notice", "window:\n  type: NOTICE\n");

		files.reload();

		assertEquals(Set.of("credential/login", "credential/register", "credential/repeat-password", "verification", "notice"), files.dialogs().keySet());
		assertNull(files.dialogs().get("notice").getQuestion());
	}

	@Test
	void readsWhichConnectionsAreAskedOnTheLoadingScreen() throws IOException {
		Files.writeString(folder.resolve("settings.yml"), """
				loadingScreen:
				  enabled: true
				  when:
				    scenario: REGISTRATION
				    host: [play.example.net, event.example.net]
				""");
		DialogsFiles files = new DialogsFiles(configura, folder);
		assertEquals(List.of(
				new DialogCondition(ConditionType.SCENARIO, List.of("REGISTRATION")),
				new DialogCondition(ConditionType.HOST, List.of("play.example.net", "event.example.net"))
		), files.loadingScreen().getConditions());

		Files.writeString(folder.resolve("settings.yml"), "loadingScreen:\n  enabled: true\n  when:\n    prompt: credential:password\n");
		files.reload();
		assertFalse(files.loadingScreen().isEnabled(), "what is asked is not known yet there");
	}

	private void write(String id, String content) throws IOException {
		Path file = folder.resolve("dialogs/" + id + ".yml");
		Files.createDirectories(file.getParent());
		Files.writeString(file, content);
	}
}
