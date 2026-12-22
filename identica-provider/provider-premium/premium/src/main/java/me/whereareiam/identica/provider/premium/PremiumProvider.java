package me.whereareiam.identica.provider.premium;

import com.google.inject.Inject;
import com.google.inject.Module;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.pipeline.completion.extension.CompletionExtensionRegistry;
import me.whereareiam.identica.pipeline.extension.PipelineExtensionRegistry;
import me.whereareiam.identica.provider.IdenticaProvider;
import me.whereareiam.identica.provider.ProviderPlatformExtension;
import me.whereareiam.identica.provider.premium.command.CommandRegistrar;
import me.whereareiam.identica.provider.premium.completion.PremiumCompletionExtension;
import me.whereareiam.identica.provider.premium.completion.PremiumCompletionStep;
import me.whereareiam.identica.provider.premium.pipeline.PremiumPipelineExtension;
import me.whereareiam.identica.provider.premium.pipeline.step.shared.FinalizeProfileStep;
import me.whereareiam.identica.provider.premium.pipeline.step.shared.OfflineCheckStep;
import me.whereareiam.identica.provider.premium.pipeline.step.shared.ProfilePresenceStep;
import me.whereareiam.identica.provider.premium.pipeline.step.type.authentication.PremiumRecognitionStep;
import me.whereareiam.identica.provider.premium.pipeline.step.type.authentication.PremiumVerificationStep;
import me.whereareiam.identica.provider.premium.pipeline.step.type.migration.PremiumMigrationCompleteStep;
import me.whereareiam.identica.provider.premium.platform.bungeecord.PremiumBungeeCordExtension;
import me.whereareiam.identica.provider.premium.platform.velocity.PremiumVelocityExtension;
import me.whereareiam.identica.provider.premium.resolver.PremiumDetector;
import me.whereareiam.identica.text.EarlierTexts;
import me.whereareiam.identica.text.TextService;
import me.whereareiam.identica.type.provider.ProviderGuarantee;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@NoArgsConstructor
@SuppressWarnings("unused")
@AllArgsConstructor(onConstructor_ = @Inject)
public class PremiumProvider extends IdenticaProvider {
	private CommandRegistrar commandRegistrar;
	private PipelineExtensionRegistry pipelineExtensionRegistry;
	private CompletionExtensionRegistry completionExtensionRegistry;
	private PremiumDetector detector;
	private TextService textService;
	private PremiumMessages messages;

	// Steps
	private ProfilePresenceStep profilePresenceStep;
	private OfflineCheckStep offlineCheckStep;
	private FinalizeProfileStep finalizeProfileStep;
	private PremiumMigrationCompleteStep premiumMigrationCompleteStep;
	private PremiumRecognitionStep premiumRecognitionStep;
	private PremiumVerificationStep premiumVerificationStep;
	private PremiumCompletionStep premiumCompletionStep;

	private final List<TextService.TextSource> texts = new ArrayList<>();

	@Override
	public @NotNull List<Module> modules() {
		return List.of(new PremiumModule());
	}

	@Override
	public @NotNull Set<ProviderGuarantee> guarantees() {
		return java.util.Set.of(ProviderGuarantee.OWNED_USERNAME);
	}

	@Override
	public @NotNull Set<String> supportedFeatures() {
		return Set.of("verification", "recognition", "restriction", "restriction-join", "sentinel");
	}

	@Override
	public @NotNull List<Class<? extends ProviderPlatformExtension>> platformExtensions() {
		return List.of(
				PremiumBungeeCordExtension.class,
				PremiumVelocityExtension.class
		);
	}

	@Override
	public @NotNull Optional<EarlierTexts> earlierTexts() {
		return Optional.of(EarlierTexts.beside(PremiumProvider.class));
	}

	@Override
	public @NotNull Message description() {
		return messages.description();
	}

	@Override
	public void onEnable() {
		detector.warnAboutUnreachableMethods();
		texts.add(textService.add(PremiumConstants.PROVIDER_ID, PremiumMessages.class, workingPath));
		commandRegistrar.registerCommands();
		pipelineExtensionRegistry.register(new PremiumPipelineExtension(
				descriptor.getId(),
				profilePresenceStep,
				offlineCheckStep,
				finalizeProfileStep,
				premiumMigrationCompleteStep,
				premiumRecognitionStep,
				premiumVerificationStep
		));
		completionExtensionRegistry.register(new PremiumCompletionExtension(
				descriptor.getId(),
				premiumCompletionStep
		));
		if (platformExtension != null)
			platformExtension.onEnable();
	}

	@Override
	public void onDisable() {
		if (platformExtension != null) platformExtension.onDisable();
		pipelineExtensionRegistry.unregister(PremiumPipelineExtension.extensionIdFor(descriptor.getId()));
		completionExtensionRegistry.unregister(PremiumCompletionExtension.extensionIdFor(descriptor.getId()));
		texts.forEach(TextService.TextSource::close);
		texts.clear();
	}
}
