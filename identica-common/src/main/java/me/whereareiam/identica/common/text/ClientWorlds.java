package me.whereareiam.identica.common.text;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.platform.adapter.LoadingScreen;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Which players' clients are in the world of a server now, where they show chat, titles and bars. A client that joins
 * or changes servers, or that the platform holds on the loading screen, shows none of them.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class ClientWorlds {
	private final Provider<LoadingScreen> loadingScreen;
	private final Set<UUID> inWorld = ConcurrentHashMap.newKeySet();

	/**
	 * Tells whether a player's client is in a world.
	 *
	 * @param connectionUniqueId the player's connection
	 * @return {@code true} while it is
	 */
	public boolean contains(@NotNull UUID connectionUniqueId) {
		return inWorld.contains(connectionUniqueId) && !loadingScreen.get().holds(connectionUniqueId);
	}

	void entered(@NotNull UUID connectionUniqueId) {
		inWorld.add(connectionUniqueId);
	}

	void left(@NotNull UUID connectionUniqueId) {
		inWorld.remove(connectionUniqueId);
	}
}
