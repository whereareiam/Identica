package me.whereareiam.identica.model.attempt;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.UUID;

/**
 * The answer to taking a try: whether it may go ahead, and if not, how long to wait.
 */
@Getter
@ToString
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class Attempt {
	private final boolean allowed;
	/**
	 * Id of the counted try, or {@code null} when none was counted: it was refused, or nothing limits it.
	 */
	private final @Nullable UUID attemptId;
	/**
	 * How long until another try is allowed; zero when this one is.
	 */
	private final @NotNull Duration retryAfter;

	/**
	 * Allows a try that counts.
	 *
	 * @param attemptId id of the counted try
	 * @return the allowed try
	 */
	public static @NotNull Attempt counted(@NotNull UUID attemptId) {
		return new Attempt(true, attemptId, Duration.ZERO);
	}

	/**
	 * Allows a try that nothing limits.
	 *
	 * @return the allowed try
	 */
	public static @NotNull Attempt unlimited() {
		return new Attempt(true, null, Duration.ZERO);
	}

	/**
	 * Refuses a try.
	 *
	 * @param retryAfter how long until another try is allowed
	 * @return the refused try
	 */
	public static @NotNull Attempt refused(@NotNull Duration retryAfter) {
		return new Attempt(false, null, retryAfter);
	}
}
