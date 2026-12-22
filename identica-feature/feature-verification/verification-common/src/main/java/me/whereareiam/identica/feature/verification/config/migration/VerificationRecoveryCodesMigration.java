package me.whereareiam.identica.feature.verification.config.migration;

import lombok.RequiredArgsConstructor;
import me.whereareiam.strata.MigrationAction;
import me.whereareiam.strata.adapter.configura.ConfigContext;
import org.jetbrains.annotations.NotNull;

/**
 * Moves the recovery codes' settings out of the authenticator app's: every method offers the same recovery codes.
 */
@RequiredArgsConstructor
final class VerificationRecoveryCodesMigration implements MigrationAction<ConfigContext> {
	static final int VERSION = 3;
	static final String NAME = "verification-recovery-codes";

	private final @NotNull String settings;

	@Override
	public void apply(@NotNull ConfigContext files) {
		files.moveSection(settings, "/totp/recoveryCodes", settings, "/recoveryCodes");
	}
}
