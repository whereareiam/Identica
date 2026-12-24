package me.whereareiam.identica.addon.dialogs.model;

import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.keystone.Condition;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.keystone.type.part.Part;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows one of the addon's dialogs. The addon asks with it for every prompt a dialog names; a plugin or provider asks
 * its own question in a dialog of its choice through Identica's prompt presenters:
 *
 * <pre>{@code
 * prompts.presenters().register((identity, prompt, messages) -> prompt.getId().equals("example:passphrase")
 *         ? Optional.of(DialogPart.question("passphrase", prompt, messages))
 *         : Optional.empty());
 * }</pre>
 *
 * <p>In the addon's {@code display.yml} it is written as {@code dialog: <name>}. A player whose client cannot show
 * dialogs, or who switched to chat, is told its texts in chat instead.</p>
 */
@Getter
@ToString
@EqualsAndHashCode
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class DialogPart implements Part {
	private static final String MESSAGE = "message";

	/**
	 * ID of the dialog, the path of its file below {@code dialogs/} without the extension.
	 */
	private final @NotNull String dialog;
	/**
	 * What the dialog asks for, or {@code null} when it asks for nothing an answer button could answer.
	 */
	private final @Nullable Prompt prompt;
	/**
	 * The messages the dialog shows, whose keys pick its errors; empty for a dialog shown for itself.
	 */
	private final @NotNull List<Message> messages;
	/**
	 * The text of the messages, which the dialog shows as {@code {message}}; empty for a dialog shown for itself.
	 */
	private final @NotNull Content text;
	/**
	 * Who sees the dialog.
	 */
	private final @NotNull Condition condition;

	/**
	 * Returns a part that shows a dialog for itself, without a message.
	 *
	 * @param dialog ID of the dialog
	 * @return the part
	 */
	public static @NotNull DialogPart of(@NotNull String dialog) {
		return new DialogPart(dialog, null, List.of(), Content.of(""), Condition.always());
	}

	/**
	 * Returns a part that shows a dialog for a message, as an entry of a display file does.
	 *
	 * @param dialog  ID of the dialog
	 * @param message the message, without values: those of the display fill it
	 * @return the part
	 */
	public static @NotNull DialogPart of(@NotNull String dialog, @NotNull Message message) {
		return new DialogPart(dialog, null, List.of(message), Content.of(message), Condition.always());
	}

	/**
	 * Returns a display that asks a whole question in a dialog. The dialog's texts see the values of every message.
	 *
	 * @param dialog   ID of the dialog
	 * @param prompt   what the player is asked for, which an answer button answers
	 * @param messages the texts that ask, in order
	 * @return the display
	 */
	public static @NotNull Display question(@NotNull String dialog, @NotNull Prompt prompt, @NotNull List<Message> messages) {
		DialogPart part = new DialogPart(dialog, prompt, List.copyOf(messages), Content.of("{" + MESSAGE + "}"), Condition.always());
		Display display = Display.of(part);
		List<Value> lines = new ArrayList<>();
		for (Message message : messages) {
			if (!lines.isEmpty()) lines.add(Value.text("\n"));
			lines.add(Value.nested(message));
			display = display.with(message.getValues());
		}

		return display.with(MESSAGE, Value.joined(lines));
	}

	@Override
	public @NotNull DialogPart when(@NotNull Condition condition) {
		return new DialogPart(dialog, prompt, messages, text, condition);
	}
}
