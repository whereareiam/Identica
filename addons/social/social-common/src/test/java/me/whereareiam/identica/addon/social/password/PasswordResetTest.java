package me.whereareiam.identica.addon.social.password;

import me.whereareiam.identica.adapter.database.testing.schema.TestDatabase;
import me.whereareiam.identica.addon.social.config.SocialSettings;
import me.whereareiam.identica.addon.social.config.defaults.SocialSettingsDefaults;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.database.PasswordResetEntity;
import me.whereareiam.identica.addon.social.database.SocialDatabase;
import me.whereareiam.identica.addon.social.text.CommandButtons;
import me.whereareiam.identica.addon.social.text.GeneratedSocialMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationState;
import me.whereareiam.identica.attempt.Attempts;
import me.whereareiam.identica.common.attempt.testing.AttemptMemory;
import me.whereareiam.identica.common.attempt.DefaultAttempts;
import me.whereareiam.identica.feature.verification.VerificationRecoveryCodes;
import me.whereareiam.identica.identity.account.AccountPasswords;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.identity.PasswordResetResult;
import me.whereareiam.semantica.Message;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Choosing a new password with a code from the linked platform")
@Tag("database")
class PasswordResetTest {
	private static final String DATABASES = "me.whereareiam.identica.adapter.database.testing.schema.TestDatabases#all";

	private final AtomicLong now = new AtomicLong(1_000_000_000L);
	private final AccountPasswords passwords = mock(AccountPasswords.class);
	private final ConfirmationState confirmation = mock(ConfirmationState.class);
	private final VerificationRecoveryCodes recoveryCodes = mock(VerificationRecoveryCodes.class);
	private final CommandButtons commands = mock(CommandButtons.class);
	private final SocialMessages messages = new GeneratedSocialMessages();
	private final SocialSettings.PasswordReset settings = new SocialSettingsDefaults().supply(new SocialSettings()).getPasswordReset();
	private final Identity player = mock(Identity.class);

	private PasswordCodes codes;
	private PasswordReset reset;
	private UUID account;

	@DisplayName("Works once, for the account it was asked for, until it expires")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void worksOnce(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			UUID other = social.account();
			String code = issue().getCode();

			assertSame(messages.password().invalidCode(), reset(other, code, null));
			assertSame(messages.password().changed(), reset(account, code, null));
			assertSame(messages.password().invalidCode(), reset(account, code, null));

			String late = issue().getCode();
			now.addAndGet(settings.lifetime().toMillis());
			assertSame(messages.password().invalidCode(), reset(account, late, null));
			verify(passwords, times(1)).reset(any(), any());
		}
	}

	@DisplayName("A newer code makes the earlier one worthless")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void replacesTheEarlierCode(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			String first = issue().getCode();
			String second = issue().getCode();

			assertNotEquals(first, second);
			assertSame(messages.password().invalidCode(), reset(account, first, null));
			assertSame(messages.password().changed(), reset(account, second, null));
		}
	}

	@DisplayName("Needs a recovery code while logins are confirmed")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void needsARecoveryCode(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			when(confirmation.isOn(account)).thenReturn(true);
			when(recoveryCodes.redeem(account, "social", "right")).thenReturn(true);
			NetworkMessage issued = issue();

			assertEquals(true, issued.getNeedsRecoveryCode());
			assertSame(messages.password().recoveryCodeRequired("/resetpassword"), reset(account, issued.getCode(), null));
			assertSame(messages.password().invalidRecoveryCode(), reset(account, issued.getCode(), "wrong"));
			verify(passwords, never()).reset(any(), any());

			assertSame(messages.password().changed(), reset(account, issued.getCode(), "right"));
		}
	}

	@DisplayName("Does not use up a second recovery code when the password is refused")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void keepsTheRecoveryCode(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			Message tooShort = messages.failed();
			when(confirmation.isOn(account)).thenReturn(true);
			when(recoveryCodes.redeem(account, "social", "right")).thenReturn(true, false);
			when(passwords.reset(any(), any())).thenReturn(PasswordResetResult.refused(tooShort), PasswordResetResult.changed());
			String code = issue().getCode();

			assertSame(tooShort, reset(account, code, "right"));
			assertSame(messages.password().changed(), reset(account, code, null));
		}
	}

	@DisplayName("Cannot be guessed: a few wrong codes and nothing is looked at for a while")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void cannotBeGuessed(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			String code = issue().getCode();
			for (int i = 0; i < 5; i++) assertSame(messages.password().invalidCode(), reset(account, "AAAA-AAA" + (i + 2), null));

			assertSame(messages.password().tooManyTries(), reset(account, code, null));
		}
	}

	@DisplayName("Is given out only a few times an hour, and only for accounts with a password")
	@ParameterizedTest(name = "{0}")
	@MethodSource(DATABASES)
	void isLimited(TestDatabase database) {
		try (SocialDatabase social = open(database)) {
			for (int i = 0; i < 3; i++) assertEquals("OK", issue().getStatus());
			assertEquals("TOO_MANY_TRIES", issue().getStatus());

			when(passwords.exists(account)).thenReturn(false);
			assertEquals("NOT_AVAILABLE", issue().getStatus());
		}
	}

	private SocialDatabase open(TestDatabase database) {
		SocialDatabase social = SocialDatabase.open(database);
		account = social.account();
		Attempts attempts = new DefaultAttempts(new AttemptMemory(), now::get);
		codes = new PasswordCodes(social.access(PasswordResetEntity.class), passwords, confirmation, attempts, () -> settings,
				() -> Instant.ofEpochMilli(now.get()));
		reset = new PasswordReset(codes, passwords, confirmation, recoveryCodes, attempts, messages, commands);
		when(commands.line(any())).thenReturn("/resetpassword");
		when(player.getIp()).thenReturn("203.0.113.7");
		when(passwords.exists(account)).thenReturn(true);
		when(passwords.reset(any(), any())).thenReturn(PasswordResetResult.changed());

		return social;
	}

	private NetworkMessage issue() {
		return codes.issue(LinkEntity.builder().uniqueId(account).platform("discord").userId("1").userName("mossfern").build()).build();
	}

	private Message reset(UUID target, String code, String recoveryCode) {
		return reset.reset(player, target, code, "new password", recoveryCode);
	}

	private static void assertSame(Message expected, Message actual) {
		assertEquals(expected.toString(), actual.toString());
	}
}
