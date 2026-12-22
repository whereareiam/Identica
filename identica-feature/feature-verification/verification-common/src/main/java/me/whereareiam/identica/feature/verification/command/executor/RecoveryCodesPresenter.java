package me.whereareiam.identica.feature.verification.command.executor;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.keystone.model.Display;
import me.whereareiam.semantica.Content;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows a player the recovery codes of a new method. They are shown this once and cannot be read again, so they reach
 * the player even when an edited text no longer names them: they then follow on their own, in no text an admin can edit.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
class RecoveryCodesPresenter {
	private static final Content ALONE = Content.of("{codes}");

	private final VerificationMessages messages;
	private final Provider<VerificationSettings> settings;
	private final CommandLinks links;
	private final TextService texts;

	void present(@NotNull Identity identity, @NotNull List<String> codes) {
		VerificationMessages.RecoveryCodes wording = messages.recoveryCodes();
		Message body = wording.body(
				CommandLinks.lines(lines(wording, codes)),
				links.run(Value.nested(wording.confirm()), "verification-enroll-confirm", "saved"),
				links.run(Value.nested(wording.cancel()), "verification-enroll-cancel")
		);

		identity.send(body);
		if (!shows(identity, body, codes)) texts.messenger().send(identity, Display.chat(ALONE).with("codes", String.join("\n", codes)));
	}

	private @NotNull List<Value> lines(@NotNull VerificationMessages.RecoveryCodes wording, @NotNull List<String> codes) {
		int columns = switch (settings.get().getTotp().getRecoveryCodes().getLayout()) {
			case SINGLE_COLUMN -> 1;
			case TWO_COLUMN -> 2;
		};

		List<Value> lines = new ArrayList<>();
		for (int index = 0; index < codes.size(); index += columns) {
			boolean paired = columns == 2 && index + 1 < codes.size();
			lines.add(Value.nested(paired
					? wording.pair(codes.get(index), codes.get(index + 1))
					: wording.code(codes.get(index))));
		}

		return lines;
	}

	private boolean shows(@NotNull Identity identity, @NotNull Message body, @NotNull List<String> codes) {
		String text = PlainTextComponentSerializer.plainText().serialize(texts.reason(identity, List.of(body)));

		return codes.stream().allMatch(text::contains);
	}
}
