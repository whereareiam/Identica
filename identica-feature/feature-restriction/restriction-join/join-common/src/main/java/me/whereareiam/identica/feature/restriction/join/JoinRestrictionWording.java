package me.whereareiam.identica.feature.restriction.join;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.feature.restriction.type.RestrictionSignal;
import me.whereareiam.identica.provider.ProviderOperations;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * Words what a restriction is about: the provider it restricts and what it lets through.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class JoinRestrictionWording {
	private final JoinRestrictionMessages messages;
	private final ProviderOperations providerOperations;

	/**
	 * Words the refusal of a join.
	 *
	 * @param providerId the restricted provider
	 * @param allow      what the provider lets through
	 * @return the refusal
	 */
	public @NotNull Message denied(@NotNull String providerId, @NotNull Set<RestrictionSignal> allow) {
		return messages.denied(providerName(providerId), providerId, allow(allow));
	}

	/**
	 * Returns the name players know a provider by.
	 *
	 * @param providerId the provider
	 * @return its name, or its ID when it has none
	 */
	public @NotNull String providerName(@NotNull String providerId) {
		String name = providerOperations.displayProviderName(providerId);

		return name != null ? name : providerId;
	}

	/**
	 * Lists what a join has to show.
	 *
	 * @param allow what the provider lets through
	 * @return the signals, or the word for nobody
	 */
	public @NotNull Value allow(@NotNull Set<RestrictionSignal> allow) {
		if (allow.isEmpty()) return Value.nested(messages.nobody());

		return Value.text(allow.stream()
				.map(RestrictionSignal::getId)
				.collect(Collectors.joining(", ")));
	}
}
