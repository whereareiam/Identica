package me.whereareiam.identica.model.attempt;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;

/**
 * How often something may be tried within a period, such as five wrong codes in ten minutes.
 */
@Getter
@ToString
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class AttemptLimit {
	/**
	 * What is limited, such as {@code social-link-code}. Limits of one name share their count.
	 */
	private final @NotNull String name;
	/**
	 * How many tries the period allows; zero or less allows any number.
	 */
	private final int amount;
	/**
	 * How long a try counts; zero or less allows any number of tries.
	 */
	private final @NotNull Duration period;

	/**
	 * Creates a limit.
	 *
	 * @param name   what is limited; start it with the name of your addon
	 * @param amount how many tries the period allows
	 * @param period how long a try counts
	 * @return the limit
	 */
	public static @NotNull AttemptLimit of(@NotNull String name, int amount, @NotNull Duration period) {
		return new AttemptLimit(name, amount, period);
	}

	/**
	 * Tells whether the limit limits anything.
	 *
	 * @return {@code false} when any number of tries is allowed
	 */
	public boolean isActive() {
		return amount > 0 && period.toMillis() > 0;
	}
}
