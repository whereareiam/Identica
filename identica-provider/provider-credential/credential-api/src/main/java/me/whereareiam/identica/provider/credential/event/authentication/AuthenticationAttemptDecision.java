package me.whereareiam.identica.provider.credential.event.authentication;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import me.whereareiam.semantica.Message;
import org.jetbrains.annotations.Nullable;

@Getter
@Setter
@ToString
@AllArgsConstructor
public class AuthenticationAttemptDecision {
	private boolean deny;
	private @Nullable Message denyMessage;
	private @Nullable Message warningMessage;

	public static AuthenticationAttemptDecision allow() {
		return new AuthenticationAttemptDecision(false, null, null);
	}
}
