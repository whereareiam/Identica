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

The folder looks like this:

```text
settings.yml                    the loading screen
dialogs/                        what each dialog is made of
  credential/
    login.yml
    register.yml
    repeat-password.yml
  verification.yml
languages/en/dialogs/           the words, in the same folders
  general.yml                   the words the dialogs share
  credential/
    login.yml
    register.yml
    repeat-password.yml
  verification.yml
```

## How it decides which dialog to show

What Identica asks a player for is a **prompt** with an ID, such as `credential:password` for an account's password.
The first ask and every ask again after a wrong password share it. Each file in `dialogs/` is one dialog, and its
`question` says when it asks:

```yaml
question:
  prompt: credential:new-password
  host: event.example.net
```

This dialog asks players who connect through `event.example.net` for a new password. A dialog asks when all of its
conditions match. If several dialogs match, **the one with more conditions asks**, so the dialog above comes before
the shipped one, whose only condition is the prompt. Of two with as many conditions, the first by name asks.

The dialog asks the whole question, so none of its texts appear in chat. If no dialog matches, Identica asks in chat.
The addon closes the dialog when the player has answered, or when Identica asks the next question.

| Condition | Matches |
|---|---|
| `prompt` | what the player is asked for; see [the prompts](#prompts-and-texts) |
| `message` | the key of one of the texts that ask, for one case of a prompt, such as only the ask again after a wrong password; see [the texts](#prompts-and-texts) |
| `scenario` | `REGISTRATION`, `AUTHENTICATION` or `MIGRATION`, what the player still has to do |
| `host` | the hostname the player connected through |

A condition takes one value, or a list of which one has to match: `host: [play.example.net, event.example.net]`.
Letter case does not matter. A dialog without conditions asks nothing by itself; it is only shown
[for another text](#show-other-texts-in-a-dialog) or by another plugin.

### The shipped dialogs

| Dialog | Asks for |
|---|---|
| `credential/login` | `credential:password` |
| `credential/register` | `credential:new-password` |
| `credential/repeat-password` | `credential:repeat-password` |
| `verification` | `verification:code` |

Moving an account from Premium to Credential asks with the same prompts as registering, so it uses the same dialogs.

**To ask a question in chat again, delete its dialog.** The shipped dialogs are written only when there is no
`dialogs/` folder yet, so a dialog you delete stays deleted.

### Prompts and texts

| Prompt | Asks for | Texts that ask again |
|---|---|---|
| `credential:password` | the password of an existing account | `credential.login.invalid` (wrong password), `credential.migration.password-invalid` (the same while moving an account), `credential.login.attempts-remaining` (few attempts are left), `credential.registration.already-registered` (the player tried to register a name that already has an account) |
| `credential:new-password` | a new password | `credential.registration.mismatch` (the repetition did not match), `credential.registration.no-pending` (the player repeated a password before choosing one), both also as `credential.migration.…` while moving an account, and `credential.password.too-short`, `too-long`, `has-spaces`, `missing.upper`, `missing.lower`, `missing.number` and `missing.special` (the password breaks a rule of Credential's settings) |
| `credential:repeat-password` | the new password once more | |
| `verification:code` | a two-factor code | `feature.verification.invalid-code` (wrong code), `feature.verification.no-pending` (no code was expected) |
| `verification:enrollment-code` | the first code of an app the player is adding | `feature.verification.invalid-code` (wrong code) |
| `identica:provider-choice` | the provider to register with | |

### Show other texts in a dialog

A dialog's `question` is for what Identica asks. To show any other text of Identica in a dialog, name the dialog in the
`display.yml` in the addon's folder, by the key of the text:

```yaml
login.session.required:
  dialog: event
```

A player whose client has no dialogs gets the text in chat. The file works like
[Identica's own `display.yml`](../../../../configuration/display/index.mdx).

### Ask on the loading screen

`loadingScreen` in `settings.yml` decides which players are asked before they enter any server, on both Velocity and
BungeeCord.

```yaml
loadingScreen:
  enabled: true
  when:
    host: play.example.net
```

The addon decides once per connection, when the player's first step waits, so `when` takes the conditions known
then: `scenario`, `provider`, `host` and `server`, each with one value or a list. Without `when`, every player with a 1.21.6 or newer client is
asked on the loading screen. Set `enabled: false` to ask everyone in the world of the authentication server instead.

While a player is on the loading screen:

- a question without a dialog, such as one whose dialog you deleted, sends the player to the authentication server, where they answer in chat and see the remaining dialogs there;
- what the dialogs show, such as a wrong password, appears in the dialog; Identica's other messages to the player wait until the player has entered a server;
- a player who does not answer is disconnected once their journey expires, after the scenario's `pipelineTtl` in
  Identica's engine settings.

On BungeeCord, the player waits in the configuration of the first server BungeeCord connects them to. That server
sees a connecting player, who enters its world only once they are in.

## Change the words

The words of a dialog are in `languages/en/dialogs/`, at the same path as the dialog: those of
`dialogs/credential/register.yml` are in `languages/en/dialogs/credential/register.yml`. Change them there, or translate
them: copy the folder to another language, such as `languages/de/dialogs/`, and every player reads the dialogs in the
language of their client. See [languages/](../../../../configuration/languages/index.mdx).

```yaml
window:
  body:
    - "<white>Welcome!</white>"
    - "<gray>Create a password to protect your account.</gray>"
    - "{error}"
  fields:
    password: "{@dialogs.general.password}"
  buttons:
    submit: "<green>Continue</green>"
    leave: "{@dialogs.general.leave}"

errors:
  repeat:
    mismatch: "<red>The passwords did not match. Choose a password again.</red>"
  password:
    too-short: "<red>This password is too short.</red>"
```

- `window` has a `title`, the lines of the `body`, and a label for each field and button by its name in the dialog's file.
  `title` and `body` are optional.
- `errors` is what the dialog says when Identica asks again, in place of `{error}`. On the first ask `{error}` is empty,
  and an empty line is left out.
- `{message}` holds Identica's own texts of the question, for a dialog that shows them instead of words of its own.
- `{@dialogs.general.leave}` is the text `leave` of `general.yml`, which the dialogs share. Every text of Identica can be
  named this way, such as `{@general.prefix}`.

After editing, run `/identica admin reload`. The new texts appear the next time a dialog is shown.

## Change a dialog

A file in `dialogs/` has two parts: `question`, what it has to do with Identica, and `window`, what is on the screen.

```yaml
question:
  prompt: credential:new-password
  errors:
    repeat: [credential.registration, credential.migration]
    password: credential.password

window:
  type: MULTI_ACTION
  closeWithEscape: false
  fields:
    password:
      type: TEXT
      maxLength: 64
  buttons:
    submit: ANSWER
    leave: DISCONNECT
```

`fields` and `buttons` appear in the order of the file. You choose their names, and give each its label under the same
name in the language file. A field that answers Identica has the name of what is asked, `password` or `code`.
Minecraft allows only letters, digits and `_` in the name of a field.

A button is written as what it does, or with a value when it needs one:

```yaml
buttons:
  submit: ANSWER
  rules:
    type: URL
    value: "https://example.net/rules"
  leave: DISCONNECT
```

| Button | Does |
|---|---|
| `ANSWER` | answers what the player is asked for, with the fields. It keeps working when you rename Identica's commands |
| `COMMAND` | runs `value` as the player, a command without its slash. `$(password)` is replaced with what the player typed into the field `password` |
| `URL` | opens `value` |
| `COPY` | copies `value` |
| `CLOSE` | closes the dialog |
| `CHAT` | asks the player in chat instead; see [below](#let-players-choose-chat) |
| `DISCONNECT` | disconnects the player. `value` is the reason their client shows; without it, that is `left` in `general.yml` |

The proxy runs a command or an answer only for a button of the dialog the player was shown.

| `window` | Values |
|---|---|
| `type` | `MULTI_ACTION` (any number of buttons; the default), `CONFIRMATION` (the first two buttons), `NOTICE` (the first button only) |
| `fields.<name>.type` | `TEXT` (`initial`, `maxLength`), `BOOLEAN` (`checked`, `onTrue`, `onFalse`), `SINGLE_OPTION` (`options`, a list of names, and `initial`, one of them; their labels are in the language file as `window.options.<field>.<option>`), `NUMBER_RANGE` (`start`, `end`, `step`) |
| `closeWithEscape` | whether Escape closes the dialog and presses its last button; `false` by default. In a `MULTI_ACTION` dialog it presses the last one only if that is `CLOSE`, `CHAT` or `DISCONNECT`, which is then also shown below the others |
| `afterAction` | what the client does after a button: `NONE` (the default; the dialog stays, and the addon shows it again with `{error}` or closes it), `CLOSE`, `WAIT_FOR_RESPONSE` |

A text field does not hide what the player types, as typing a password into chat does not either.

If a file has a mistake, the log names the file and what is wrong when Identica starts or reloads. That dialog is left
out until you fix it, and its question is asked by another matching dialog or in chat.

### Say why the player is asked again

`errors` connects Identica's texts to words of the dialog. Each name in it is a group, with the start of the keys of
the texts that belong to it. When Identica asks again with such a text, the dialog shows the word of the same name from
that group in its language file:

| In `dialogs/credential/register.yml` | Identica's text | The dialog's word |
|---|---|---|
| `password: credential.password` | `credential.password.too-short` | `errors.password.too-short` |
| `repeat: [credential.registration, …]` | `credential.registration.mismatch` | `errors.repeat.mismatch` |

A text without a word in the dialog adds nothing to `{error}`. The words can use the values of Identica's text, such as
`{remaining}` of `credential.login.attempts-remaining`.

## Add a dialog

Put a file anywhere in `dialogs/`, in folders of your own if you like, and its words at the same path in
`languages/en/dialogs/`. Letters, digits, `-` and `_` are allowed in the names. This one greets players who register
through an event's hostname:

```yaml
# dialogs/events/spring/register.yml
question:
  prompt: credential:new-password
  host: event.example.net

window:
  fields:
    password:
      maxLength: 64
  buttons:
    submit: ANSWER
```

```yaml
# languages/en/dialogs/events/spring/register.yml
window:
  title: "<gold>Spring Event"
  body: "<white>Choose a password to take part."
  fields:
    password: "{@dialogs.general.password}"
  buttons:
    submit: "<green>Take part"
```

To move or rename a dialog, move both files. A label you forgot appears in the dialog as the key it is missing under,
such as `{@dialogs.events.spring.register.window.buttons.submit}`.

## Let players choose chat

The shipped dialogs keep players in dialogs. To let them answer in chat instead, add a `CHAT` button to a dialog, and
its label to the dialog's language file:

```yaml
# dialogs/credential/login.yml
window:
  buttons:
    submit: ANSWER
    chat: CHAT
    leave: DISCONNECT
```

```yaml
# languages/en/dialogs/credential/login.yml
window:
  buttons:
    chat: "<white>Use chat instead"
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
