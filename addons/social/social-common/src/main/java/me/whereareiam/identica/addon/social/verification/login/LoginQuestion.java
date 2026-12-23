package me.whereareiam.identica.addon.social.verification.login;

import me.whereareiam.identica.addon.social.link.Member;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * A login on this proxy that a member was asked about.
 *
 * @param id the question's id
 * @param account the account that logs in
 * @param connection the player's connection
 * @param member the member who was asked
 * @param expiresAt until when an answer counts, in epoch milliseconds
 */
record LoginQuestion(@NotNull String id, @NotNull UUID account, @NotNull UUID connection, @NotNull Member member, long expiresAt) {
}
