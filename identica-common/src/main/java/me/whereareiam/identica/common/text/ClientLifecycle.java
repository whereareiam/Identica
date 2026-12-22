package me.whereareiam.identica.common.text;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.connection.ServerJoinedEvent;
import me.whereareiam.identica.event.connection.ServerSwitchingEvent;
import me.whereareiam.identica.event.identity.IdentityAttachedEvent;
import me.whereareiam.identica.event.identity.IdentityDetachedEvent;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.text.TextService;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Follows each player's client through the proxy: what it could not show yet is shown once it joined a server, and
 * dropped when the player leaves.
 */
@Singleton
public class ClientLifecycle implements EventListener {
	private final ClientWorlds worlds;
	private final TextService texts;
	private final Map<UUID, Identity> identities = new ConcurrentHashMap<>();

	@Inject
	public ClientLifecycle(@NotNull ClientWorlds worlds, @NotNull TextService texts, @NotNull EventManager eventManager) {
		this.worlds = worlds;
		this.texts = texts;
		eventManager.register(this);
	}

	@IdenticEvent
	public void onIdentityAttached(@NotNull IdentityAttachedEvent event) {
		identities.put(event.getIdentity().getUniqueId(), event.getIdentity());
	}

	@IdenticEvent
	public void onServerSwitching(@NotNull ServerSwitchingEvent event) {
		worlds.left(event.getIdentity().getUniqueId());
	}

	@IdenticEvent
	public void onServerJoined(@NotNull ServerJoinedEvent event) {
		worlds.entered(event.getIdentity().getUniqueId());
		texts.messenger().retry(event.getIdentity());
	}

	@IdenticEvent
	public void onIdentityDetached(@NotNull IdentityDetachedEvent event) {
		worlds.left(event.getUniqueId());
		Identity identity = identities.remove(event.getUniqueId());
		if (identity != null) texts.messenger().discard(identity);
	}
}
