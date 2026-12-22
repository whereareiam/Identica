package me.whereareiam.identica.common.text.testing;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.audience.MessageType;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.TitlePart;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * An audience that keeps what it was shown.
 */
public final class RecordingAudience implements Audience {
	private final List<Component> chat = new ArrayList<>();
	private final List<String> titles = new ArrayList<>();

	@Override
	@SuppressWarnings({"deprecation", "UnstableApiUsage"})
	public void sendMessage(@NotNull Identity source, @NotNull Component message, @NotNull MessageType type) {
		chat.add(message);
	}

	@Override
	public <T> void sendTitlePart(@NotNull TitlePart<T> part, @NotNull T value) {
		if (value instanceof Component text) titles.add(plain(text));
	}

	/**
	 * The chat messages shown, in order, as components.
	 *
	 * @return the messages
	 */
	public @NotNull List<Component> components() {
		return List.copyOf(chat);
	}

	/**
	 * The chat messages shown, in order, as plain text.
	 *
	 * @return the messages
	 */
	public @NotNull List<String> chat() {
		return chat.stream().map(RecordingAudience::plain).toList();
	}

	/**
	 * The titles and subtitles shown, in the order they were sent, as plain text.
	 *
	 * @return the texts
	 */
	public @NotNull List<String> titles() {
		return List.copyOf(titles);
	}

	private static String plain(Component component) {
		return PlainTextComponentSerializer.plainText().serialize(component);
	}
}
