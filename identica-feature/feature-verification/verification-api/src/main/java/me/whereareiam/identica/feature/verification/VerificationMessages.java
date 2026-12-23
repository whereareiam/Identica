package me.whereareiam.identica.feature.verification;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

import java.time.Instant;

/**
 * Verification's texts. A provider that asks for a code words the question itself and asks with
 * {@link VerificationPrompts#CODE}.
 */
@Messages("feature.verification")
public interface VerificationMessages {
	/**
	 * The action is not allowed.
	 */
	@Default("{@general.prefix}<white>This verification action is not allowed.</white>")
	Message notAllowed();

	/**
	 * Nothing waits for a code or a cancellation.
	 */
	@Default("{@general.prefix}<white>No pending verification action.</white>")
	Message noPending();

	/**
	 * The code is wrong.
	 */
	@Default("{@general.prefix}<white>Invalid verification code.</white>")
	Message invalidCode();

	/**
	 * Too many codes for protected actions were wrong.
	 */
	@Default("{@general.prefix}<white>Too many wrong codes. Try again in <red>{seconds}s</red>.</white>")
	Message tooManyWrongCodes(long seconds);

	/**
	 * A protected action needs a session.
	 */
	@Default("{@general.prefix}<white>You must have an <red>active session</red> to confirm this protected action.</white>")
	Message sessionRequired();

	/**
	 * The answers to choosing a method for a provider.
	 */
	Selection selection();

	/**
	 * What {@code /2fa status} shows.
	 */
	Status status();

	/**
	 * The recovery codes of a new method.
	 */
	RecoveryCodes recoveryCodes();

	/**
	 * The texts of the authenticator app method.
	 */
	Totp totp();

	/**
	 * The answers to {@code /identica admin 2fa reset}.
	 */
	Reset reset();

	/**
	 * Returns the texts about enrolling a method.
	 */
	Enrollment enrollment();

	/**
	 * Returns the texts about the methods a player names.
	 */
	Method method();

	/**
	 * Returns the texts of a login that has to verify.
	 */
	Login login();

	/**
	 * The answers to choosing a method for a provider.
	 */
	interface Selection {
		/**
		 * The method that was set up is now used for the provider as well.
		 */
		@Default("{@general.prefix}<white>Verification method <green>{method}</green> was automatically selected for <gray>{provider}</gray>.</white>")
		Message automatic(String method, String provider);

		/**
		 * A protected action needs a method selected for the provider the player logged in with.
		 */
		@Default("{@general.prefix}<white>Select a verification method for your current provider before continuing.</white>")
		Message required();

		/**
		 * No provider has the given ID.
		 */
		@Default("{@general.prefix}<white>Unknown provider <gray>{provider}</gray>.</white>")
		Message providerNotFound(String provider);

		/**
		 * The provider cannot verify.
		 */
		@Default("{@general.prefix}<white>Provider <gray>{provider}</gray> does not support verification.</white>")
		Message providerUnsupported(String provider);

		/**
		 * Verification is turned off for the provider.
		 */
		@Default("{@general.prefix}<white>Verification is disabled for <gray>{provider}</gray>.</white>")
		Message providerDisabled(String provider);

		/**
		 * The provider does not take the method.
		 */
		@Default("{@general.prefix}<white>Method <gray>{method}</gray> is not enabled for <gray>{provider}</gray>.</white>")
		Message methodDisabled(String method, String provider);

		/**
		 * The provider already uses the method.
		 */
		@Default("{@general.prefix}<white><green>{method}</green> is already selected for <gray>{provider}</gray>.</white>")
		Message alreadySelected(String method, String provider);

		/**
		 * The provider uses the method from now on.
		 */
		@Default("{@general.prefix}<white><green>{method}</green> selected for <gray>{provider}</gray>.</white>")
		Message updated(String method, String provider);
	}

	/**
	 * What {@code /2fa status} shows.
	 */
	interface Status {
		/**
		 * What the player set up. {@code enrollments} and {@code selections} are the entries below.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				"  <white>Here you can see all enrolled 2FA methods</white>",
				"  <white>and to which providers they are assigned.</white>",
				" ",
				"  <white>Enrolled methods:</white>",
				"{enrollments}",
				" ",
				"  <white>Provider selections:</white>",
				"{selections}",
				" "
		})
		Message body(Value enrollments, Value selections);

		/**
		 * A method the player set up.
		 */
		@Default("  <dark_gray>▪</dark_gray> <aqua>{method}</aqua> <gray>[{enabledAt, date, dd.MM.yyyy HH:mm:ss}]</gray>")
		Message enrollment(String method, Instant enabledAt);

		/**
		 * A method the player set up at an unknown time.
		 */
		@Default("  <dark_gray>▪</dark_gray> <aqua>{method}</aqua>")
		Message undatedEnrollment(String method);

		/**
		 * The player set no method up.
		 */
		@Default("  <dark_gray>▪</dark_gray> <gray>No enrolled methods</gray>")
		Message noEnrollments();

		/**
		 * The method a provider uses.
		 */
		@Default("  <dark_gray>▪</dark_gray> <white>{provider}</white>: <green>{method}</green>")
		Message selection(String provider, String method);

