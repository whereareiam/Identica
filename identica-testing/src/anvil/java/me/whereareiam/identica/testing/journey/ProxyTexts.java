package me.whereareiam.identica.testing.journey;

import lombok.RequiredArgsConstructor;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.addon.dialogs.text.GeneralDialogMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.common.text.testing.TestTexts;
import me.whereareiam.identica.example.provider.ExampleMessages;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.premium.PremiumMessages;
import me.whereareiam.identica.testing.environment.Addon;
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
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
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

	private static final Pattern VALUE = Pattern.compile("\\{[a-z_]+}");
	private static final String LANGUAGES = "languages";
	private static final Map<Provider, Class<?>> PROVIDERS = Map.of(
			Provider.CREDENTIAL, CredentialMessages.class,
			Provider.PREMIUM, PremiumMessages.class,
			Provider.EXAMPLE, ExampleMessages.class
	);

	private static final Map<Addon, Class<?>> ADDONS = Map.of(
			Addon.DIALOGS, GeneralDialogMessages.class,
			Addon.SOCIAL, SocialMessages.class
	);

	/** The texts by the files they were read from, which most proxies have in common. */
	private static final Map<Map<String, String>, TestTexts> READ = new ConcurrentHashMap<>();

	private final IdenticaFiles proxy;
	private final Map<Addon, IdenticaFiles> addons;

	/**
	 * Returns the texts of a proxy of a running network, with those of the addons it runs.
	 */
	static ProxyTexts of(ScenarioContext anvil, String proxy) {
		Map<Addon, IdenticaFiles> addons = new EnumMap<>(Addon.class);
		for (Addon addon : ADDONS.keySet())
			addons.put(addon, IdenticaFiles.of(anvil, proxy, addon));

		return new ProxyTexts(IdenticaFiles.of(anvil, proxy), addons);
	}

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

	/**
	 * Words a part of a dialog of the dialogs addon. A line that only holds a value, such as {@code {error}}, is left out,
	 * since the journey does not know what the proxy fills in.
	 *
	 * @param dialog the dialog's ID, such as {@code credential/login}
	 * @param part   the part, as its language file names it, such as {@code window.buttons.submit}
	 * @return the text, or empty when the dialog's language file has none for the part
	 */
	Optional<MessageText> dialog(String dialog, String part) {
		TestTexts texts = READ.computeIfAbsent(files(), ProxyTexts::read);
		String key = "dialogs." + dialog.replace('/', '.') + "." + part;
		if (!texts.getService().has(key)) return Optional.empty();

		return Optional.of(new MessageText(word(texts, Message.of(key)).stream()
				.filter(line -> !VALUE.matcher(line).matches())
				.toList()));
	}

	private static List<String> word(TestTexts texts, Message message) {
		return PlainTextComponentSerializer.plainText()
				.serialize(texts.getService().reason(null, List.of(message)))
				.lines()
				.toList();
	}

	/**
	 * Returns the language files of the proxy, its providers and its addons, by the path they are copied to.
	 */
	private Map<String, String> files() {
		Map<String, String> files = new TreeMap<>();
		collect(proxy, LANGUAGES, "", files);
		for (Provider provider : PROVIDERS.keySet())
			collect(proxy, provider.getDirectory() + "/" + LANGUAGES, "", files);
		addons.forEach((addon, addonFiles) -> collect(addonFiles, LANGUAGES, copyOf(addon), files));
		if (files.isEmpty()) throw new IllegalStateException("The proxy generated no language files");

		return files;
	}

	private static void collect(IdenticaFiles source, String directory, String copy, Map<String, String> files) {
		for (String name : source.list(directory)) {
			String path = directory + "/" + name;
			if (name.endsWith(".yml")) files.put(copy + path, source.read(path));
			else collect(source, path, copy, files);
		}
	}

	private static String copyOf(Addon addon) {
		return "addons/" + addon.name().toLowerCase(Locale.ROOT) + "/";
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
				ADDONS.forEach((addon, messages) -> {
					Path directory = copy.resolve(copyOf(addon));
					if (Files.isDirectory(directory)) texts.getService().add(addon.name().toLowerCase(Locale.ROOT), messages, directory);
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
