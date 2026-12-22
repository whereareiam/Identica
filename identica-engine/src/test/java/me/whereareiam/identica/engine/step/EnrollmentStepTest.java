package me.whereareiam.identica.engine.step;

import me.whereareiam.identica.common.config.defaults.EngineDefaults;
import me.whereareiam.identica.common.provider.selection.DefaultProviderSelector;
import me.whereareiam.identica.common.provider.selection.ProviderClaimRanking;
import me.whereareiam.identica.engine.pipeline.scenario.shared.group.journey.option.JourneyOptions;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.pipeline.scenario.registration.EnrollmentOptionsEvent;
import me.whereareiam.identica.identity.actor.ConnectionIdentity;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.model.config.provider.Providers;
import me.whereareiam.identica.model.pipeline.journey.ProviderMethod;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.model.provider.InternalProvider;
import me.whereareiam.identica.model.provider.ProviderDescriptor;
import me.whereareiam.identica.model.provider.selection.ProviderClaim;
import me.whereareiam.identica.model.provider.selection.ProviderSelection;
import me.whereareiam.identica.model.registration.RegistrationContext;
import me.whereareiam.identica.pipeline.journey.registry.type.AuthenticationJourneyRegistry;
import me.whereareiam.identica.pipeline.journey.registry.type.MigrationJourneyRegistry;
import me.whereareiam.identica.pipeline.journey.registry.type.RegistrationJourneyRegistry;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.provider.ProviderManager;
import me.whereareiam.identica.provider.ProviderOperations;
import me.whereareiam.identica.text.GeneratedProviderChoiceMessages;
import me.whereareiam.identica.text.ProviderChoiceMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.identica.type.pipeline.journey.JourneyChoice;
import me.whereareiam.identica.type.provider.ProviderClaimOrigin;
import me.whereareiam.identica.type.provider.ProviderState;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;

@ExtendWith(MockitoExtension.class)
@DisplayName("Enrollment Step")
class EnrollmentStepTest {
	@Mock
	private ProviderOperations providerOperations;
	@Mock
	private EventManager eventManager;
	@Mock
	private ProviderManager providerManager;
	@Mock(strictness = Mock.Strictness.LENIENT)
	private PromptService prompts;
	@Mock(strictness = Mock.Strictness.LENIENT)
	private RegistrationJourneyRegistry registrationJourneyRegistry;

	private final ProviderChoiceMessages messages = new GeneratedProviderChoiceMessages();

	@BeforeEach
	void answerWithTheEnrollCommand() {
		when(prompts.answer(any(), any())).thenAnswer(call ->
				Optional.of("identica enroll " + call.<Map<String, String>>getArgument(1).get("option")));
	}

	@BeforeEach
	void enableProviders() {
		lenient().when(providerManager.getProviders()).thenReturn(List.of(
				provider("alpha", "Alpha"),
				provider("beta", "Beta"),
				provider("gamma", "Gamma")
		));
	}

	@DisplayName("Picks the only option without asking")
	@Test
	void picksTheOnlyOptionWithoutAsking() {
		RegistrationContext context = context();
		offer("alpha");

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(StepResult.StepStatus.COMPLETE, result.getStatus());
		assertEquals(List.of(), result.getMessages());
		assertEquals(context, result.getUpdatedContext());
		assertNotNull(context.getProvider());
		assertEquals("alpha", context.getProvider().getProviderId());
		assertEquals("PlayerOne", context.getProvider().getProviderUsername());
		verify(eventManager).call(any());
	}

	@DisplayName("Leaves the options to the journey when Identica picks")
	@Test
	void leavesTheOptionsToTheJourneyWhenAutomatic() {
		RegistrationContext context = context();

		StepResult result = run(step(settings(JourneyChoice.AUTOMATIC)), context);

		assertEquals(StepResult.StepStatus.CONTINUE, result.getStatus());
		assertNull(context.getProvider());
		verify(eventManager, never()).call(any());
	}

	@DisplayName("Asks the player when more than one option is available")
	@Test
	void asksWhenSeveralOptionsRemain() {
		RegistrationContext context = context();
		offer("alpha", "beta");

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertNotNull(result.getPrompt());
		assertEquals("identica:provider-choice", result.getPrompt().getId());
		assertEquals("enroll", result.getPrompt().getCommand());
		assertEquals(List.of("alpha", "beta"), offeredOptions(result));
		assertEquals(List.of(messages.choice(Value.joined(List.of(
				picks("alpha", messages.plainOption(Value.text("alpha"))),
				Value.text("\n"),
				picks("beta", messages.plainOption(Value.text("beta")))
		)))), result.getMessages());
		assertNull(context.getProvider());
		verify(eventManager).call(any());
	}

