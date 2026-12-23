package me.whereareiam.identica.addon.social;

import me.whereareiam.identica.IdenticaAPI;
import me.whereareiam.identica.addon.social.account.AccountControl;
import me.whereareiam.identica.addon.social.account.AccountOverview;
import me.whereareiam.identica.addon.social.account.BlockStep;
import me.whereareiam.identica.addon.social.account.LoginFollower;
import me.whereareiam.identica.addon.social.action.Action;
import me.whereareiam.identica.addon.social.action.ActionStatus;
import me.whereareiam.identica.addon.social.action.ActionType;
import me.whereareiam.identica.addon.social.action.BotActions;
import me.whereareiam.identica.addon.social.command.LinkCommands;
import me.whereareiam.identica.addon.social.command.PasswordCommand;
import me.whereareiam.identica.addon.social.command.StaffCommands;
import me.whereareiam.identica.addon.social.command.UnlinkCommand;
import me.whereareiam.identica.addon.social.database.LinkCodeEntity;
import me.whereareiam.identica.addon.social.database.PasswordResetEntity;
import me.whereareiam.identica.addon.social.link.LinkListing;
import me.whereareiam.identica.addon.social.link.LinkedAction;
import me.whereareiam.identica.addon.social.link.UnlinkQuestion;
import me.whereareiam.identica.addon.social.link.Unlinking;
import me.whereareiam.identica.addon.social.link.code.CodeAnswer;
import me.whereareiam.identica.addon.social.link.code.CodeIssue;
import me.whereareiam.identica.addon.social.link.code.CodeRedemption;
import me.whereareiam.identica.addon.social.link.code.CodeWatch;
import me.whereareiam.identica.addon.social.link.code.LinkCodeStore;
import me.whereareiam.identica.addon.social.link.code.PlatformChoice;
import me.whereareiam.identica.addon.social.password.PasswordCodes;
import me.whereareiam.identica.addon.social.password.PasswordReset;
import me.whereareiam.identica.addon.social.text.SocialMessages;
import me.whereareiam.identica.addon.social.verification.LinkedMethod;
import me.whereareiam.identica.addon.social.verification.login.LoginChallenge;
import me.whereareiam.identica.addon.social.verification.login.LoginAnswers;
import me.whereareiam.identica.addon.social.verification.login.LoginQuestions;
import me.whereareiam.identica.addon.social.verification.setup.ConfirmationSwitch;
import me.whereareiam.identica.addon.social.verification.setup.LinkedEnrollment;
import me.whereareiam.identica.event.EventListener;
import me.whereareiam.identica.event.base.IdenticEvent;
import me.whereareiam.identica.event.lifecycle.IdenticaShutdownEvent;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationRecoveryCodes;
import me.whereareiam.identica.feature.verification.VerificationRegistry;
import me.whereareiam.identica.feature.verification.VerificationService;
import me.whereareiam.identica.identity.account.AccountPasswords;
import me.whereareiam.identica.identity.address.AccountAddressService;
import me.whereareiam.identica.model.CommandDefinition;
import me.whereareiam.identica.persistence.provider.ProviderLinkPersistenceService;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.type.event.EventOrder;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.time.Duration;
import java.util.EnumMap;
import java.util.Map;

/**
 * The addon on a proxy, the same on every platform: puts its parts together, and stops them with Identica.
 */
public final class SocialAddon implements EventListener {
	/** How often a proxy looks whether someone entered a code it shows. */
	private static final Duration CODE_INTERVAL = Duration.ofSeconds(1);

	private final SocialParts parts;
	private final CodeWatch codeWatch;
	private final LinkedMethod method;
	private final LoginFollower follower;
	private final Map<String, CommandDefinition> commands;
	private final BotActions actions;

