package me.whereareiam.identica.addon.social.link;

import lombok.RequiredArgsConstructor;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.dialectica.entity.Where;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.database.LinkEntityColumns;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Which accounts are linked to which members. An account has one link at most; a member may have several accounts.
 */
@RequiredArgsConstructor
public final class LinkStore {
	private final @NotNull EntityAccess<LinkEntity> links;

	public @NotNull Optional<LinkEntity> find(@NotNull UUID account) {
		return links.find(account);
	}

	/**
	 * Finds an account's link only when it belongs to the given member.
	 *
	 * @param account the account
	 * @param member the member
	 * @return the link, or empty when the account is not linked to the member
	 */
	public @NotNull Optional<LinkEntity> find(@NotNull UUID account, @NotNull Member member) {
		return links.query(LinkEntityColumns.UNIQUE_ID.is(account).and(belongingTo(member))).first();
	}

	public @NotNull List<LinkEntity> of(@NotNull Member member) {
		return links.query(belongingTo(member)).orderBy(LinkEntityColumns.LINKED_AT.ascending()).list();
	}

	/**
	 * Returns the links of a platform a page at a time, member by member. A page never splits a member's links, so it
	 * may hold a few more than asked for.
	 *
	 * @param platform the platform's id
	 * @param after the last member of the page before, or an empty text for the first page
	 * @param limit how many links to return
	 * @return the links, of which the last one belongs to the page's last member; fewer than {@code limit} on the last
	 * page
	 */
	public @NotNull List<LinkEntity> page(@NotNull String platform, @NotNull String after, int limit) {
		List<LinkEntity> page = links.query(LinkEntityColumns.PLATFORM.is(platform).and(LinkEntityColumns.USER_ID.above(after)))
				.orderBy(LinkEntityColumns.USER_ID.ascending())
				.limit(limit)
				.list();
		if (page.size() < limit) return page;

		String last = page.getLast().getUserId();
		return Stream.concat(page.stream().filter(link -> !link.getUserId().equals(last)), of(new Member(platform, last)).stream()).toList();
	}

	/**
	 * Adds a link.
	 *
	 * @param link the link
	 * @return whether it was added; an account that has a link keeps it
	 */
	public boolean add(@NotNull LinkEntity link) {
		return links.insertIfAbsent(link);
	}

	public boolean remove(@NotNull UUID account) {
		return links.delete(account);
	}

	public void setNotices(@NotNull UUID account, boolean notices) {
		links.update(account).set(LinkEntityColumns.NOTICES, notices).execute();
	}

	/**
	 * Blocks or unblocks an account.
	 *
	 * @param account the account
	 * @param blockedAt when it was blocked, or {@code null} to unblock it
	 */
	public void setBlocked(@NotNull UUID account, @Nullable Long blockedAt) {
		links.update(account).set(LinkEntityColumns.BLOCKED_AT, blockedAt).execute();
	}

	private static @NotNull Where<LinkEntity> belongingTo(@NotNull Member member) {
		return LinkEntityColumns.PLATFORM.is(member.platform()).and(LinkEntityColumns.USER_ID.is(member.user()));
	}
}
