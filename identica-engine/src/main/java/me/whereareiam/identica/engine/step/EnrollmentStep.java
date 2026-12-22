package me.whereareiam.identica.engine.step;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import me.whereareiam.identica.engine.pipeline.scenario.shared.group.journey.option.JourneyOption;
import me.whereareiam.identica.engine.pipeline.scenario.shared.group.journey.option.JourneyOptions;
import me.whereareiam.identica.event.EventManager;
import me.whereareiam.identica.event.pipeline.scenario.registration.EnrollmentOptionsEvent;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.model.auth.EnrollmentEntry;
import me.whereareiam.identica.model.config.Engine;
import me.whereareiam.identica.model.pipeline.journey.JourneyOverrideItem;
import me.whereareiam.identica.model.pipeline.journey.ProviderMethod;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.model.prompt.Prompt;
import me.whereareiam.identica.model.provider.ProviderContext;
import me.whereareiam.identica.model.provider.selection.ProviderClaim;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.journey.step.AbstractStep;
import me.whereareiam.identica.pipeline.journey.step.StatefulStep;
import me.whereareiam.identica.pipeline.state.PipelineState;
import me.whereareiam.identica.prompt.PromptService;
import me.whereareiam.identica.provider.ProviderOperations;
import me.whereareiam.identica.provider.selection.ProviderSelector;
import me.whereareiam.identica.text.ProviderChoiceMessages;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.identica.type.pipeline.journey.JourneyChoice;
import me.whereareiam.identica.type.provider.ProviderClaimOrigin;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Lets the player pick how a scenario gets done when its {@code choice} is {@link JourneyChoice#PROMPTED}: one option per
 * provider, or per method of a provider that offers several. The player is not asked when the selection already
 * settled the provider, such as by hostname or a linked account, and that provider has one option left, or when
 * there is only one option. With {@link JourneyChoice#AUTOMATIC} the step does nothing: the journey tries the options
 * in their order.
 */
@Singleton
public class EnrollmentStep extends AbstractStep implements StatefulStep {
	private static final String PROMPT = "identica:provider-choice";
	private static final String OPTION = "option";

	private final JourneyOptions journeyOptions;
	private final ProviderOperations providerOperations;
	private final Provider<Engine> engineProvider;
	private final ProviderChoiceMessages messages;
	private final PromptService prompts;
	private final EventManager eventManager;
	private final ProviderSelector providerSelector;

	@Inject
	public EnrollmentStep(
			JourneyOptions journeyOptions,
			ProviderOperations providerOperations,
			Provider<Engine> engineProvider,
			ProviderChoiceMessages messages,
			PromptService prompts,
			EventManager eventManager,
			ProviderSelector providerSelector
	) {
		super("enrollment");
		this.journeyOptions = journeyOptions;
		this.providerOperations = providerOperations;
		this.engineProvider = engineProvider;
		this.messages = messages;
		this.prompts = prompts;
		this.eventManager = eventManager;
		this.providerSelector = providerSelector;
	}

	@Override
	public @NotNull CompletableFuture<StepResult> execute(@NotNull ScenarioContext context, @NotNull PipelineState state) {
		PipelineType pipelineType = state.getPipelineType();
		if (pipelineType == null || choice(pipelineType) != JourneyChoice.PROMPTED)
			return CompletableFuture.completedFuture(StepResult.proceed(context));

		List<JourneyOption> options = journeyOptions.resolve(
				context,
				pipelineType,
				state.get(JourneyOverrideItem.KEY).orElse(null)
		);
		if (options.isEmpty())
			return CompletableFuture.completedFuture(StepResult.failed(messages.empty()));

		List<EnrollmentEntry> entries = settledEntries(context, buildEntries(options));
		EnrollmentOptionsEvent optionsEvent = new EnrollmentOptionsEvent(context, entries);
		eventManager.call(optionsEvent);
		entries = optionsEvent.getEntries();

		if (entries.isEmpty())
			return CompletableFuture.completedFuture(StepResult.failed(messages.empty()));

		if (entries.size() == 1) {
			EnrollmentEntry only = entries.getFirst();
			Logger.debug("Enrollment skipped the choice username=%s option=%s", context.getUsername(), only.getOptionId());
			runOption(context, only.getProviderId(), only.getMethod());
			return CompletableFuture.completedFuture(StepResult.complete(context));
		}

		return CompletableFuture.completedFuture(ask(entries));
	}

	private @NotNull JourneyChoice choice(@NotNull PipelineType pipelineType) {
		Engine.Scenarios scenarios = engineProvider.get().getScenarios();
		Engine.Scenario scenario = switch (pipelineType) {
			case REGISTRATION -> scenarios.getRegistration();
			case MIGRATION -> scenarios.getMigration();
			case AUTHENTICATION -> scenarios.getAuthentication();
		};

		return scenario.getChoice();
	}

	/**
	 * Keeps the options of the provider the selection already settled with its hostname or a stronger claim, such as
	 * a verified subject already linked to an account. The player is not asked to choose the provider again, only
	 * among its methods.
	 */
	private @NotNull List<EnrollmentEntry> settledEntries(
			@NotNull ScenarioContext context,
			@NotNull List<EnrollmentEntry> entries
	) {
		List<String> offered = entries.stream().map(EnrollmentEntry::getProviderId).distinct().toList();
		ProviderClaim winner = providerSelector.winner(context.getSelection(), offered);
		if (winner == null || !providerSelector.isAtLeast(winner.getOrigin(), ProviderClaimOrigin.HOSTNAME)) return entries;

		Logger.debug("Enrollment kept the options of the settled provider username=%s provider=%s origin=%s",
				context.getUsername(),
				winner.getProviderId(),
				winner.getOrigin());
		return entries.stream()
				.filter(entry -> entry.getProviderId().equalsIgnoreCase(winner.getProviderId()))
				.toList();
	}

	private void runOption(@NotNull ScenarioContext context, @NotNull String providerId, @Nullable String method) {
		ProviderContext provider = context.getProvider();
		String username = context.getUsername() != null ? context.getUsername() : "";
		if (provider == null) {
			provider = ProviderContext.of(providerId, null, username);
			context.setProvider(provider);
		} else {
			provider.setProviderId(providerId);
			if (provider.getProviderUsername().isBlank())
				provider.setProviderUsername(username);
		}

		if (provider != null)
			provider.setMethod(method);
	}

	private @NotNull List<EnrollmentEntry> buildEntries(@NotNull List<JourneyOption> options) {
		Map<String, Long> optionsPerProvider = options.stream()
				.collect(Collectors.groupingBy(option -> option.getProviderId().toLowerCase(Locale.ROOT), Collectors.counting()));

		List<EnrollmentEntry> entries = new ArrayList<>();
		for (JourneyOption option : options) {
			String providerId = option.getProviderId();
			// A provider with one option is answered by its ID alone.
			boolean namesMethod = optionsPerProvider.get(providerId.toLowerCase(Locale.ROOT)) > 1;
			String name = providerOperations.displayProviderName(providerId);
			if (name == null || name.isBlank())
				name = providerId;

			ProviderMethod method = option.getMethod();
			Message description = method != null ? method.getDescription() : null;
			if (description == null) description = providerOperations.describeProvider(providerId);

			entries.add(EnrollmentEntry.builder()
					.providerId(providerId)
					.providerName(name)
					.description(description)
					.method(namesMethod ? option.methodName() : null)
					.methodName(namesMethod ? method.getLabel() : null)
					.build());
		}
		return entries;
	}

	private @NotNull StepResult ask(@NotNull List<EnrollmentEntry> entries) {
		Prompt prompt = Prompt.builder()
				.id(PROMPT)
				.field(Prompt.Field.choice(OPTION, entries.stream()
						.map(entry -> new Prompt.Option(entry.getOptionId(), name(entry)))
						.toList()))
				.command("enroll")
				.build();

		List<Value> lines = new ArrayList<>();
		for (EnrollmentEntry entry : entries) {
			if (!lines.isEmpty()) lines.add(Value.text("\n"));
			lines.add(line(prompt, entry));
		}

		return StepResult.waiting(prompt, messages.choice(Value.joined(lines)));
	}

	private @NotNull Value line(@NotNull Prompt prompt, @NotNull EnrollmentEntry entry) {
		Message description = entry.getDescription();
		Value shown = Value.nested(description != null
				? messages.option(name(entry), description)
				: messages.plainOption(name(entry)));

		return prompts.answer(prompt, Map.of(OPTION, entry.getOptionId()))
				.<Value>map(command -> Value.linked(shown, Value.Link.runCommand("/" + command)))
				.orElse(shown);
	}

	private static @NotNull Value name(@NotNull EnrollmentEntry entry) {
		Message methodName = entry.getMethodName();

		return methodName != null ? Value.nested(methodName) : Value.text(entry.getProviderName());
	}
}
