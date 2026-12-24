package me.whereareiam.identica.addon.dialogs.presentation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogPart;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Shows a {@link DialogPart}, written {@code dialog: <name>} in a display file. A player whose client cannot show
 * dialogs, who switched to chat, or whose dialog no file defines, is told its messages in chat instead. A dialog that
 * does not reach the client yet waits.
 */
@RequiredArgsConstructor
public final class DialogKind implements PartKind<DialogPart, String> {
	/**
	 * Name of the value that holds the messages' own text.
	 */
	static final String MESSAGE = "message";
	/**
	 * Name of the value that holds the dialog's own words for the messages.
	 */
	private static final String ERROR = "error";

	private final DialogViewers viewers;
	private final OpenDialogs open;
	private final Supplier<Map<String, Dialog>> dialogs;
	private final TextService texts;

	@Override
	public @NotNull String name() {
		return "dialog";
	}

	@Override
	public @NotNull Class<DialogPart> part() {
		return DialogPart.class;
	}

	@Override
	public @NotNull Class<String> document() {
		return String.class;
	}

	@Override
	public @NotNull Optional<DialogPart> read(@NotNull String document, @Nullable Message own) {
		if (document.isBlank()) throw new IllegalArgumentException("dialog needs the path of a file in dialogs/");

		return Optional.of(own != null ? DialogPart.of(document, own) : DialogPart.of(document));
	}

	@Override
	public @NotNull String write(@NotNull DialogPart part) {
		return part.getDialog();
	}

	@Override
	public @NotNull List<Content> texts(@NotNull DialogPart part) {
		return part.getMessages().isEmpty() ? List.of() : List.of(part.getText());
	}

	@Override
	public @NotNull Function<Viewer, Outcome> show(@NotNull DialogPart part, @NotNull Stage stage) {
		Dialog dialog = dialogs.get().get(part.getDialog());
		if (dialog == null) Logger.warn("No file in dialogs/ defines the dialog %s", part.getDialog());

		return viewer -> {
			UUID connectionUniqueId = viewer.recipient().uniqueId().orElse(null);
			if (dialog == null || connectionUniqueId == null || !viewers.shows(connectionUniqueId))
				return Outcome.unsupported(texts(part).stream().map(Chat::of).toArray(Part[]::new));
			if (!viewers.reaches(connectionUniqueId)) return Outcome.notYet();

			OpenDialogs.Opened opened = open.open(connectionUniqueId, dialog, part, words(viewer, dialog, part));

			return Outcome.shown(() -> open.close(connectionUniqueId, opened));
		};
	}

	/**
	 * Words the messages first, with the values they are shown with, so that the dialog's words can place them anywhere.
	 */
	private DialogWords words(Viewer viewer, Dialog dialog, DialogPart part) {
		Map<String, Value> values = new HashMap<>();
		values.put(MESSAGE, value(viewer.text(part.getText())));
		values.put(ERROR, value(viewer.text(Content.of(errors(dialog, part.getMessages())))));

		return new DialogWords(viewer, dialog, Map.copyOf(values), texts::has);
	}

	private Value value(Component text) {
		return texts.messenger().value(text);
	}

	private String errors(Dialog dialog, List<Message> messages) {
		return messages.stream()
				.flatMap(message -> error(dialog, message.getKey()).stream())
				.map(word -> "{@" + word + "}")
				.collect(Collectors.joining("\n"));
	}

	/**
	 * Finds the dialog's own word for a text of Identica: the one of the same name in an error group the text belongs to.
	 */
	private Optional<String> error(Dialog dialog, String text) {
		if (dialog.getQuestion() == null) return Optional.empty();

		return dialog.getQuestion().getErrors().entrySet().stream()
				.flatMap(group -> group.getValue().stream()
						.filter(prefix -> text.startsWith(prefix + "."))
						.map(prefix -> dialog.textKey() + ".errors." + group.getKey() + text.substring(prefix.length())))
				.filter(texts::has)
				.findFirst();
	}
}
