package me.whereareiam.identica.common.identity;

import me.whereareiam.identica.common.text.testing.TestIdentity;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.session.SessionOpenedEvent;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.identica.util.EventUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

@ExtendWith(MockitoExtension.class)
@DisplayName("Default Identity Service")
class DefaultIdentityServiceTest {
	@Mock
	private EventManager eventManager;

	private DefaultIdentityService service;

	@BeforeEach
	void setUp() {
		EventUtil.initialize(eventManager);
		service = new DefaultIdentityService(eventManager);
	}

	@Test
	@DisplayName("Session opened updates the existing live attachment with the resolved account UUID")
	void sessionOpenedUpdatesLiveAttachmentAccountUniqueId() {
		UUID connectionUniqueId = UUID.randomUUID();
		UUID accountUniqueId = UUID.randomUUID();
		TestIdentity identity = new TestIdentity(connectionUniqueId, null, "PlayerOne");

		service.attach(connectionUniqueId, null, identity);
		service.onSessionOpened(new SessionOpenedEvent(
				connectionUniqueId,
				PipelineType.REGISTRATION,
				Session.builder()
						.uniqueId(accountUniqueId)
						.providerId("premium")
						.originalUsername(identity.getUsername())
						.effectiveUsername(identity.getUsername())
						.build()
		));

		assertEquals(accountUniqueId, identity.getAccountUniqueId());
		assertEquals(accountUniqueId, service.findByConnectionUniqueId(connectionUniqueId).orElseThrow().getAccountUniqueId());
		assertTrue(service.findByAccountUniqueId(accountUniqueId).isPresent());
	}

	@Test
	@DisplayName("Session opened does nothing when the live connection is no longer attached")
	void sessionOpenedIgnoresMissingAttachment() {
		service.onSessionOpened(new SessionOpenedEvent(
				UUID.randomUUID(),
				PipelineType.REGISTRATION,
				Session.builder()
						.uniqueId(UUID.randomUUID())
						.providerId("premium")
						.originalUsername("PlayerOne")
						.effectiveUsername("PlayerOne")
						.build()
		));

		assertTrue(service.list().isEmpty());
	}
}
