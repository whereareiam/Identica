package me.whereareiam.identica.testing.environment;

import me.whereareiam.commandant.message.CommandantMessages;
import me.whereareiam.configura.Config;
import me.whereareiam.configura.Configura;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.addon.dialogs.text.GeneralDialogMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionMessages;
import me.whereareiam.identica.feature.sentinel.SentinelMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.premium.PremiumMessages;
import me.whereareiam.identica.text.IdenticaMessages;
import me.whereareiam.semantica.catalog.Catalog;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.source.file.ClasspathSource;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The default texts of every module together, as an administrator finds them. A module's build checks only the
 * references between its own texts, so what one module's texts take from another's is checked here.
 */
class DefaultTextsTest {
	private static final List<Class<?>> OWNERS = List.of(
			IdenticaMessages.class,
			CommandMessages.class,
			CommandantMessages.class,
			VerificationMessages.class,
			SentinelMessages.class,
			JoinRestrictionMessages.class,
			CredentialMessages.class,
			PremiumMessages.class,
			SocialMessages.class,
			GeneralDialogMessages.class
	);
	private static final Set<String> FOLDERS = Set.of("login", "account", "command", "feature", "dialogs");
	private static final Set<String> FILES = Set.of("general", "credential", "premium", "social");

	@Test
	void resolvesEveryReference() {
		assertEquals(List.of(), catalog().getIssues());
	}

	@Test
	void wordsEveryTextOnce() {
		List<List<String>> repeated = catalog().entries(Locale.ENGLISH).values().stream()
				.filter(entry -> !entry.source().matches("\\{@[a-z0-9.-]+}"))
				.collect(Collectors.groupingBy(Catalog.Entry::message, Collectors.mapping(Catalog.Entry::key, Collectors.toList())))
				.values().stream()
				.filter(keys -> keys.size() > 1)
				.toList();

		assertEquals(List.of(), repeated, "texts written more than once; let one refer to the other with {@key}");
	}

	@Test
	void keepsEveryFileInTheFolderOfItsSubject() {
		Collection<String> misplaced = catalog().keys(Locale.ENGLISH).stream()
				.map(key -> key.substring(0, key.indexOf('.')))
				.filter(first -> !FOLDERS.contains(first) && !FILES.contains(first))
				.collect(Collectors.toSet());

		assertEquals(Set.of(), misplaced);
	}

	private static Catalog catalog() {
		Configura configura = Config.builder().build();
		Semantica.Builder semantica = Semantica.builder().syntax(new IcuSyntax()).watch(false);
		for (Class<?> owner : OWNERS)
			semantica.layer(Layer.of(ClasspathSource.of(owner, configura), Layer.DEFAULTS));

		try (Semantica texts = semantica.build()) {
			return texts.getCatalog();
		}
	}
}
