package me.whereareiam.identica.testing.verification;

import me.whereareiam.anvil.api.player.model.SessionIdentity;
import me.whereareiam.anvil.api.scenario.ScenarioContext;
import me.whereareiam.anvil.environment.yggdrasil.YggdrasilMock;
import me.whereareiam.identica.testing.environment.Identica;
import me.whereareiam.identica.testing.fixture.Authenticator;
import me.whereareiam.identica.testing.journey.Journey;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static me.whereareiam.identica.testing.environment.IdenticaNetwork.AUTH;
import static me.whereareiam.identica.testing.environment.IdenticaNetwork.LOBBY;

/**
 * A player with a premium account protects it with the built-in authenticator-app (TOTP) verification. Verification
 * is enabled and optional, as Identica generates it: a returning premium player without a method goes straight to the
 * lobby, one who enrolled a method types its code on the step server first.
 */
@Tag("account")
class PremiumVerificationTest {
	@Test
	@Identica(configure = Authenticator.ShortPeriod.class)
	void asksAReturningPremiumPlayerForTheAuthenticatorCodeOnTheStepServer(ScenarioContext anvil, YggdrasilMock yggdrasil) {
		SessionIdentity account = yggdrasil.register("Steve");
		Journey steve = Journey.premium(anvil, account).join()
				.on(LOBBY)
				.sees(m -> m.premium().completion().registration().message(m.player()));

		Authenticator app = Authenticator.of(steve.command("2fa enroll totp")
				.sees(m -> m.verification().totp().setup(m.any("secret"), Value.nested(m.verification().totp().openQrCode())))
				.reads("secret"));
		steve.command("2fa enroll confirm " + app.code())
				.sees(m -> m.verification().recoveryCodes().body(m.anyValue("codes"), Value.nested(m.verification().recoveryCodes().confirm()), Value.nested(m.verification().recoveryCodes().cancel())))
				.command("2fa enroll confirm saved")
				.sees(m -> m.verification().enrollment().enabled(Authenticator.NAME));

		steve.leave()
				.rejoin()
				.on(AUTH)
				.sees(m -> m.premium().verification().code())
				.remainsOn(AUTH)
				.command("2fa confirm " + app.nextCode())
				.on(LOBBY)
				.sees(m -> m.premium().completion().authentication().message(m.player()));
	}
}