	private SocialAddon(IdenticaAPI identica, Path folder) {
		parts = new SocialParts(identica, folder, this::connect);
		identica.getTextService().add("social", SocialMessages.class, folder);
		commands = parts.getFiles().commands().getCommands();

		VerificationService verification = parts.service(VerificationService.class);
		LoginQuestions questions = new LoginQuestions(parts.getNews(), parts.getNames(), parts.getClock());
		ConfirmationSwitch confirmation = new ConfirmationSwitch(parts.getConfirmation(), verification, identica.getSessionService(),
				parts.getPlayers(), parts.getPlatforms(), parts.getMessages(), parts.getButtons(), parts.getClock());
		PasswordCodes passwords = new PasswordCodes(parts.access(PasswordResetEntity.class), parts.service(AccountPasswords.class),
				parts.getConfirmation(), parts.getAttempts(), () -> parts.settings().getPasswordReset(), parts.getClock());
		Unlinking unlinking = new Unlinking(parts.getLinks(), parts.getConfirmation(), parts.getNews(), parts.getNames());
		LinkCodeStore codes = new LinkCodeStore(parts.access(LinkCodeEntity.class), parts.getClock());

		codeWatch = new CodeWatch(CODE_INTERVAL, codes, parts.getPlatforms(), parts.getPlayers(), parts.getMessages(), parts.getButtons(), parts.getLogger());
		method = method(questions);
		follower = new LoginFollower(parts.getLinks(), questions, confirmation, parts.service(AccountAddressService.class),
				parts.getNews(), parts.getNames(), parts.getLogger());
		actions = new BotActions(actions(codes, unlinking, confirmation, passwords, questions), parts.getNews()::result, parts.getLogger());

		registerCommands(codes, unlinking, confirmation, passwords);
	}

	/**
	 * Starts the addon, which stops with Identica.
	 *
	 * @param identica Identica, once it is ready
	 * @param folder the addon's data folder
	 */
	public static void start(@NotNull IdenticaAPI identica, @NotNull Path folder) {
		SocialAddon addon = new SocialAddon(identica, folder);
		identica.getPipelineExtensionRegistry().register(new BlockStep.Extension(new BlockStep(addon.parts.getLinks(), addon.parts.getPlatforms(), addon.parts.getMessages())));
		addon.parts.service(VerificationRegistry.class).register(addon.method);
		identica.getEventManager().register(addon.follower);
		identica.getEventManager().register(addon);
		identica.getReloadables().register(addon.parts.getFiles());
		addon.connect();
	}

	/**
	 * Ends what the addon runs by itself, while Identica's database and texts still work. What it registered goes with
	 * Identica.
	 *
	 * @param event Identica stops
	 */
	@IdenticEvent(EventOrder.LOWEST)
	public void onShutdown(@NotNull IdenticaShutdownEvent event) {
		parts.getPlatforms().close();
		codeWatch.close();
	}

	private void connect() {
		parts.getPlatforms().connect(parts.settings().getPlatforms(), actions);
	}

	private LinkedMethod method(LoginQuestions questions) {
		VerificationRecoveryCodes recoveryCodes = parts.service(VerificationRecoveryCodes.class);
		LinkedEnrollment enrollment = new LinkedEnrollment(parts.getLinks(), parts.getPlatforms(), recoveryCodes, parts.getMessages());
		LoginChallenge challenge = new LoginChallenge(parts.getLinks(), questions, parts.getAttempts(), recoveryCodes,
				parts.getPlatforms(), parts.getMessages(), parts.getButtons(), parts.getIdentica().getIdentityService());

		return new LinkedMethod(enrollment, challenge);
	}

