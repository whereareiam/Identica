package me.whereareiam.identica.identity.address;

import me.whereareiam.identica.type.identity.address.AddressFamiliarity;
import me.whereareiam.identica.type.identity.address.AddressRecording;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Keeps the IP addresses accounts register and log in from, as {@code identity/addresses.yml} says: which are kept,
 * whether they are stored as they are or hashed, which are never kept, and which addresses count as one. Identica
 * records them itself; other parts read them, such as the sentinel's limit on accounts per address.
 *
 * <pre>{@code
 * List<Long> registrations = addresses.findRegistrationTimes(context.getIp(), Duration.ofDays(30));
 * if (registrations.size() >= 3) refuse();
 * }</pre>
 */
public interface AccountAddressService {
	/**
	 * Returns which addresses are kept.
	 *
	 * @return what {@code identity/addresses.yml} records
	 */
	@NotNull AddressRecording recording();

	/**
	 * Records the address an account was just registered from. Nothing is recorded when registrations are not
	 * recorded, the address is not an IP address, or it is one of the ignored addresses.
	 *
	 * @param uniqueId the account
	 * @param ip       the address
	 */
	void recordRegistration(@NotNull UUID uniqueId, @Nullable String ip);

	/**
	 * Records an address an account just logged in from, and removes its oldest addresses beyond the number each
	 * account keeps. Nothing is recorded when logins are not recorded, the address is not an IP address, or it is
	 * one of the ignored addresses.
	 *
	 * @param uniqueId the account
	 * @param ip       the address
	 */
	void recordConnection(@NotNull UUID uniqueId, @Nullable String ip);

	/**
	 * Tells whether an account used an address before, counting the addresses of one group as one. Identica records
	 * the address of a login once its session opens, so ask before that: while the player still logs in, or in a
	 * listener of {@link me.whereareiam.identica.event.session.SessionOpenedEvent} with
	 * {@link me.whereareiam.identica.type.event.EventOrder#LOWEST}.
	 *
	 * @param uniqueId the account
	 * @param ip       the address
	 * @return whether the address is known, new, or cannot be told
	 */
	@NotNull AddressFamiliarity familiarity(@NotNull UUID uniqueId, @Nullable String ip);

	/**
	 * Names the group an address belongs to, such as {@code 2001:db8:1:2::/64}, so that something counted by address
	 * counts the addresses of one group as one. It is not a stored form: hash it before keeping it.
	 *
	 * @param ip the address
	 * @return the group, or empty when the address is not an IP address
	 */
	@NotNull Optional<String> groupOf(@Nullable String ip);

	/**
	 * Finds when each account registered from the group of an address, oldest first; the grouping in
	 * {@code identity/addresses.yml} decides which addresses count as one.
	 *
	 * @param ip     the address
	 * @param window how far back registrations count; {@code null}, zero or negative counts every registration whose
	 *               address is still kept
	 * @return the registration times in epoch milliseconds, one per account; empty when the address is not an IP
	 * address, is ignored, or registrations are not recorded
	 */
	@NotNull List<Long> findRegistrationTimes(@Nullable String ip, @Nullable Duration window);
}
