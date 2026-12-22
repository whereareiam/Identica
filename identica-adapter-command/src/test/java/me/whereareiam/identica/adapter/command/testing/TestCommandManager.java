package me.whereareiam.identica.adapter.command.testing;

import lombok.Setter;
import me.whereareiam.identica.identity.actor.Actor;
import org.incendo.cloud.CloudCapability;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.internal.CommandRegistrationHandler;
import org.jetbrains.annotations.NotNull;

/**
 * A command manager without a proxy, which asks the sender for permissions.
 */
public final class TestCommandManager extends CommandManager<Actor> {
	private @Setter boolean deletionSupported = true;

	public TestCommandManager(@NotNull CommandRegistrationHandler<Actor> registrationHandler) {
		super(ExecutionCoordinator.simpleCoordinator(), registrationHandler);
		registerCapability(CloudCapability.StandardCapabilities.ROOT_COMMAND_DELETION);
	}

	/**
	 * Closes the registration, as a platform does once it started.
	 */
	public void lock() {
		lockRegistration();
	}

	@Override
	public boolean hasCapability(@NotNull CloudCapability capability) {
		return deletionSupported && super.hasCapability(capability);
	}

	@Override
	public boolean hasPermission(@NotNull Actor sender, @NotNull String permission) {
		return permission.isEmpty() || sender.hasPermission(permission);
	}
}
