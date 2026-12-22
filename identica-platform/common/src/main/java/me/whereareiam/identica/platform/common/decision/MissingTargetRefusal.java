package me.whereareiam.identica.platform.common.decision;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.routing.RoutingTargetMissingEvent;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.model.routing.RoutingIntent;
import me.whereareiam.identica.text.TextService;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Decides what happens to a player whose routing target is no server of the proxy.
 */
@Singleton
@RequiredArgsConstructor(onConstructor_ = @Inject)
public class MissingTargetRefusal {
	private final @NotNull EventManager eventManager;
	private final @NotNull IdentityService identityService;
	private final @NotNull TextService texts;

	/**
	 * Announces the missing target and words the reason the player is disconnected with, in the player's language.
	 *
	 * @param connectionUniqueId the player's connection
	 * @param username           the player's name
	 * @param intent             the intent whose target is missing
	 * @return the reason, or empty when the player stays
	 */
	public @NotNull Optional<Component> find(
			@NotNull UUID connectionUniqueId,
			@NotNull String username,
			@NotNull RoutingIntent intent
	) {
		RoutingTargetMissingEvent event = new RoutingTargetMissingEvent(connectionUniqueId, username, intent);
		eventManager.call(event);
		if (!event.isDisconnect() || event.getMessage() == null) return Optional.empty();

		return Optional.of(texts.reason(
				identityService.findByConnectionUniqueId(connectionUniqueId).orElse(null),
				List.of(event.getMessage())
		));
	}
}
