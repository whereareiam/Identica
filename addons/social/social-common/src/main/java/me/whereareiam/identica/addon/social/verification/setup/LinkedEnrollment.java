package me.whereareiam.identica.addon.social.verification.setup;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.addon.social.verification.LinkedMethod;
import me.whereareiam.identica.feature.verification.VerificationInteraction;
import me.whereareiam.identica.feature.verification.VerificationRecoveryCodes;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollmentContext;
import me.whereareiam.identica.feature.verification.model.enrollment.VerificationEnrollmentResult;
import me.whereareiam.identica.feature.verification.model.interaction.SavedVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import me.whereareiam.identica.feature.verification.process.VerificationEnrollmentProcess;
import me.whereareiam.identica.feature.verification.type.status.VerificationEnrollmentStatus;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Turns on confirming logins on the linked platform. The account has to be linked, and the player is given recovery
 * codes first: without them, losing the account there would mean losing the account.
 */
@RequiredArgsConstructor
public final class LinkedEnrollment implements VerificationEnrollmentProcess<LinkedEnrollmentState> {
	private final @NotNull LinkStore links;
	private final @NotNull Platforms platforms;
	private final @NotNull VerificationRecoveryCodes recoveryCodes;
	private final @NotNull SocialMessages messages;

	@Override
	public @NotNull Class<LinkedEnrollmentState> stateType() {
		return LinkedEnrollmentState.class;
	}

	@Override
	public @NotNull VerificationEnrollmentResult<LinkedEnrollmentState> start(@NotNull VerificationEnrollmentContext<LinkedEnrollmentState> context) {
		LinkEntity link = links.find(context.getSubjectUniqueId()).orElse(null);
		if (link == null)
			return waiting(context, null, VerificationProcessDisplay.of(messages.link().refusal().missing()));

		List<String> codes = recoveryCodes.generate();
		VerificationEnrollmentResult<LinkedEnrollmentState> result = waiting(context, new LinkedEnrollmentState(platforms.nameOf(link.getPlatform()), codes), null);
		result.setRecoveryCodes(codes);

		return result;
	}

	@Override
	public @NotNull VerificationEnrollmentResult<LinkedEnrollmentState> submit(
			@NotNull VerificationEnrollmentContext<LinkedEnrollmentState> context,
			@NotNull LinkedEnrollmentState state,
			@NotNull VerificationInteraction interaction
	) {
		boolean linked = links.find(context.getSubjectUniqueId()).isPresent();
		boolean saved = interaction instanceof SavedVerificationInteraction;

		return VerificationEnrollmentResult.<LinkedEnrollmentState>builder()
				.status(linked && saved ? VerificationEnrollmentStatus.ACTIVATED : VerificationEnrollmentStatus.INVALID)
				.enrollmentId(LinkedMethod.ID)
				.methodId(context.getMethodId())
				.providerId(context.getProviderId())
				.state(state)
				.recoveryCodes(state.getRecoveryCodes())
				.build();
	}

	private static VerificationEnrollmentResult<LinkedEnrollmentState> waiting(
			VerificationEnrollmentContext<LinkedEnrollmentState> context,
			LinkedEnrollmentState state,
			VerificationProcessDisplay display
	) {
		return VerificationEnrollmentResult.waiting(context.getEnrollmentId(), context.getMethodId(), context.getProviderId(), state, display);
	}
}
