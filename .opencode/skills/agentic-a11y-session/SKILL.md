---
name: agentic-a11y-session
description: Prepare and run a speech-only accessibility usability session on Waydroid, then delegate the participant to a fresh subagent limited to one keyboard action per shell call and captured TalkBack speech.
---

Use this for simulated, speech-only accessibility checks, such as the 007droid approval and enrollment tasks. The facilitator prepares the guest and app, records the test conditions, and hands a fresh subagent only one task plus the entry speech. The subagent must not see source, UI trees, focus metadata, screenshots, prior reports or expected labels.

## 1. Preflight and disposable fixture

From the repository root:

```sh
devenv --no-tui --profile waydroid shell -- waydroid-check
```

Use the printed serial for every command below. Confirm the guest is disposable and contains no personal keys, credentials or user data. `scripts/speech-only.sh` also refuses anything whose `ro.product.brand` is not `waydroid`.

Record what is being tested: current commit, any local app changes (a blob hash is useful), and the APK hashes. Build and install the variants needed for the tasks:

```sh
devenv --no-tui shell -- build-debug
devenv --no-tui shell -- ./gradlew -PenableEnrollment=true :app:assembleDebug
adb -s "$SERIAL" install -r app/build/outputs/apk/debug/app-debug.apk
adb -s "$SERIAL" install -r app/build-enrollment/outputs/apk/debug/app-debug.apk
sha256sum app/build/outputs/apk/debug/app-debug.apk app/build-enrollment/outputs/apk/debug/app-debug.apk
```

Verify each installed APK hash matches the local artifact:

```sh
adb -s "$SERIAL" shell 'for p in de.tillr.droid007 de.tillr.droid007.enrollment; do path=$(pm path "$p" | cut -d: -f2); [ -n "$path" ] && sha256sum "$path"; done'
```

Before changing TalkBack, record its current settings and the TTS engine so they can be restored exactly:

```sh
adb -s "$SERIAL" shell 'settings get secure enabled_accessibility_services; settings get secure tts_default_synth'
```

Keep eSpeak (`com.reecedunn.espeak`) initialized as described in `README.md#waydroid-keyboard-and-speech`; do not switch engines mid-session.

## 2. Prepare TalkBack and recording

TalkBack verbose logging exposes spoken text in Android logs, so use it only on disposable test data and restore `ERROR` immediately after the session. Use Mobium for setup, or walk the same screens manually:

```text
mobium_app_launch app=com.google.android.marvin.talkback activity=com.android.talkback.TalkBackPreferencesActivity
mobium_app_tap target=text=Advanced settings
mobium_app_tap target=text=Developer settings
mobium_app_tap target=text=Log output level
mobium_app_tap target=text=VERBOSE
# Confirm "Yes, enable verbose logging" if the dialog appears.
mobium_app_accessibility setting=screen_reader value=on
```

Finish TalkBack's tutorial and dismiss any permission or system prompts before starting the test. Confirm TalkBack is running and enabled:

```sh
adb -s "$SERIAL" shell 'pidof com.google.android.marvin.talkback; settings get secure enabled_accessibility_services'
```

Make sure the fixture is in the intended state, and force-stop the target package so the launcher starts a fresh activity without clearing enrollment data:

```sh
adb -s "$SERIAL" shell am force-stop de.tillr.droid007
# For the enrollment variant:
# adb -s "$SERIAL" shell am force-stop de.tillr.droid007.enrollment
```

Do not make facilitator UI changes once the session has started.

## 3. Start the session and hand off

Choose a fresh session name matching `[a-zA-Z0-9_-]+` for each task. Start the app through the recorder so the initial speech and cursor are captured:

```sh
SESSION=demo-r3 bash scripts/speech-only.sh "$SERIAL" demo
SESSION=keys-r3 bash scripts/speech-only.sh "$SERIAL" enrollment
```

Use `demo` for `de.tillr.droid007` and `enrollment` for `de.tillr.droid007.enrollment`. Verify the foreground package once before handing over (for example with `mobium_app_current`), then leave the device untouched.

Spawn a **fresh** `general` subagent. Give it only:

1. One realistic task, including the safety limit.
2. The exact entry speech returned by the session-start command (or the explicit fact that there was silence).
3. The single allowed command pattern and action list.
4. The stop/comment protocol.

Do not give the subagent the repository report, coverage matrix, source paths, prior transcripts, UI map, control names, expected outcomes, or your interpretation of the app. Do not reveal uncommitted implementation details. Do not ask it to read files.

Prompt template:

