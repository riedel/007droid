# TalkBack and keyboard walkthrough

Use the [task sessions and full transcripts](usability-sessions.md) for the stop-on-confusion assessment. The baseline and exploratory reports are archived in `db6b3c5`. A button can be reachable while the information needed to use it safely remains inaccessible.

## Test conditions

On 2026-12-31, `devenv --no-tui --profile waydroid shell -- waydroid-check` verified Android 13 at `192.168.240.112:5555`, with official Google TalkBack `17.2.0.1032531236`. The latest run used `94d1c6b` with local `EnrollmentScreen.kt` blob `ce991262669ac7400cd0229f8125e081034db047`, `EnrollmentActivity.kt` blob `70cf6ddd6f79c4768a600afed5e08fd069f0bf24`, and `EnrollmentScreenTest.kt` blob `bbc367d2990b04fe42eda55be5ee66c7971b1d80`; the enrollment build was reinstalled with `install -r` before the final session. The guest was rebooted during preflight after a SurfaceFlinger crash in a discarded attempt; the final clean session ran after TalkBack was re-enabled.

On 2027-01-02, the configured debug app was built from `ea5706b` with the local Global menu announcement change (later committed as `2ef7736`) and updated in place with the repository's pinned `devenv` and Waydroid workflow; app data was preserved. The guest ran Android 13 with Google TalkBack 17.2 and eSpeak selected. A fresh simulated participant used the keyboard-only recorder and stopped at the first unclear transition. Raw recorder output and artifact/device identifiers remain local.

| Launcher | Artifact | SHA-256 |
|---|---|---|
| `dev.droid007` | `app/build/outputs/apk/debug/app-debug.apk` | `75ae264fcb5834d9d10e66af80c75c4cad2b5fde185282a9d5438e5b3a314e4f` |
| `dev.droid007.enrollment` | `app/build-enrollment/outputs/apk/debug/app-debug.apk` | `55e93a58c9997a50fb2f3262f55dbe8b450def5922139a5ce06063939321eabf` |

These launcher/artifact entries document the historical 2026-12-31 sessions; the `.enrollment` variant is not built by the current project. Enrollment is available in the current app's default package, `de.tillr.droid007`.

