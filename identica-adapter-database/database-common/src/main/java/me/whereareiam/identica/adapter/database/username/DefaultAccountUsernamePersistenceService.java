package me.whereareiam.identica.adapter.database.username;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.dialectica.adapter.jdbi.entity.EntityAccess;
import me.whereareiam.dialectica.exception.KeyConflictException;
import me.whereareiam.identica.adapter.database.entity.username.UsernameEntity;
import me.whereareiam.identica.adapter.database.entity.username.UsernameEntityColumns;
import me.whereareiam.identica.adapter.database.entity.username.UsernameHistoryEntity;
import me.whereareiam.identica.adapter.database.mapper.username.UsernameHistoryMapper;
import me.whereareiam.identica.adapter.database.mapper.username.UsernameMapper;
import me.whereareiam.identica.adapter.database.repository.username.UsernameRepository;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.model.identity.username.AccountUsername;
import me.whereareiam.identica.model.identity.username.AccountUsernameHistoryEntry;
import me.whereareiam.identica.model.identity.username.UsernameWriteResult;
import me.whereareiam.identica.persistence.username.AccountUsernamePersistenceService;
import me.whereareiam.identica.type.identity.AccountUsernameSource;
import org.jdbi.v3.core.Jdbi;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;
import java.util.UUID;

/**
 * Keeps the usernames of accounts in {@code identica_account_usernames} and appends renames to
 * {@code identica_account_username_history}.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class DefaultAccountUsernamePersistenceService implements AccountUsernamePersistenceService {
	private final Provider<Jdbi> jdbi;
	private final Provider<EntityAccess<UsernameEntity>> usernames;
	private final Provider<EntityAccess<UsernameHistoryEntity>> history;
	private final Provider<UsernameRepository> usernameRepository;

	@Override
	public @NotNull Optional<AccountUsername> find(@NotNull UUID uniqueId) {
		try {
			return usernames.get().find(uniqueId).map(UsernameMapper::toModel);
		} catch (Exception e) {
			Logger.warn(e, "Failed to load the username of %s", uniqueId);
			return Optional.empty();
		}
	}

	@Override
	public void setSource(@NotNull UUID uniqueId, @NotNull AccountUsernameSource source) {
		try {
			usernames.get().update(uniqueId)
					.set(UsernameEntityColumns.SOURCE, source.getId())
					.set(UsernameEntityColumns.CHANGED_AT, System.currentTimeMillis())
					.execute();
		} catch (Exception e) {
			Logger.warn(e, "Failed to set the username source of %s", uniqueId);
		}
	}

	/**
	 * Renames the account and appends the history entry in one transaction. A new username whose key another account
	 * holds fails the update on the unique key, which leaves both unchanged.
	 */
	@Override
	public @NotNull Optional<AccountUsername> findHolder(@NotNull String username) {
		return usernameRepository.get().findByUsernameKey(UsernameEntity.keyOf(username)).map(UsernameMapper::toModel);
	}

	/**
	 * Renames an account in one transaction with its history entry, unless another row holds the new username's
	 * key. The key's unique index still refuses a username another account takes between the check and the
	 * write; the rename then reports the username taken by that account, outside the failed transaction.
	 */
	@Override
	public @NotNull UsernameWriteResult rename(@NotNull AccountUsernameHistoryEntry change) {
		if (change.getNewUsername().isBlank()) throw new IllegalArgumentException("A username must not be blank");

		try {
			return renameInTransaction(change);
		} catch (KeyConflictException conflict) {
			String key = UsernameEntity.keyOf(change.getNewUsername());
			return usernameRepository.get().findByUsernameKey(key)
					.map(holder -> UsernameWriteResult.taken(holder.getUniqueId()))
					.orElseThrow(() -> conflict);
		}
	}

	private @NotNull UsernameWriteResult renameInTransaction(@NotNull AccountUsernameHistoryEntry change) {
		return jdbi.get().inTransaction(handle -> {
			Optional<UsernameEntity> holder = usernameRepository.get()
					.findByUsernameKey(UsernameEntity.keyOf(change.getNewUsername()))
					.filter(row -> !row.getUniqueId().equals(change.getUniqueId()));
			if (holder.isPresent()) return UsernameWriteResult.taken(holder.get().getUniqueId());

			int renamed = usernames.get().update(change.getUniqueId())
					.set(UsernameEntityColumns.USERNAME, change.getNewUsername())
					.set(UsernameEntityColumns.USERNAME_KEY, UsernameEntity.keyOf(change.getNewUsername()))
					.set(UsernameEntityColumns.SOURCE, change.getSource().getId())
					.set(UsernameEntityColumns.PROVIDER_ID, change.getProviderId())
					.set(UsernameEntityColumns.CHANGED_AT, change.getChangedAt())
					.execute();
			if (renamed == 0) throw new IllegalStateException("Account " + change.getUniqueId() + " has no username");

			history.get().insert(UsernameHistoryMapper.toEntity(change));
			return UsernameWriteResult.written();
		});
	}
}
