package me.whereareiam.identica.text;

import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * Why an authentication, a registration or a migration cannot go on. Each text takes the scenario it happened in, so a
 * translation can word one differently for each with {@code {scenario, select, REGISTRATION {...} other {...}}}.
 */
@Messages("scenarios")
public interface ScenarioMessages {
	/**
	 * The player took too long.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Your time for {scenario, select, REGISTRATION {registration} MIGRATION {migration} other {authentication}} ran out.</white>",
			"<white>Reconnect to try again.</white>",
			"",
			"{@messages.footer}"
	})
	Message expired(PipelineType scenario);

	/**
	 * The scenario could not be completed.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>{scenario, select, REGISTRATION {Registration} MIGRATION {Migration} other {Authentication}} could not be completed.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message failed(PipelineType scenario);

	/**
	 * The scenario ended without completing.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>{scenario, select, REGISTRATION {Registration} MIGRATION {Migration} other {Authentication}} pipeline incomplete.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message noCompletion(PipelineType scenario);

	/**
	 * Preparing the connection left nothing to go on with.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Connection setup did not produce a context.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message contextMissing(PipelineType scenario);

	/**
	 * Finishing the scenario gave no result.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Finalization did not return a result.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message finalizeMissing(PipelineType scenario);

	/**
	 * Finding out who the player is gave no result.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>{scenario, select, REGISTRATION {Registration} MIGRATION {Migration} other {Authentication}} journey could not continue.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message identityMissing(PipelineType scenario);

	/**
	 * The provider gave no profile.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Unable to load provider profile.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message profileMissing(PipelineType scenario);

	/**
	 * The account was not found.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Account data is missing.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message accountMissing(PipelineType scenario);

	/**
	 * The provider could not be checked.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Unable to validate provider.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message providerValidationMissing(PipelineType scenario);

	/**
	 * The provider could not be linked to the account.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Unable to link provider.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message providerLinkMissing(PipelineType scenario);

	/**
	 * The account could not be reviewed.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Unable to review account.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message accountReviewMissing(PipelineType scenario);

	/**
	 * Whether the account is new could not be decided.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Unable to verify account status.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message newAccountMissing(PipelineType scenario);

	/**
	 * The account could not be created.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Unable to create account.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message accountCreationMissing(PipelineType scenario);

	/**
	 * The session step gave no result.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>{scenario, select, REGISTRATION {Registration} MIGRATION {Migration} other {Authentication}} journey could not continue.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message sessionMissing(PipelineType scenario);

	/**
	 * No session was built.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Unable to build a session.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message sessionBuildMissing(PipelineType scenario);

	/**
	 * The journey gave no result.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Journey did not return a result.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message journeyResultMissing(PipelineType scenario);

	/**
	 * The journey had nothing to start from.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Journey could not start.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message journeyContextMissing(PipelineType scenario);

	/**
	 * No journey was planned.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Journey could not start.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message journeyPlanMissing(PipelineType scenario);

	/**
	 * A stage that has to complete did not.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Journey stage pipeline incomplete.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message stageIncomplete(PipelineType scenario);

	/**
	 * A step gave no result.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>Journey step returned no status.</white>",
			"<white>Please contact a server administrator.</white>",
			"",
			"{@messages.footer}"
	})
	Message stepWithoutStatus(PipelineType scenario);

	/**
	 * Checking the policies gave no result.
	 */
	@Default({
			"{@messages.header}",
			"",
			"<white>{scenario, select, REGISTRATION {Registration} MIGRATION {Migration} other {Authentication}} journey could not continue.</white>",
			"<white>Policy stage did not return a result.</white>",
			"",
			"{@messages.footer}"
	})
	Message policyMissing(PipelineType scenario);

	/**
	 * The server the scenario sends the player to does not exist. The text for any connection is shown unless this one
	 * says something else.
	 */
	@Default("{@connection.missing-server}")
	Message missingServer(PipelineType scenario);
}
