package me.whereareiam.identica.feature.verification.recovery;

import me.whereareiam.identica.feature.verification.config.defaults.VerificationDefaults;
import me.whereareiam.identica.feature.verification.database.VerificationPersistenceService;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Default Verification Recovery Codes")
class DefaultVerificationRecoveryCodesTest {
	private static final UUID ALICE = UUID.randomUUID();

	private final VerificationSettings settings = new VerificationDefaults().supply(new VerificationSettings());
	private final VerificationPersistenceService persistence = mock(VerificationPersistenceService.class);
	private final DefaultVerificationRecoveryCodes codes = new DefaultVerificationRecoveryCodes(() -> settings, persistence);

	@Test
	@DisplayName("Generates as many different codes as the settings ask for, and none when they are turned off")
	void followsTheSettings() {
		settings.getRecoveryCodes().setAmount(4);
		List<String> generated = codes.generate();
		assertEquals(4, new HashSet<>(generated).size());

		settings.getRecoveryCodes().setEnabled(false);
		assertTrue(codes.generate().isEmpty());
	}

	@Test
	@DisplayName("Redeems a code by its hash, for the method it belongs to")
	void redeemsByHash() {
		when(persistence.markRecoveryCodeUsed(eq(ALICE), eq("example"), eq(RecoveryCodeGenerator.hash("abcd-efgh")), anyLong())).thenReturn(true);

		assertTrue(codes.redeem(ALICE, "example", "abcd-efgh"));
		assertFalse(codes.redeem(ALICE, "totp", "abcd-efgh"));
	}
}
