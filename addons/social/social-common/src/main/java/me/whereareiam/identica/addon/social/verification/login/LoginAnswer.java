package me.whereareiam.identica.addon.social.verification.login;

import me.whereareiam.identica.feature.verification.VerificationInteraction;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * What a member answered to the question whether a login is theirs.
 *
 * @param subjectUniqueId the account that logs in
 * @param question the question's id, so that the answer fits only this login
 * @param allowed whether the login is theirs
 */
public record LoginAnswer(@NotNull UUID subjectUniqueId, @NotNull String question, boolean allowed) implements VerificationInteraction {
}
