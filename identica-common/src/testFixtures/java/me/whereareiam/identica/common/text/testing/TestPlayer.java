package me.whereareiam.identica.common.text.testing;

import lombok.Getter;
import lombok.Setter;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * A connected player whose client shows the texts it is sent through {@link TestTexts}, as a platform's player does.
 */
public final class TestPlayer extends TestIdentity {
	private final TestTexts texts;
	@Getter
	private final RecordingAudience audience = new RecordingAudience();
	@Setter
	private @Nullable Locale clientLanguage;

	TestPlayer(@NotNull TestTexts texts, @NotNull String username) {
		super(UUID.randomUUID(), null, username);
		this.texts = texts;
	}

	@Override
	public void send(@NotNull Message message) {
		super.send(message);
		texts.getService().messenger().send(this, message);
	}

	@Override
	public @NotNull Optional<Locale> getLanguage() {
		return Optional.ofNullable(clientLanguage);
	}
}
