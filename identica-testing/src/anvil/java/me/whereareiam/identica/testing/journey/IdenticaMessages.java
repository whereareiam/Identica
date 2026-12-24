package me.whereareiam.identica.testing.journey;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.Commandant;
import me.whereareiam.commandant.message.CommandantMessages;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.adapter.command.text.GeneratedCommandMessages;
import me.whereareiam.identica.addon.dialogs.text.GeneralDialogMessages;
import me.whereareiam.identica.addon.dialogs.text.GeneratedGeneralDialogMessages;
import me.whereareiam.identica.addon.social.text.GeneratedSocialMessages;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.example.provider.ExampleMessages;
import me.whereareiam.identica.example.provider.GeneratedExampleMessages;
import me.whereareiam.identica.feature.restriction.join.GeneratedJoinRestrictionMessages;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionMessages;
import me.whereareiam.identica.feature.sentinel.GeneratedSentinelMessages;
import me.whereareiam.identica.feature.sentinel.SentinelMessages;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.credential.GeneratedCredentialMessages;
import me.whereareiam.identica.provider.premium.GeneratedPremiumMessages;
import me.whereareiam.identica.provider.premium.PremiumMessages;
import me.whereareiam.identica.text.AccountMessages;
import me.whereareiam.identica.text.ConnectionMessages;
import me.whereareiam.identica.text.GeneratedAccountMessages;
import me.whereareiam.identica.text.GeneratedConnectionMessages;
import me.whereareiam.identica.text.GeneratedMigrationMessages;
import me.whereareiam.identica.text.GeneratedProviderChoiceMessages;
import me.whereareiam.identica.text.GeneratedScenarioMessages;
import me.whereareiam.identica.text.GeneratedSessionMessages;
import me.whereareiam.identica.text.GeneratedUsernameMessages;
import me.whereareiam.identica.text.MigrationMessages;
import me.whereareiam.identica.text.ProviderChoiceMessages;
import me.whereareiam.identica.text.ScenarioMessages;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.text.UsernameMessages;
import me.whereareiam.semantica.Value;

import java.util.Date;
import java.util.function.Supplier;

/**
 * The messages Identica sends, by the interfaces it sends them through. A journey expectation names a message as the
 * plugin does, so a renamed or removed message no longer compiles, and gives the values it knows, which the player
 * then has to read. A value it does not know is {@link #any(String) any} value.
 */
@RequiredArgsConstructor(access = AccessLevel.PACKAGE)
public final class IdenticaMessages {
	private final Supplier<String> player;

	/**
	 * Returns the username the proxy gives the player of this journey, for the messages that address the player.
	 */
	public String player() {
		return player.get();
	}

	/**
	 * Stands for a value the journey does not know, such as a secret. It matches any text, which
	 * {@link Journey#reads(String)} returns by its name. For a value that is a number, replace it in the message:
	 *
	 * <pre>{@code
	 * player.kickedWith(m -> m.sentinel().resumeSpam(0).with("seconds", m.any("seconds")));
	 * }</pre>
	 *
	 * @param name name to read the value by
	 */
	public String any(String name) {
		return MessageText.any(name);
	}

	/**
	 * Stands for a value the journey does not know that is more than a text, such as a list or a button.
	 *
	 * @param name name to read the value by
	 * @see #any(String)
	 */
	public Value anyValue(String name) {
		return Value.text(any(name));
	}

	/**
	 * Stands for a time the journey does not know. A line that shows it is not compared.
	 */
	public Date anyTime() {
		return ProxyTexts.ANY_TIME;
	}

	public ScenarioMessages scenarios() {
		return new GeneratedScenarioMessages();
	}

	public ConnectionMessages connection() {
		return new GeneratedConnectionMessages();
	}

	public SessionMessages sessions() {
		return new GeneratedSessionMessages();
	}

	public UsernameMessages username() {
		return new GeneratedUsernameMessages();
	}

	public AccountMessages accounts() {
		return new GeneratedAccountMessages();
	}

	public MigrationMessages migration() {
		return new GeneratedMigrationMessages();
	}

	public ProviderChoiceMessages providerChoice() {
		return new GeneratedProviderChoiceMessages();
	}

	/**
	 * Returns what Identica's own commands answer.
	 */
	public CommandMessages commands() {
		return new GeneratedCommandMessages();
	}

	/**
	 * Returns what every command shares: the help, its pages and the errors, such as a wrong syntax.
	 */
	public CommandantMessages commandant() {
		return Commandant.messages();
	}

	/**
	 * Returns the Credential provider's messages; the provider must be enabled in the network.
	 */
	public CredentialMessages credential() {
		return new GeneratedCredentialMessages();
	}

	/**
	 * Returns the Premium provider's messages; the provider must be enabled in the network.
	 */
	public PremiumMessages premium() {
		return new GeneratedPremiumMessages();
	}

	/**
	 * Returns the example provider's messages; the provider must be enabled in the network.
	 */
	public ExampleMessages example() {
		return new GeneratedExampleMessages();
	}

	public SentinelMessages sentinel() {
		return new GeneratedSentinelMessages();
	}

	/**
	 * Returns the verification feature's messages, which its {@code /2fa} commands answer with.
	 */
	public VerificationMessages verification() {
		return new GeneratedVerificationMessages();
	}

	public JoinRestrictionMessages joinRestriction() {
		return new GeneratedJoinRestrictionMessages();
	}

	/**
	 * Returns the words the dialogs addon's dialogs share; the network needs {@code Addon.DIALOGS}. What a dialog says
	 * itself, {@link Journey#seesDialog} expects by the dialog's name.
	 */
	public GeneralDialogMessages dialogs() {
		return new GeneratedGeneralDialogMessages();
	}

	/**
	 * Returns the social addon's messages; the network needs {@code Addon.SOCIAL}.
	 */
	public SocialMessages social() {
		return new GeneratedSocialMessages();
	}
}
