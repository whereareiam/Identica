package me.whereareiam.identica.addon.dialogs.testing;

import lombok.Getter;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.platform.DialogDisplay;
import me.whereareiam.identica.addon.dialogs.platform.DialogPlatform;
import me.whereareiam.identica.addon.dialogs.platform.DialogText;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The proxy and its display in one, recording the calls to both in order. A shown dialog is recorded with the lines of
 * its body the player reads.
 */
@Getter
public final class RecordingPlatform implements DialogPlatform, DialogDisplay {
	private final List<String> calls = new ArrayList<>();
	private final Set<UUID> supported = new HashSet<>();
	private DialogPlatform.Listener listener;

	@Override
	public void start(@NotNull DialogPlatform.Listener listener) {
		this.listener = listener;
	}

	@Override
	public boolean supports(@NotNull UUID connectionUniqueId) {
		return supported.contains(connectionUniqueId);
	}

	@Override
	public @NotNull DialogDisplay display() {
		return this;
	}

	@Override
	public void show(@NotNull UUID connectionUniqueId, @NotNull Dialog dialog, @NotNull DialogText text) {
		calls.add("show " + dialog.getId() + dialog.getBody().stream()
				.map(line -> plain(text.render(line)))
				.filter(line -> !line.isEmpty())
				.collect(Collectors.joining(" | ", ": ", "")));
	}

	@Override
	public void clear(@NotNull UUID connectionUniqueId) {
		calls.add("clear");
	}

	@Override
	public void run(@NotNull UUID connectionUniqueId, @NotNull String command) {
		calls.add("run " + command);
	}

	@Override
	public void disconnect(@NotNull UUID connectionUniqueId, @NotNull Component reason) {
		calls.add("disconnect " + plain(reason));
	}

	/**
	 * Presses a button of a dialog, as the client reports it.
	 *
	 * @param connectionUniqueId the player's connection
	 * @param click              the click's ID
	 * @param values             the button's values and the inputs
	 */
	public void click(@NotNull UUID connectionUniqueId, @NotNull String click, @NotNull Map<String, String> values) {
		listener.clicked(connectionUniqueId, click, values);
	}

	private static String plain(Component text) {
		return PlainTextComponentSerializer.plainText().serialize(text);
	}
}
