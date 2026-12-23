---
title: Dialogs
description: Show Identica's prompts as Minecraft dialogs, with chat as the fallback.
---

The dialogs addon shows Identica's prompts as Minecraft dialogs: a window with a password field and a button,
instead of a chat message asking the player to type `/login <password>`. When the player presses the button,
the proxy runs the same command the player would type, as that player, so Identica handles the answer exactly as it
handles chat.

Players are asked on the loading screen, before they enter any server: Identica keeps them there until they are in
and then sends them straight to where they play. A player whose client has no dialogs, such as Minecraft 1.21.5 or
older, answers on the authentication server in chat as before.

## Install it

| Proxy | Needs |
|---|---|
| Velocity | Identica and [PacketEvents](https://modrinth.com/plugin/packetevents) 2.14 or newer, because Velocity cannot show dialogs itself |
| BungeeCord, Waterfall | Identica, on a version with dialogs (1.21.6 clients or newer) |

1. Download `Identica-Dialogs-<version>.jar` from the same release as Identica.
2. On Velocity, install PacketEvents.
3. Put the jar into the proxy's `plugins/` folder and restart the proxy.

On the first start the addon writes its files to `plugins/identica-dialogs/` on Velocity and
`plugins/Identica-Dialogs/` on BungeeCord. They already cover the official providers: Credential's login,
registration and migration prompts, and two-factor codes. With them, players of a network that uses Credential see
dialogs right away.

To check it works, join with a 1.21.6 or newer client: on the loading screen, a window greets you with
**Welcome!** and asks for a password. If it does not appear, check the proxy log for `identica-dialogs` on
Velocity, and that PacketEvents loaded before it, or for `Identica-Dialogs` on BungeeCord.

## How it decides which dialog to show

What Identica asks a player for is a **prompt** with an ID, such as `credential:password` for an account's password.
The first ask and every ask again after a wrong password share it. Each text that asks has a key, the one it has in
`languages/`, such as `credential.login.invalid` for a wrong password.

When Identica asks a player something, the addon tries the rules in `rules.yml` from top to bottom, and the first rule
whose conditions all match picks the dialog. The dialog asks the whole question, so none of its texts appear in chat.
If no rule matches, or the rule shows none, Identica asks in chat. The addon closes the dialog when the player has
answered, or when Identica asks the next question.

```yaml
rules:
  - when:
      prompt: credential:password
    dialog: login
  - when:
      prompt: credential:new-password
      host: event.example.net
    dialog: event-register
  - when:
      prompt: credential:new-password
    dialog: register
  - when:
      prompt: verification:code
    dialog: none
```

The second rule shows its own registration dialog to players who connect through `event.example.net`; the third
covers everyone else. The last one keeps two-factor codes in chat: `dialog: none` shows no dialog.

| Condition | Matches |
|---|---|
| `prompt` | what the player is asked for; see [the prompts](#prompts-and-texts) |
| `message` | the key of one of the texts that ask, for one case of a prompt, such as only the ask again after a wrong password; see [the texts](#prompts-and-texts) |
| `scenario` | `REGISTRATION`, `AUTHENTICATION` or `MIGRATION`, what the player still has to do |
| `host` | the hostname the player connected through |

A rule without conditions matches every question.

Values are compared without regard to letter case.

### The shipped rules

| Prompt | Dialog |
|---|---|
| `credential:password` | `login` |
| `credential:new-password` | `register` |
| `credential:repeat-password` | `register-confirm` |
| `verification:code` | `verification` |

Moving an account from Premium to Credential asks with the same prompts as registering, so it uses the same dialogs.
A rule for a provider you do not use never matches. Delete it or leave it.

### Prompts and texts

| Prompt | Asks for | Texts that ask again |
|---|---|---|
| `credential:password` | the password of an existing account | `credential.login.invalid` (wrong password), `credential.migration.password-invalid` (the same while moving an account), `credential.login.attempts-remaining` (few attempts are left), `credential.registration.already-registered` (the player tried to register a name that already has an account) |
| `credential:new-password` | a new password | `credential.registration.mismatch` (the repetition did not match), `credential.registration.no-pending` (the player repeated a password before choosing one), both also as `credential.migration.…` while moving an account, and `credential.password.too-short`, `too-long`, `has-spaces`, `missing-upper`, `missing-lower`, `missing-number` and `missing-special` (the password breaks a rule of Credential's settings) |
| `credential:repeat-password` | the new password once more | |
| `verification:code` | a two-factor code | `feature.verification.invalid-code` (wrong code), `feature.verification.no-pending` (no code was expected) |
| `verification:enrollment-code` | the first code of an app the player is adding | `feature.verification.invalid-code` (wrong code) |
| `identica:provider-choice` | the provider to register with | |

### Show other texts in a dialog

Rules are for questions. To show any other text of Identica in a dialog, name the dialog in the `display.yml` in the
addon's folder, by the key of the text:

```yaml
login.session.required:
  dialog: event
```

A player whose client has no dialogs gets the text in chat. The file works like
[Identica's own `display.yml`](../../../../configuration/display/index.mdx).

### Ask on the loading screen

`loadingScreen` in `rules.yml` decides which players are asked before they enter any server, on both Velocity and
BungeeCord.

```yaml
loadingScreen:
  enabled: true
  when:
    host: play.example.net
```

The addon decides once per connection, when the player's first step waits, so `when` takes the conditions known
then: `scenario`, `provider`, `host` and `server`. Without `when`, every player with a 1.21.6 or newer client is
asked on the loading screen. Set `enabled: false` to ask everyone in the world of the authentication server instead.

While a player is on the loading screen:

- a question no rule shows as a dialog, such as one with `dialog: none`, sends the player to the authentication
  server, where they answer in chat and see the remaining dialogs there;
- what the dialogs show, such as a wrong password, appears in the dialog; Identica's other messages to the player wait until the player has entered a server;
- a player who does not answer is disconnected once their journey expires, after the scenario's `pipelineTtl` in
  Identica's engine settings.

On BungeeCord, the player waits in the configuration of the first server BungeeCord connects them to. That server
sees a connecting player, who enters its world only once they are in.

## Change the words

The words of the shipped dialogs are in `languages/en/dialogs.yml` in the addon's folder. Change them there, or
translate them: copy the file to the folder of another language, such as `languages/de/dialogs.yml`, and every player
reads the dialogs in the language of their client. See [languages/](../../../../configuration/languages/index.mdx).

```yaml
login:
  greeting: "<white>Welcome back!</white>"
  instruction: "<gray>Enter your password to continue to the server.</gray>"
  refused:
    wrong-password: "<red>Wrong password. Try again.</red>"
```

`refused`, and `repeat` and `password` under `registration`, hold what the dialog says when it asks again.

After editing, run `/identica admin reload`. The new texts appear the next time a dialog is shown.

## Change a dialog

Each file in `dialogs/` is one dialog, named after the file: `dialogs/login.yml` is `login`. It says what the dialog
is made of. The shipped dialogs are written only on the first start, so a dialog you delete stays deleted. Add a file
to create your own.

```yaml
type: MULTI_ACTION
title: ""
body:
  - "{@dialogs.login.greeting}"
  - "{@dialogs.login.instruction}"
  - "{answer}"
inputs:
  - key: password
    type: TEXT
    label: "{@dialogs.password}"
    maxLength: 64
actions:
  - label: "{@dialogs.login.submit}"
    type: ANSWER
exitAction:
  label: "{@dialogs.leave}"
  type: DISCONNECT
  value: "{@dialogs.left}"
answers:
  credential.login.invalid: "{@dialogs.login.refused.wrong-password}"
  credential.registration.already-registered: "{@dialogs.login.refused.already-registered}"
closeWithEscape: false
afterAction: NONE
```

`{@dialogs.login.greeting}` is the text `login.greeting` of `dialogs.yml`; every text of Identica can be named this
way, such as `{@general.prefix}`. You can also write MiniMessage directly, which every player then reads the same.

- `{answer}` holds the dialog's own text for each text that asks, from `answers`, such as **Wrong password. Try
  again.** after a wrong password. On the first ask, and for a text the dialog has no answer for, it is empty, and a
  body line that is empty is left out.
- `{message}` holds Identica's own texts of the question, for a dialog that shows them instead of words of its own.
- An `ANSWER` button answers what the player is asked for, with the inputs whose keys name what is asked, such as
  `password` or `code`. Identica builds the command, so the button keeps working when you rename its commands. The
  proxy runs the command as the player, and only the buttons of the dialog the player was shown can run one.
- A `COMMAND` button runs its own command, without its slash, the same way. `$(password)` is replaced with what the
  player typed into the input with the key `password`.
- The `DISCONNECT` button below the form, **Leave**, lets a player who does not want to log in leave the server.
  `value` is the reason their client shows. Only the button of the dialog the player was shown disconnects them.
- `afterAction: NONE` keeps the dialog open after a button: after a wrong password the addon shows it again with
  `{answer}`, and once the player answered the addon closes it.

| Field | Values |
|---|---|
| `type` | `MULTI_ACTION` (any number of `actions`, `exitAction` below them), `NOTICE` (the first action only), `CONFIRMATION` (the first action and `exitAction`) |
| `inputs[].type` | `TEXT` (`initial`, `maxLength`), `BOOLEAN` (`checked`, `onTrue`, `onFalse`), `SINGLE_OPTION` (`options` with `id`, `display`, `initial`), `NUMBER_RANGE` (`start`, `end`, `step`) |
| `actions[].type` | `ANSWER`, `COMMAND`, `URL`, `COPY` (copies `value`), `CLOSE`, `CHAT`, `DISCONNECT` (with `value` as the reason) |
| `afterAction` | `NONE`, `CLOSE`, `WAIT_FOR_RESPONSE` |
| `answers` | text for `{answer}` by the key of the text that asks; see [the texts](#prompts-and-texts) |

A text input does not hide what the player types, as typing a password into chat does not either.

After editing, run `/identica admin reload`. The new texts appear the next time a dialog is shown.

## Let players choose chat

The shipped dialogs keep players in dialogs. To let them answer in chat instead, add a button with `type: CHAT` to a
dialog's `actions`, next to its main button:

```yaml
actions:
  - label: "{@dialogs.login.submit}"
    type: ANSWER
  - label: "<white>Use chat instead"
    type: CHAT
```

The button closes the dialog, asks the player in chat, and shows them no more dialogs until they
reconnect. On the loading screen, which has no chat, it sends the player to the authentication server to answer
there.

## Limits

- A player who is not asked on the loading screen sees a dialog only once they are on a server, so it appears just
  after they arrive on the authentication server.

## Use it from another plugin

Other plugins and providers can ask their own questions in dialogs and show the configured dialogs directly. See
[the dialogs addon's API](../../../../developers/api/dialogs/index.mdx).
