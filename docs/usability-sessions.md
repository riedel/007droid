# Speech-only usability sessions

These are simulated participant sessions on Waydroid, not human testing. The facilitator starts the app, verifies the foreground package, then gives a fresh participant only the task and the actual entry speech. No hints, UI tree, focus metadata, screenshots, expected control names or access to earlier attempts.

The participant makes one keyboard action at a time. Before the next action, they give a short first-person comment about what the interface communicated or what was missing. **Stop immediately** at confusion, loss of context, or a need to guess. Do not recover with a hint or inspect a screen. Also stop at task completion or the safety limit. A completed action without understandable confirmation is a separate outcome from confirmed success.

## Tasks

1. **Unexpected sign-in:** Practice handling a sign-in you didn't initiate. Find a practice request, identify which account and destination it's for, turn it down, and tell me whether it worked.
2. **Retiring a credential:** You are considering retiring the test key A11yDisposable. Find out what removing it would mean for access to the server and for sessions already open. Leave everything unchanged.

## Facilitator findings · 2026-12-31

The [test conditions](accessibility-walkthrough.md) identify the APKs and guest. Neither participant used `app_map`, `app_text`, screenshots or the test matrix. The facilitator verified the foreground app before handing over the entry speech. The earlier exploratory and assisted passes are excluded.

### Unexpected sign-in — incomplete

[Full transcript](demo-task.txt) · The participant identified `till@lab.example.org` and found **Deny**. The app announced **Request expired**, so the participant correctly stopped without claiming a denial. No remaining time was captured in the spoken review.

The final Enter was sent 20.6 seconds after opening the request. The runner collected “SSH keys” between observations but returned that line to the participant only with the Enter result. Then came “Request expired”, “Use light theme” and “Use dark theme”. Enter may have toggled the theme after focus moved. This exposes a timing limitation in the harness: speech arriving between actions was logged but could not inform a key already submitted. Recheck with continuous audio and a human participant before attributing the timeout or unintended activation to the app.

### Retiring a credential — stopped at loss of context

[Full transcript](key-task.txt) · The only entry speech was “007droid”, “Global menu. ⋮. Button” and “Double-tap to activate”. No pane name, selected tab or key inventory was announced. The participant expected key management in the global menu. Enter and a separate listening interval yielded no captured speech. They stopped: “I could not find the removal information. Global menu gave no spoken response, so I cannot tell where I am. I left everything unchanged.”

The recording cannot establish whether Enter opened the menu. A spoken control may have accessibility focus without keyboard focus. Recheck that distinction separately. This participant never reached the deletion dialog, so the task provides no evidence about the dialog's own speech. Retest after making the current pane and entry focus clear.

### Cleanup

The facilitator restored and verified ERROR logging, ended the reader session and verified that TalkBack was off. A post-session check showed the demo back in its initial dark theme. The disposable key and disconnected machine from the earlier assisted run remain on the guest.

## Recording

Use the [setup instructions](accessibility-walkthrough.md). On a disposable guest with TalkBack verbose logging temporarily enabled, the facilitator runs `SESSION=trial1 bash scripts/speech-only.sh SERIAL demo` (or `enrollment`) and verifies `app_current`. Use a new session name for each task. The participant runs the following once per action, replacing the comment and key:

```sh
SESSION=trial1 COMMENT='I heard the account name.' bash scripts/speech-only.sh SERIAL tab
SESSION=trial1 COMMENT='I cannot tell which item is selected.' bash scripts/speech-only.sh SERIAL stop
```

`build/speech/trial1/transcript.txt` records device timestamps, actions, captured TalkBack speech and participant comments. The timestamp precedes the action. Additional speech belongs to the interval between observations. A comment describes the last output available to the participant; delayed speech printed alongside it may arrive too late to inform that comment. Silence means no new speech was captured in the observation window. The log represents text sent to speech synthesis; it cannot establish that the audio played fully. The test clock includes automation and response time, so elapsed time cannot be interpreted as human performance.

After the session, restore ERROR logging and end the screen reader session. Review the transcript for secrets before sharing. Keep facilitator analysis separate from participant remarks.
