package me.whereareiam.identica.feature.verification.model.challenge;

import lombok.*;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Pending challenge process record.
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder(toBuilder = true)
public class PendingVerificationChallenge {
	private @NotNull String challengeId;
	private @NotNull UUID uniqueId;
	private @NotNull String methodId;
	private @Nullable String providerId;
	private @Nullable String purpose;
	private boolean required;
	private @NotNull String stateType;
	private @NotNull String statePayload;
	private long createdAt;
	private long expiresAt;
	/**
	 * Connection on this proxy the challenge verifies, or {@code null} when it is not about a connection.
	 */
	private @Nullable UUID connectionUniqueId;
	/**
	 * Address the connection comes from, or {@code null} when it is not known.
	 */
	private @Nullable String address;
	/**
	 * What the method showed the player when the challenge started, shown again while it waits, or {@code null} when
	 * the method has no words of its own.
	 */
	private @Nullable VerificationProcessDisplay display;
}
