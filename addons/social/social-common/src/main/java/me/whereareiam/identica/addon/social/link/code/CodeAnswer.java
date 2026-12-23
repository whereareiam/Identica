package me.whereareiam.identica.addon.social.link.code;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.NetworkNews;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkCodeEntity;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.link.Member;
import me.whereareiam.identica.addon.social.player.AccountNames;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.identity.actor.Identity;
import org.jetbrains.annotations.NotNull;

import java.time.InstantSource;
import java.util.Optional;
import java.util.UUID;
import java.util.function.IntSupplier;

/**
 * Takes the player's answer to whether the member who entered their code is them.
 */
@RequiredArgsConstructor
public final class CodeAnswer {
	private final @NotNull SocialMessages messages;
	private final @NotNull LinkStore links;
	private final @NotNull LinkCodeStore codes;
	private final @NotNull NetworkNews news;
	private final @NotNull AccountNames names;
	private final @NotNull Platforms platforms;
	private final @NotNull IntSupplier accountsPerMember;
	private final @NotNull InstantSource clock;

	public void confirm(@NotNull Identity player, @NotNull UUID account) {
		LinkCodeEntity code = take(player, account).orElse(null);
		if (code == null) return;

		Member member = new Member(code.getPlatform(), code.getUserId());
		// Checked when the code was entered too, but a member can enter several before anyone confirms.
		if (links.of(member).size() >= accountsPerMember.getAsInt()) {
			news.linkDeclined(member, names.of(account));
			player.send(messages.link().refusal().tooMany(code.getUserName()));
			return;
		}

		boolean added = links.add(LinkEntity.builder()
				.uniqueId(account)
				.platform(code.getPlatform())
				.userId(code.getUserId())
				.userName(code.getUserName())
				.linkedAt(clock.millis())
				.notices(true)
				.build());
		if (!added) {
			links.find(account).ifPresent(link ->
					player.send(messages.link().refusal().already(link.getUserName(), platforms.nameOf(link.getPlatform()))));
			return;
		}

		news.linkCreated(member, names.of(account));
		player.send(messages.link().question().linked(code.getUserName(), platforms.nameOf(code.getPlatform())));
	}

	public void cancel(@NotNull Identity player, @NotNull UUID account) {
		take(player, account).ifPresent(code -> {
			news.linkDeclined(new Member(code.getPlatform(), code.getUserId()), names.of(account));
			player.send(messages.link().question().cancelled());
		});
	}

	/** Uses up the code a member claimed, so that two clicks count once. */
	private Optional<LinkCodeEntity> take(Identity player, UUID account) {
		player.getAudience().clearTitle();
		Optional<LinkCodeEntity> code = codes.ofAccount(account)
				.filter(claimed -> claimed.getUserId() != null)
				.filter(claimed -> codes.consume(claimed.getHash()));
		if (code.isEmpty()) player.send(messages.link().code().expired());

		return code;
	}
}
