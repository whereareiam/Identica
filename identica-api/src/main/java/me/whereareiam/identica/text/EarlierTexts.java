package me.whereareiam.identica.text;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;
import org.jetbrains.annotations.NotNull;

import java.io.InputStream;

/**
 * Where an owner's texts were before they had language files. Identica carries what an admin changed in those
 * documents into the owner's language files, once, before anything reads them: a text that still is one of the earlier
 * defaults is left to the new ones, a text that has no new place is named in the console, and the earlier document is
 * kept as a backup.
 * <p>
 * The table is {@value #TABLE}, a JSON file beside the anchor class, which holds:
 * <ul>
 *     <li>{@code documents}: the earlier documents, as paths in the owner's folder without extension;</li>
 *     <li>{@code texts}: for each text its language {@code file}, its {@code key} in it and the addresses it comes
 *     {@code from}, each written {@code <document>:<JSON pointer>}. {@code scenarios} instead of {@code from} joins
 *     one text per scenario; {@code rename} and {@code insert} say what became of its placeholders, {@code dates}
 *     which of them are times and {@code arguments} which others it may use; {@code buttons} names the clickable
 *     words that became texts of their own;</li>
 *     <li>{@code moved}: addresses of settings that sat among the texts, with their new address;</li>
 *     <li>{@code gone}: addresses of texts that have no new place;</li>
 *     <li>{@code defaults}: for each address every default it had.</li>
 * </ul>
 * A provider returns its own from {@link me.whereareiam.identica.provider.IdenticaProvider#earlierTexts()}.
 */
@Getter
@ToString
@EqualsAndHashCode
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class EarlierTexts {
	/** Name of the table beside the anchor class. */
	public static final String TABLE = "earlier-texts.json";

	/** The class the table lies beside, whose jar also ships the language files. */
	private final @NotNull Class<?> anchor;

	/**
	 * Names the table beside a class.
	 *
	 * @param anchor a class of the owner's jar that has {@value #TABLE} beside it
	 * @return the earlier texts
	 * @throws IllegalArgumentException if there is no table beside the class
	 */
	public static @NotNull EarlierTexts beside(@NotNull Class<?> anchor) {
		if (anchor.getResource(TABLE) == null)
			throw new IllegalArgumentException("There is no " + TABLE + " beside " + anchor.getName());

		return new EarlierTexts(anchor);
	}

	/**
	 * Opens the table.
	 *
	 * @return the table's content, closed by the caller
	 */
	public @NotNull InputStream open() {
		InputStream table = anchor.getResourceAsStream(TABLE);
		if (table == null) throw new IllegalStateException("There is no " + TABLE + " beside " + anchor.getName());

		return table;
	}
}
