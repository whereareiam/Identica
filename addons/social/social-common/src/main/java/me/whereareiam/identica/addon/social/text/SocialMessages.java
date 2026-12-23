package me.whereareiam.identica.addon.social.text;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The addon's texts in the game. The bot words its own.
 */
@Messages("social")
public interface SocialMessages {
	/**
	 * Linking an account.
	 */
	Link link();

	/**
	 * Confirming logins on the linked platform.
	 */
	Confirmation confirmation();

	/**
	 * The buttons below a question.
	 */
	Button button();

	/**
	 * Accounts their owner blocked.
	 */
	Block block();

	/**
	 * Choosing a new password with a code from the linked platform.
	 */
	Password password();

	/**
	 * The answers to the staff's commands.
	 */
	Staff staff();

	/**
	 * The addon could not do it, for a reason only the log tells.
	 */
	@Default("{@general.prefix}<white>That did not work. Try again in a moment.</white>")
	Message failed();

	/**
	 * Linking an account.
	 */
	interface Link {
		/**
		 * Choosing where to link the account.
		 */
		Platform platform();

		/**
		 * The code to enter on the platform.
		 */
		Code code();

		/**
		 * Whether the member who entered the code is the player.
		 */
		Question question();

		/**
		 * Removing the link.
		 */
		Removal removal();

		/**
		 * Why an account cannot be linked, or lacks a link.
		 */
		Refusal refusal();

		/**
		 * Choosing where to link the account.
		 */
		interface Platform {
			/**
			 * Several platforms are there to choose from. {@code options} has a line for each.
			 */
			@Default({
					" ",
					" <green><bold>Identica</bold></green>",
					"  <white>Where do you want to link this account?</white>",
					" ",
					"  <gray>Available platforms:</gray>",
					"{options}",
					" "
			})
			Message choose(Value options);

			/**
			 * One platform of the choice. A click on it chooses it.
			 */
			@Default("   <dark_gray>▪</dark_gray> <gray>[{platform}]</gray>")
			Message option(String platform);

			/**
			 * The network is connected to no platform, or none of several can be reached.
			 */
			@Default("{@general.prefix}<white>There is nowhere to link your account right now.</white>")
			Message nowhere();

			/**
			 * The bot cannot be reached, so a code would be of no use.
			 */
			@Default("{@general.prefix}<white>{platform} cannot be reached right now. Try again later.</white>")
			Message unreachable(String platform);
		}

		/**
		 * The code to enter on the platform.
		 */
		interface Code {
			/**
			 * The code to enter on the platform. {@code copy} is the button below, which copies the code.
			 */
			@Default({
					" ",
					" <green><bold>Identica</bold></green>",
					"  <white>Enter this code in {platform} within {minutes, plural, one {# minute} other {# minutes}}.</white>",
					"   <yellow>{code}</yellow>",
					" ",
					"  {copy}",
					" "
			})
			Message message(String platform, String code, int minutes, Value copy);

			/**
			 * The button that copies the code.
			 */
			@Default("<green>[COPY CODE]</green>")
			Message copy();

			/**
			 * Large in the middle of the screen while the code works.
			 */
			@Default("<yellow>{code}</yellow>")
			Message title(String code);

			/**
			 * Below the large code.
			 */
			@Default("<white>Enter this in {platform}</white>")
			Message subtitle(String platform);

			/**
			 * The code expired before anyone entered it, or nothing waits for an answer.
			 */
			@Default("{@general.prefix}<white>The code no longer works. Use <yellow>/link</yellow> for a new one.</white>")
			Message expired();
		}

		/**
		 * Whether the member who entered the code is the player.
		 */
		interface Question {
			/**
			 * Someone entered the code. {@code confirm} and {@code cancel} are the buttons below.
			 */
			@Default({
					" ",
					" <green><bold>Identica</bold></green>",
					"  <white>Link this account to {platform}?</white>",
					"   <aqua>@{name}</aqua>",
					" ",
					"  {confirm}  {cancel}",
					" "
			})
			Message message(String name, String platform, Value confirm, Value cancel);

			/**
			 * Large in the middle of the screen when someone entered the code.
			 */
			@Default("<white>Is this you?</white>")
			Message title();

			/**
			 * Below the large question.
			 */
			@Default("<aqua>@{name}</aqua>")
			Message subtitle(String name);

			/**
			 * The account is linked now.
			 */
			@Default("{@general.prefix}<white>Your account is linked to <aqua>@{name}</aqua> on {platform}.</white>")
			Message linked(String name, String platform);

