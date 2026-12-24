package me.whereareiam.identica.addon.dialogs.journey;

import me.whereareiam.identica.addon.dialogs.presentation.DialogClicks;
import me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed;
import me.whereareiam.identica.addon.dialogs.testing.RecordingStop;
import me.whereareiam.identica.event.step.StepFinishedEvent;
import me.whereareiam.identica.model.pipeline.journey.stage.step.StepResult;
import me.whereareiam.identica.pipeline.ScenarioContext;
import me.whereareiam.identica.pipeline.journey.step.Step;
import me.whereareiam.identica.type.checkpoint.CheckpointPlacement;
import me.whereareiam.identica.type.pipeline.PipelineType;
import me.whereareiam.identica.type.pipeline.journey.StageType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed.CREDENTIAL;
import static me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed.PASSWORD;
import static me.whereareiam.identica.addon.dialogs.testing.DialogsTestbed.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


class HeldPlayersTest {
	private static final String LOGIN = "show credential/login: Welcome back! | Enter your password to continue to the server.";
	private static final StepResult ASKING = StepResult.waiting(PASSWORD, CREDENTIAL.login().invalid());

	@TempDir
	private Path folder;
	private DialogsTestbed bed;

	@BeforeEach
	void startTheAddon() throws IOException {
		bed = new DialogsTestbed(folder, Map.of("display.yml", "credential.login.invalid:\n  dialog: credential/login\n"));
	}

	@AfterEach
	void stopTheAddon() {
		bed.close();
	}

	/**
	 * The addon's checkpoint shows dialogs on the loading screen only while it holds the player there.
	 */
	@Test
	void showsWhatWaitedForThePlayerOnTheLoadingScreen() {
		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of());
		assertEquals(List.of(), bed.getPlatform().getCalls());

		RecordingStop stop = hold(CheckpointPlacement.LOADING_SCREEN, ASKING);
		assertEquals(List.of(LOGIN), bed.getPlatform().getCalls());
		assertEquals(0, stop.getHandOvers());

		stop.getRelease().complete(null);
		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of());
		assertEquals(List.of(LOGIN, "clear"), bed.getPlatform().getCalls());
	}

	@Test
	void showsAPlayerHeldOnTheStepsServerNothingBeforeItsWorld() {
		bed.getPrompts().open(bed.getAlice(), PASSWORD, List.of());
		RecordingStop stop = hold(CheckpointPlacement.STEP_SERVER, StepResult.waiting(UNKNOWN));

		assertEquals(List.of(), bed.getPlatform().getCalls());
		assertEquals(0, stop.getHandOvers());
	}

	/**
	 * The loading screen shows no chat, so a player goes on to the step's server when no dialog shows what waits.
	 */
	@Test
	void handsAPlayerOverWhoseStepNoDialogShows() {
		assertEquals(1, hold(CheckpointPlacement.LOADING_SCREEN, StepResult.waiting(UNKNOWN)).getHandOvers());
		assertEquals(1, hold(CheckpointPlacement.LOADING_SCREEN, StepResult.waiting(CREDENTIAL.login().attemptsRemaining(1))).getHandOvers());
		assertEquals(0, hold(CheckpointPlacement.LOADING_SCREEN, StepResult.waiting(CREDENTIAL.login().invalid())).getHandOvers());

		RecordingStop later = hold(CheckpointPlacement.LOADING_SCREEN, ASKING);
		finish(ASKING);
		assertEquals(0, later.getHandOvers());
		finish(StepResult.waiting(UNKNOWN));
		assertEquals(1, later.getHandOvers());
	}

	@Test
	void handsAPlayerOverWhoSwitchesToChatOrShowsNoDialogs() {
		RecordingStop chat = hold(CheckpointPlacement.LOADING_SCREEN, ASKING);
		bed.getPlatform().click(bed.getAlice().getUniqueId(), DialogClicks.CHAT, Map.of());
		assertEquals(1, chat.getHandOvers());

		bed.getPlatform().getListener().left(bed.getAlice().getUniqueId());
		bed.getPlatform().getSupported().clear();
		assertEquals(1, hold(CheckpointPlacement.LOADING_SCREEN, ASKING).getHandOvers());
	}

	private RecordingStop hold(CheckpointPlacement placement, StepResult waiting) {
		RecordingStop stop = new RecordingStop(bed.getAlice(), placement, waiting);
		bed.hold(stop);

		return stop;
	}

	private void finish(StepResult result) {
		ScenarioContext context = mock(ScenarioContext.class);
		when(context.getConnectionUniqueId()).thenReturn(bed.getAlice().getUniqueId());
		bed.getEvents().call(new StepFinishedEvent(null, mock(Step.class), context, PipelineType.AUTHENTICATION, result, StageType.PROVIDER));
	}
}
