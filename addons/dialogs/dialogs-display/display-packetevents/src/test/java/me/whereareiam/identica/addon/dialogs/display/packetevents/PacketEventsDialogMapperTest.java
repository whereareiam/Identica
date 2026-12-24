package me.whereareiam.identica.addon.dialogs.display.packetevents;

import com.github.retrooper.packetevents.protocol.dialog.DialogAction;
import com.github.retrooper.packetevents.protocol.dialog.MultiActionDialog;
import com.github.retrooper.packetevents.protocol.dialog.action.DynamicCustomAction;
import com.github.retrooper.packetevents.protocol.dialog.body.PlainMessageDialogBody;
import com.github.retrooper.packetevents.protocol.dialog.input.TextInputControl;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.window.DialogButton;
import me.whereareiam.identica.addon.dialogs.model.window.DialogField;
import me.whereareiam.identica.addon.dialogs.model.window.DialogWindow;
import me.whereareiam.identica.addon.dialogs.platform.DialogText;
import me.whereareiam.identica.addon.dialogs.type.ActionType;
import me.whereareiam.identica.addon.dialogs.type.FieldType;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class PacketEventsDialogMapperTest {
	private static final Dialog LOGIN = Dialog.builder()
			.id("credential/login")
			.window(DialogWindow.builder()
					.field(DialogField.builder().name("password").type(FieldType.TEXT).maxLength(64).build())
					.button(new DialogButton("submit", ActionType.COMMAND, "login $(password)"))
					.button(new DialogButton("chat", ActionType.CHAT, ""))
					.button(new DialogButton("leave", ActionType.DISCONNECT, ""))
					.build())
			.build();

	@Test
	void buildsAMultiActionDialogWithItsFieldsAndButtons() {
		MultiActionDialog dialog = assertInstanceOf(MultiActionDialog.class,
				PacketEventsDialogMapper.of(LOGIN, new NamedText()));

		assertEquals(Component.text("title"), dialog.getCommon().getTitle());
		assertEquals(DialogAction.NONE, dialog.getCommon().getAfterAction());
		assertFalse(dialog.getCommon().isCanCloseWithEscape());
		assertFalse(dialog.getCommon().isPause());
		assertEquals(1, dialog.getCommon().getBody().size());
		assertEquals(Component.text("Welcome back!"),
				assertInstanceOf(PlainMessageDialogBody.class, dialog.getCommon().getBody().getFirst()).getMessage().getContents());

		TextInputControl password = assertInstanceOf(TextInputControl.class, dialog.getCommon().getInputs().getFirst().getControl());
		assertEquals("password", dialog.getCommon().getInputs().getFirst().getKey());
		assertEquals(64, password.getMaxLength());
		assertEquals(Component.text("field password"), password.getLabel());

		DynamicCustomAction login = assertInstanceOf(DynamicCustomAction.class, dialog.getActions().getFirst().getAction());
		assertEquals("identica:dialogs/command", login.getId().toString());
		assertEquals("credential/login", login.getAdditions().getStringTagValueOrNull("identica:dialog"));
		assertEquals("submit", login.getAdditions().getStringTagValueOrNull("identica:button"));
		assertEquals("identica:dialogs/chat",
				assertInstanceOf(DynamicCustomAction.class, dialog.getActions().get(1).getAction()).getId().toString());

		DynamicCustomAction leave = assertInstanceOf(DynamicCustomAction.class, dialog.getExitAction().getAction());
		assertEquals("identica:dialogs/disconnect", leave.getId().toString());
		assertEquals("credential/login", leave.getAdditions().getStringTagValueOrNull("identica:dialog"));
		assertEquals("leave", leave.getAdditions().getStringTagValueOrNull("identica:button"));
		assertEquals(List.of(Component.text("button submit"), Component.text("button chat")),
				dialog.getActions().stream().map(button -> button.getButton().getLabel()).toList());
	}

	/** Words every part by its name. */
	private static final class NamedText implements DialogText {
		@Override
		public Component title() {
			return Component.text("title");
		}

		@Override
		public List<Component> body() {
			return List.of(Component.text("Welcome back!"));
		}

		@Override
		public Component field(String field) {
			return Component.text("field " + field);
		}

		@Override
		public Component option(String field, String option) {
			return Component.text("option " + field + " " + option);
		}

		@Override
		public Component button(String button) {
			return Component.text("button " + button);
		}
	}
}
