package me.whereareiam.identica.feature.verification.model.resolution;

import lombok.*;
import me.whereareiam.identica.feature.verification.VerificationInteraction;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Request used to resolve the provider verification requirement. A request with an
 * {@code interaction} first submits it to the active challenge, then resolves the requirement.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class VerificationResolutionRequest {
	private @NotNull UUID uniqueId;
	private @NotNull String providerId;
	private @Nullable String purpose;
	/**
	 * What the player answered to the active challenge, or {@code null} when the request only resolves the requirement.
	 */
	private @Nullable VerificationInteraction interaction;
	/**
	 * Connection on this proxy that has to be verified, or {@code null} when the request is not about a connection. A
	 * challenge belongs to one connection: another connection of the same account gets a challenge of its own.
	 */
	private @Nullable UUID connectionUniqueId;
	/**
	 * Address the connection comes from, for methods that tell the player who is asking.
	 */
	private @Nullable String address;
}
