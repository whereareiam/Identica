package me.whereareiam.identica.provider.credential.migration;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.provider.credential.CredentialMessages;
import me.whereareiam.identica.provider.migration.MigrationPrecheckContext;
import me.whereareiam.identica.provider.migration.MigrationPrecheckResult;
import me.whereareiam.identica.provider.migration.ProviderMigrationPrecheck;
import org.jetbrains.annotations.NotNull;


@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class CredentialMigrationPrecheck implements ProviderMigrationPrecheck {
	private final CredentialMessages messages;

	@Override
	public @NotNull MigrationPrecheckResult precheck(@NotNull MigrationPrecheckContext context) {
		return MigrationPrecheckResult.allow(messages.move().confirmed());
	}
}
