package me.whereareiam.identica.addon.dialogs.display.packetevents;

import com.github.retrooper.packetevents.protocol.chat.clickevent.ClickEvent;
import com.github.retrooper.packetevents.protocol.dialog.CommonDialogData;
import com.github.retrooper.packetevents.protocol.dialog.ConfirmationDialog;
import com.github.retrooper.packetevents.protocol.dialog.DialogAction;
import com.github.retrooper.packetevents.protocol.dialog.MultiActionDialog;
import com.github.retrooper.packetevents.protocol.dialog.NoticeDialog;
import com.github.retrooper.packetevents.protocol.dialog.action.Action;
import com.github.retrooper.packetevents.protocol.dialog.action.DynamicCustomAction;
import com.github.retrooper.packetevents.protocol.dialog.action.StaticAction;
import com.github.retrooper.packetevents.protocol.dialog.body.DialogBody;
import com.github.retrooper.packetevents.protocol.dialog.body.PlainMessage;
import com.github.retrooper.packetevents.protocol.dialog.body.PlainMessageDialogBody;
import com.github.retrooper.packetevents.protocol.dialog.button.ActionButton;
import com.github.retrooper.packetevents.protocol.dialog.button.CommonButtonData;
import com.github.retrooper.packetevents.protocol.dialog.input.BooleanInputControl;
import com.github.retrooper.packetevents.protocol.dialog.input.Input;
import com.github.retrooper.packetevents.protocol.dialog.input.InputControl;
import com.github.retrooper.packetevents.protocol.dialog.input.NumberRangeInputControl;
import com.github.retrooper.packetevents.protocol.dialog.input.SingleOptionInputControl;
import com.github.retrooper.packetevents.protocol.dialog.input.TextInputControl;
import com.github.retrooper.packetevents.protocol.nbt.NBTCompound;
import com.github.retrooper.packetevents.protocol.nbt.NBTString;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import me.whereareiam.identica.addon.dialogs.model.Dialog;
import me.whereareiam.identica.addon.dialogs.model.window.DialogButton;
import me.whereareiam.identica.addon.dialogs.model.window.DialogField;
import me.whereareiam.identica.addon.dialogs.model.window.DialogWindow;
import me.whereareiam.identica.addon.dialogs.platform.DialogText;
import me.whereareiam.identica.addon.dialogs.presentation.DialogClicks;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Builds PacketEvents' dialog from the addon's: rendered text, its fields, and a button per action. A command button, a
 * disconnect button and the button that switches to chat send a click to the proxy, with the dialog's fields; the proxy
 * runs the command as the player, so the client never has to know it. {@link DialogClickListener} reads the clicks.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class PacketEventsDialogMapper {
	private static final int BUTTON_WIDTH = 150;
	private static final int BODY_WIDTH = 200;
	private static final int FIELD_WIDTH = 200;

	static com.github.retrooper.packetevents.protocol.dialog.Dialog of(Dialog dialog, DialogText text) {
		DialogWindow window = dialog.getWindow();
		CommonDialogData common = new CommonDialogData(
				text.title(),
				null,
				window.isCloseWithEscape(),
				false,
				DialogAction.valueOf(window.getAfterAction().name()),
				text.body().stream().map(PacketEventsDialogMapper::line).toList(),
				window.getFields().stream().map(field -> new Input(field.getName(), control(field, text))).toList()
		);

		List<ActionButton> actions = window.actions().stream().map(button -> button(dialog.getId(), button, text)).toList();
		ActionButton exit = window.exit().map(button -> button(dialog.getId(), button, text)).orElse(null);

		return switch (window.getType()) {
			case NOTICE -> new NoticeDialog(common, actions.isEmpty() ? NoticeDialog.DEFAULT_ACTION : actions.getFirst());
			case CONFIRMATION -> new ConfirmationDialog(common, actions.getFirst(), exit);
			case MULTI_ACTION -> new MultiActionDialog(common, actions, exit, 1);
		};
	}

	private static DialogBody line(Component line) {
		return new PlainMessageDialogBody(new PlainMessage(line, BODY_WIDTH));
	}

	private static InputControl control(DialogField field, DialogText text) {
		Component label = text.field(field.getName());
		return switch (field.getType()) {
			case TEXT -> new TextInputControl(FIELD_WIDTH, label, true, field.getInitial(), field.getMaxLength(), null);
			case BOOLEAN -> new BooleanInputControl(label, field.isChecked(), field.getOnTrue(), field.getOnFalse());
			case SINGLE_OPTION -> new SingleOptionInputControl(FIELD_WIDTH, field.getOptions().stream()
					.map(option -> new SingleOptionInputControl.Entry(option, text.option(field.getName(), option), option.equals(field.getInitial())))
					.toList(), label, true);
			case NUMBER_RANGE -> new NumberRangeInputControl(FIELD_WIDTH, label, "options.generic_value",
					new NumberRangeInputControl.RangeInfo(field.getStart(), field.getEnd(), null, field.getStep()));
		};
	}

	private static ActionButton button(String dialog, DialogButton button, DialogText text) {
		return new ActionButton(new CommonButtonData(text.button(button.getName()), null, BUTTON_WIDTH), action(dialog, button));
	}

	private static @Nullable Action action(String dialog, DialogButton button) {
		String value = button.getValue();
		return switch (button.getType()) {
			case COMMAND, ANSWER -> new DynamicCustomAction(new ResourceLocation(DialogClicks.COMMAND), values(DialogClicks.button(dialog, button.getName())));
			case DISCONNECT -> new DynamicCustomAction(new ResourceLocation(DialogClicks.DISCONNECT), values(DialogClicks.button(dialog, button.getName())));
			case URL -> new StaticAction(ClickEvent.fromAdventure(net.kyori.adventure.text.event.ClickEvent.openUrl(value)));
			case COPY -> new StaticAction(ClickEvent.fromAdventure(net.kyori.adventure.text.event.ClickEvent.copyToClipboard(value)));
			case CLOSE -> null;
			case CHAT -> new DynamicCustomAction(new ResourceLocation(DialogClicks.CHAT), new NBTCompound());
		};
	}

	private static NBTCompound values(Map<String, String> values) {
		NBTCompound compound = new NBTCompound();
		values.forEach((key, value) -> compound.setTag(key, new NBTString(value)));

		return compound;
	}
}