			/**
			 * The player did not want to link the account.
			 */
			@Default("{@general.prefix}<white>Your account was not linked.</white>")
			Message cancelled();
		}

		/**
		 * Removing the link.
		 */
		interface Removal {
			/**
			 * The player wants to remove the link and has to say so again. {@code confirm} and {@code cancel} are the buttons
			 * above.
			 */
			@Default({
					" ",
					" <green><bold>Identica</bold></green>",
					"  <white>Remove the link to <aqua>@{name}</aqua> on {platform}?</white>",
					"  <white>You get no more messages about logins there.</white>",
					" ",
					"  {confirm}  {cancel}",
					" "
			})
			Message question(String name, String platform, Value confirm, Value cancel);

			/**
			 * The player confirmed, and their account needs a verification code for it. {@code command} is what a player
			 * types.
			 */
			@Default("{@general.prefix}<white>Confirm with <yellow>{command}</yellow> <gray>[Code]</gray> to remove the link.</white>")
			Message code(String command);

			/**
			 * The link is gone.
			 */
			@Default("{@general.prefix}<white>Your account is no longer linked.</white>")
			Message removed();

			/**
			 * The player did not want to remove the link.
			 */
			@Default("{@general.prefix}<white>Your account stays linked.</white>")
			Message kept();

			/**
			 * The player was not asked whether to remove the link, or too long ago.
			 */
			@Default("{@general.prefix}<white>Nothing to confirm. Use <yellow>{command}</yellow> first.</white>")
			Message nothing(String command);

			/**
			 * The link has to stay while logins are confirmed over it.
			 */
			@Default("{@general.prefix}<white>Turn off confirming logins in {platform} first.</white>")
			Message confirmationOn(String platform);
		}

		/**
		 * Why an account cannot be linked, or lacks a link.
		 */
		interface Refusal {
			/**
			 * The account has a link already.
			 */
			@Default("{@general.prefix}<white>Your account is linked to <aqua>@{name}</aqua> on {platform} already.</white>")
			Message already(String name, String platform);

			/**
			 * The member has as many accounts as the network allows.
			 */
			@Default("{@general.prefix}<white><aqua>@{name}</aqua> cannot be linked to another account.</white>")
			Message tooMany(String name);

			/**
			 * The account has no link.
			 */
			@Default("{@general.prefix}<white>Your account is not linked. Use <yellow>/link</yellow> first.</white>")
			Message missing();
		}
	}

	/**
	 * Confirming logins on the linked platform.
	 */
	interface Confirmation {
		/**
		 * A login that has to be confirmed.
		 */
		Login login();

		/**
		 * Turning the confirmation of logins on and off.
		 */
		Toggle toggle();

		/**
		 * A login that has to be confirmed.
		 */
		interface Login {
			/**
			 * The login waits for the member's answer. {@code command} is what a player types to use a recovery code.
			 */
			@Default({
					" ",
					" <green><bold>Identica</bold></green>",
					"  <white>No {platform}? Use <yellow>{command}</yellow> <gray>[Recovery code]</gray></white>",
					" "
			})
			Message message(String platform, String command);

			/**
			 * Large in the middle of the screen while the login waits.
			 */
			@Default("<white>Check {platform}</white>")
			Message title(String platform);

			/**
			 * Below it.
			 */
			@Default("<white>Confirm this login there</white>")
			Message subtitle();

			/**
			 * The screen of a player whose login the member refused: it was not them.
			 */
			@Default({
					"{@general.header}",
					"",
					"<white>This login was refused in {platform}.</white>",
					"",
					"{@general.footer}"
			})
			Message refused(String platform);

			/**
			 * The account's link is gone while its logins still have to be confirmed.
			 */
			@Default("{@general.prefix}<white>Your account is not linked. Use <yellow>{command}</yellow> <gray>[Recovery code]</gray></white>")
			Message unlinked(String command);

			/**
			 * The bot could not ask: it cannot be reached, or it cannot write to the member.
			 */
			@Default("{@general.prefix}<white>{platform} cannot be reached. Use <yellow>{command}</yellow> <gray>[Recovery code]</gray></white>")
			Message unreachable(String platform, String command);

			/**
			 * The member was asked too often in a short time.
			 */
			@Default("{@general.prefix}<white>Too many logins to confirm. Wait a few minutes, or use <yellow>{command}</yellow> <gray>[Recovery code]</gray></white>")
			Message tooMany(String command);
		}

