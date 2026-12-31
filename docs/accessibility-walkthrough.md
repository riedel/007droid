# TalkBack and keyboard walkthrough

Use the [task sessions and full transcripts](usability-sessions.md) for the stop-on-confusion assessment. The [exploratory speech report](speech-only-results.md) and [earlier assisted notes](accessibility-results.md) are separate; the assisted run used nonspoken information and cannot establish blind usability. A button can be reachable while the information needed to use it safely remains inaccessible.

## Test conditions

On 2026-12-31, `devenv --no-tui --profile waydroid shell -- waydroid-check` verified Android 13 at `192.168.240.112:5555`. At `3617ae0`, SHA-256 of each installed `base.apk` matched the local debug artifact:

| Launcher | Artifact | SHA-256 |
|---|---|---|
| `dev.droid007` | `app/build/outputs/apk/debug/app-debug.apk` | `f60a92e86100728f16aef2cf92ca7f1561367c42981ed9a8b6df60d61a3aecbc` |
| `dev.droid007.enrollment` | `app/build-enrollment/outputs/apk/debug/app-debug.apk` | `38d59ba0d3d2914493aefd5ccc14544c60033746c3f9a0605fc8e2d857e82ed7` |

1. Follow [Mobium setup](../README.md#waydroid-keyboard-and-speech). Restrict verbose speech logs to disposable data. Keep display settings unchanged. Start each app at its launcher. Record any system prompt separately.
2. The facilitator runs `bash scripts/speech-only.sh SERIAL demo` or `enrollment`, verifies the foreground package with `app_current` and hands over only the launch speech and task goals. Start each test **after** the correct app is open. Withhold this matrix, past results, source, UI trees, screenshots and expected labels until the tester has submitted the transcript. The tester runs `bash scripts/speech-only.sh SERIAL` with `tab`, `reverse`, `up`, `down`, `left`, `right`, `enter`, `space`, `back` or `listen`. The script returns new TalkBack speech fragments for each action. It cannot certify audio playback or capture utterances between invocations. Treat a capture gap as inconclusive.
3. Use only spoken words to identify the pane, selected item, status, available actions and consequences. Do not use `app_map`, `app_text`, `app_press` focus feedback, speech-tool element annotations, direct focus, gestures, internal launches or test injection. If a keypress is silent, do not infer focus or activate an unknown control. Try a bounded alternate keyboard route, then Back. Never confirm an ambiguous action. Report where independent progress stopped. On Waydroid, Tab can miss static content; findings describe this keyboard path.
4. Recheck a failure with a bounded alternative keyboard route. Record **error** for reproducible blocked navigation, misleading or missing speech on this route, or an unexpected side effect. Distinguish **blocked** prerequisites, **untested** cases and **passed** observations. If a parent fails, identify its dependent tasks instead of counting each as a separate defect.
5. Restore the original theme, remove only records created for this run, restore TalkBack logging to ERROR and end the session. Record cleanup exceptions. Keep private keys, passwords, user data and raw device logs out of the report.

## Decision criteria

At each transition, ask the tester to answer from the transcript:

- Where am I now? What changed, and which item or account am I working with?
- What status or problem needs attention? Which information is verified?
- What will the focused action do? What will it leave unchanged? How do I cancel safely?
- After acting, what happened, and where did focus return?

Record a missing answer separately from being unable to move focus. For example, “Cancel” and “Delete key” alone do not identify the key, whether pending approvals end, whether server access changes, or whether existing sessions end. A line such as `(nothing) — Cancel (button)` supplies **no speech**. The words following the dash are automation metadata.

Before any synthetic approval, check whether speech identifies the account, verified destination, key, fingerprint, forwarding hop if present, unverified caller hints, warning and deadline. Check that the selected action is unambiguous and that the outcome names what happened. Back, expiry and stale actions must never approve. Only exercise approvals in the offline demo. See [PLAN.md, G4A](../PLAN.md#pass-criteria).

On enrollment screens, listen for the selected tab, field names, validation, key protection, host trust, allowed keys, connection state and removal consequences. Cancel file pickers and destructive dialogs involving existing data. Leave live connection, pairing, credential export and authorization to a separately provisioned disposable lab. See [G4B](../PLAN.md#g4b-enroll-real-ssh-keys-and-workstations-from-home).

## Route matrix

The tests supply expected outcomes. Replace each test's `performClick()` and `performScrollTo()` with keyboard discovery, focus and activation. An assertion that text is displayed calls for a separate speech check.

| Route | Expected observation | Source |
|---|---|---|
| Demo home → theme → restore → each key | Named controls; selected account matches the prompt. Listen on entry for “Review request …” and identity. | [ApprovalScreenTest:41–89][ui] |
| Lab server → Back | Request denied; recent activity names Lab server; no decision buttons remain. | [ApprovalScreenTest:81–89][ui] |
| New sample → Approve once; separate sample → Deny | Exactly one terminal outcome per request. Recheck focus on return; repeated input cannot reverse a decision. | [ApprovalScreenTest:91–99][ui], [ApprovalModelTest:12–31][model] |
| Sample → no action until deadline | Announced expiry; no late approval or stale controls. | [ApprovalModelTest:57–77][model] |
| Keys → Add key → fields → validation → cancel | Name, destination hostname, account, trusted host public key, protection choice and Generate key accessible. Check instructions and errors as well as button names. | [EnrollmentScreenTest:45–51][home] |
| Machines → Add machine → fields → validation → cancel | Hostname or IP:port, account, remote socket, trusted workstation public key, allowed keys and submit/cancel. | [EnrollmentScreenTest:17–24][home] |
| Activity → return to Keys | Recent activity, empty state or recorded outcomes readable; tab changes announced. | [EnrollmentScreenTest:39–43][home] |
| Global menu → theme → reopen → restore | System, Dark, AMOLED and Light reachable; selected scheme identified. | [EnrollmentScreenTest:26–37][home] |
| Global menu → import/export → Back | Config choices and any picker or dialog reachable and dismissible. Check focus return. Do not select personal files. | [EnrollmentScreenTest:26–37][home], [EnrollmentConfigTest][config] |
| Disposable records only → details → actions → removal | Identify setup state, copy public key, inspect allowlist, confirm named deletion and verify revocation. Check visible menu alternative to long press. | [EnrollmentStoreTest][store], PLAN.md:166–178 |

### Cases requiring additional setup

- [ApprovalScreenTest:41–78, 101–242][ui] and [ApprovalModelTest:32–55][model] also use model injection, retained callbacks, rotation or special layouts. Replacement, cancellation, pending deletion and exact races require their own trigger. A second ordinary request cannot prove replacement while pending.
- Encrypted round trips, incorrect passwords, unknown-key rejection, persistence and software-key portability require disposable data. Keep barriers to opening a form separate from these later checks.
- Direct/forwarded prompts, connection state, remote `ssh-add`, mismatched pins, username and allowlist rejection, pending disconnect and socket teardown require controlled external events. The [legacy lab script](../scripts/lab-waydroid-test.sh) launches a different activity. Its results cannot establish keyboard access from Home.
- Human audio, swipe order, large-text layouts and the uncoached review in PLAN.md:157–160 remain separate checks.

## Follow-up checks for the reviewer

These are source-based hypotheses. Keep them out of the tester's instructions.

| Source | What to verify from speech |
|---|---|
| [EnrollmentScreen.kt:148–158, 332–345][enroll] | The subtitle changes and the tab has a selected state. After switching tabs, can the user identify the new pane and its contents without cycling back to the navigation bar? Test a meaningful pane title and a keyboard-reachable summary for each page. |
| [EnrollmentScreen.kt:362–381][enroll] | The dialog title and consequences are separate from the buttons. Verify both on entry and when revisiting the explanation. Prefer initial focus on a safe action and a specific name such as “Delete key A11yDisposable”. A title by itself cannot explain server-side cleanup. |
| [EnrollmentScreen.kt:694–708, 740–751][enroll] | Text and checkboxes are siblings. Test a single labeled toggle per option, with the fingerprint independently readable before confirmation. Verify that errors are announced and can be found again. |
| [ApprovalScreen.kt:127–161][approval] | The live heading describes the account and host. The trust details and reported caller are separate. Verify that the user can review each section on demand before deciding, including after an interruption. |

Compose references: [pane titles and live regions](https://developer.android.com/develop/ui/compose/accessibility/semantics), [grouping related semantics](https://developer.android.com/develop/ui/compose/accessibility/merging-clearing). Verify both TalkBack announcements and keyboard traversal after any change.

[enroll]: ../app/src/enrollment/java/dev/droid007/lab/EnrollmentScreen.kt
[approval]: ../app/src/main/java/dev/droid007/approval/ApprovalScreen.kt
[ui]: ../app/src/androidTest/java/dev/droid007/approval/ApprovalScreenTest.kt
[model]: ../app/src/test/java/dev/droid007/approval/ApprovalModelTest.kt
[home]: ../app/src/enrollmentAndroidTest/java/dev/droid007/lab/EnrollmentScreenTest.kt
[config]: ../app/src/enrollmentAndroidTest/java/dev/droid007/lab/EnrollmentConfigTest.kt
[store]: ../app/src/enrollmentAndroidTest/java/dev/droid007/lab/EnrollmentStoreTest.kt
