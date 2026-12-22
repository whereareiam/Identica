package me.whereareiam.identica.feature.verification.type.totp.step;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationPrompts;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.feature.verification.model.interaction.CodeVerificationInteraction;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessContext;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessDisplay;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessResult;
import me.whereareiam.identica.feature.verification.model.process.VerificationProcessTransition;
import me.whereareiam.identica.feature.verification.process.VerificationProcessStep;
import me.whereareiam.identica.feature.verification.type.process.VerificationProcessStatus;
import me.whereareiam.identica.feature.verification.type.totp.TotpCodec;
import me.whereareiam.identica.feature.verification.type.totp.state.TotpEnrollmentState;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Singleton
public class TotpSetupStep implements VerificationProcessStep<CodeVerificationInteraction, TotpEnrollmentState> {
	private static final int SECRET_BYTES = 20;
	private static final String QR_CODE = "https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=";

	private final Provider<VerificationSettings> verificationProvider;
	private final VerificationMessages messages;

	@Inject
	public TotpSetupStep(Provider<VerificationSettings> verificationProvider, VerificationMessages messages) {
		this.verificationProvider = verificationProvider;
		this.messages = messages;
	}

	@Override
	public @NotNull String id() {
		return "totp-setup";
	}

	@Override
	public @NotNull Class<CodeVerificationInteraction> interactionType() {
		return CodeVerificationInteraction.class;
	}

	@Override
	public @NotNull Class<TotpEnrollmentState> stateType() {
		return TotpEnrollmentState.class;
	}

	@Override
	public @NotNull VerificationProcessResult<TotpEnrollmentState> start(
			@NotNull VerificationProcessContext<TotpEnrollmentState> context
	) {
		VerificationSettings.Totp totp = verificationProvider.get().getTotp();
		String providerId = context.getProviderId() == null || context.getProviderId().isBlank()
				? "unknown"
				: context.getProviderId();
		String username = context.getUsername() == null || context.getUsername().isBlank()
				? "unknown"
				: context.getUsername();
		String secret = TotpCodec.generateSecret(SECRET_BYTES);
		String label = totp.getLabelFormat()
				.replace("{player}", username)
				.replace("{providerId}", providerId);
		String uri = TotpCodec.buildOtpAuthUri(
				totp.getIssuer(),
				label,
				secret,
				totp.getDigits(),
				totp.periodSeconds()
		);

		TotpEnrollmentState state = TotpEnrollmentState.builder()
				.stepId(id())
				.secret(secret)
				.uri(uri)
				.verified(false)
				.build();

		return VerificationProcessResult.<TotpEnrollmentState>builder()
				.status(VerificationProcessStatus.WAITING)
				.state(state)
				.display(VerificationProcessDisplay.asking(
						VerificationPrompts.ENROLLMENT_CODE,
						messages.totp().setup(secret, Value.linked(Value.nested(messages.totp().openQrCode()), qrCode(uri)))
				))
				.transition(VerificationProcessTransition.advance())
				.build();
	}

	@Override
	public @NotNull VerificationProcessResult<TotpEnrollmentState> submit(
			@NotNull VerificationProcessContext<TotpEnrollmentState> context,
			@NotNull CodeVerificationInteraction interaction
	) {
		return start(context);
	}

	private static @NotNull Value.Link qrCode(@NotNull String uri) {
		return Value.Link.openUrl(QR_CODE + URLEncoder.encode(uri, StandardCharsets.UTF_8));
	}
}
