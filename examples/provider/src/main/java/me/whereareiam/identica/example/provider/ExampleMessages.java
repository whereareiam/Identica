package me.whereareiam.identica.example.provider;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * The provider's texts. The defaults are English; an administrator changes or translates them in
 * {@code providers/Example/languages/<language>/}. {@code {@messages.prefix}} is Identica's own prefix.
 */
@Messages("example")
public interface ExampleMessages {
	/**
	 * Asks for the passphrase.
	 */
	@Default("{@messages.prefix}<white>Type <yellow>/passphrase</yellow> <gray>[Passphrase]</gray> to continue.</white>")
	Message prompt();

	/**
	 * The typed passphrase is wrong; Identica keeps waiting.
	 */
	@Default("{@messages.prefix}<white>That passphrase is <red>wrong</red>.</white>")
	Message invalid();

	/**
	 * Answer to {@code /passphrase} when nothing waits for one.
	 */
	@Default("{@messages.prefix}<white>Nothing is waiting for a passphrase.</white>")
	Message noPending();
}
