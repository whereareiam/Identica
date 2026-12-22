package me.whereareiam.identica.adapter.command.executor;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.suggestion.CrossPlayerSuggestions;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.adapter.command.text.MigrationCommandMessages;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.model.identity.provider.AccountProviderLink;
import me.whereareiam.identica.model.migration.operation.MigrationCancel;
import me.whereareiam.identica.model.migration.operation.MigrationResult;
import me.whereareiam.identica.model.migration.operation.MigrationStart;
import me.whereareiam.identica.model.provider.InternalProvider;
import me.whereareiam.identica.persistence.AccountPersistenceService;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.persistence.provider.ProviderProfilePersistenceService;
import me.whereareiam.identica.provider.ProviderManager;
import me.whereareiam.identica.service.MigrationService;
import me.whereareiam.identica.type.migration.MigrationCancelScope;
import me.whereareiam.identica.type.migration.MigrationInitiator;
import me.whereareiam.identica.type.migration.MigrationResultStatus;
import me.whereareiam.identica.util.UniqueIdUtil;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class MigrationCommand {
	private final CommandMessages commandMessages;
	private final AccountPersistenceService accountPersistenceService;
	private final ProviderLinkPersistenceService providerLinkPersistenceService;
	private final ProviderProfilePersistenceService providerProfilePersistenceService;
	private final ProviderManager providerManager;
	private final MigrationService migrationService;
	private final IdentityService identityService;

	@Definition("migration-list")
	@Command("identica migration list <target>")
	public void list(
			@NotNull Actor sender,
			@Argument(value = "target", suggestions = CrossPlayerSuggestions.KEY) String target
	) {
		MigrationCommandMessages messages = commandMessages.migration();
		ResolvedTarget resolved = resolveTarget(sender, target);
		if (resolved == null)
			return;

		List<AccountProviderLink> links = providerLinkPersistenceService.findByUniqueId(resolved.uniqueId());
		if (links.isEmpty()) {
			sender.send(messages.noLinks(resolved.display()));
			return;
		}

		Map<String, String> providerNames = resolveProviderNames();
		List<Value> lines = links.stream()
				.<Value>map(link -> Value.nested(describe(link, providerNames.get(link.getProviderId()))))
				.toList();
		sender.send(messages.list(resolved.display(), CommandLinks.lines(lines)));
	}

	private @NotNull Message describe(@NotNull AccountProviderLink link, @Nullable String providerName) {
		MigrationCommandMessages messages = commandMessages.migration();
		String providerId = link.getProviderId();
		if (providerName == null || providerName.isBlank()) return messages.unloadedLink(providerId);

		return link.isPrimaryLink()
				? messages.primaryLink(providerName, providerId)
				: messages.link(providerName, providerId);
	}

	@Definition("migration-start")
	@Command("identica migration start <target> <provider>")
	public void start(
			@NotNull Actor sender,
			@Argument(value = "target", suggestions = CrossPlayerSuggestions.KEY) String target,
			@Argument("provider") String providerId
	) {
		MigrationCommandMessages messages = commandMessages.migration();
		ResolvedTarget resolved = resolveTarget(sender, target);
		if (resolved == null) return;

		MigrationResult result = migrationService.start(MigrationStart.builder()
				.connectionUniqueId(resolved.uniqueId())
				.uniqueId(resolved.uniqueId())
				.targetProviderId(providerId)
				.username(resolved.username())
				.initiator(MigrationInitiator.ADMIN)
				.initiatorUniqueId(sender.getUniqueId())
				.build());

		if (result.getStatus() == MigrationResultStatus.PENDING_EXISTS) {
			sender.send(messages.pendingExists(resolved.display()));
			return;
		}

		if (result.getStatus() == MigrationResultStatus.ALREADY_PRIMARY) {
			sender.send(messages.alreadyPrimary(providerId, resolved.display()));
			return;
		}

		if (result.getStatus() == MigrationResultStatus.PRIMARY_SET) {
			sender.send(messages.primarySet(providerId, resolved.display()));
			return;
		}

		if (result.getStatus() == MigrationResultStatus.PRECHECK_DENIED) {
			if (result.getMessage() != null) sender.send(result.getMessage());
			return;
		}
		if (result.getStatus() == MigrationResultStatus.TARGET_UNSUPPORTED) {
			sender.send(messages.providerUnsupported(providerId));
			return;
		}
		if (result.getStatus() == MigrationResultStatus.PROVIDER_UNAVAILABLE) {
			sender.send(messages.providerUnavailable(providerId));
			return;
		}

		if (result.getStatus() == MigrationResultStatus.STARTED) {
			sender.send(messages.started(resolved.display(), providerId));
		}
	}

	@Definition("migration-cancel")
	@Command("identica migration cancel <target>")
	public void cancel(
			@NotNull Actor sender,
			@Argument(value = "target", suggestions = CrossPlayerSuggestions.KEY) String target
	) {
		MigrationCommandMessages messages = commandMessages.migration();
		ResolvedTarget resolved = resolveTarget(sender, target);
		if (resolved == null)
			return;

		MigrationResult result = migrationService.cancel(MigrationCancel.builder()
				.connectionUniqueId(resolved.uniqueId())
				.scope(MigrationCancelScope.ALL)
				.build());

		if (result.getStatus() == MigrationResultStatus.CANCELLED) {
			sender.send(messages.cancelled(resolved.display()));
			return;
		}

		sender.send(messages.noPending(resolved.display()));
	}

	@Definition("migration-primary")
	@Command("identica migration primary <target> <provider>")
	public void primary(
			@NotNull Actor sender,
			@Argument(value = "target", suggestions = CrossPlayerSuggestions.KEY) String target,
			@Argument("provider") String providerId
	) {
		MigrationCommandMessages messages = commandMessages.migration();
		ResolvedTarget resolved = resolveTarget(sender, target);
		if (resolved == null)
			return;

		List<AccountProviderLink> links = providerLinkPersistenceService.findByUniqueId(resolved.uniqueId());
		if (links.isEmpty()) {
			sender.send(messages.noLinks(resolved.display()));
			return;
		}

		AccountProviderLink link = findLink(links, providerId);
		if (link == null) {
			sender.send(messages.notLinked(providerId, resolved.display()));
			return;
		}

		if (link.isPrimaryLink()) {
			sender.send(messages.alreadyPrimary(providerId, resolved.display()));
			return;
		}

		providerLinkPersistenceService.setPrimaryExclusive(resolved.uniqueId(), providerId);
		sender.send(messages.primarySet(providerId, resolved.display()));
	}

	@Definition("migration-drop")
	@Command("identica migration drop <target> <provider>")
	public void drop(
			@NotNull Actor sender,
			@Argument(value = "target", suggestions = CrossPlayerSuggestions.KEY) String target,
			@Argument("provider") String providerId
	) {
		MigrationCommandMessages messages = commandMessages.migration();
		ResolvedTarget resolved = resolveTarget(sender, target);
		if (resolved == null)
			return;

		List<AccountProviderLink> links = providerLinkPersistenceService.findByUniqueId(resolved.uniqueId());
		if (links.isEmpty()) {
			sender.send(messages.noLinks(resolved.display()));
			return;
		}

		AccountProviderLink link = findLink(links, providerId);
		if (link == null) {
			sender.send(messages.notLinked(providerId, resolved.display()));
			return;
		}

		if (link.isPrimaryLink()) {
			sender.send(messages.primaryDropDenied());
			return;
		}

		if (links.size() <= 1) {
			sender.send(messages.lastDropDenied());
			return;
		}

		providerLinkPersistenceService.delete(resolved.uniqueId(), providerId);
		providerProfilePersistenceService.delete(providerId, link.getProviderSubject());
		sender.send(messages.dropped(providerId, resolved.display()));
	}

	private ResolvedTarget resolveTarget(
			@NotNull Actor sender,
			@NotNull String target
	) {
		UUID parsed = UniqueIdUtil.parseUniqueId(target);
		if (parsed != null) {
			Optional<Account> account = accountPersistenceService.findByUniqueId(parsed);
			if (account.isEmpty()) {
				sender.send(commandMessages.accountNotFound(target));
				return null;
			}
			return new ResolvedTarget(parsed, account.get().getUsername());
		}

		Optional<Identity> identity = identityService.find(target);
		if (identity.isPresent()) {
			Identity resolved = identity.get();
			return new ResolvedTarget(resolved.getUniqueId(), resolved.getUsername());
		}

		List<Account> matches = accountPersistenceService.findByUsername(target);
		if (matches.isEmpty()) {
			sender.send(commandMessages.accountNotFound(target));
			return null;
		}

		Account account = matches.getFirst();
		return new ResolvedTarget(account.getUniqueId(), account.getUsername());
	}

	private Map<String, String> resolveProviderNames() {
		Map<String, String> names = new HashMap<>();
		for (InternalProvider provider : providerManager.getProviders()) {
			if (provider == null || provider.getDescriptor() == null)
				continue;
			names.putIfAbsent(provider.getDescriptor().getId(), provider.getDescriptor().getName());
		}
		return names;
	}

	private AccountProviderLink findLink(@NotNull List<AccountProviderLink> links, @NotNull String providerId) {
		for (AccountProviderLink link : links) {
			if (link == null)
				continue;
			String id = link.getProviderId();
			if (id.equalsIgnoreCase(providerId))
				return link;
		}
		return null;
	}

	private record ResolvedTarget(UUID uniqueId, String username) {
		String display() {
			return username != null && !username.isBlank() ? username : uniqueId.toString();
		}
	}
}