		/**
		 * No provider uses a method.
		 */
		@Default("  <dark_gray>▪</dark_gray> <gray>No provider selections</gray>")
		Message noSelections();
	}

	/**
	 * The recovery codes of a new method.
	 */
	interface RecoveryCodes {
		/**
		 * The codes that replace a lost authenticator app, shown this once.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				"  <white>Use these recovery codes if you cannot use</white>",
				"  <white>this verification method.</white>",
				" ",
				"  <white>Store them in a safe place before continuing:</white>",
				"{codes}",
				" ",
				"  {confirm}  {cancel}",
				" "
		})
		Message body(Value codes, Value confirm, Value cancel);

		/**
		 * A line with one code.
		 */
		@Default("   <gray>{code}</gray>")
		Message code(String code);

		/**
		 * A line with two codes.
		 */
		@Default("   <gray>{left}</gray>  <gray>{right}</gray>")
		Message pair(String left, String right);

		/**
		 * Confirms that the codes are stored, when clicked.
		 */
		@Default("{@general.button.confirm}")
		Message confirm();

		/**
		 * Cancels the enrollment, when clicked.
		 */
		@Default("{@general.button.cancel}")
		Message cancel();
	}

	/**
	 * The texts of the authenticator app method.
	 */
	interface Totp {
		/**
		 * Asks to add the secret to an authenticator app and to type its code. {@code qrCode} is {@link #openQrCode}.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Scan or enter this TOTP secret:</white>",
				"   <gray>{secret}</gray>",
				" ",
				"  {qrCode}",
				" ",
				"  <white>Use <yellow>/2fa enroll confirm</yellow> <gray>[Code]</gray> to continue.</white>",
				" "
		})
		Message setup(String secret, Value qrCode);

		/**
		 * Opens the secret as a QR code, when clicked.
		 */
		@Default("<green>[OPEN QR CODE]</green>")
		Message openQrCode();
	}

	/**
	 * The answers to {@code /identica admin 2fa reset}.
	 */
	interface Reset {
		/**
		 * Neither a player nor an account has the given name or ID.
		 */
		@Default("{@general.account-not-found}")
		Message targetNotFound(String target);

		/**
		 * The account has no method set up any more.
		 */
		@Default("{@general.prefix}<white>Verification state reset for <gray>{target}</gray>.</white>")
		Message completed(String target);
	}

	/**
	 * Enrolling a method.
	 */
	interface Enrollment {
		/**
		 * The player already set the method up.
		 */
		@Default("{@general.prefix}<white>Method <gray>{method}</gray> is already enrolled.</white>")
		Message alreadyEnrolled(String method);

		/**
		 * The method was set up.
		 */
		@Default("{@general.prefix}<white>Verification method <green>{method}</green> enabled.</white>")
		Message enabled(String method);

		/**
		 * Setting a method up was cancelled.
		 */
		@Default("{@general.prefix}<white>Pending verification enrollment cancelled.</white>")
		Message cancelled();
	}

	/**
	 * A method a player names or turns off.
	 */
	interface Method {
		/**
		 * No method has the given name.
		 */
		@Default("{@general.prefix}<white>Unknown verification method <gray>{method}</gray>.</white>")
		Message unknown(String method);

		/**
		 * The provider does not take the method.
		 */
		@Default("{@general.prefix}<white>Method <gray>{method}</gray> is not available for <gray>{provider}</gray>.</white>")
		Message unavailable(String method, String provider);

		/**
		 * The player has not set the method up.
		 */
		@Default("{@general.prefix}<white>Method <gray>{method}</gray> is not enrolled.</white>")
		Message notEnrolled(String method);

		/**
		 * Asks for a code before a method is turned off.
		 */
		@Default("{@general.prefix}<white>Confirm with <yellow>/2fa confirm</yellow> <gray>[Code]</gray> to disable <gray>{method}</gray>.</white>")
		Message confirmDisable(String method);

		/**
		 * The method was turned off.
		 */
		@Default("{@general.prefix}<white>Verification method <red>{method}</red> disabled.</white>")
		Message disabled(String method);
	}

	/**
	 * What a player who logs in is told about their verification. The providers' own texts refer to these.
	 */
	interface Login {
		/**
		 * The login waits for a code.
		 */
		@Default({
				" ",
				" <green><bold>Identica</bold></green>",
				" ",
				"  <white>Verification required for your account.</white>",
				"  <white>Use <yellow>/2fa confirm</yellow> <gray>[Code]</gray> to continue.</white>",
				" "
		})
		Message code();

		/**
		 * The login is refused, because the account has to verify and has no method.
		 */
		@Default("{@general.prefix}<white>A verification method is <red>required</red> before login.</white>")
		Message required();

		/**
		 * The login is refused, because the method the player selected cannot be used.
		 */
		@Default("{@general.prefix}<white>Your selected verification method is <red>unavailable</red>.</white>")
		Message unavailable();

		/**
		 * The login is refused, because too many codes entered from the player's address were wrong.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Too many wrong codes.</white>",
				"<white>Try again in <red>{seconds}s</red>.</white>",
				"",
				"{@general.footer}"
		})
		Message tooManyWrongCodes(long seconds);
	}
}
