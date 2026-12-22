package me.whereareiam.identica.feature.verification.model;

import lombok.*;
import me.whereareiam.identica.feature.verification.type.VerificationMethodCapability;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Set;

/**
 * Public metadata for a registered verification method.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class VerificationMethodDescriptor {
	@Builder.Default
	private @NotNull String id = "";
	@Builder.Default
	private @NotNull String displayName = "";
	@Builder.Default
	private @NotNull Set<VerificationMethodCapability> capabilities = new HashSet<>();
	/**
	 * Whether Identica ships the method. A built-in method is available for a provider when the verification settings
	 * list it; one an addon registers is available unless they turn it off.
	 */
	private boolean builtIn;
	private boolean userEnrollable;
}