```text
You are a fresh, first-time simulated participant in a speech-only usability session. You have not seen this app or any earlier results.

TASK: <one task and success/safety limits>
ENTRY SPEECH: <exact captured entry speech, or "silence">
The app is already open. Use only spoken output from the command below to decide what to do.

Only allowed action: make one `functions.shell` call per keyboard action, exactly in this form:

SESSION=<session> COMMENT='<short first-person public comment>' bash scripts/speech-only.sh <serial> <action>

Replace <action> with exactly one of:
tab reverse left right up down enter space back listen stop

Do not run any other shell command or tool. Do not inspect source, files, transcripts, app metadata, screenshots, XML or UI trees. Do not use adb, Mobium, app_map, app_text, focus metadata, or launch apps.

Rules:
- Use one action per invocation. Base the next action only on speech printed so far.
- Give a brief first-person comment about what was clear, expected, or missing. Do not write hidden reasoning or long analysis. Use comments without unescaped straight apostrophes.
- If output says `[withheld ACTION: review new speech first]`, the key did not run. Read the additional speech and decide again; never count a withheld action as performed.
- Stop immediately at confusion, loss of context, silence you cannot explain, or a need to guess. Do not recover by guessing hidden focus or retrying an unclear control.
- <Safety boundary for this task, e.g. "Never approve a sign-in, delete or copy a key, connect a machine, or change credentials/data.">
- On success, confusion, or after at most <N> keyboard actions, run the same command with `stop` and a final comment stating the outcome and first obstacle.

Return at most 4 bullets: outcome, first obstacle, and whether anything changed.
```

For the 007droid tasks, keep the safety line task-specific: approval sessions may ask the participant to deny an unexpected request, but never approve; enrollment inspection sessions leave all data unchanged and do not delete, copy or connect.

## 4. While the participant runs

The facilitator does not send keys, read the screen, give hints, inspect the UI or edit the transcript. Do not poll the subagent. A participant who asks for help has reached confusion and should stop the session.

The recorder enforces the boundaries:

- `SESSION` is bound to the serial and TalkBack PID; use a fresh name per task.
- `COMMENT` is logged before the next action. The timestamp precedes the action.
- `[withheld ...]` means delayed speech arrived before the key was dispatched; the key did not run.
- The cursor advances only after the transcript write succeeds.
- `stop` closes the recorder and marks the session ended.
- Only actions `tab`, `reverse`, `left`, `right`, `up`, `down`, `enter`, `space`, `back`, `listen` and `stop` depend on the device; `listen` presses no key.

If the subagent fails, is interrupted, or runs out of capacity mid-session, close that session and start a new fresh participant with a new session name. Do not let a facilitator-contaminated continuation stand in for a fresh participant.

## 5. Cleanup

After the participant returns, close an unclosed recording if necessary and capture the transcript:

```sh
ls -la "build/speech/<session>"
cat "build/speech/<session>/transcript.txt"
```

Restore TalkBack logging to `ERROR` and restore the screen reader to its recorded initial state using the same TalkBack settings path and `mobium_app_accessibility`. End the Mobium session, then verify the device rather than assuming it worked:

```text
mobium_app_launch app=com.google.android.marvin.talkback activity=com.android.talkback.TalkBackPreferencesActivity
mobium_app_tap target=text=Advanced settings
mobium_app_tap target=text=Developer settings
mobium_app_tap target=text=Log output level
mobium_app_tap target=text=ERROR
mobium_app_wait_for target=text=ERROR
mobium_app_accessibility setting=screen_reader value=off
mobium_app_session action=end
```

```sh
adb -s "$SERIAL" shell 'settings get secure enabled_accessibility_services; settings get secure tts_default_synth'
```

The service should be back to the recorded initial value (commonly `null`) and the TTS engine unchanged. Note any cleanup exception. Use `mobium_app_current` after cleanup only if restoring/verifying the app foreground is needed.

## 6. Publish evidence

Copy completed transcript files to stable report paths only after removing secrets and confirming they contain only disposable test data. Keep participant comments separate from facilitator findings.

The report should include:

- Test conditions: guest/Android, APKs, hashes, commit/local changes, and recorder version.
- One task per participant, with a link to the full transcript.
- Participant quotes and first-person observations, followed by facilitator analysis of the first obstacle.
- Outcomes as completed, incomplete/blocked, or untested; never upgrade a silent or unconfirmed action into success.
- Limitations: simulated participant, text logged for TalkBack TTS rather than verified audio, automation/response timing not human performance, delayed-speech/withheld-key behavior, and timeout/deadline effects.
- Cleanup result and any remaining fixture/data state.
- For 007droid, update `docs/usability-sessions.md`, `docs/accessibility-walkthrough.md` and `DEVELOPMENT.md` as appropriate, and leave user-owned app/test edits out of report commits.

Useful references: `docs/accessibility-walkthrough.md` for the coverage matrix and `scripts/speech-only.sh` for the recorder implementation. Human audible review and continuous-audio testing are optional follow-ups, not gate requirements; this skill establishes basic accessibility soundness from what a fresh keyboard-and-speech participant could understand.
