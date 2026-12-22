package me.whereareiam.identica.adapter.command.executor.admin;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import lombok.RequiredArgsConstructor;
import me.whereareiam.commandant.Pagination;
import me.whereareiam.commandant.annotation.Definition;
import me.whereareiam.commandant.builder.PaginationBuilder;
import me.whereareiam.identica.adapter.command.executor.admin.base.AccountMatches;
import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.adapter.command.text.CommandMessages;
import me.whereareiam.identica.identity.IdentityService;
import me.whereareiam.identica.identity.actor.Actor;
import me.whereareiam.identica.identity.actor.Identity;
import me.whereareiam.identica.identity.session.SessionService;
import me.whereareiam.identica.model.Session;
import me.whereareiam.identica.model.SessionCloseRequest;
import me.whereareiam.identica.model.SessionConnection;
import me.whereareiam.identica.model.config.Commands;
import me.whereareiam.identica.model.identity.Account;
import me.whereareiam.identica.persistence.AccountPersistenceService;
import me.whereareiam.identica.text.SessionMessages;
import me.whereareiam.identica.util.UniqueIdUtil;
import me.whereareiam.semantica.Value;
import org.incendo.cloud.annotation.specifier.Range;
import org.incendo.cloud.annotations.Argument;
import org.incendo.cloud.annotations.Command;
import org.incendo.cloud.annotations.Default;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.Date;

@Singleton
@RequiredArgsConstructor(onConstructor = @__(@Inject))
public class SessionsCommand {
	private static final String INFO = "admin-session-info";
	private static final String END = "admin-session-end";

	private final CommandMessages messages;
	private final SessionMessages sessionMessages;
	private final CommandLinks links;
	private final Provider<Commands> commandsProvider;
	private final AccountPersistenceService accountPersistenceService;
	private final SessionService sessionService;
	private final IdentityService identityService;

	@Definition("admin-session")
	@Command("identica admin session [page]")
	public void sessions(
			@NotNull Actor sender,
			@Argument("page") @Default("1") @Range(min = "1") int page
	) {
		list(sender, page);
	}

	@Definition("admin-session-list")
	@Command("identica admin session list [page]")
	public void list(
			@NotNull Actor sender,
			@Argument("page") @Default("1") @Range(min = "1") int page
	) {
		int pageSize = commandsProvider.get().getBehavior().getSessions().getListPageSize();

		SessionService.Page pageData = sessionService.list(page, pageSize).join();
		int total = pageData.total();
		if (total <= 0) {
			sender.send(messages.session().empty());
			return;
		}

		int maxPage = (int) Math.ceil(total / (double) pageSize);
		if (page > maxPage) {
			page = maxPage;
			pageData = sessionService.list(page, pageSize).join();
		}

		List<Session> sessions = resolveSessions(pageData.entries());
		if (sessions.isEmpty()) {
			sender.send(messages.session().empty());
			return;
		}

		sender.send(messages.session().list(CommandLinks.lines(sessions.stream().map(this::entry).toList())));
		pageLine().build(total, page, pageSize).ifPresent(sender::send);
	}

	private @NotNull Value entry(@NotNull Session session) {
		String uniqueId = session.getUniqueId().toString();

		return Value.nested(messages.session().entry(
				links.run(Value.text(uniqueId), INFO, uniqueId),
				known(session.getProviderId()),
				username(session),
				server(session)
		));
	}

	private @NotNull PaginationBuilder pageLine() {
		Commands.Behavior.Pagination pagination = commandsProvider.get().getBehavior().getPagination();

		return Pagination.builder()
				.pageCommand(next -> links.line("admin-session-list", String.valueOf(next)).orElse(""))
				.showIfOnePage(pagination.isShowIfOnePage())
				.showPreviousOnFirst(pagination.isShowPreviousOnFirst())
				.showNextOnLast(pagination.isShowNextOnLast())
				.build();
	}

	@Definition(INFO)
	@Command("identica admin session info <target>")
	public void info(@NotNull Actor sender, @Argument("target") String target) {
		Session session = resolveSession(sender, target, INFO);
		if (session == null) return;

		SessionConnection connection = session.getConnection();
		sender.send(messages.session().info(
				username(session),
				session.getUniqueId().toString(),
				known(session.getProviderSubject()),
				known(session.getSessionId()),
				known(session.getProviderId()),
				known(session.getIp()),
				server(session),
				known(connection != null ? connection.getConnectionUniqueId().toString() : null),
				new Date(session.getCreatedAt()),
				known(session.getOriginalUsername()),
				known(session.getEffectiveUsername())
		));
	}

	@Definition(END)
	@Command("identica admin session end <target>")
	public void end(@NotNull Actor sender, @Argument("target") String target) {
		Session session = resolveSession(sender, target, END);
		if (session == null) return;

		sessionService.close(SessionCloseRequest.builder()
				.uniqueId(session.getUniqueId())
				.disconnect(true)
				.disconnectMessage(sessionMessages.ended())
				.build()).join();

		sender.send(messages.session().ended(username(session), session.getUniqueId().toString()));
	}

	/**
	 * Resolves listed session ids, leaving out the sessions that ended since the listing.
	 */
	private List<Session> resolveSessions(List<String> ids) {
		List<Session> sessions = new ArrayList<>();
		for (String id : ids)
			sessionService.findBySessionId(id).join().ifPresent(sessions::add);
		return sessions;
	}

	/**
	 * Finds the session a sender means. When there is none, or several accounts match, the sender is told so instead.
	 */
	private @Nullable Session resolveSession(@NotNull Actor sender, @NotNull String target, @NotNull String definitionId) {
		UUID uniqueId = UniqueIdUtil.parseUniqueId(target);
		if (uniqueId == null) uniqueId = identityService.find(target).map(Identity::getUniqueId).orElse(null);
		if (uniqueId == null) {
			List<Account> matches = accountPersistenceService.findByUsername(target);
			if (matches.size() > 1) {
				sender.send(AccountMatches.list(messages, target, matches, (account, id) -> links.run(account, definitionId, id)));
				return null;
			}

			if (!matches.isEmpty()) uniqueId = matches.getFirst().getUniqueId();
		}

		Session session = uniqueId != null ? sessionService.findByUniqueId(uniqueId).join().orElse(null) : null;
		if (session == null) sender.send(messages.session().notFound(target));

		return session;
	}

	private @NotNull Value username(@NotNull Session session) {
		String effective = session.getEffectiveUsername();

		return known(effective != null && !effective.isBlank() ? effective : session.getOriginalUsername());
	}

	private @NotNull Value server(@NotNull Session session) {
		return known(session.getConnection() != null ? session.getConnection().getServerId() : null);
	}

	private @NotNull Value known(@Nullable String value) {
		return value == null || value.isBlank() ? Value.nested(messages.unknown()) : Value.text(value);
	}
}
