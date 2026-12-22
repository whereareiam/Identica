package me.whereareiam.identica.common.config.testing.text;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.configura.Config;
import me.whereareiam.configura.Configura;
import me.whereareiam.identica.common.config.migration.text.model.EarlierText;
import me.whereareiam.identica.common.config.migration.text.model.EarlierTextTable;
import me.whereareiam.semantica.catalog.Layer;
import me.whereareiam.semantica.common.Semantica;
import me.whereareiam.semantica.issue.Issue;
import me.whereareiam.semantica.source.file.ClasspathSource;
import me.whereareiam.semantica.source.file.FileSource;
import me.whereareiam.semantica.syntax.icu.IcuSyntax;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Reads language files over the defaults their owners ship, as Identica does.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class LanguageFileIssues {
	/**
	 * Lists what is wrong with the files.
	 *
	 * @param folder    the folder of the languages
	 * @param configura reads the files
	 * @param anchors   a class of each owner's messages
	 * @return the issues, as the console names them
	 */
	public static List<String> of(Path folder, Configura configura, Collection<Class<?>> anchors) {
		List<Issue> issues = new ArrayList<>();
		List<Layer> layers = new ArrayList<>();
		anchors.forEach(anchor -> layers.add(Layer.of(ClasspathSource.of(anchor, configura), Layer.DEFAULTS)));
		layers.add(Layer.of(FileSource.of(folder, configura), Layer.OVERRIDES));

		try (Semantica semantica = Semantica.builder()
				.syntax(new IcuSyntax())
				.defaultLocale(Locale.ENGLISH)
				.issues(issues::add)
				.watch(false)
				.build()) {
			semantica.add(layers.toArray(Layer[]::new));
		}

		return issues.stream().map(Issue::toString).toList();
	}

	/**
	 * Lists the texts a table names that no owner ships.
	 *
	 * @param table   the table
	 * @param anchors a class of each owner's messages
	 * @return the texts, as file and key
	 */
	public static List<String> unshipped(EarlierTextTable table, Collection<Class<?>> anchors) {
		return table.getTexts().stream()
				.filter(text -> anchors.stream().noneMatch(anchor -> isShipped(anchor, text)))
				.map(text -> text.getFile() + " " + text.getKey())
				.toList();
	}

	private static boolean isShipped(Class<?> anchor, EarlierText text) {
		try (InputStream file = anchor.getClassLoader().getResourceAsStream("META-INF/semantica/en/" + text.getFile() + ".json")) {
			return file != null && !Config.json().mapper().readTree(file).at("/" + text.getKey().replace('.', '/')).isMissingNode();
		} catch (IOException failure) {
			throw new UncheckedIOException(failure);
		}
	}
}
