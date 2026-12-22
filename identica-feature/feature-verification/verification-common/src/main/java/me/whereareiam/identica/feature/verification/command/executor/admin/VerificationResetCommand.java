package me.whereareiam.identica.feature.verification.command.executor.admin;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.identica.adapter.command.suggestion.CrossPlayerSuggestions;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.feature.verification.type.status.VerificationResetStatus;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.persistence.AccountPersistenceService;
import me.whereareiam.identica.util.UniqueIdUtil;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class VerificationResetCommand {
	private final VerificationMessages messages;
	private final VerificationService verificationService;
	private final IdentityService identityService;
	private final AccountPersistenceService accountPersistenceService;

	@Definition("admin-verification-reset")
	@Command("identica admin 2fa reset <target> [provider]")
	public void reset(
			@NotNull Actor sender,
			@Argument(value = "target", suggestions = CrossPlayerSuggestions.KEY) String target,
			@Argument("provider") @Nullable String providerId
	) {
		ResolvedTarget resolved = resolveTarget(sender, target);
		if (resolved == null) return;

		if (verificationService.reset(resolved.uniqueId(), isBlank(providerId) ? null : providerId).getStatus() != VerificationResetStatus.RESET)
			return;

		sender.send(messages.reset().completed(resolved.display()));
	}

	private @Nullable ResolvedTarget resolveTarget(@NotNull Actor sender, @NotNull String target) {
		UUID parsed = UniqueIdUtil.parseUniqueId(target);
		if (parsed != null) return resolveUniqueId(sender, parsed, target);

		Optional<Identity> identity = identityService.find(target);
		if (identity.isPresent()) return new ResolvedTarget(identity.get().getUniqueId(), identity.get().getUsername());

		List<Account> matches = accountPersistenceService.findByUsername(target);
		if (matches.isEmpty()) {
			sender.send(messages.reset().targetNotFound(target));
			return null;
		}

		Account account = matches.getFirst();
		return new ResolvedTarget(account.getUniqueId(), account.getUsername());
	}

	private @Nullable ResolvedTarget resolveUniqueId(@NotNull Actor sender, @NotNull UUID uniqueId, @NotNull String target) {
		Optional<Account> account = accountPersistenceService.findByUniqueId(uniqueId);
		if (account.isEmpty()) {
			sender.send(messages.reset().targetNotFound(target));
			return null;
		}

		return new ResolvedTarget(uniqueId, target);
	}

	private boolean isBlank(@Nullable String value) {
		return value == null || value.isBlank();
	}

	private record ResolvedTarget(@NotNull UUID uniqueId, @NotNull String display) {
	}
}
