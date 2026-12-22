package me.whereareiam.identica.feature.verification.config.migration;

import me.whereareiam.identica.common.config.testing.DataDirectory;

import me.whereareiam.configura.type.Format;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Verification Recovery Codes Migration")
class VerificationRecoveryCodesMigrationTest {
	@TempDir
	Path dataPath;

	@Test
	@DisplayName("Moves the recovery codes' settings out of the authenticator app's and keeps the rest")
	void movesTheRecoveryCodes() {
		DataDirectory directory = new DataDirectory(dataPath, Format.YAML);
		directory.write("features/verification/settings", "totp:\n  digits: 8\n  recoveryCodes:\n    amount: 4\n");

		directory.migrate(new VerificationRecoveryCodesMigration("features/verification/settings.yml"));

		assertEquals("totp:\n  digits: 8\nrecoveryCodes:\n  amount: 4\n", directory.files().get("features/verification/settings.yml"));
	}
}
