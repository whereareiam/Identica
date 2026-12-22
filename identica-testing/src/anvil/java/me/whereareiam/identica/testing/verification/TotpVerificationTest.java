package me.whereareiam.identica.testing.verification;

import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.environment.Provider;
import me.whereareiam.identica.testing.environment.ProxyConfiguration;
import me.whereareiam.identica.testing.fixture.Accounts;
import me.whereareiam.identica.testing.fixture.Authenticator;
import me.whereareiam.identica.testing.journey.Administrator;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.PROXY;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A player with a Credential account protects it with the built-in authenticator-app (TOTP) verification on a
 * network whose only provider is Credential. Verification is enabled and optional, as Identica generates it: a
 * player who enrolled a method is asked for its code after the password, everyone else only types the password.
 * Each authenticator code is accepted once, so a journey that types a second code takes the app's next one.
 */
@Tag("account")
class TotpVerificationTest {
	private static final String PASSWORD = "Secret-123";
	/** Recovery codes Identica generates by default. */
	private static final int RECOVERY_CODES = 8;
	/** A validity window short enough for a journey to let it pass. */
	private static final Duration SHORT_TTL = Duration.ofSeconds(6);

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void asksForTheAuthenticatorCodeAfterThePasswordOnceEnrolled(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		alice.journey().leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code())
				.remainsOn(AUTH)
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void refusesAWrongAuthenticatorCodeAndAcceptsTheRightOne(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		alice.journey().leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code())
				.command("2fa confirm " + alice.app().wrongCode())
				.sees(m -> m.verification().invalidCode())
				.doesNotSee(m -> m.credential().verification().code())
				.remainsOn(AUTH)
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	/**
	 * A code typed while Alice is still asked for her password has nothing to confirm; her password prompt is not
	 * shown again, and the login goes on as usual.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void answersACodeTypedAtThePasswordPromptWithNothingPending(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		alice.journey().leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.command("2fa confirm " + alice.app().wrongCode())
				.sees(m -> m.verification().noPending())
				.doesNotSee(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code())
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void acceptsARecoveryCodeInsteadOfTheAuthenticatorCodeOnlyOnce(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);
		String recoveryCode = alice.recoveryCodes().getFirst();

		alice.journey().leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code())
				.command("2fa confirm " + recoveryCode)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()))
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code())
				.command("2fa confirm " + recoveryCode)
				.sees(m -> m.verification().invalidCode())
				.remainsOn(AUTH);
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void logsInWithThePasswordAloneOnceTheAuthenticatorIsDisabled(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		alice.journey().command("2fa disable totp")
				.sees(m -> m.verification().method().confirmDisable(Authenticator.NAME))
				.command("2fa confirm " + alice.app().nextCode())
				.sees(m -> m.verification().method().disabled(Authenticator.NAME))
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void keepsTheAuthenticatorWhenTheCodeConfirmingItsDisablingIsWrong(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		alice.journey().command("2fa disable totp")
				.sees(m -> m.verification().method().confirmDisable(Authenticator.NAME))
				.command("2fa confirm " + alice.app().wrongCode())
				.sees(m -> m.verification().invalidCode())
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code())
				.remainsOn(AUTH);
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void doesNotEnrollTheAuthenticatorWhenTheConfirmingCodeIsWrong(ScenarioContext anvil) {
		Journey alice = Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY);
		Authenticator app = Authenticator.of(alice.command("2fa enroll totp")
				.sees(m -> m.verification().totp().setup(m.any("secret"), Value.nested(m.verification().totp().openQrCode())))
				.reads("secret"));

		alice.command("2fa enroll confirm " + app.wrongCode())
				.sees(m -> m.verification().invalidCode())
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void refusesAnAuthenticatorCodeUsedAtAnEarlierLoginAndAcceptsTheNextOne(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		verificationPrompt(alice.journey().leave())
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
		verificationPrompt(alice.journey().leave())
				.command("2fa confirm " + alice.app().usedCode())
				.sees(m -> m.verification().invalidCode())
				.remainsOn(AUTH)
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void refusesTheCodeThatConfirmedTheEnrollmentAtTheFirstLogin(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		verificationPrompt(alice.journey().leave())
				.command("2fa confirm " + alice.app().usedCode())
				.sees(m -> m.verification().invalidCode())
				.remainsOn(AUTH)
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	/**
	 * Alice's phone runs a period ahead, so she types the code of the next period. Identica accepts it as clock
	 * drift, and from then on only codes after it.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void acceptsTheCodeOfAnAppWhoseClockRunsAheadOnce(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		verificationPrompt(alice.journey().leave())
				.command("2fa confirm " + alice.app().codeAhead())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
		verificationPrompt(alice.journey().leave())
				.command("2fa confirm " + alice.app().usedCode())
				.sees(m -> m.verification().invalidCode())
				.remainsOn(AUTH)
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void keepsTheAuthenticatorWhenAUsedCodeConfirmsItsDisabling(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		verificationPrompt(alice.journey().command("2fa disable totp")
				.sees(m -> m.verification().method().confirmDisable(Authenticator.NAME))
				.command("2fa confirm " + alice.app().usedCode())
				.sees(m -> m.verification().invalidCode())
				.leave())
				.remainsOn(AUTH);
	}

	/**
	 * A new authenticator starts from the code that confirmed it, as the first one did.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void refusesTheCodeThatConfirmedAReEnrolledAuthenticator(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);
		Journey journey = alice.journey().command("2fa disable totp")
				.sees(m -> m.verification().method().confirmDisable(Authenticator.NAME))
				.command("2fa confirm " + alice.app().nextCode())
				.sees(m -> m.verification().method().disabled(Authenticator.NAME));

		Authenticator phone = Authenticator.of(journey.command("2fa enroll totp")
				.sees(m -> m.verification().totp().setup(m.any("secret"), Value.nested(m.verification().totp().openQrCode())))
				.reads("secret"));
		journey.command("2fa enroll confirm " + phone.code())
				.sees(m -> m.verification().recoveryCodes().body(m.anyValue("codes"), Value.nested(m.verification().recoveryCodes().confirm()), Value.nested(m.verification().recoveryCodes().cancel())))
				.command("2fa enroll confirm saved")
				.sees(m -> m.verification().enrollment().enabled(Authenticator.NAME));

		verificationPrompt(journey.leave())
				.command("2fa confirm " + phone.usedCode())
				.sees(m -> m.verification().invalidCode())
				.remainsOn(AUTH)
				.command("2fa confirm " + phone.nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = RequiredVerification.class)
	void refusesALoginWithoutAMethodWhileVerificationIsRequired(ScenarioContext anvil) {
		Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.kickedWith(m -> m.credential().verification().required());
	}

	/**
	 * Registers Alice, logs her in and enrolls an authenticator app: she reads the secret, confirms it with the
	 * app's code, keeps the recovery codes and confirms she saved them. Alice ends on the lobby, logged in.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void anAdministratorResetLetsThePlayerInWithThePasswordAlone(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);
		alice.journey().leave();

		Administrator.at(anvil, PROXY).resetsVerificationOf("Alice");

		alice.journey().rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void anAdministratorResetOfAnOnlinePlayerLetsThemInWithThePasswordAlone(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		Administrator.at(anvil, PROXY).resetsVerificationOf("Alice");

		alice.journey().leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void anAdministratorResetByUniqueIdLetsThePlayerInWithThePasswordAlone(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);
		String uniqueId = alice.journey().profile().uniqueId().toString();
		alice.journey().leave();

		Administrator.at(anvil, PROXY).resetsVerificationOf(uniqueId);

		alice.journey().rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void statusShowsAMethodOnlyOnceEnrolled(ScenarioContext anvil) {
		Journey alice = Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY)
				.command("2fa status")
				.sees(m -> m.verification().status().body(m.anyValue("enrollments"), m.anyValue("selections")))
				.with(m -> m.verification().status().noEnrollments());

		Authenticator app = Authenticator.of(alice.command("2fa enroll totp")
				.sees(m -> m.verification().totp().setup(m.any("secret"), Value.nested(m.verification().totp().openQrCode())))
				.reads("secret"));
		alice.command("2fa enroll confirm " + app.code())
				.sees(m -> m.verification().recoveryCodes().body(m.anyValue("codes"), Value.nested(m.verification().recoveryCodes().confirm()), Value.nested(m.verification().recoveryCodes().cancel())))
				.command("2fa enroll confirm saved")
				.sees(m -> m.verification().enrollment().enabled(Authenticator.NAME))
				.command("2fa status")
				.sees(m -> m.verification().status().body(m.anyValue("enrollments"), m.anyValue("selections")))
				.without(m -> m.verification().status().noEnrollments());
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = Authenticator.ShortPeriod.class)
	void cancellingAnEnrollmentLeavesTheAccountWithoutVerification(ScenarioContext anvil) {
		Journey alice = Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY);
		Authenticator app = Authenticator.of(alice.command("2fa enroll totp")
				.sees(m -> m.verification().totp().setup(m.any("secret"), Value.nested(m.verification().totp().openQrCode())))
				.reads("secret"));

		alice.command("2fa enroll cancel")
				.sees(m -> m.verification().enrollment().cancelled())
				.command("2fa enroll confirm " + app.code())
				.sees(m -> m.verification().noPending())
				.command("2fa enroll cancel")
				.sees(m -> m.verification().noPending())
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY);
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = ShortEnrollment.class)
	void anEnrollmentConfirmedTooLateLeavesTheAccountWithoutVerification(ScenarioContext anvil) {
		Journey alice = Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY);
		Authenticator app = Authenticator.of(alice.command("2fa enroll totp")
				.sees(m -> m.verification().totp().setup(m.any("secret"), Value.nested(m.verification().totp().openQrCode())))
				.reads("secret"));

		alice.waits(SHORT_TTL)
				.command("2fa enroll confirm " + app.code())
				.sees(m -> m.verification().noPending())
				.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY);
	}

	/**
	 * A code typed after {@code challengeTtl} answers no challenge and does not log Alice in. Her password asks for a
	 * new code, which does.
	 */
	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = ShortChallenge.class)
	void aCodeTypedAfterTheChallengeExpiredDoesNotLogIn(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil);

		alice.journey().leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code())
				.waits(SHORT_TTL)
				.command("2fa confirm " + alice.app().nextCode())
				.sees(m -> m.verification().noPending())
				.remainsOn(AUTH)
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code())
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY)
				.sees(m -> m.credential().completion().authentication(m.player()));
	}

	@Test
	@Identica(providers = Provider.CREDENTIAL, configure = TwoRecoveryCodes.class)
	void usingUpEveryRecoveryCodeStillLeavesTheAuthenticator(ScenarioContext anvil) {
		Enrolled alice = enrolled(anvil, 2);
		Journey journey = alice.journey();

		for (String recoveryCode : alice.recoveryCodes())
			journey.leave()
					.rejoin()
					.on(AUTH)
					.sees(m -> m.credential().login().prompt())
					.login(PASSWORD)
					.sees(m -> m.credential().verification().code())
					.command("2fa confirm " + recoveryCode)
					.on(LOBBY);

		journey.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code())
				.command("2fa confirm " + alice.recoveryCodes().getFirst())
				.sees(m -> m.verification().invalidCode())
				.command("2fa confirm " + alice.app().nextCode())
				.on(LOBBY);
	}

	private static Enrolled enrolled(ScenarioContext anvil) {
		return enrolled(anvil, RECOVERY_CODES);
	}

	private static Enrolled enrolled(ScenarioContext anvil, int recoveryCodeCount) {
		Journey alice = Accounts.credential(anvil, "Alice", PASSWORD).rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.on(LOBBY);

		Authenticator app = Authenticator.of(alice.command("2fa enroll totp")
				.sees(m -> m.verification().totp().setup(m.any("secret"), Value.nested(m.verification().totp().openQrCode())))
				.reads("secret"));
		List<String> recoveryCodes = Arrays.asList(alice.command("2fa enroll confirm " + app.code())
				.sees(m -> m.verification().recoveryCodes().body(m.anyValue("codes"), Value.nested(m.verification().recoveryCodes().confirm()), Value.nested(m.verification().recoveryCodes().cancel())))
				.reads("codes")
				.split("\\s+"));
		assertEquals(recoveryCodeCount, recoveryCodes.size(), "Alice must be shown every recovery code: " + recoveryCodes);

		alice.command("2fa enroll confirm saved")
				.sees(m -> m.verification().enrollment().enabled(Authenticator.NAME))
				.sees(m -> m.verification().selection().automatic(Authenticator.NAME, Provider.CREDENTIAL.getId()));
		return new Enrolled(alice, app, recoveryCodes);
	}

	/**
	 * Rejoins after leaving and types the password, which brings Alice to the authenticator prompt.
	 */
	private static Journey verificationPrompt(Journey left) {
		return left.rejoin()
				.on(AUTH)
				.sees(m -> m.credential().login().prompt())
				.login(PASSWORD)
				.sees(m -> m.credential().verification().code());
	}

	private record Enrolled(Journey journey, Authenticator app, List<String> recoveryCodes) {
	}

	private static final class RequiredVerification implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			proxy.verification().getDefaults().setRequired(true);
		}
	}

	static final class ShortEnrollment implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			new Authenticator.ShortPeriod().accept(proxy);
			proxy.verification().setEnrollmentTtl(SHORT_TTL);
		}
	}

	static final class ShortChallenge implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			new Authenticator.ShortPeriod().accept(proxy);
			proxy.verification().setChallengeTtl(SHORT_TTL);
		}
	}

	static final class TwoRecoveryCodes implements Consumer<ProxyConfiguration> {
		@Override
		public void accept(ProxyConfiguration proxy) {
			new Authenticator.ShortPeriod().accept(proxy);
			proxy.verification().getTotp().getRecoveryCodes().setAmount(2);
		}
	}
}
