package me.whereareiam.identica.testing.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.text.testing.TestTexts;
import me.whereareiam.identica.example.provider.ExampleMessages;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.premium.PremiumMessages;
import me.whereareiam.identica.testing.environment.IdenticaFiles;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * The texts a running proxy uses. Identica's own text service words a message in English over the language files of the
 * proxy as they are at that moment, so an expectation follows a text an administrator changed. The service writes
 * missing files, so it works on a copy.
 */
@RequiredArgsConstructor
final class ProxyTexts {
	/** Stands for a time the journey does not know. */
	static final Date ANY_TIME = new Date(0);
	private static final Date ANOTHER_TIME = new Date(Duration.ofDays(400).plusSeconds(3661).toMillis());

	private static final String LANGUAGES = "languages";
	private static final Map<Provider, Class<?>> PROVIDERS = Map.of(
			Provider.CREDENTIAL, CredentialMessages.class,
			Provider.PREMIUM, PremiumMessages.class,
			Provider.EXAMPLE, ExampleMessages.class
	);

	/** The texts by the files they were read from, which most proxies have in common. */
	private static final Map<Map<String, String>, TestTexts> READ = new ConcurrentHashMap<>();

	private final IdenticaFiles proxy;

	/**
	 * Words a message as the proxy does. A line that shows {@link #ANY_TIME} is left out.
	 */
	MessageText text(Message message) {
		TestTexts texts = READ.computeIfAbsent(files(), ProxyTexts::read);
		List<String> lines = word(texts, message);
		for (Map.Entry<String, Value> value : message.getValues().entrySet()) {
			if (!value.getValue().equals(Value.time(ANY_TIME))) continue;

			List<String> another = word(texts, message.with(value.getKey(), ANOTHER_TIME));
			lines = lines.stream().filter(another::contains).toList();
		}

		return new MessageText(lines);
	}

	private static List<String> word(TestTexts texts, Message message) {
		return PlainTextComponentSerializer.plainText()
				.serialize(texts.getService().reason(null, List.of(message)))
				.lines()
				.toList();
	}

	/**
	 * Returns the language files of the proxy and of its providers, by path inside the data directory.
	 */
	private Map<String, String> files() {
		Map<String, String> files = new TreeMap<>();
		collect(LANGUAGES, files);
		for (Provider provider : PROVIDERS.keySet())
			collect(provider.getDirectory() + "/" + LANGUAGES, files);
		if (files.isEmpty()) throw new IllegalStateException("The proxy generated no language files");

		return files;
	}

	private void collect(String languages, Map<String, String> files) {
		for (String language : proxy.list(languages))
			for (String name : proxy.list(languages + "/" + language)) {
				String path = languages + "/" + language + "/" + name;
				files.put(path, proxy.read(path));
			}
	}

	private static TestTexts read(Map<String, String> files) {
		try {
			Path copy = Files.createTempDirectory("identica-texts-");
			try {
				for (Map.Entry<String, String> file : files.entrySet()) {
					Path path = copy.resolve(file.getKey());
					Files.createDirectories(path.getParent());
					Files.writeString(path, file.getValue(), StandardCharsets.UTF_8);
				}

				TestTexts texts = new TestTexts(copy);
				PROVIDERS.forEach((provider, messages) -> {
					Path directory = copy.resolve(provider.getDirectory());
					if (Files.isDirectory(directory)) texts.getService().add(provider.getId(), messages, directory);
				});

				return texts;
			} finally {
				delete(copy);
			}
		} catch (IOException failure) {
			throw new UncheckedIOException("Could not copy the texts of the proxy", failure);
		}
	}

	private static void delete(Path directory) throws IOException {
		try (Stream<Path> paths = Files.walk(directory)) {
			for (Path path : paths.sorted(Comparator.reverseOrder()).toList())
				Files.delete(path);
		}
	}
}
