package me.whereareiam.identica.feature.restriction.join.command;

import com.google.inject.Inject;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.feature.restriction.RestrictionService;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionMessages;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionType;
import me.whereareiam.identica.feature.restriction.join.JoinRestrictionWording;
import me.whereareiam.identica.feature.restriction.model.RestrictionStatus;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code /identica admin provider restriction join}: turns the join restriction of a provider on and off, and shows it.
 */
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class JoinRestrictionCommand {
	private final JoinRestrictionMessages messages;
	private final JoinRestrictionWording wording;
	private final RestrictionService restrictionService;

	@Definition("admin-provider-restriction-join-enable")
	@Command("identica admin provider restriction join enable <provider>")
	public void enable(
			@NotNull Actor sender,
			@Argument(value = "provider", suggestions = "providerId") String providerId
	) {
		if (restrictionService.status(JoinRestrictionType.TYPE, providerId).isEmpty()) {
			sender.send(messages.providerNotFound(providerId));
			return;
		}

		RestrictionStatus status = restrictionService.enable(JoinRestrictionType.TYPE, providerId);
		String restricted = status.getProviderId();
		sender.send(status.isActive()
				? messages.enabled(wording.providerName(restricted), restricted, wording.allow(status.getAllow()))
				: messages.enableFailed(restricted));
	}

	@Definition("admin-provider-restriction-join-disable")
	@Command("identica admin provider restriction join disable <provider>")
	public void disable(
			@NotNull Actor sender,
			@Argument(value = "provider", suggestions = "providerId") String providerId
	) {
		if (restrictionService.status(JoinRestrictionType.TYPE, providerId).isEmpty()) {
			sender.send(messages.providerNotFound(providerId));
			return;
		}

		RestrictionStatus status = restrictionService.disable(JoinRestrictionType.TYPE, providerId);
		sender.send(messages.disabled(wording.providerName(status.getProviderId()), status.getProviderId()));
	}

	@Definition("admin-provider-restriction-join-status")
	@Command("identica admin provider restriction join status [provider]")
	public void status(
			@NotNull Actor sender,
			@Argument(value = "provider", suggestions = "providerId") @Nullable String providerId
	) {
		if (providerId == null || providerId.isBlank()) {
			list(sender);
			return;
		}

		sender.send(restrictionService.status(JoinRestrictionType.TYPE, providerId)
				.map(status -> messages.status(
						wording.providerName(status.getProviderId()),
						status.getProviderId(),
						status.isActive(),
						wording.allow(status.getAllow())
				))
				.orElseGet(() -> messages.providerNotFound(providerId)));
	}

	private void list(@NotNull Actor sender) {
		List<RestrictionStatus> statuses = restrictionService.statuses(JoinRestrictionType.TYPE);
		if (statuses.isEmpty()) {
			sender.send(messages.noProviders());
			return;
		}

		sender.send(messages.statuses(CommandLinks.lines(statuses.stream()
				.<Value>map(status -> Value.nested(entry(status)))
				.toList())));
	}

	private @NotNull Message entry(@NotNull RestrictionStatus status) {
		String providerId = status.getProviderId();
		String name = wording.providerName(providerId);
		if (status.getAllow().isEmpty()) return messages.open(name, providerId, status.isActive());

		return messages.restricted(name, providerId, status.isActive(), wording.allow(status.getAllow()));
	}
}
