package me.whereareiam.identica.provider.credential.cryptography;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.provider.credential.CryptographyAlgorithm;
import me.whereareiam.identica.provider.credential.CryptographyRegistry;
import me.whereareiam.identica.provider.credential.PasswordCheck;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

@Singleton
public class DefaultCryptographyRegistry implements CryptographyRegistry {
	private final ConcurrentMap<String, PasswordCheck> checks = new ConcurrentHashMap<>();

	@Inject
	public DefaultCryptographyRegistry(@NotNull Set<PasswordCheck> checks) {
		checks.forEach(this::register);
		if (this.checks.isEmpty()) Logger.warn("No password checks were registered");
	}

	@Override
	public @Nullable PasswordCheck check(@Nullable String id) {
		if (id == null || id.isBlank()) return null;
		return checks.get(normalize(id));
	}

	@Override
	public @Nullable CryptographyAlgorithm algorithm(@Nullable String id) {
		return check(id) instanceof CryptographyAlgorithm algorithm ? algorithm : null;
	}

	@Override
	public @NotNull Collection<PasswordCheck> all() {
		return List.copyOf(checks.values());
	}

	@Override
	public boolean register(@NotNull PasswordCheck check) {
		String id = normalize(check.id());
		if (id.isBlank()) return false;

		PasswordCheck existing = checks.putIfAbsent(id, check);
		if (existing != null) {
			Logger.warn("Duplicate password check id %s, keeping the first", id);
			return false;
		}

		return true;
	}

	@Override
	public boolean unregister(@NotNull String id) {
		if (id.isBlank()) return false;
		return checks.remove(normalize(id)) != null;
	}

	private String normalize(String id) {
		return id.trim().toLowerCase(Locale.ROOT);
	}
}
