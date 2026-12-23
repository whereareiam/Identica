package me.whereareiam.identica.addon.social.link.code;

import lombok.RequiredArgsConstructor;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.identica.addon.social.database.LinkCodeEntity;
import me.whereareiam.identica.addon.social.database.LinkCodeEntityColumns;
import me.whereareiam.identica.addon.social.guard.OneTimeCode;
import org.jetbrains.annotations.NotNull;

import java.time.InstantSource;
import java.util.Optional;
import java.util.UUID;

/**
 * The open link codes of the whole network. A code is claimed by the first member who enters it and consumed once;
 * both hold when two proxies try at the same moment, because the database decides.
 */
@RequiredArgsConstructor
public final class LinkCodeStore {
	private final @NotNull EntityAccess<LinkCodeEntity> codes;
	private final @NotNull InstantSource clock;

	/**
	 * Opens a new code for an account in place of any earlier one.
	 *
	 * @param account the account
	 * @param platform the id of the platform where it works
	 * @param expiresAt until when the code works, in epoch milliseconds
	 * @return the code, as the player reads it
	 */
	public @NotNull String open(@NotNull UUID account, @NotNull String platform, long expiresAt) {
		String code = OneTimeCode.create();
		codes.delete(LinkCodeEntityColumns.UNIQUE_ID.is(account).or(LinkCodeEntityColumns.EXPIRES_AT.atMost(clock.millis())));
		codes.insert(LinkCodeEntity.builder().hash(OneTimeCode.hash(code)).uniqueId(account).platform(platform).expiresAt(expiresAt).build());

		return code;
	}

	/**
	 * Finds an open code that nobody has claimed yet.
	 *
	 * @param platform the id of the member's platform
	 * @param code the code, as a member typed it
	 * @return the code's row, or empty when there is no such code
	 */
	public @NotNull Optional<LinkCodeEntity> findUnclaimed(@NotNull String platform, @NotNull String code) {
		return codes.query(LinkCodeEntityColumns.HASH.is(OneTimeCode.hash(code))
				.and(LinkCodeEntityColumns.PLATFORM.is(platform))
				.and(LinkCodeEntityColumns.USER_ID.isNull())
				.and(LinkCodeEntityColumns.EXPIRES_AT.above(clock.millis()))).first();
	}

	/**
	 * Claims a code for a member, whose name the player is asked to confirm.
	 *
	 * @param hash the code's hash
	 * @param user the member's id
	 * @param userName the member's name
	 * @return whether the member claimed it; {@code false} when another one was faster
	 */
	public boolean claim(@NotNull String hash, @NotNull String user, @NotNull String userName) {
		return codes.update(LinkCodeEntityColumns.HASH.is(hash).and(LinkCodeEntityColumns.USER_ID.isNull()))
				.set(LinkCodeEntityColumns.USER_ID, user)
				.set(LinkCodeEntityColumns.USER_NAME, userName)
				.execute() == 1;
	}

	/**
	 * Finds a code by its hash until it expires, claimed or not.
	 *
	 * @param hash the code's hash
	 * @return the code's row, or empty when it expired, was used or was replaced
	 */
	public @NotNull Optional<LinkCodeEntity> find(@NotNull String hash) {
		return codes.query(LinkCodeEntityColumns.HASH.is(hash)
				.and(LinkCodeEntityColumns.EXPIRES_AT.above(clock.millis()))).first();
	}

	public @NotNull Optional<LinkCodeEntity> ofAccount(@NotNull UUID account) {
		return codes.query(LinkCodeEntityColumns.UNIQUE_ID.is(account)
				.and(LinkCodeEntityColumns.EXPIRES_AT.above(clock.millis()))).first();
	}

	/**
	 * Uses a code up.
	 *
	 * @param hash the code's hash
	 * @return whether this call used it up; {@code false} when it was gone already
	 */
	public boolean consume(@NotNull String hash) {
		return codes.delete(hash);
	}
}
