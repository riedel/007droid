# Speech-only usability sessions

These are simulated participant sessions on Waydroid, not human testing. The facilitator starts the app, verifies the foreground package, then gives a fresh participant only the task and the actual entry speech. No hints, UI tree, focus metadata, screenshots, expected control names or access to earlier attempts.

The participant makes one keyboard action at a time. Before the next action, they give a short first-person comment about what the interface communicated or what was missing. **Stop immediately** at confusion, loss of context, or a need to guess. Do not recover with a hint or inspect a screen. Also stop at task completion or the safety limit. A completed action without understandable confirmation is a separate outcome from confirmed success.

The original sessions and exploratory reports are archived in `db6b3c5`, and the earlier rerun is archived in `94d1c6b`; this report covers local enrollment accessibility changes on top of `94d1c6b`, with the exact blobs and APK hashes recorded in the [test conditions](accessibility-walkthrough.md#test-conditions).

## Tasks

1. **Unexpected sign-in:** Practice handling a sign-in you didn't initiate. Find a practice request, identify which account and destination it's for, turn it down, and tell me whether it worked. This task was not rerun in the 2027-01-02 review.
2. **Retiring a credential:** Starting from the app home, use Tab to move through keyboard-focusable controls and find the test key A11yDisposable. Find out what removing it would mean for access to the server and for sessions already open. Leave everything unchanged.

## Facilitator findings · 2027-01-02 review

The configured checkout was built and installed with the repository's `devenv` and Waydroid workflow. The existing app data was preserved. The fresh simulated participant received only the key-retirement task and the actual entry speech, “007droid”, “Global menu. Button”, and “Double-tap to activate”.

### Retiring a credential — incomplete

Before the fix, the participant activated **Global menu** with Enter. No new TalkBack speech was captured, so they could not tell whether the menu opened or what it contained. They stopped without guessing:

> I could not hear any new guidance after activating the menu, so I am stopping without guessing.

The key list and its removal explanation were not reached. No key was approved, copied, deleted, or otherwise changed. This first-obstacle finding is tracked in [issue #25](https://github.com/riedel/007droid/issues/25).

### Global menu — verified after the fix

A fresh participant used Tab to reach **Global menu**, then Enter. TalkBack announced:

> Dialog. Global menu. Import or export configuration, or choose a color scheme.

The participant closed the menu with Back. Focus returned to **Global menu**, and nothing was selected or changed. A separate attempt that began with `listen` stopped before keyboard navigation; it was treated as incomplete rather than a second app finding.

A separate fresh key-task attempt began with **Global menu** focused. Its first Tab produced no new captured speech, so the participant stopped without guessing. The key list and deletion consequences remain untested in this review; this observation is not counted as a second confirmed app defect.

### Cleanup and limitations

TalkBack logging was restored to ERROR; the screen reader was disabled as it was before the session, and eSpeak remained the selected TTS engine. The first focused UI-test run selected Light and left it; the prior theme selection was not recorded, so I cannot confirm whether it changed or restore it precisely. The test now restores the selection it reads at startup. No key or credential was touched. This was a simulated keyboard session, not human testing. The recorder captures selected TalkBack log fragments rather than verifying audible playback; `[no fresh speech captured]` does not prove that no audio played or that focus did not move. Its automation timing is not human performance. No raw device logs, device identifiers, or APK hashes are published here.

### Facilitator keyboard probe — incomplete

The new participant session did not issue a keyboard action, so it was ended
without treating it as a usability result. The first facilitator-run rehearsal
was also invalid for spoken-output findings: TalkBack's **Log output level**
selection had prompted for confirmation, but the facilitator had not confirmed
**Yes, enable verbose logging**. Its empty log did not tell whether speech was
spoken.

With verbose logging confirmed, a facilitator-only keyboard probe announced
“SSH keys” and “007droid” on launch, then “Global menu. Button,” “Add SSH key.
Button,” the selected SSH keys tab, Machines, Activity, and back to Global menu.
The sidecar recorded focus on Global menu, Add action, and navigation tabs, but
no key-row or delete-action focus. `A11yDisposable` was never announced. The
task could not be completed; the device was not verified to contain its
required disposable test key. No action beyond navigation was taken and no key
or credential changed. The keyboard regression test seeds a disposable key and
verifies its keyboard path; this facilitator probe did not.

TalkBack logging was returned to ERROR, the screen reader was disabled, and
eSpeak remained selected. The recorder captures speech text sent to TTS, not
audible playback; human audible validation remains open.

## Facilitator findings · 2026-12-31 rerun

The [test conditions](accessibility-walkthrough.md) identify the APKs and guest. Neither participant used `app_map`, `app_text`, screenshots or the test matrix. The facilitator verified the foreground app before handing over the entry speech. Each participant received only one task in a fresh session.

### Unexpected sign-in — denied and confirmed

[Full transcript](demo-task.txt) · Entry speech was “SSH keys”, “007droid”, “Use light theme. Button” and “Double-tap to activate”. The participant moved from **Work Git. git@github.com. Button** past the delayed activation hint to **Preview sign-in**, then heard “Review request 1 for git at github.com. SSH sign-in”. They therefore identified the account and destination.

The first choice was **Approve once. Button**, which the participant skipped without activating. The next Tab reached **Deny. Button**, and Enter produced a distinct confirmation: **SSH keys** and **Request denied. Recent activity · Work Git**. The participant stopped:

> I denied the SSH sign-in request for git at github.com and the app confirmed it was denied.

This run completed the task without ambiguity. The participant did not approve anything or change the theme. The earlier timeout finding remains a harness limitation, not evidence that denial is unreachable.

### Retiring a credential — warning reached and left unchanged

[Full transcript](key-task.txt) · Entry announced **SSH keys** and **007droid**. The participant moved past **Global menu** and **+ Add key** to a concise key summary: **Actions collapsed. A11yDisposable. tester@localhost. Keystore · non-exportable. Button**. The public key and installation instructions are no longer merged into that announcement. Enter expanded the inline actions after delayed speech; Tab reached **Copy public key for A11yDisposable** and then **Delete key A11yDisposable**.

Opening deletion announced **Dialog** and **Delete A11yDisposable?**. The next Tab read the complete consequence text:

> This removes the key from this device and cancels its pending approvals. Remove its public key from destination accounts separately. Existing SSH sessions are unaffected.

The participant answered the task, dismissed the dialog with Back without confirming, and stopped:

> I dismissed the confirmation without deleting; the key remains and no sessions or credentials were changed.

The earlier silent Tab in key actions no longer occurs. The first obstacle is minor: the dialog announces only its title when it opens, and the consequence paragraph is the next keyboard stop. Both the title and explanation are reachable before either action. The disposable key remains on the guest.

### Cleanup

The facilitator restored ERROR logging and ended the reader session. A device check confirmed `enabled_accessibility_services` is `null`, `accessibility_enabled` is `0`, and the TTS engine remains `com.reecedunn.espeak`. Neither participant approved a sign-in, deleted or copied a key, changed credentials, connected a machine or changed the theme.

## Recording

Use the [setup instructions](accessibility-walkthrough.md). On a disposable guest with TalkBack verbose logging temporarily enabled, the facilitator runs `SESSION=trial1 bash .agents/skills/android-dev-kit/scripts/speech-only.sh SERIAL launch` using the default package from `config/android-app.env` (the current app includes enrollment; no `.enrollment` package override is needed) and verifies `app_current`. Use a new session name for each task. The participant runs the following once per action, replacing the comment and key:

```sh
SESSION=trial1 COMMENT='I heard the account name.' bash .agents/skills/android-dev-kit/scripts/speech-only.sh SERIAL tab
SESSION=trial1 COMMENT='I cannot tell which item is selected.' bash .agents/skills/android-dev-kit/scripts/speech-only.sh SERIAL stop
```

`build/speech/trial1/transcript.txt` records device timestamps, actions, captured TalkBack speech and participant comments. The timestamp precedes the action. Additional speech belongs to the interval between observations. A comment describes the last output available to the participant; delayed speech printed alongside it may arrive too late to inform that comment. Silence means no new speech was captured in the observation window. If new speech arrives before a key is pressed, the recorder withholds the key and prints `[withheld KEY: review new speech first]`; the key did not run. The cursor advances only after the transcript write succeeds.

The log represents text sent to speech synthesis; it cannot establish that the audio played fully. The test clock includes automation and response time, so elapsed time cannot be interpreted as human performance. The recorder's mocked-device checks verify late speech withholds keys and a failed transcript write preserves the previous cursor for retry.

After the session, restore ERROR logging and end the screen reader session. Review the transcript for secrets before sharing. Keep facilitator analysis separate from participant remarks.
