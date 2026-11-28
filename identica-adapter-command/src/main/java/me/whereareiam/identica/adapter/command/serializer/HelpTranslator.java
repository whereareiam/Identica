package me.whereareiam.identica.adapter.command.serializer;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.commandant.builder.ArgumentFactory;
import me.whereareiam.commandant.builder.HelpBuilder;
import me.whereareiam.commandant.builder.PaginationBuilder;
import me.whereareiam.commandant.builder.TranslationArgument;
import me.whereareiam.commandant.builder.TranslationKey;
import me.whereareiam.identica.Serializer;
import me.whereareiam.identica.model.config.Messages;
import me.whereareiam.keystone.model.SerializerOptions;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.minimessage.translation.Argument;
import net.kyori.adventure.text.minimessage.translation.MiniMessageTranslator;
import net.kyori.adventure.text.renderer.TranslatableComponentRenderer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Renders the help and the page lines Commandant builds, translatable components under {@link #HELP} and
 * {@link #PAGINATION}, with the texts of {@code commands.help} and {@code commands.pagination} in Identica's
 * messages, as they are at each render. A text names its arguments as Identica's placeholders, such as
 * {@code {host}}, in the serializer's placeholder format. Nothing is registered with Adventure's global translator:
 * a command renders what it sends with {@link #render(Component)}.
 */
@Singleton
public final class HelpTranslator {
	/** The prefix of the help's texts. */
	public static final String HELP = "identica.help";
	/** The prefix of the page line's texts. */
	public static final String PAGINATION = "identica.pagination";

	/** Makes the named arguments of the help and the page line, as the texts refer to them. */
	public static final ArgumentFactory ARGUMENTS = (name, value) -> switch (value) {
		case ComponentLike component -> Argument.component(name, component);
		case Number number -> Argument.numeric(name, number);
		default -> Argument.string(name, String.valueOf(value));
	};

	private static final Map<String, TranslationKey> TEXTS = new HashMap<>();

	static {
		for (HelpBuilder.Text text : HelpBuilder.Text.values()) TEXTS.put(text.under(HELP), text);
		for (PaginationBuilder.Text text : PaginationBuilder.Text.values()) TEXTS.put(text.under(PAGINATION), text);
	}

	private final Provider<Messages> messages;
	private final TranslatableComponentRenderer<Locale> renderer;

	@Inject
	public HelpTranslator(@NotNull Provider<Messages> messages) {
		this.messages = messages;
		renderer = TranslatableComponentRenderer.usingTranslationSource(new Texts());
	}

	/**
	 * Renders the help's and the page line's texts in a component, leaving every other component as it is.
	 *
	 * @param component a help or a page line, or a component holding one
	 * @return the component with those texts rendered
	 */
	public @NotNull Component render(@NotNull Component component) {
		return renderer.render(component, Locale.ROOT);
	}

	private @Nullable String text(@NotNull TranslationKey key) {
		Messages.Commands commands = messages.get().getCommands();
		Messages.Commands.Help help = commands.getHelp();
		Messages.Commands.Pagination pagination = commands.getPagination();

		return switch (key) {
			case HelpBuilder.Text.TITLE -> String.join("\n", help.getTitle());
			case HelpBuilder.Text.COMMAND -> help.getCommand();
			case HelpBuilder.Text.ARGUMENT -> help.getArgument();
			case HelpBuilder.Text.OPTIONAL_ARGUMENT -> help.getOptionalArgument();
			case HelpBuilder.Text.EMPTY -> help.getEmpty();
			case PaginationBuilder.Text.LINE -> pagination.getLine();
			case PaginationBuilder.Text.PREVIOUS -> pagination.getPrevious();
			case PaginationBuilder.Text.NEXT -> pagination.getNext();
			default -> null;
		};
	}

	// Identica's placeholders of a text's arguments, written as MiniMessage's argument tags.
	private static @NotNull String withTags(@NotNull String text, @NotNull TranslationKey key) {
		SerializerOptions.PlaceholderFormat format = Serializer.getEngine().getPlaceholderFormat();
		String tagged = text;
		for (TranslationArgument argument : key.getArguments())
			tagged = tagged.replace(format.format(argument.getId()), "<" + argument.getId() + ">");

		return tagged;
	}

	private final class Texts extends MiniMessageTranslator {
		private static final Key NAME = Key.key("identica", "help");

		@Override
		public @NotNull Key name() {
			return NAME;
		}

		@Override
		protected @Nullable String getMiniMessageString(@NotNull String key, @NotNull Locale locale) {
			TranslationKey text = TEXTS.get(key);
			if (text == null) return null;

			String value = text(text);
			return value == null ? null : withTags(value, text);
		}
	}
}
