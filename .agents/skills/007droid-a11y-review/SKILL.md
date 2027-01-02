---
name: 007droid-a11y-review
description: Run and record repeatable keyboard and TalkBack accessibility reviews of 007droid on disposable Waydroid.
---

# 007droid keyboard and spoken-output review

Use the shared `agentic-a11y-session` skill for the participant protocol and
the route checklist in `docs/accessibility-walkthrough.md`. This project skill
adds a facilitator-only diagnostic sidecar and the keyboard regression
procedure. It does not replace human audible TalkBack testing.

## Trust boundary

- Use only a disposable Waydroid guest with disposable app data. Never use a
  personal device, profile, keys, credentials, or user data.
- For facilitator setup and device checks, use the configured Mobium MCP when
  it is available in the active session. Use the speech recorder as the
  participant interface; do not expose facilitator MCP tools to the participant.
- The diagnostic trace is available only in the debug APK. Release builds use
  a no-op implementation and never write it.
- The trace contains fixed screen/dialog categories, fixed keyboard/action
  event names, sanitized focus tokens, and wall/elapsed timestamps. It must never receive
  UI text, names, account or key identifiers, endpoints, fingerprints, field
  contents, credentials, or arbitrary state objects.
- Start/finish the trace as facilitator before/after the participant session.
  Use a separate participant session, give it only the task and captured entry
  speech, and restrict it to the `speech-only.sh` one-action command when the
  host supports tool allowlists. Keep host ADB access, the trace script, and
  facilitator output in the facilitator workspace; do not show the participant
  source, prior findings, UI metadata, or trace. If a tool boundary is not
  available, keep the prompt narrow and review the participant's activity for
  signs of source/filesystem inspection before treating the run as usable.
  Record the actual boundary used; do not claim stronger isolation than was
  enforced.
- The app stores the trace in private app files. A debug-only `DUMP`-protected
  action copies only that sidecar into app-specific external files for the
  facilitator to pull; collection clears the device-side copy. Host output is
  created with mode `0700` and the trace with mode `0600` under ignored
  `build/facilitator-a11y/`. Never publish raw trace artifacts.

## Facilitator workflow

1. Pick one task from `docs/usability-sessions.md`. Follow
   `docs/accessibility-walkthrough.md` and the shared skill to verify a
   disposable guest, build/install the debug APK, initialize TalkBack/TTS, and
   record original accessibility settings. Set the TalkBack log output level
   to **VERBOSE**, accept its confirmation dialog, and verify that the displayed
   level is VERBOSE before recording. Use the serial from `waydroid-check`.
2. Before handing over the task, enable a fresh trace:

   ```sh
   bash scripts/facilitator-a11y-trace.sh "$SERIAL" start key-retirement-1
   ```

   Use one new session name per run. Start the speech recorder and hand the
   participant only the task and actual entry speech.
3. Keep the participant focused on one action at a time through the
   `speech-only.sh` interface. Do not send this skill, trace script, ADB/Mobium
   commands, app-private storage paths, repo files, UI trees, screenshots, or
   previous reports. Stop at the first unclear transition. Never confirm
   deletion.
4. After the participant ends the speech recording, disable and collect the
   trace:

   ```sh
   bash scripts/facilitator-a11y-trace.sh "$SERIAL" finish key-retirement-1
   ```

   Compare the trace with participant speech only after the task is over. The
   trace can show app focus/state transitions; it cannot establish that TTS
   audio was audible or understood.
5. Restore TalkBack logging and original screen-reader/TTS settings, remove
   only records created for the run, and verify cleanup. Keep transcripts,
   identifiers, trace files, and device logs local. Record human audible
   validation separately from simulated/log-based observations. Append a dated
   finding to `docs/usability-sessions.md`: identify the tested app revision,
   task, first obstacle, passed/blocked/untested routes, cleanup, and the limits
   of log-derived speech evidence. Update task status instead of treating an
   untested route as a pass.

## Keyboard regression gate

Before a key-retirement run, verify the disposable guest has the dedicated
non-production test key `A11yDisposable`. The participant must not create it.
If the key is absent or ambiguous, mark the task blocked and stop; never
substitute a real or unknown key. Remove only a fixture created for that run.

For keyboard regression, seed only a disposable test key named `A11yDisposable`.
Use an Android Compose test that sends Tab and Enter key events, asserts focus
on the key row and each action, opens the deletion explanation, then dismisses
with Back and confirms the key remains. Keep a test for the allowlisted trace
content: it should contain categories/tokens and timestamps only, not the
disposable key name or any user-provided text. Do not infer a TalkBack playback
pass from the Compose test or trace.

## Interpreting evidence

Keep the first-obstacle report, blocked prerequisites, untested routes, and
passed checks distinct. A missing log fragment is not proof that no audio
played or focus did not move. A debug trace establishes only the app event it
records; only a human listening check can validate audible output.