1. Follow [Mobium setup](../README.md#waydroid-keyboard-and-speech). Restrict verbose speech logs to disposable data. Keep display settings unchanged. Start the configured app at its launcher. Record any system prompt separately.
2. The facilitator runs `SESSION=trial1 bash .agents/skills/android-dev-kit/scripts/speech-only.sh SERIAL launch` with the default `config/android-app.env` package. Use a fresh session name, verify the foreground package with `app_current`, and hand over only the launch speech and task goals. Start each test **after** the correct app is open. Withhold this matrix, past results, source, UI trees, screenshots and expected labels. The tester runs `SESSION=trial1 COMMENT='Participant feedback' bash .agents/skills/android-dev-kit/scripts/speech-only.sh SERIAL tab` with one action per call: `tab`, `reverse`, `up`, `down`, `left`, `right`, `enter`, `space`, `back`, `listen` or `stop`. A withheld key did not run. Review the additional speech before acting.
3. Use only spoken words to identify the pane, selected item, status, available actions and consequences. Do not use `app_map`, `app_text`, `app_press` focus feedback, speech-tool element annotations, direct focus, gestures, internal launches or test injection. Stop at confusion or uncertainty. Never confirm an ambiguous action. On Waydroid, Tab can miss static content; findings describe this keyboard path.
4. Record the first obstacle, leaving any diagnostic retries to a separate run. Distinguish **blocked** prerequisites, **untested** cases and **passed** observations. If a parent fails, identify its dependent tasks instead of counting each as a separate defect.
5. Restore the original theme, remove only records created for this run, restore TalkBack logging to ERROR and end the session. Record cleanup exceptions. Keep private keys, passwords, user data and raw device logs out of the report.

For an app-state cross-check on a disposable debug build, follow the
[project facilitator-trace skill](../.agents/skills/007droid-a11y-review/SKILL.md).
Enable and collect its sidecar only from the facilitator workspace. The
participant must be isolated in a separate workspace with only the
speech-recorder action tool available; otherwise skip the simulated participant
run. A trace can distinguish an app focus/state transition from a missing
speech-log fragment, but it does not prove that speech was audible.

## Decision criteria

At each transition, ask the tester to answer from the transcript:

- Where am I now? What changed, and which item or account am I working with?
- What status or problem needs attention? Which information is verified?
- What will the focused action do? What will it leave unchanged? How do I cancel safely?
- After acting, what happened, and where did focus return?

Record a missing answer separately from being unable to move focus. For example, “Cancel” and “Delete key” alone do not identify the key, whether pending approvals end, whether server access changes, or whether existing sessions end. A line such as `(nothing) — Cancel (button)` supplies **no speech**. The words following the dash are automation metadata.

Before any synthetic approval, check whether speech identifies the account, verified destination, key, fingerprint, forwarding hop if present, unverified caller hints, warning and deadline. Check that the selected action is unambiguous and that the outcome names what happened. Back, expiry and stale actions must never approve. Only exercise approvals against disposable test profiles.

On management screens, listen for the selected tab, field names, validation, key protection, host trust, allowed keys, connection state and removal consequences. Cancel file pickers and destructive dialogs involving existing data. Leave live connection, pairing, credential export and authorization to a separately provisioned disposable lab.

## Route matrix

The tests supply expected outcomes. Replace each test's `performClick()` and `performScrollTo()` with keyboard discovery, focus and activation. An assertion that text is displayed calls for a separate speech check.

| Route | Expected observation | Source |
|---|---|---|
| Home → Global menu → close | Opening announces the menu and its available import, export, and color-scheme actions; actions are keyboard reachable, and dismissal returns focus safely. | [EnrollmentScreen.kt:186–195, 340–397][enroll] |
| Demo home → theme → restore → each key | Named controls; selected account matches the prompt. Listen on entry for “Review request …” and identity. | [ApprovalScreenTest:41–89][ui] |
| Lab server → Back | Request denied; recent activity names Lab server; no decision buttons remain. | [ApprovalScreenTest:81–89][ui] |
| New sample → Approve once; separate sample → Deny | Exactly one terminal outcome per request. Recheck focus on return; repeated input cannot reverse a decision. | [ApprovalScreenTest:91–99][ui], [ApprovalModelTest:12–31][model] |
| Sample → no action until deadline | Announced expiry; no late approval or stale controls. | [ApprovalModelTest:57–77][model] |
| Keys → Add key → fields → validation → cancel | Name, destination hostname, account, trusted host public key, protection choice and Generate key accessible. Check instructions and errors as well as button names. | [EnrollmentScreenTest:45–51][home] |
| Machines → Add machine → fields → validation → cancel | Hostname or IP:port, account, remote socket, trusted workstation public key, allowed keys and submit/cancel. | [EnrollmentScreenTest:17–24][home] |
| Activity → return to Keys | Recent activity, empty state or recorded outcomes readable; tab changes announced. | [EnrollmentScreenTest:39–43][home] |
| Global menu → theme → reopen → restore | System, Dark, AMOLED and Light reachable; selected scheme identified. | [EnrollmentScreenTest:26–37][home] |
| Global menu → import/export → Back | Config choices and any picker or dialog reachable and dismissible. Check focus return. Do not select personal files. | [EnrollmentScreenTest:26–37][home], [EnrollmentConfigTest][config] |
| Disposable records only → details → actions → removal | Identify setup state, copy public key, inspect allowlist, confirm named deletion and verify revocation. Check visible menu alternative to long press. | [EnrollmentStoreTest][store] |

### Cases requiring additional setup

- [ApprovalScreenTest:41–78, 101–242][ui] and [ApprovalModelTest:32–55][model] also use model injection, retained callbacks, rotation or special layouts. Replacement, cancellation, pending deletion and exact races require their own trigger. A second ordinary request cannot prove replacement while pending.
- Encrypted round trips, incorrect passwords, unknown-key rejection, persistence and software-key portability require disposable data. Keep barriers to opening a form separate from these later checks.
- Direct/forwarded prompts, connection state, remote `ssh-add`, mismatched pins, username and allowlist rejection, pending disconnect and socket teardown require controlled external events. The [legacy lab script](../scripts/lab-waydroid-test.sh) launches a different activity. Its results cannot establish keyboard access from Home.
- Swipe order and large-text layouts remain separate checks. Basic accessibility soundness uses Compose semantics tests plus the recorded keyboard/speech walkthrough.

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
