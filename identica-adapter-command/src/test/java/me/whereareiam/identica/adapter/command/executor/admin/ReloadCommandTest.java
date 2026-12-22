package me.whereareiam.identica.adapter.command.executor.admin;

import me.whereareiam.identica.Registry;
import me.whereareiam.identica.Reloadable;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.adapter.command.text.GeneratedCommandMessages;
import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.lifecycle.IdenticaReloadedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Reload Command")
class ReloadCommandTest {
	private final CommandMessages messages = new GeneratedCommandMessages();
	private final TestIdentity admin = new TestIdentity(UUID.randomUUID(), null, "Admin");
	private final List<String> reloaded = new ArrayList<>();
	private final EventManager eventManager = mock(EventManager.class);

	@DisplayName("Reloads every registered component in the registry's order and answers with success")
	@Test
	void reloadsEveryComponentInOrder() {
		command(reloadable("settings"), reloadable("providers"), reloadable("serializer")).command(admin);

		assertEquals(List.of("settings", "providers", "serializer"), reloaded);
		assertEquals(List.of(messages.reload().done()), admin.getSent());
	}

	@DisplayName("A component that fails keeps the others reloading and the answer is the error with its reason")
	@Test
	void failureIsReportedAfterTheOthersReloaded() {
		Reloadable broken = () -> {
			throw new IllegalStateException("Failed to read config tree: settings.yml");
		};

		command(reloadable("messages"), broken, reloadable("serializer")).command(admin);

		assertEquals(List.of("messages", "serializer"), reloaded);
		assertEquals(List.of(messages.reload().failed("Failed to read config tree: settings.yml")), admin.getSent());
	}

	@DisplayName("Calls the reloaded event once, after every component, also when one failed")
	@Test
	void reloadedEventFollowsTheComponents() {
		doAnswer(call -> {
			assertInstanceOf(IdenticaReloadedEvent.class, call.getArgument(0));
			reloaded.add("event");
			return null;
		}).when(eventManager).call(any());
		Reloadable broken = () -> {
			throw new IllegalStateException("Failed to read config tree: messages.yml");
		};

		command(reloadable("settings"), broken, reloadable("serializer")).command(admin);

		assertEquals(List.of("settings", "serializer", "event"), reloaded);
	}

	private Reloadable reloadable(String name) {
		return () -> reloaded.add(name);
	}

	private ReloadCommand command(Reloadable... reloadables) {
		Set<Reloadable> ordered = new LinkedHashSet<>(List.of(reloadables));
		@SuppressWarnings("unchecked")
		Registry<Reloadable> registry = mock(Registry.class);
		when(registry.values()).thenReturn(ordered);

		return new ReloadCommand(registry, messages, eventManager);
	}
}
