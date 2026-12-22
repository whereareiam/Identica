package me.whereareiam.identica.common.config.migration.text;

import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import me.whereareiam.identica.common.config.migration.text.model.EarlierTextTable;
import me.whereareiam.identica.common.config.migration.text.source.EarlierDocuments;
import me.whereareiam.identica.common.config.migration.text.source.MigrationBackups;
import me.whereareiam.identica.logging.Logger;
import me.whereareiam.identica.text.EarlierTexts;
import me.whereareiam.strata.MigrationAction;
import me.whereareiam.strata.adapter.configura.ConfigContext;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Replaces the documents that held the texts of a folder's owners with language files. What an admin changed goes
 * where the owners' {@link EarlierTexts} say, settings that sat among the texts go to the documents of settings, and
 * the console names every change that has no new place. The documents are deleted; Strata keeps them as they were in
 * its backup of this migration, which the console names too.
 */
@RequiredArgsConstructor
final class LanguageFilesMigration implements MigrationAction<ConfigContext> {
	static final int VERSION = 2;
	static final String NAME = "language-files";

	/** Extension of the documents, with its dot. */
	private final @NotNull String extension;
	private final @NotNull Collection<EarlierTexts> owners;
	private final @NotNull MigrationBackups backups;

	@Override
	public void apply(@NotNull ConfigContext files) {
		EarlierTextTable table = EarlierTextTable.of(owners);
		EarlierDocuments originals = new EarlierDocuments(files, extension, table, Map.of());
		List<String> present = originals.present();
		if (present.isEmpty()) return;

		LanguageFiles languages = new LanguageFiles(files, extension, owners);
		ScreenLines screens = new ScreenLines(table, originals, languages);
		EarlierDocuments documents = originals.sharing(screens.changed());
		LeftOutTexts leftOut = new LeftOutTexts();
		TextCarrier carrier = new TextCarrier(
				table,
				documents,
				languages,
				screens,
				(address, part) -> leftOut.add(backups.own(document(address)), part.isEmpty() ? pointer(address) : pointer(address) + " (" + part + ")")
		);
		carrier.carry();
		moveSettings(table, documents, leftOut);
		findUnplaced(table, documents, carrier.getCarried(), leftOut);
		findDropped(table, documents, carrier.getCarried(), leftOut);
		documents.delete();

		for (String document : present)
			Logger.info("The texts of %s are in the language files now. The file as it was is kept as %s", document + extension, backups.own(document + extension));
		leftOut.warn();
	}

	private void moveSettings(EarlierTextTable table, EarlierDocuments documents, LeftOutTexts leftOut) {
		table.getMoved().forEach((address, target) -> {
			if (documents.isEdited(address) && !documents.move(address, target)) leftOut.add(backups.own(document(address)), pointer(address));
		});
	}

	/** Finds the edited texts of the documents no table has a new place for. */
	private void findUnplaced(EarlierTextTable table, EarlierDocuments documents, Set<String> carried, LeftOutTexts leftOut) {
		Set<String> placed = table.placed();
		documents.values().forEach((address, value) -> {
			if (placed.contains(address) || !documents.isEdited(address, value)) return;
			if (!carried.contains(EarlierDocuments.joined(value))) leftOut.add(backups.own(document(address)), pointer(address));
		});
	}

	/** Finds the edited texts an earlier migration dropped, which only its backup still holds. */
	private void findDropped(EarlierTextTable table, EarlierDocuments documents, Set<String> carried, LeftOutTexts leftOut) {
		for (String address : table.getGone()) {
			if (!documents.at(address).isMissingNode()) continue;

			Map.Entry<Path, JsonNode> backup = backups.earliest(document(address)).orElse(null);
			if (backup == null) continue;

			JsonNode value = backup.getValue().at(pointer(address));
			if (documents.isEdited(address, value) && !carried.contains(EarlierDocuments.joined(value)))
				leftOut.add(backup.getKey(), pointer(address));
		}
	}

	private String document(String address) {
		return EarlierDocuments.document(address) + extension;
	}

	private static String pointer(String address) {
		return EarlierDocuments.pointer(address);
	}
}