		/**
		 * Turning the confirmation of logins on and off.
		 */
		interface Toggle {
			/**
			 * The member wants logins to be confirmed; the player has to agree in the game.
			 */
			@Default({
					" ",
					" <green><bold>Identica</bold></green>",
					"  <white>Confirm each login in {platform} from now on?</white>",
					" ",
					"  {confirm}  {cancel}",
					" "
			})
			Message enable(String platform, Value confirm, Value cancel);

			/**
			 * The member no longer wants logins to be confirmed; the player has to agree in the game.
			 */
			@Default({
					" ",
					" <green><bold>Identica</bold></green>",
					"  <white>Stop confirming logins in {platform}?</white>",
					" ",
					"  {confirm}  {cancel}",
					" "
			})
			Message disable(String platform, Value confirm, Value cancel);

			/**
			 * Logins are no longer confirmed on the platform.
			 */
			@Default("{@general.prefix}<white>Logins are no longer confirmed in {platform}.</white>")
			Message disabled(String platform);

			/**
			 * Nothing about confirming logins waits for the player's answer.
			 */
			@Default("{@general.prefix}<white>Nothing to confirm. Ask for it where your account is linked first.</white>")
			Message nothing();

			/**
			 * The player pressed the button that changes nothing.
			 */
			@Default("{@general.prefix}<white>Nothing was changed.</white>")
			Message unchanged();
		}
	}

	/**
	 * The buttons below a question.
	 */
	interface Button {
		/**
		 * Agrees to what is asked.
		 */
		@Default("{@general.button.confirm}")
		Message confirm();

		/**
		 * Leaves everything as it is.
		 */
		@Default("{@general.button.cancel}")
		Message cancel();
	}

	/**
	 * Accounts their owner blocked.
	 */
	interface Block {
		/**
		 * The screen of a player whose account is blocked.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>Your account is blocked.</white>",
				"<white>You blocked it in {platform}. Unblock it there to join again.</white>",
				"",
				"{@general.footer}"
		})
		Message screen(String platform);

		/**
		 * The screen of a player who was kicked from the platform.
		 */
		@Default({
				"{@general.header}",
				"",
				"<white>You were kicked from {platform}.</white>",
				"",
				"{@general.footer}"
		})
		Message kicked(String platform);
	}

	/**
	 * Choosing a new password with a code from the linked platform.
	 */
	interface Password {
		/**
		 * The password was replaced.
		 */
		@Default("{@general.prefix}<white>Your password was changed. Log in with the new one.</white>")
		Message changed();

		/**
		 * The code is wrong or expired.
		 */
		@Default("{@general.prefix}<white>This code does not work. Ask for a new one where you got it.</white>")
		Message invalidCode();

		/**
		 * Logins are confirmed on the platform, so the code from there alone is not enough. {@code command} is what a
		 * player types.
		 */
		@Default("{@general.prefix}<white>Add one of your recovery codes: <yellow>{command}</yellow> <gray>[Code] [New password] [Recovery code]</gray></white>")
		Message recoveryCodeRequired(String command);

		/**
		 * The recovery code is wrong or was used before.
		 */
		@Default("{@general.prefix}<white>This recovery code does not work.</white>")
		Message invalidRecoveryCode();

		/**
		 * Too many wrong codes.
		 */
		@Default("{@general.prefix}<white>Too many tries. Wait a few minutes.</white>")
		Message tooManyTries();
	}

	/**
	 * The answers to the staff's commands.
	 */
	interface Staff {
		/**
		 * The player's link is gone, and with it confirming logins and a block.
		 */
		@Default("{@general.prefix}<white>Removed the link of <green>{player}</green>.</white>")
		Message unlinked(String player);

		/**
		 * The player can log in again.
		 */
		@Default("{@general.prefix}<white>Unblocked <green>{player}</green>.</white>")
		Message unblocked(String player);

		/**
		 * The player has no link.
		 */
		@Default("{@general.prefix}<white><gray>{player}</gray> has no linked account.</white>")
		Message notLinked(String player);

		/**
		 * The player's account is not blocked.
		 */
		@Default("{@general.prefix}<white><gray>{player}</gray> is not blocked.</white>")
		Message notBlocked(String player);

		/**
		 * No account, or more than one, has the name.
		 */
		@Default("{@general.prefix}<white>No single account is called <gray>{player}</gray>. Use its id.</white>")
		Message unknown(String player);
	}
}
