package me.whereareiam.identica.provider.credential.cryptography.sha;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("SHA Password Check")
class ShaPasswordCheckTest {
	private static final String SALT = "a1b2c3d4e5f60718";

	private final ShaPasswordCheck sha256 = new ShaPasswordCheck("sha256", "SHA-256", false, ShaPasswordCheck.Hex.FULL);
	private final ShaPasswordCheck sha512 = new ShaPasswordCheck("sha512", "SHA-512", false, ShaPasswordCheck.Hex.FULL);
	private final ShaPasswordCheck doubleSha256 = new ShaPasswordCheck("double-sha256", "SHA-256", true, ShaPasswordCheck.Hex.FULL);
	private final ShaPasswordCheck doubleSha512 = new ShaPasswordCheck("double-sha512", "SHA-512", true, ShaPasswordCheck.Hex.FULL);
	private final ShaPasswordCheck trimmedSha512 = new ShaPasswordCheck(
			"double-sha512-trimmed", "SHA-512", true, ShaPasswordCheck.Hex.TRIMMED
	);

	@DisplayName("Reads AuthMe's own SHA256 hashes, special characters included")
	@Test
	void readsAuthMeHashes() {
		String password = "11aa0706173d7272$dbba96681c2ae4e0bfdf226d70fbbc5e4ee3d8071faa613bc533fe8a64817d10";
		String symbols = "584cea1cfab90030$adc006330e73d81e463fe02a4fe9b17bdbbcc05955bff72fb27cf2089f0b3859";
		String accents = "0b503d90dd9949d4$ba70c330242e0daa9a154ec9f4cce7f01dd05aff489d37c653e36a507c74d84f";

		assertTrue(doubleSha256.verify("password", password));
		assertTrue(doubleSha256.verify("&^%te$t?Pw@_", symbols));
		assertTrue(doubleSha256.verify("âË_3(íù*", accents));
		assertFalse(doubleSha256.verify("PassWord1", password));
	}

	@DisplayName("Hashes the salted password once")
	@Test
	void hashesOnce() {
		assertTrue(sha256.verify("Secret-123", SALT + "$5cdc5f88a9d8cb84e7d664570946fd908b3ab8a087fe70ff2d2c4d7839c0ba48"));
		assertTrue(sha512.verify("Secret-123", SALT + "$723f35eaac00e8cff6b5121c2a765e3ef0a77cc3da1ecad79030f73fe6890d43"
				+ "d2700ad93acad43321fb60fa3b29c3d06b0d2f4abca72ab9d1e4cef278baffd1"));
		assertFalse(sha256.verify("Secret-124", SALT + "$5cdc5f88a9d8cb84e7d664570946fd908b3ab8a087fe70ff2d2c4d7839c0ba48"));
	}

	@DisplayName("Hashes the password, then its hex digest with the salt")
	@Test
	void hashesTwice() {
		assertTrue(doubleSha256.verify("Secret-123", SALT + "$05328d8c364c4f3d2c1d3d37b32b3c6f536432046b46276ff5b9c6b78038f303"));
		assertTrue(doubleSha512.verify("Secret-123", SALT + "$599022f4dca65cb8abba6e319ec0ff38c82bf8a035e56246148939bc98fe980d"
				+ "6e9791dc7877b2c260df8ff6b7cb61906d035e8b8d364358ebbf9003ac8c15f0"));
	}

	@DisplayName("Reads LibreLogin's SHA-512 hashes, whose hex drops leading zeros")
	@Test
	void readsTrimmedHex() {
		String salt = "5f3c9a1e7b2d4c60";
		String innerTrimmed = "d208bbad4b86bc7d74487bd77dbfae5eb714f4bc83797a9bae3c66697dff812c"
				+ "c583adebe438bace41831eb39f880b2adf077806b5bf2dff10095b8994e99ad4";
		String storedTrimmed = "a3b3f33a7d47dbb770783c635ed77a863afb7b2fa07294b191653b5ea5c6e80"
				+ "cf259dcc4a6ea4c34279243745694ff09e7ac7c3d7227f0b3a4f25c40ff4700b";
		String full = "79ab093663894026ec0ad3eb51d302e3c20ad1408ce35ee396d8ec77b1d58735"
				+ "cbea7b84ffa0364eb48883d2ca8079060c5b7aceafc70d90fd8f29db3964e93c";

		assertTrue(trimmedSha512.verify("Secret-1", salt + "$" + innerTrimmed));
		assertTrue(trimmedSha512.verify("Secret-22", salt + "$" + storedTrimmed));
		assertTrue(trimmedSha512.verify("Secret-123", salt + "$" + full));
		assertFalse(doubleSha512.verify("Secret-1", salt + "$" + innerTrimmed));
	}

	@DisplayName("Reads a hash without a salt")
	@Test
	void readsAnEmptySalt() {
		assertTrue(sha256.verify("Secret-123", "$aa7a5b227f50614b0cbd59762f63386f324fa914003aaa42caff652820435682"));
		assertTrue(doubleSha256.verify("Secret-123", "$41196f027d2993c7ef10b23324fe439246b9cd26e27f46f705fcec5eb5aa23f8"));
	}

	@DisplayName("Reads an uppercase digest")
	@Test
	void readsAnUppercaseDigest() {
		assertTrue(sha256.verify("Secret-123", SALT + "$5CDC5F88A9D8CB84E7D664570946FD908B3AB8A087FE70FF2D2C4D7839C0BA48"));
	}

	@DisplayName("Refuses a hash it cannot read")
	@Test
	void refusesAForeignHash() {
		assertFalse(sha256.verify("Secret-123", "5cdc5f88a9d8cb84e7d664570946fd908b3ab8a087fe70ff2d2c4d7839c0ba48"));
		assertFalse(sha256.verify("Secret-123", SALT + "$"));
	}
}
