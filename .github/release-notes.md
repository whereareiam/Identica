---
version: 4.0.0
---

# Update 4.0.0 - Texts in Language Files

Every text of Identica is now in a language file, so it can be translated and players can read it in the language of their client. Which provider a player logs in with is chosen in a new way, and accounts registered from one address can be limited. Players can link their account to Discord or another chat platform with the new Social addon, and answer in Minecraft dialogs instead of chat with the new Dialogs addon.

## Upgrading

* Update from 2.2.1 or 3.0.x, and replace the plugin jar and every provider jar together.
* **Your texts are carried over:** the first start moves the texts you changed from the `messages.yml` files, those of Credential and Premium included, into `languages/en/`. Texts you never changed take the new defaults.
* **Check the console after the first start:** it lists every changed text that has no place any more or lost a part, with its old place. The old files are kept in `.strata/backup/`, and the console names each one.
* The page size of the help and the switches of its page line are now in `commands.yml`, and the layout of the recovery codes in the settings of verification. Your values move there.
* **PostgreSQL is no longer encrypted by itself:** Identica used to encrypt the connection whenever the server offered it. Now `encryption` in `persistence.yml` decides, and it is `NONE` until you change it. If your PostgreSQL server accepts only encrypted connections, as many hosted databases do, add `encryption: "UNVERIFIED"` or `"VERIFIED"` before you start the new version, or Identica does not start and lets no player in. Add it as well if the server is reached over a network you do not control. MySQL and MariaDB connections stay as they were.
* Providers and addons made for 3.0 need a version made for 4.0.