	private Map<ActionType, Action> actions(
			LinkCodeStore codes,
			Unlinking unlinking,
			ConfirmationSwitch confirmation,
			PasswordCodes passwords,
			LoginQuestions questions
	) {
		IdenticaAPI identica = parts.getIdentica();
		VerificationService verification = parts.service(VerificationService.class);
		AccountControl control = new AccountControl(parts.getLinks(), parts.getPlayers(), parts.getPlatforms(), parts.getMessages(), parts.getClock());
		LoginAnswers answers = new LoginAnswers(questions, identica.getIdentityService(), verification, parts.getPlatforms(), parts.getMessages(), parts.getButtons());

		Map<ActionType, Action> actions = new EnumMap<>(ActionType.class);
		actions.put(ActionType.REDEEM_CODE, new CodeRedemption(codes, parts.getLinks(), parts.getAttempts(), parts.getNames(),
				() -> parts.settings().getLink().getAccountsPerMember()));
		actions.put(ActionType.SHOW_ACCOUNTS, new AccountOverview(parts.getLinks(), identica.getAccountService(), parts.getPlayers(),
				identica.getSessionService(), parts.getConfirmation(), verification, parts.service(ProviderLinkPersistenceService.class), passwords));
		actions.put(ActionType.LIST_LINKS, new LinkListing(parts.getLinks(), parts.getNames()));
		actions.put(ActionType.ANSWER_LOGIN, answers::answer);
		actions.put(ActionType.LOGIN_UNDELIVERED, answers::undelivered);
		actions.put(ActionType.KICK, onLink((link, message) -> control.kick(link)));
		actions.put(ActionType.BLOCK, onLink((link, message) -> control.block(link)));
		actions.put(ActionType.UNBLOCK, onLink((link, message) -> control.unblock(link)));
		actions.put(ActionType.UNLINK, onLink((link, message) ->
				(unlinking.remove(link) ? ActionStatus.OK : ActionStatus.CONFIRMATION_ON).result()));
		actions.put(ActionType.SET_NOTICES, onLink((link, message) -> {
			if (message.getOn() == null) return ActionStatus.FAILED.result();

			parts.getLinks().setNotices(link.getUniqueId(), message.getOn());
			return ActionStatus.OK.result();
		}));
		actions.put(ActionType.SET_CONFIRMATION, onLink(confirmation::request));
		actions.put(ActionType.RESET_PASSWORD, onLink((link, message) -> passwords.issue(link)));

		return actions;
	}

	private Action onLink(LinkedAction.OnLink action) {
		return new LinkedAction(parts.getLinks(), action);
	}

	private UnlinkCommand unlinkCommand(Unlinking unlinking) {
		UnlinkQuestion question = new UnlinkQuestion(parts.getLinks(), unlinking, parts.getPlatforms(), parts.getMessages(), parts.getButtons(), parts.getClock());

		return new UnlinkCommand(question, parts.service(VerificationService.class), parts.getIdentica().getSessionService(),
				parts.service(SessionMessages.class), parts.service(VerificationMessages.class));
	}

	private void registerCommands(LinkCodeStore codes, Unlinking unlinking, ConfirmationSwitch confirmation, PasswordCodes passwords) {
		SocialMessages messages = parts.getMessages();
		CodeIssue issue = new CodeIssue(messages, parts.getLinks(), codes, codeWatch, parts.getPlatforms(),
				() -> parts.settings().getLink().lifetime(), parts.getClock());
		PlatformChoice choice = new PlatformChoice(parts.getPlatforms(), issue, messages, parts.getButtons());
		CodeAnswer answer = new CodeAnswer(messages, parts.getLinks(), codes, parts.getNews(), parts.getNames(), parts.getPlatforms(),
				() -> parts.settings().getLink().getAccountsPerMember(), parts.getClock());
		PasswordReset reset = new PasswordReset(passwords, parts.service(AccountPasswords.class), parts.getConfirmation(),
				parts.service(VerificationRecoveryCodes.class), parts.getAttempts(), messages, parts.getButtons());

		parts.getIdentica().getCommandService().registerCommandInstances(
				commands,
				new LinkCommands(parts.getPlayers(), choice, answer, confirmation),
				unlinkCommand(unlinking),
				new PasswordCommand(reset, parts.getIdentica().getAccountService(), messages),
				new StaffCommands(parts.getIdentica().getAccountService(), parts.getLinks(), unlinking, messages)
		);
	}
}
