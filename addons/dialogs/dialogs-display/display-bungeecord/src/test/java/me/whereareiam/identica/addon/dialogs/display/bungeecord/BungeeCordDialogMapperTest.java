package me.whereareiam.identica.addon.dialogs.display.bungeecord;

import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.window.DialogButton;
import me.whereareiam.identica.addon.dialogs.model.window.DialogField;
import me.whereareiam.identica.addon.dialogs.model.window.DialogWindow;
import me.whereareiam.identica.addon.dialogs.platform.DialogText;
import me.whereareiam.identica.addon.dialogs.type.ActionType;
import me.whereareiam.identica.addon.dialogs.type.FieldType;
import net.kyori.adventure.text.Component;
import net.md_5.bungee.api.dialog.DialogBase;
import net.md_5.bungee.api.dialog.MultiActionDialog;
import net.md_5.bungee.api.dialog.action.CustomClickAction;
import net.md_5.bungee.api.dialog.input.TextInput;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

class BungeeCordDialogMapperTest {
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
				BungeeCordDialogMapper.of(LOGIN, new NamedText()));

		assertEquals("title", dialog.getBase().title().toPlainText());
		assertEquals(DialogBase.AfterAction.NONE, dialog.getBase().afterAction());
		assertFalse(dialog.getBase().canCloseWithEscape());
		assertFalse(dialog.getBase().pause());
		assertEquals(1, dialog.getBase().body().size());

		TextInput password = assertInstanceOf(TextInput.class, dialog.getBase().inputs().getFirst());
		assertEquals("password", password.key());
		assertEquals(64, password.maxLength());
		assertEquals("field password", password.label().toPlainText());

		CustomClickAction login = assertInstanceOf(CustomClickAction.class, dialog.actions().getFirst().action());
		assertEquals("identica:dialogs/command", login.id());
		assertEquals("credential/login", login.additions().getAsJsonObject().get("identica:dialog").getAsString());
		assertEquals("submit", login.additions().getAsJsonObject().get("identica:button").getAsString());
		assertEquals("identica:dialogs/chat", assertInstanceOf(CustomClickAction.class, dialog.actions().get(1).action()).id());

		CustomClickAction leave = assertInstanceOf(CustomClickAction.class, dialog.exitAction().action());
		assertEquals("identica:dialogs/disconnect", leave.id());
		assertEquals("credential/login", leave.additions().getAsJsonObject().get("identica:dialog").getAsString());
		assertEquals("leave", leave.additions().getAsJsonObject().get("identica:button").getAsString());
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
