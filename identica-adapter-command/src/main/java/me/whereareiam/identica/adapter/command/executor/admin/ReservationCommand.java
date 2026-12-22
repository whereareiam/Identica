package me.whereareiam.identica.adapter.command.executor.admin;

import com.google.inject.Inject;
import com.google.inject.Provider;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.text.AccountCommandMessages;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.model.config.Settings;
import me.whereareiam.identica.persistence.AccountReservationPersistenceService;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

/**
 * Administers the UUID reservations of usernames: the account registered next under a reserved username receives
 * the reserved UUID.
 */
public class ReservationCommand {
	private final AccountReservationPersistenceService reservationPersistenceService;
	private final AccountCommandMessages.Reservation messages;
	private final Provider<Settings> settingsProvider;

	@Inject
	public ReservationCommand(
			@NotNull AccountReservationPersistenceService reservationPersistenceService,
			@NotNull CommandMessages messages,
			@NotNull Provider<Settings> settingsProvider
	) {
		this.reservationPersistenceService = reservationPersistenceService;
		this.messages = messages.account().reservation();
		this.settingsProvider = settingsProvider;
	}

	@Definition("admin-reservation-set")
	@Command("identica admin reservation set <username> <uniqueId>")
	public void set(
			@NotNull Actor sender,
			@Argument("username") String username,
			@Argument("uniqueId") UUID uniqueId
	) {
		String reservationKey = AccountReservationPersistenceService.usernameKey(username);
		if (reservationKey == null) {
			sender.send(messages.invalid(String.valueOf(username)));
			return;
		}

		long now = System.currentTimeMillis();
		long expiresAt = now + settingsProvider.get().getIdentity().reservationTtlMillis();
		reservationPersistenceService.reserve(reservationKey, uniqueId, now, expiresAt);
		sender.send(messages.set(username.trim(), uniqueId.toString()));
	}

	@Definition("admin-reservation-info")
	@Command("identica admin reservation info <username>")
	public void info(
			@NotNull Actor sender,
			@Argument("username") String username
	) {
		String reservationKey = AccountReservationPersistenceService.usernameKey(username);
		if (reservationKey == null) {
			sender.send(messages.invalid(String.valueOf(username)));
			return;
		}

		Optional<UUID> reservation = reservationPersistenceService.find(reservationKey);
		if (reservation.isEmpty()) {
			sender.send(messages.notFound(username.trim()));
			return;
		}

		sender.send(messages.info(username.trim(), reservation.get().toString()));
	}

	@Definition("admin-reservation-delete")
	@Command("identica admin reservation delete <username>")
	public void delete(
			@NotNull Actor sender,
			@Argument("username") String username
	) {
		String reservationKey = AccountReservationPersistenceService.usernameKey(username);
		if (reservationKey == null) {
			sender.send(messages.invalid(String.valueOf(username)));
			return;
		}

		reservationPersistenceService.delete(reservationKey);
		sender.send(messages.deleted(username.trim()));
	}
}
