package me.whereareiam.identica.addon.social.link;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.player.AccountNames;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationState;
import org.jetbrains.annotations.NotNull;

/**
 * Removes links, together with what hangs on them.
 */
@RequiredArgsConstructor
public final class Unlinking {
	private final @NotNull LinkStore links;
	private final @NotNull ConfirmationState confirmation;
	private final @NotNull NetworkNews news;
	private final @NotNull AccountNames names;

	/**
	 * Tells whether a link has to stay for now, because logins are confirmed over it: removing it would turn that off
	 * with one side only.
	 *
	 * @param link the link
	 * @return whether its owner cannot remove it
	 */
	public boolean isHeld(@NotNull LinkEntity link) {
		return confirmation.isOn(link.getUniqueId());
	}

	/**
	 * Removes a link for its owner. A block ends with it.
	 *
	 * @param link the link
	 * @return {@code false} when the link {@linkplain #isHeld has to stay}
	 */
	public boolean remove(@NotNull LinkEntity link) {
		if (isHeld(link)) return false;

		delete(link);
		return true;
	}

	/**
	 * Removes a link for the staff, and with it confirming logins.
	 *
	 * @param link the link
	 */
	public void force(@NotNull LinkEntity link) {
		confirmation.turnOff(link.getUniqueId());
		delete(link);
	}

	private void delete(LinkEntity link) {
		if (links.remove(link.getUniqueId())) news.linkRemoved(Member.of(link), names.of(link.getUniqueId()));
	}
}