	@DisplayName("Offers each method of a provider that has several as an option of its own")
	@Test
	void offersEachMethodOfAProviderWithSeveral() {
		RegistrationContext context = context();
		offer("alpha", "beta");
		when(registrationJourneyRegistry.methods("beta")).thenReturn(List.of(method("beta", "quick"), method("beta", "guided")));

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(List.of("alpha", "beta:quick", "beta:guided"), offeredOptions(result));
		assertEquals(List.of("alpha", "beta:quick", "beta:guided"), pickedOptions(result));
	}

	@DisplayName("Names a method by its label and describes an option by its method, else by its provider")
	@Test
	void namesAndDescribesTheOptions() {
		RegistrationContext context = context();
		Message quick = Message.of("test.quick");
		Message quickDescription = Message.of("test.quick-description");
		Message provider = Message.of("test.beta-description");
		offer("beta");
		when(providerOperations.displayProviderName("beta")).thenReturn("Beta");
		when(providerOperations.describeProvider("beta")).thenReturn(provider);
		when(registrationJourneyRegistry.methods("beta")).thenReturn(List.of(
				method("beta", "quick").toBuilder().label(quick).description(quickDescription).build(),
				method("beta", "guided")
		));

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(List.of(messages.choice(Value.joined(List.of(
				picks("beta:quick", messages.option(Value.nested(quick), quickDescription)),
				Value.text("\n"),
				picks("beta:guided", messages.option(Value.text("Beta"), provider))
		)))), result.getMessages());
	}

	@DisplayName("Lists the options without a click while the command that picks one is disabled")
	@Test
	void listsTheOptionsWithoutAClickWhileTheCommandIsDisabled() {
		RegistrationContext context = context();
		offer("alpha", "beta");
		doReturn(Optional.empty()).when(prompts).answer(any(), any());

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(List.of("alpha", "beta"), offeredOptions(result));
		assertEquals(List.of(), pickedOptions(result));
	}

	@DisplayName("Fails with the empty-choice message when an addon takes every option away")
	@Test
	void failsWhenNoOptionIsLeft() {
		RegistrationContext context = context();
		offer("alpha", "beta");
		doAnswer(call -> {
			call.<EnrollmentOptionsEvent>getArgument(0).setEntries(List.of());
			return null;
		}).when(eventManager).call(any(EnrollmentOptionsEvent.class));

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(StepResult.StepStatus.FAILED, result.getStatus());
		assertEquals(List.of(messages.empty()), result.getMessages());
	}

	@DisplayName("Asks only among the methods of the provider its hostname selected")
	@Test
	void asksAmongTheMethodsOfTheEntrypointProvider() {
		RegistrationContext context = context(ProviderClaim.of("beta", ProviderClaimOrigin.HOSTNAME));
		offer("alpha", "beta");
		when(registrationJourneyRegistry.methods("beta")).thenReturn(List.of(method("beta", "quick"), method("beta", "guided")));

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertEquals(List.of("beta:quick", "beta:guided"), offeredOptions(result));
		assertEquals(List.of("beta:quick", "beta:guided"), pickedOptions(result));
	}

	@DisplayName("Skips the choice for an offered provider its hostname selected")
	@Test
	void skipsTheChoiceForAnOfferedEntrypointProvider() {
		RegistrationContext context = context(ProviderClaim.of("beta", ProviderClaimOrigin.HOSTNAME));
		offer("alpha", "beta");

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(StepResult.StepStatus.COMPLETE, result.getStatus());
		assertEquals("beta", context.getProvider().getProviderId());
	}

	@DisplayName("Skips the choice for an offered provider whose verified subject is linked to an account")
	@Test
	void skipsTheChoiceForAnOfferedLinkedProvider() {
		RegistrationContext context = context(
				ProviderClaim.of("alpha", ProviderClaimOrigin.HOSTNAME),
				ProviderClaim.of("beta", ProviderClaimOrigin.ACCOUNT_LINK)
		);
		offer("alpha", "beta");

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(StepResult.StepStatus.COMPLETE, result.getStatus());
		assertEquals("beta", context.getProvider().getProviderId());
	}

