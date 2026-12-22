package me.whereareiam.identica.feature.verification.command.executor;

import me.whereareiam.identica.adapter.command.text.CommandLinks;
import me.whereareiam.identica.command.CommandService;
import me.whereareiam.identica.common.text.testing.TestPlayer;
import me.whereareiam.identica.common.text.testing.TestTexts;
import me.whereareiam.identica.event.lifecycle.IdenticaReloadedEvent;
import me.whereareiam.identica.feature.verification.GeneratedVerificationMessages;
import me.whereareiam.identica.feature.verification.VerificationMessages;
import me.whereareiam.identica.feature.verification.config.defaults.VerificationDefaults;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings;
import me.whereareiam.identica.feature.verification.model.config.VerificationSettings.RecoveryCodes.Layout;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Recovery Codes Presenter")
class RecoveryCodesPresenterTest {
	private static final List<String> CODES = List.of("AAAA-1111", "BBBB-2222", "CCCC-3333");
	private static final String ALONE = "AAAA-1111\nBBBB-2222\nCCCC-3333";

	private final VerificationSettings settings = new VerificationDefaults().supply(new VerificationSettings());
	private final CommandService commands = mock(CommandService.class);
	private TestTexts texts;
	private TestPlayer alice;
	private RecoveryCodesPresenter presenter;

	@TempDir
	private Path folder;

	@BeforeEach
	void connectAlice() {
		when(commands.commandLine("verification-enroll-confirm")).thenReturn(Optional.of("2fa enroll confirm"));
		when(commands.commandLine("verification-enroll-cancel")).thenReturn(Optional.of("2fa enroll cancel"));
		texts = new TestTexts(folder);
		texts.getService().add("verification", VerificationMessages.class, folder);
		alice = texts.join("Alice");
		presenter = new RecoveryCodesPresenter(
				new GeneratedVerificationMessages(),
				() -> settings,
				new CommandLinks(() -> commands),
				texts.getService()
		);
	}

	@DisplayName("Shows every code once, inside the text that explains them")
	@ParameterizedTest(name = "{0}")
	@EnumSource(Layout.class)
	void showsTheCodesInTheirBody(Layout layout) {
		present(layout, CODES);

		assertEquals(1, chat().size());
		assertTrue(chat().getFirst().contains("Store them in a safe place before continuing:\n" + lines(layout) + "\n"), chat()::toString);
	}

	@DisplayName("Lets the player confirm and cancel with a click, under the configured commands")
	@Test
	void linksTheCommands() {
		present(Layout.TWO_COLUMN, CODES);

		List<ClickEvent> clicks = clicks(alice.getAudience().components().getFirst()).distinct().toList();
		assertEquals(List.of(
				ClickEvent.runCommand("/2fa enroll confirm saved"),
				ClickEvent.runCommand("/2fa enroll cancel")
		), clicks);
	}

	@DisplayName("Sends the codes on their own after an edited text that no longer names them")
	@ParameterizedTest(name = "{0}")
	@EnumSource(Layout.class)
	void sendsTheCodesAfterATextWithoutThem(Layout layout) throws IOException {
		edit("recovery-codes:\n  body: Keep these safe\n");

		present(layout, CODES);

		assertEquals(List.of("Keep these safe", ALONE), chat());
	}

	@DisplayName("Sends the codes on their own when an admin emptied the text around them")
	@ParameterizedTest(name = "{0}")
	@EnumSource(Layout.class)
	void sendsTheCodesWithoutABody(Layout layout) throws IOException {
		edit("recovery-codes:\n  body: ''\n");

		present(layout, CODES);

		assertEquals(ALONE, chat().getLast());
	}

	@DisplayName("Sends the codes on their own when the edited lines no longer name them")
	@ParameterizedTest(name = "{0}")
	@EnumSource(Layout.class)
	void sendsTheCodesAfterLinesWithoutThem(Layout layout) throws IOException {
		edit("recovery-codes:\n  code: a code\n  pair: two codes\n");

		present(layout, CODES);

		assertEquals(ALONE, chat().getLast());
	}

	@DisplayName("Sends the codes once when an edited text still names them")
	@ParameterizedTest(name = "{0}")
	@EnumSource(Layout.class)
	void sendsTheCodesOnceInAnEditedText(Layout layout) throws IOException {
		edit("recovery-codes:\n  body: 'Yours: {codes}'\n");

		present(layout, CODES);

		assertEquals(List.of("Yours: " + lines(layout)), chat());
	}

	private void present(Layout layout, List<String> codes) {
		settings.getTotp().getRecoveryCodes().setLayout(layout);
		presenter.present(alice, codes);
	}

	private void edit(String content) throws IOException {
		Files.writeString(folder.resolve("languages/en/feature/verification.yml"), content);
		texts.getService().onReloaded(new IdenticaReloadedEvent());
	}

	private List<String> chat() {
		return alice.getAudience().chat();
	}

	private static String lines(Layout layout) {
		return switch (layout) {
			case SINGLE_COLUMN -> "   AAAA-1111\n   BBBB-2222\n   CCCC-3333";
			case TWO_COLUMN -> "   AAAA-1111  BBBB-2222\n   CCCC-3333";
		};
	}

	private static Stream<ClickEvent> clicks(Component component) {
		return Stream.concat(Stream.ofNullable(component.clickEvent()), component.children().stream().flatMap(RecoveryCodesPresenterTest::clicks));
	}
}
