# Speech-only usability sessions

These are simulated participant sessions on Waydroid, not human testing. The facilitator starts the app, verifies the foreground package, then gives a fresh participant only the task and the actual entry speech. No hints, UI tree, focus metadata, screenshots, expected control names or access to earlier attempts.

The participant makes one keyboard action at a time. Before the next action, they give a short first-person comment about what the interface communicated or what was missing. **Stop immediately** at confusion, loss of context, or a need to guess. Do not recover with a hint or inspect a screen. Also stop at task completion or the safety limit. A completed action without understandable confirmation is a separate outcome from confirmed success.

The original sessions and exploratory reports are archived in `db6b3c5`; this report covers the rerun with the latest local enrollment changes.

## Tasks

1. **Unexpected sign-in:** Practice handling a sign-in you didn't initiate. Find a practice request, identify which account and destination it's for, turn it down, and tell me whether it worked.
2. **Retiring a credential:** You are considering retiring the test key A11yDisposable. Find out what removing it would mean for access to the server and for sessions already open. Leave everything unchanged.

## Facilitator findings · 2026-12-31 rerun

The [test conditions](accessibility-walkthrough.md) identify the APKs and guest. Neither participant used `app_map`, `app_text`, screenshots or the test matrix. The facilitator verified the foreground app before handing over the entry speech. Each participant received only one task in a fresh session.

### Unexpected sign-in — expired before denial

[Full transcript](demo-task.txt) · Entry speech was “SSH keys”, “007droid”, “Use light theme. Button” and “Double-tap to activate”. The participant moved from Work Git to **Lab server. till@lab.example.org. Button**, opened its preview, and heard “Review request 1 for till at lab.example.org. SSH sign-in”. They therefore identified the account and destination.

After opening the review, delayed speech announced the theme button and then its activation hint, each causing a Tab action to be withheld. The next completed Tab announced **Approve once. Button**, then **SSH keys** and **Request expired. Recent activity · Lab server**. The participant did not activate approval and stopped:

> The request expired before I could find and activate a denial. I did not approve anything, so I cannot confirm that it was turned down.

The participant never heard a denial control before expiry, so the session provides no evidence that denial is unreachable or mislabeled. The request expired within about 16 seconds of opening the review. Harness latency and withheld keys likely contributed; this run cannot separate that from the app's deadline. Recheck with continuous audio and a human participant.

### Retiring a credential — stopped at a silent Tab in key actions

[Full transcript](key-task.txt) · Entry now announced **SSH keys** and **007droid**. The participant moved past **Global menu** and **+ Add key** to **A11yDisposable**, whose full description included the entire public key. They commented that the long key made the installation instructions hard to follow. The next Tab reached **Actions for A11yDisposable**. Its activation hint arrived late, so the first Enter was withheld; after reviewing the hint the participant submitted Enter again and heard the **Pop-Up Window**, **Copy public key** and its activation hint.

The next Tab produced no captured speech. The participant stopped:

> I stopped without changing anything. After Copy public key, Tab went silent and I lost my place before hearing what removal means.

This run got further than the baseline: the pane name and key actions were announced. It still did not reach deletion or explain how removal affects server access or existing sessions. The silent Tab is the first obstacle on this keyboard route.

### Cleanup

The facilitator restored ERROR logging and ended the reader session. A device check confirmed `enabled_accessibility_services` is `null` and the TTS engine remains `com.reecedunn.espeak`. The participant did not approve a sign-in, delete or copy a key, change credentials, connect a machine or change the theme. The disposable key and disconnected machine from the earlier assisted run remain on the guest.

## Recording

Use the [setup instructions](accessibility-walkthrough.md). On a disposable guest with TalkBack verbose logging temporarily enabled, the facilitator runs `SESSION=trial1 bash scripts/speech-only.sh SERIAL demo` (or `enrollment`) and verifies `app_current`. Use a new session name for each task. The participant runs the following once per action, replacing the comment and key:

```sh
SESSION=trial1 COMMENT='I heard the account name.' bash scripts/speech-only.sh SERIAL tab
SESSION=trial1 COMMENT='I cannot tell which item is selected.' bash scripts/speech-only.sh SERIAL stop
```

`build/speech/trial1/transcript.txt` records device timestamps, actions, captured TalkBack speech and participant comments. The timestamp precedes the action. Additional speech belongs to the interval between observations. A comment describes the last output available to the participant; delayed speech printed alongside it may arrive too late to inform that comment. Silence means no new speech was captured in the observation window. If new speech arrives before a key is pressed, the recorder withholds the key and prints `[withheld KEY: review new speech first]`; the key did not run. The cursor advances only after the transcript write succeeds.

The log represents text sent to speech synthesis; it cannot establish that the audio played fully. The test clock includes automation and response time, so elapsed time cannot be interpreted as human performance. The recorder's mocked-device checks verify late speech withholds keys and a failed transcript write preserves the previous cursor for retry.

After the session, restore ERROR logging and end the screen reader session. Review the transcript for secrets before sharing. Keep facilitator analysis separate from participant remarks.
