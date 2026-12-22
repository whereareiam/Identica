package me.whereareiam.identica.platform.common;

import me.whereareiam.identica.text.TextService;
import me.whereareiam.semantica.Message;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Texts that word a reason as the messages it is made of, so a test can compare the reason it expects without wording.
 */
public final class ReasonTexts {
	private ReasonTexts() {
	}

	/**
	 * Returns a text service whose reasons are those of {@link #reason(Message...)}.
	 */
	public static @NotNull TextService service() {
		TextService texts = mock(TextService.class);
		when(texts.reason(any(), anyList())).thenAnswer(call -> reason(call.<List<Message>>getArgument(1)));

		return texts;
	}

	/**
	 * Returns the reason {@link #service()} words these messages with.
	 */
	public static @NotNull Component reason(@NotNull Message... messages) {
		return reason(List.of(messages));
	}

	private static @NotNull Component reason(@NotNull List<Message> messages) {
		return Component.text(messages.toString());
	}
}
