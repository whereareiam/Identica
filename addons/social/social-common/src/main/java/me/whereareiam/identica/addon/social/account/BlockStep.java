package me.whereareiam.identica.addon.social.account;

import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.addon.social.connection.platform.Platforms;
import me.whereareiam.identica.addon.social.database.LinkEntity;
import me.whereareiam.identica.addon.social.link.LinkStore;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.extension.PipelineExtension;
import me.whereareiam.identica.pipeline.extension.PipelineExtensionBuilder;
import me.whereareiam.identica.pipeline.journey.step.Step;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.identica.type.pipeline.journey.StageType;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Turns away logins to a blocked account. It runs before the player is asked for anything, and again before the login
 * ends, for an account that is blocked while someone is logging in to it.
 */
@RequiredArgsConstructor
public final class BlockStep implements Step {
	private final @NotNull LinkStore links;
	private final @NotNull Platforms platforms;
	private final @NotNull SocialMessages messages;

	@Override
	public @NotNull String getName() {
		return "social-block";
	}

	@Override
	public int order() {
		return Integer.MIN_VALUE;
	}

	@Override
	public @NotNull CompletableFuture<StepResult> execute(@NotNull ScenarioContext context) {
		UUID account = context.getAccountUniqueId();
		Optional<LinkEntity> blocked = Optional.ofNullable(account).flatMap(links::find).filter(link -> link.getBlockedAt() != null);

		return CompletableFuture.completedFuture(blocked
				.map(link -> StepResult.denied(messages.block().screen(platforms.nameOf(link.getPlatform()))))
				.orElseGet(() -> StepResult.proceed(context)));
	}

	/**
	 * Puts the step where every login passes.
	 */
	@RequiredArgsConstructor
	public static final class Extension implements PipelineExtension {
		private final @NotNull BlockStep step;

		@Override
		public @NotNull String id() {
			return "social";
		}

		@Override
		public void apply(@NotNull PipelineExtensionBuilder builder) {
			for (PipelineType pipeline : List.of(PipelineType.AUTHENTICATION, PipelineType.MIGRATION))
				for (StageType stage : List.of(StageType.PRE, StageType.END)) builder.registerStep(pipeline, null, stage, step);
		}
	}
}
