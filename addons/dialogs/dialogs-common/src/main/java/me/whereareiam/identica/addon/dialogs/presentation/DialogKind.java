package me.whereareiam.identica.addon.dialogs.presentation;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.DialogPart;
import me.whereareiam.identica.addon.dialogs.platform.DialogText;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.keystone.type.part.Chat;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.keystone.type.part.PartKind;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Objects;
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
	 * Placeholder of the dialog's own texts for the messages it shows.
	 */
	private static final String ANSWER = "{answer}";
	/**
	 * Placeholder of the messages' own text.
	 */
	private static final String MESSAGE = "{message}";

	private final DialogViewers viewers;
	private final OpenDialogs open;
	private final Supplier<Map<String, Dialog>> dialogs;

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
		if (document.isBlank()) throw new IllegalArgumentException("dialog needs the name of a file in dialogs/");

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

			OpenDialogs.Opened opened = open.open(connectionUniqueId, dialog, part, text(viewer, dialog, part));

			return Outcome.shown(() -> open.close(connectionUniqueId, opened));
		};
	}

	private static DialogText text(Viewer viewer, Dialog dialog, DialogPart part) {
		String answers = part.getMessages().stream()
				.map(message -> dialog.getAnswers().get(message.getKey()))
				.filter(Objects::nonNull)
				.collect(Collectors.joining("\n"));

		return source -> viewer.text(Content.of(source.replace(ANSWER, answers).replace(MESSAGE, part.getText().getSource())));
	}
}
