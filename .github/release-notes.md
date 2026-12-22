---
version: 4.0.0
---

# Update 4.0.0 - Texts in Language Files

Every text of Identica is now in a language file, so it can be translated and players can read it in the language of their client. Which provider a player logs in with is chosen in a new way, and accounts registered from one address can be limited.

## Upgrading

* Update from 2.2.1 or 3.0.x, and replace the plugin jar and every provider jar together.
* **Your texts are carried over:** the first start moves the texts you changed from the `messages.yml` files, those of Credential and Premium included, into `languages/en/`. Texts you never changed take the new defaults.
* **Check the console after the first start:** it lists every changed text that has no place any more or lost a part, with its old place. The old files are kept in `.strata/backup/`, and the console names each one.
* The page size of the help and the switches of its page line are now in `commands.yml`, and the layout of the recovery codes in the settings of verification. Your values move there.
* Providers and addons made for 3.0 need a version made for 4.0.