	@DisplayName("Shows the choice when the hostname selected a provider that is not offered")
	@Test
	void showsTheChoiceWhenTheEntrypointProviderIsNotOffered() {
		RegistrationContext context = context(ProviderClaim.of("gamma", ProviderClaimOrigin.HOSTNAME));
		offer("alpha", "beta");

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertNull(context.getProvider());
	}

	@DisplayName("Shows the choice when only a claim weaker than a hostname selects a provider")
	@Test
	void showsTheChoiceForAWeakerClaim() {
		RegistrationContext context = context(
				ProviderClaim.verified("alpha", "alpha-proof"),
				ProviderClaim.of("beta", ProviderClaimOrigin.DISCOVERY)
		);
		offer("alpha", "beta");

		StepResult result = run(step(settings(JourneyChoice.PROMPTED)), context);

		assertEquals(StepResult.StepStatus.WAITING, result.getStatus());
		assertNull(context.getProvider());
	}

	private static Value picks(String optionId, Message shown) {
		return Value.linked(Value.nested(shown), Value.Link.runCommand("/identica enroll " + optionId));
	}

	/** The options the prompt accepts as an answer. */
	private static List<String> offeredOptions(StepResult result) {
		return result.getPrompt().getFields().getFirst().getOptions().stream()
				.map(Prompt.Option::getValue)
				.toList();
	}

	/** The options a click in the shown list picks. */
	private static List<String> pickedOptions(StepResult result) {
		Value.Joined lines = (Value.Joined) result.getMessages().getFirst().getValues().get("options");

		return lines.values().stream()
				.filter(Value.Linked.class::isInstance)
				.map(line -> ((Value.Linked) line).link().target().replace("/identica enroll ", ""))
				.toList();
	}

	private void offer(String... providerIds) {
		List<InternalProvider> providers = Arrays.stream(providerIds)
				.map(id -> provider(id, id.toUpperCase(Locale.ROOT)))
				.toList();
		when(providerOperations.eligibleProviders(any(), eq(PipelineType.REGISTRATION)))
				.thenReturn(providers);
	}

	private StepResult run(EnrollmentStep step, RegistrationContext context) {
		PipelineState state = PipelineState.initial();
		state.setPipelineType(PipelineType.REGISTRATION);
		state.setScenario(context);

		return step.execute(context, state).join();
	}

	private EnrollmentStep step(Engine settings) {
		DefaultProviderSelector selector = new DefaultProviderSelector(new ProviderClaimRanking(providerManager));
		JourneyOptions options = new JourneyOptions(
				providerOperations,
				selector,
				() -> mock(AuthenticationJourneyRegistry.class),
				() -> registrationJourneyRegistry,
				() -> mock(MigrationJourneyRegistry.class),
				Providers::new
		);

		return new EnrollmentStep(
				options,
				providerOperations,
				() -> settings,
				messages,
				prompts,
				eventManager,
				selector
		);
	}

	private ProviderMethod method(String providerId, String name) {
		return ProviderMethod.builder()
				.providerId(providerId)
				.name(name)
				.scenario(PipelineType.REGISTRATION)
				.build();
	}

	private RegistrationContext context(ProviderClaim... claims) {
		RegistrationContext context = context();
		context.setSelection(new DefaultProviderSelector(new ProviderClaimRanking(providerManager))
				.claim(ProviderSelection.empty(), List.of(claims)));
		return context;
	}

	private Engine settings(JourneyChoice choice) {
		Engine settings = new EngineDefaults().supply(new Engine());
		settings.getScenarios().getRegistration().setChoice(choice);
		return settings;
	}

	private RegistrationContext context() {
		return RegistrationContext.builder()
				.connectionUniqueId(UUID.randomUUID())
				.identity(new ConnectionIdentity(UUID.randomUUID(), "PlayerOne", "127.0.0.1"))
				.build();
	}

	private InternalProvider provider(String providerId, String providerName) {
		ProviderDescriptor descriptor = new ProviderDescriptor();
		descriptor.setId(providerId);
		descriptor.setName(providerName);
		descriptor.setVersion("1.0.0");
		descriptor.setMain("example.Main");
		descriptor.setSupportedPlatforms(List.of("velocity"));

		return InternalProvider.builder()
				.descriptor(descriptor)
				.state(ProviderState.ENABLED)
				.build();
	}
}
