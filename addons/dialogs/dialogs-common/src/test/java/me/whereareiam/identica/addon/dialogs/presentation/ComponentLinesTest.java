package me.whereareiam.identica.addon.dialogs.presentation;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ComponentLinesTest {
	@Test
	void keepsTheStylesOfEachLineAndLeavesOutLinesWithoutWords() {
		List<Component> lines = ComponentLines.of(MiniMessage.miniMessage().deserialize("<white>Hello <bold>there\nagain</bold></white>\n\n<red></red>\n<gray>Bye</gray>"));

		assertEquals(List.of("<white>Hello </white><bold><white>there", "<bold><white>again", "<gray>Bye"),
				lines.stream().map(line -> MiniMessage.miniMessage().serialize(line.compact())).toList());
	}

	@Test
	void keepsAPartThatIsNoPlainText() {
		Component key = Component.keybind("key.jump");

		assertEquals(List.of(Component.text().append(Component.text("Press ", NamedTextColor.RED)).append(key.color(NamedTextColor.RED)).build().compact()),
				ComponentLines.of(Component.text("Press ", NamedTextColor.RED).append(key)).stream().map(Component::compact).toList());
	}

	@Test
	void hasNoLinesWithoutText() {
		assertEquals(List.of(), ComponentLines.of(Component.empty()));
	}
}
