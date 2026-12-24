package me.whereareiam.identica.addon.dialogs.text;

import me.whereareiam.configura.Config;
import me.whereareiam.configura.type.Format;
import me.whereareiam.identica.addon.dialogs.config.DialogsFiles;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.text.IdenticaMessages;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.source.file.ClasspathSource;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The shipped dialogs and their words find each other by name only, so a name written differently in one of them would
 * go unnoticed until a player sees a key, or no reason for being asked again.
 */
class ShippedWordsTest {
	private static final String GENERAL = "dialogs.general.";

	@TempDir
	private Path folder;

	@Test
	void hasAWordForEveryPartOfTheShippedDialogsAndNoOther() {
		Set<String> parts = dialogs().stream().flatMap(ShippedWordsTest::parts).collect(Collectors.toCollection(TreeSet::new));

		assertEquals(parts, words(key -> !key.contains(".errors.") && !key.startsWith(GENERAL)));
	}

	/**
	 * An error shows for the text of the same name in one of its group's texts.
	 */
	@Test
	void namesEveryErrorAfterATextIdenticaHas() {
		Set<String> identica = keys(IdenticaMessages.class, CredentialMessages.class, VerificationMessages.class);
		Set<String> reachable = dialogs().stream().flatMap(dialog -> errors(dialog, identica)).collect(Collectors.toCollection(TreeSet::new));

		Set<String> unreachable = words(key -> key.contains(".errors."));
		unreachable.removeAll(reachable);
		assertEquals(Set.of(), unreachable);
	}

	private Collection<Dialog> dialogs() {
		return new DialogsFiles(Config.builder().format(Format.YAML).build(), folder).dialogs().values();
	}

	private static Stream<String> parts(Dialog dialog) {
		String window = dialog.textKey() + ".window.";

		return Stream.of(
				Stream.of(window + "body"),
				dialog.getWindow().getFields().stream().map(field -> window + "fields." + field.getName()),
				dialog.getWindow().getButtons().stream().map(button -> window + "buttons." + button.getName())
		).flatMap(keys -> keys);
	}

	private static Stream<String> errors(Dialog dialog, Set<String> identica) {
		return dialog.getQuestion().getErrors().entrySet().stream()
				.flatMap(group -> group.getValue().stream()
						.flatMap(prefix -> identica.stream()
								.filter(key -> key.startsWith(prefix + "."))
								.map(key -> dialog.textKey() + ".errors." + group.getKey() + key.substring(prefix.length()))));
	}

	private static Set<String> words(Predicate<String> which) {
		return keys(GeneralDialogMessages.class).stream().filter(which).collect(Collectors.toCollection(TreeSet::new));
	}

	private static Set<String> keys(Class<?>... owners) {
		Semantica.Builder texts = Semantica.builder().syntax(new IcuSyntax()).watch(false);
		for (Class<?> owner : List.of(owners))
			texts.layer(Layer.of(ClasspathSource.of(owner, Config.builder().build()), Layer.DEFAULTS));

		try (Semantica built = texts.build()) {
			return Set.copyOf(built.getCatalog().keys(Locale.ENGLISH));
		}
	}
}
