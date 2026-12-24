package me.whereareiam.identica.addon.dialogs.display.bungeecord;

import com.google.gson.JsonObject;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.window.DialogButton;
import me.whereareiam.identica.addon.dialogs.model.window.DialogField;
import me.whereareiam.identica.addon.dialogs.model.window.DialogWindow;
import me.whereareiam.identica.addon.dialogs.platform.DialogText;
import me.whereareiam.identica.addon.dialogs.presentation.DialogClicks;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.bungeecord.BungeeComponentSerializer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.dialog.ConfirmationDialog;
import net.md_5.bungee.api.dialog.DialogBase;
import net.md_5.bungee.api.dialog.MultiActionDialog;
import net.md_5.bungee.api.dialog.NoticeDialog;
import net.md_5.bungee.api.dialog.action.Action;
import net.md_5.bungee.api.dialog.action.ActionButton;
import net.md_5.bungee.api.dialog.action.CustomClickAction;
import net.md_5.bungee.api.dialog.action.StaticAction;
import net.md_5.bungee.api.dialog.body.DialogBody;
import net.md_5.bungee.api.dialog.body.PlainMessageBody;
import net.md_5.bungee.api.dialog.input.BooleanInput;
import net.md_5.bungee.api.dialog.input.DialogInput;
import net.md_5.bungee.api.dialog.input.InputOption;
import net.md_5.bungee.api.dialog.input.NumberRangeInput;
import net.md_5.bungee.api.dialog.input.SingleOptionInput;
import net.md_5.bungee.api.dialog.input.TextInput;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Builds BungeeCord's dialog from the addon's: rendered text, its fields, and a button per action. A command button, a
 * disconnect button and the button that switches to chat send a click to the proxy, with the dialog's fields; the proxy
 * runs the command as the player, so the client never has to know it. {@link DialogClickListener} reads the clicks.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class BungeeCordDialogMapper {
	private static final int BUTTON_WIDTH = 150;
	private static final int BODY_WIDTH = 200;
	private static final int FIELD_WIDTH = 200;

	static net.md_5.bungee.api.dialog.Dialog of(Dialog dialog, DialogText text) {
		DialogWindow window = dialog.getWindow();
		DialogBase base = new DialogBase(bungee(text.title()))
				.body(text.body().stream().map(BungeeCordDialogMapper::line).toList())
				.inputs(window.getFields().stream().map(field -> input(field, text)).toList())
				.canCloseWithEscape(window.isCloseWithEscape())
				.pause(false)
				.afterAction(DialogBase.AfterAction.valueOf(window.getAfterAction().name()));

		List<ActionButton> actions = window.actions().stream().map(button -> button(dialog.getId(), button, text)).toList();
		ActionButton exit = window.exit().map(button -> button(dialog.getId(), button, text)).orElse(null);

		return switch (window.getType()) {
			case NOTICE -> actions.isEmpty() ? new NoticeDialog(base) : new NoticeDialog(base, actions.getFirst());
			case CONFIRMATION -> new ConfirmationDialog(base, actions.getFirst(), exit);
			case MULTI_ACTION -> new MultiActionDialog(base, actions, 1, exit);
		};
	}

	private static DialogBody line(Component line) {
		return new PlainMessageBody(bungee(line), BODY_WIDTH);
	}

	private static DialogInput input(DialogField field, DialogText text) {
		String name = field.getName();
		BaseComponent label = bungee(text.field(name));
		return switch (field.getType()) {
			case TEXT -> new TextInput(name, FIELD_WIDTH, label, true, field.getInitial(), field.getMaxLength());
			case BOOLEAN -> new BooleanInput(name, label, field.isChecked(), field.getOnTrue(), field.getOnFalse());
			case SINGLE_OPTION -> new SingleOptionInput(name, FIELD_WIDTH, label, true, field.getOptions().stream()
					.map(option -> new InputOption(option, bungee(text.option(name, option)), option.equals(field.getInitial())))
					.toList());
			case NUMBER_RANGE -> new NumberRangeInput(name, FIELD_WIDTH, label, "options.generic_value",
					field.getStart(), field.getEnd(), null, field.getStep());
		};
	}

	private static ActionButton button(String dialog, DialogButton button, DialogText text) {
		return new ActionButton(bungee(text.button(button.getName())), null, BUTTON_WIDTH, action(dialog, button));
	}

	private static @Nullable Action action(String dialog, DialogButton button) {
		String value = button.getValue();
		return switch (button.getType()) {
			case COMMAND, ANSWER -> new CustomClickAction(DialogClicks.COMMAND).additions(values(DialogClicks.button(dialog, button.getName())));
			case DISCONNECT -> new CustomClickAction(DialogClicks.DISCONNECT).additions(values(DialogClicks.button(dialog, button.getName())));
			case URL -> new StaticAction(new ClickEvent(ClickEvent.Action.OPEN_URL, value));
			case COPY -> new StaticAction(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, value));
			case CLOSE -> null;
			case CHAT -> new CustomClickAction(DialogClicks.CHAT);
		};
	}

	private static JsonObject values(Map<String, String> values) {
		JsonObject object = new JsonObject();
		values.forEach(object::addProperty);

		return object;
	}

	private static BaseComponent bungee(Component component) {
		return new TextComponent(BungeeComponentSerializer.get().serialize(component));
	}
}
