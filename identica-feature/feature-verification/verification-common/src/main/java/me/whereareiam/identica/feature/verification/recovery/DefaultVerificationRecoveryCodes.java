package me.whereareiam.identica.feature.verification.recovery;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.feature.verification.VerificationRecoveryCodes;
import me.whereareiam.identica.feature.verification.database.VerificationPersistenceService;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;

/**
 * Generates recovery codes from the verification settings and redeems the hashed ones in the database.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class DefaultVerificationRecoveryCodes implements VerificationRecoveryCodes {
	private final Provider<VerificationSettings> settingsProvider;
	private final VerificationPersistenceService persistenceService;

	@Override
	public @NotNull List<String> generate() {
		VerificationSettings.RecoveryCodes settings = settingsProvider.get().getRecoveryCodes();
		if (!settings.isEnabled()) return List.of();

		return RecoveryCodeGenerator.generateCodes(settings.getAmount(), settings.getLength(), settings.getGroupSize());
	}

	@Override
	public boolean redeem(@NotNull UUID uniqueId, @NotNull String methodId, @NotNull String code) {
		return persistenceService.markRecoveryCodeUsed(uniqueId, methodId, RecoveryCodeGenerator.hash(code), System.currentTimeMillis());
	}
}
