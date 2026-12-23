package me.whereareiam.identica.addon.dialogs.config;

import me.whereareiam.configura.Config;
import me.whereareiam.configura.Configura;
import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogAction;
import me.whereareiam.identica.addon.dialogs.model.DialogRule;
import me.whereareiam.identica.addon.dialogs.type.ActionType;
import me.whereareiam.identica.addon.dialogs.type.AfterAction;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.text.IdenticaMessages;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.source.file.ClasspathSource;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogsFilesTest {
	private final Configura configura = Config.builder().format(Format.YAML).build();

	@Test
	void writesTheShippedRulesAndDialogsOnTheFirstStart(@TempDir Path folder) {
		DialogsFiles files = new DialogsFiles(configura, folder);

		assertTrue(Files.exists(folder.resolve("rules.yml")));
		assertEquals(Set.of("login", "register", "register-confirm", "verification"), files.dialogs().keySet());
		assertEquals(DialogRule.builder().when("prompt", "credential:password").dialog("login").build(),
				files.rules().getFirst());
		assertEquals(4, files.rules().size());

		Dialog login = files.dialogs().get("login");
		assertEquals(List.of(new DialogAction("{@dialogs.login.submit}", ActionType.ANSWER, "")), login.getActions());
		assertEquals(new DialogAction("{@dialogs.leave}", ActionType.DISCONNECT, "{@dialogs.left}"), login.getExitAction());
		assertEquals(List.of("{@dialogs.login.greeting}", "{@dialogs.login.instruction}", "{answer}"), login.getBody());
		assertEquals("", login.getTitle());
		assertEquals("{@dialogs.login.refused.wrong-password}", login.getAnswers().get("credential.login.invalid"));
		assertEquals("password", login.getInputs().getFirst().getKey());
		assertEquals(64, login.getInputs().getFirst().getMaxLength());
		assertEquals(AfterAction.NONE, login.getAfterAction());
		assertFalse(login.isCloseWithEscape());
	}

	/**
	 * An answer is found by the key of the text it stands for, so a key no text has would never show.
	 */
	@Test
	void answersOnlyTextsIdenticaHas(@TempDir Path folder) {
		Semantica.Builder texts = Semantica.builder().syntax(new IcuSyntax()).watch(false);
		for (Class<?> owner : List.of(IdenticaMessages.class, CredentialMessages.class, VerificationMessages.class))
			texts.layer(Layer.of(ClasspathSource.of(owner, Config.builder().build()), Layer.DEFAULTS));

		Set<String> unknown = new DialogsFiles(configura, folder).dialogs().values().stream()
				.flatMap(dialog -> dialog.getAnswers().keySet().stream())
				.collect(Collectors.toSet());
		try (Semantica built = texts.build()) {
			unknown.removeAll(built.getCatalog().keys(Locale.ENGLISH));
		}

		assertEquals(Set.of(), unknown);
	}

	@Test
	void keepsADeletedShippedDialogDeletedAndReadsAnAdministratorsOwn(@TempDir Path folder) throws Exception {
		DialogsFiles files = new DialogsFiles(configura, folder);
		Files.delete(folder.resolve("dialogs/verification.yml"));
		Files.writeString(folder.resolve("dialogs/rules.yml"), """
				type: NOTICE
				title: "Server rules"
				body:
				  - "Be nice."
				afterAction: CLOSE
				""");
		Files.writeString(folder.resolve("rules.yml"), """
				rules:
				  - when:
				      prompt: credential:new-password
				    dialog: rules
				  - when:
				      prompt: credential:password
				    dialog: none
				""");

		files.reload();

		assertEquals(Set.of("login", "register", "register-confirm", "rules"), files.dialogs().keySet());
		assertEquals("Server rules", files.dialogs().get("rules").getTitle());
		assertEquals(List.of("Be nice."), files.dialogs().get("rules").getBody());
		assertEquals("rules", files.rules().getFirst().getDialog());
		assertNull(files.rules().get(1).getDialog());
	}
}
