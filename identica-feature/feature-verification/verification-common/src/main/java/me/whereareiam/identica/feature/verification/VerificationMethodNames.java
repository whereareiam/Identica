package me.whereareiam.identica.feature.verification;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Names verification methods as players know them.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class VerificationMethodNames {
	private final VerificationRegistry methods;

	/**
	 * Returns the name of a method.
	 *
	 * @param methodId the method, or {@code null} for none
	 * @return its display name, its ID when it has none, or an empty text for no method
	 */
	public @NotNull String of(@Nullable String methodId) {
		if (methodId == null || methodId.isBlank()) return "";

		return methods.find(methodId)
				.map(method -> method.descriptor().getDisplayName())
				.filter(name -> !name.isBlank())
				.orElse(methodId);
	}
}
