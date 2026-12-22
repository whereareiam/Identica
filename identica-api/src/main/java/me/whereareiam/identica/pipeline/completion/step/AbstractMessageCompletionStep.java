package me.whereareiam.identica.pipeline.completion.step;

import me.whereareiam.identica.model.pipeline.completion.CompletionContext;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Base completion step that tells the player their journey completed. How the text is shown, such as with a title, is
 * decided by the display file of its owner.
 */
public abstract class AbstractMessageCompletionStep extends AbstractCompletionStep {
	protected AbstractMessageCompletionStep(@NotNull String name) {
		super(name);
	}

	/**
	 * Returns the text that tells the player their journey completed.
	 *
	 * @param context completion context containing the resolved identity and provider details
	 * @return the text, or {@code null} to tell nothing
	 */
	protected abstract @Nullable Message message(@NotNull CompletionContext context);

	/**
	 * Tells the player the completion text.
	 *
	 * @param context completion context containing the resolved identity and provider details
	 */
	@Override
	public final void execute(@NotNull CompletionContext context) {
		Message message = message(context);
		if (message == null) return;

		context.getIdentity().send(message);
	}
}
