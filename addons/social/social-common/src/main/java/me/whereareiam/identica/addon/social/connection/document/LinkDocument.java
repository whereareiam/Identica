package me.whereareiam.identica.addon.social.connection.document;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A member and the account linked to them.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class LinkDocument {
	private String user;
	private AccountDocument account;
}
