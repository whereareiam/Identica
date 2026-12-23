package me.whereareiam.identica.addon.social.account;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.connection.document.NetworkMessage;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.player.AccountNames;
import me.whereareiam.identica.addon.social.verification.LinkedMethod;
import me.whereareiam.identica.addon.social.verification.login.LoginQuestions;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationSwitch;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.identity.IdentityDetachedEvent;
import me.whereareiam.identica.event.session.SessionOpenedEvent;
import me.whereareiam.identica.feature.verification.event.enroll.VerificationEnrollmentConfirmedEvent;
import me.whereareiam.identica.identity.address.AccountAddressService;
import me.whereareiam.identica.logging.LoggingHelper;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.type.event.EventOrder;
import me.whereareiam.identica.type.identity.address.AddressFamiliarity;
import org.jetbrains.annotations.NotNull;


/**
 * Follows logins on this proxy: tells members about them, and forgets questions about players who left.
 */
@RequiredArgsConstructor
public final class LoginFollower implements EventListener {
	private final @NotNull LinkStore links;
	private final @NotNull LoginQuestions questions;
	private final @NotNull ConfirmationSwitch confirmation;
	private final @NotNull AccountAddressService addresses;
	private final @NotNull NetworkNews news;
	private final @NotNull AccountNames names;
	private final @NotNull LoggingHelper logger;

	/** Runs before Identica records the login's address, so that a new one can be told from a known one. */
	@IdenticEvent(EventOrder.LOWEST)
	public void onSessionOpened(@NotNull SessionOpenedEvent event) {
		boolean confirmed = questions.takeConfirmed(event.getConnectionUniqueId());
		if (confirmed) return;

		try {
			links.find(event.getSession().getUniqueId())
					.filter(LinkEntity::isNotices)
					.ifPresent(link -> tell(link, event.getSession()));
		} catch (RuntimeException failure) {
			logger.warn("Could not tell the bot about a login: %s", failure);
		}
	}

	@IdenticEvent
	public void onIdentityDetached(@NotNull IdentityDetachedEvent event) {
		questions.left(event.getUniqueId());
	}

	@IdenticEvent
	public void onEnrolled(@NotNull VerificationEnrollmentConfirmedEvent event) {
		if (LinkedMethod.ID.equalsIgnoreCase(event.getMethodId())) confirmation.enrolled(event.getUniqueId());
	}

	private void tell(LinkEntity link, Session session) {
		news.loginNotice(Member.of(link), NetworkMessage.builder()
				.account(names.of(link.getUniqueId()))
				.address(session.getIp())
				.newAddress(addresses.familiarity(link.getUniqueId(), session.getIp()) == AddressFamiliarity.NEW));
	}
}
