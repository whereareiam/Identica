package me.whereareiam.identica.feature.restriction.join;

import me.whereareiam.semantica.Message;
import me.whereareiam.semantica.Value;
import me.whereareiam.semantica.declaration.Default;
import me.whereareiam.semantica.declaration.Messages;

/**
 * What a restricted provider answers to joining players, and what its commands answer.
 */
@Messages("feature.join-restriction")
public interface JoinRestrictionMessages {
	/**
	 * The provider lets the player not join right now.
	 *
	 * @param providerName the provider's name
	 * @param providerId   the provider's ID
	 * @param allow        what a join has to show to be let through
	 */
	@Default({
			"{@general.header}",
			"",
			"<white>{providerName} is temporarily unavailable.</white>",
			"<white>Allowed joins currently require: <green>{allow}</green>.</white>",
			"<white>If you think this is a mistake, contact a server administrator.</white>",
			"",
			"{@general.footer}"
	})
	Message denied(String providerName, String providerId, Value allow);

	/**
	 * What a join has to show when the provider lets nobody through.
	 */
	@Default("NONE")
	Message nobody();

	/**
	 * The restriction was turned on.
	 */
	@Default("{@general.prefix}<white>Enabled provider restriction for <gold>{providerName}</gold> <gray>({providerId})</gray> with <green>{allow}</green> allowed.</white>")
	Message enabled(String providerName, String providerId, Value allow);

	/**
	 * The restriction was turned off.
	 */
	@Default("{@general.prefix}<white>Disabled provider restriction for <gold>{providerName}</gold> <gray>({providerId})</gray>.</white>")
	Message disabled(String providerName, String providerId);

	/**
	 * The restriction could not be turned on.
	 */
	@Default("{@general.prefix}<white>Could not enable provider restriction for <gray>{providerId}</gray>.</white>")
	Message enableFailed(String providerId);

	/**
	 * No loaded provider has the given ID.
	 */
	@Default("{@general.prefix}<white>Unknown provider <gray>{providerId}</gray>.</white>")
	Message providerNotFound(String providerId);

	/**
	 * The restriction of one provider.
	 */
	@Default({
			" ",
			" <green><bold>Identica</bold></green>",
			" ",
			"  <white>Provider restriction for <gold>{providerName}</gold> <gray>({providerId})</gray></white>",
			" ",
			"  <white>Runtime active:</white> <gray>{active, select, true {true} other {false}}</gray>",
			"  <white>Allow:</white> <gray>{allow}</gray>",
			" "
	})
	Message status(String providerName, String providerId, boolean active, Value allow);

	/**
	 * The restrictions of every provider.
	 *
	 * @param entries one {@link #restricted} or {@link #open} per provider
	 */
	@Default({
			" ",
			" <green><bold>Identica</bold></green>",
			" ",
			"  <white>Provider restriction status:</white>",
			"{entries}",
			" "
	})
	Message statuses(Value entries);

	/**
	 * An entry of {@link #statuses} of a provider that lets some joins through.
	 */
	@Default({
			"   <dark_gray>▪</dark_gray> <white>{providerName}:</white> {active, select, true {<green>Enabled</green>} other {<red>Disabled</red>}}",
			"     <gray>[{allow}]</gray>"
	})
	Message restricted(String providerName, String providerId, boolean active, Value allow);

	/**
	 * An entry of {@link #statuses} of a provider without anything a join could show.
	 */
	@Default("   <dark_gray>▪</dark_gray> <white>{providerName}:</white> {active, select, true {<green>Enabled</green>} other {<red>Disabled</red>}}")
	Message open(String providerName, String providerId, boolean active);

	/**
	 * No provider is loaded.
	 */
	@Default("{@general.prefix}<white>No providers available.</white>")
	Message noProviders();
}
