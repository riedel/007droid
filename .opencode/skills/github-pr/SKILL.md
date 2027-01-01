---
name: GitHub PR Workflow
description: Safely inspect, update, verify, and respond to reviews on a 007droid GitHub pull request.
---

# GitHub pull request workflow

Use this skill when asked to work on an existing 007droid PR, rebase its branch, respond to review feedback, wait for CI, or request a follow-up review.

## 1. Establish the exact PR and branch state

Before editing:

```sh
git status --short --branch
git branch --show-current
git remote -v
gh pr view <PR> --repo riedel/007droid \
  --json url,state,headRefName,headRefOid,baseRefName,baseRefOid,statusCheckRollup
gh pr checks <PR> --repo riedel/007droid
```

- Confirm the checked-out branch is the PR head and note its exact commit SHA.
- Inspect local changes before any rebase or checkout. Preserve user work; never reset or discard it.
- If the task is to rebase, fetch the base (`git fetch upstream main`) and compare both sides before running `git rebase upstream/main`.
- Resolve conflicts by preserving valid intent from both sides. Do not skip a commit or take one side wholesale without understanding the change.
- After a rebase, verify status, diff, and merge base. Push rewritten history only with `git push --force-with-lease upstream <branch>`, after confirming the remote branch has not advanced unexpectedly.

## 2. Read reviews and inline threads, not just the overview

Inspect the latest review, all review records, and inline comments:

```sh
gh api repos/riedel/007droid/pulls/<PR>/reviews
gh api repos/riedel/007droid/pulls/<PR>/comments
gh pr view <PR> --repo riedel/007droid --json reviews,latestReviews,reviewRequests,comments
```

Treat a review summary as a map, not the source of truth. Match comments to their commit and current code; check replies and thread resolution. A review overview can be stale or aggregate comments from an older head.

For each finding, independently decide whether it is:

1. **Valid and actionable** — reproduce or trace the behavior, fix it, and add a focused regression test when practical.
2. **Already fixed** — verify the fix is present on the current head and reply in that inline thread with the commit and relevant verification.
3. **Not applicable / false positive** — verify the actual workflow or code path, reply with concise evidence, and resolve or downvote the thread only when appropriate.
4. **Unclear** — investigate before accepting or rejecting it.

Do not blindly accept every automated suggestion. For example, `.gitignore` patterns affect untracked files; they do not prevent staging modifications to files already tracked. Verify with:

```sh
git ls-files --error-unmatch <path>
git check-ignore -v <path>
```

If an ignored file is genuinely untracked and should be committed, force-add only the precise intended path (`git add -f -- <path>`); never force-add broad globs that could include generated or secret files.

## 3. Reply to individual review comments

When asked to acknowledge or respond to feedback, reply to the specific inline thread rather than posting only a general PR summary:

```sh
gh api --method POST repos/riedel/007droid/pulls/<PR>/comments \
  -f body='Specific response with fix or evidence.' \
  -F in_reply_to=<COMMENT_ID>
```

Keep the reply factual. Do not say a finding is fixed until the fix is on the PR head. Do not address Copilot by name unless the user asks.

To formally reject a false-positive Copilot inline finding, GitHub supports a 👎 reaction and resolving its review thread. The reaction endpoint is:

```sh
gh api --method POST repos/riedel/007droid/pulls/comments/<COMMENT_ID>/reactions \
  -f content=-1
```

Resolve a thread using its GraphQL node ID:

```sh
gh api graphql \
  -f query='mutation($threadId:ID!){resolveReviewThread(input:{threadId:$threadId}){thread{id isResolved}}}' \
  -f threadId=<THREAD_NODE_ID>
```

Resolving/downvoting records the disposition but does **not** guarantee Copilot will never raise the finding again in a later review.

## 4. Fix and verify against the project’s pinned environment

- Make the smallest safe change that addresses the real issue.
- Add or update a regression test for behavior or security findings. For UI behavior, prefer a Compose/instrumentation test; for pure decisions, prefer a JVM test.
- Never weaken security boundaries just to satisfy a review. For 007droid, preserve the rules in `AGENTS.md`: approval is bound to one live request; synthetic fixtures stay debug-only; do not expose real enrollment data in screenshots; never silently downgrade hardware-backed signing.
- For local verification, use the repository’s pinned shell. The command below is intentionally broader than CI because it also runs `spotlessCheck`. The current CI-equivalent Gradle task list is maintained in `.github/workflows/ci.yml`:

```sh
devenv --no-tui shell -- ./gradlew \
  spotlessCheck \
  :app:testDebugUnitTest \
  :app:assembleDebug \
  :app:assembleRelease \
  :app:assembleDebugAndroidTest
```

- For a connected test, first run `devenv --profile waydroid shell -- waydroid-check`, use the exact serial it prints, and run only the relevant instrumentation test when possible:

```sh
devenv --profile waydroid shell -- env ANDROID_SERIAL=<serial> \
  ./gradlew :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=<fully.qualified.TestClass>
```

Connected tests install/update an app on the guest. Reuse the authorized guest and avoid clearing app data or changing enrollment state.
- If a local check fails, fix or explain the blocker before relying on hosted CI. Do not use successive PR pushes as the first debugging loop.

## 5. Commit and push focused changes

- Keep commits focused and use Conventional Commit messages.
- This repository has a devenv-managed pre-commit hook; commit inside devenv so the hook has the pinned JDK and tools:

```sh
devenv --no-tui shell -- git add <specific paths>
devenv --no-tui shell -- git commit -m "fix: <concise change>"
git diff --check
git push
```

- Do not amend or force-push unless rewriting the PR branch was requested or required by a rebase. Use `--force-with-lease`, never plain `--force`.
- Follow `AGENTS.md`: have an independent reviewer check each commit and address actionable findings before declaring it complete.

## 6. Efficient asynchronous review–fix loop

Use this loop when the user asks to keep iterating until the PR is clear. Track the exact PR head SHA at every stage; never treat an old review or old CI run as evidence about a newer commit.

1. **Arm an event listener instead of polling.** In a background terminal, run:

   ```sh
   gh event listen \
     --resource https://github.com/riedel/007droid/pull/<PR> \
     --event com.github.pull_request.review.submitted.v1
   ```

   This listener exits after its first matching event, and the event has no review details. It can miss events submitted before it starts. Immediately re-read the PR and reviews after starting it; after each event, fetch the PR/reviews/comments and arm it again before the next wait.

2. **Inspect the review on the current head.** Read all review records and inline comments, and inspect unresolved review threads (for example with the GraphQL `reviewThreads` connection). The overview is only a summary: match each inline finding to its commit, current code, replies, and resolution state. Ignore neither a stale comment nor a newly reopened one without checking it.

3. **Classify and fix findings independently.** Reproduce or trace actionable findings, make the smallest safe change, and add focused regression coverage. Reply to each actionable inline thread only after its fix is pushed. For false positives, reply with specific code/workflow evidence; resolve or downvote only when appropriate. If a security, product, or scope choice needs a human, stop and ask instead of guessing.

4. **Verify before pushing.** Run the pinned local gates from section 4 and relevant connected tests. If a test fails, reproduce and inspect it; distinguish a real failure from an unrelated or environment-specific blocker. Do not call hosted CI green based only on local results.

5. **Commit, independently review, and push.** Use a focused Conventional Commit, have a separate reviewer inspect the commit, address actionable review findings, then push. After pushing, confirm the PR head SHA changed to the commit you tested.

6. **Watch that head’s pipeline once.** Prefer:

   ```sh
   gh pr checks <PR> --repo riedel/007droid --watch
   ```

   Or use `gh run watch <RUN_ID> --repo riedel/007droid --exit-status` for the run associated with the exact pushed head. Do not repeatedly poll. If checks fail, inspect the failed job (`gh run view <RUN_ID> --job <JOB_ID> --log-failed`), reproduce locally when possible, fix, verify, and push before continuing.

7. **Request the next review only after CI passes.** Start/re-arm the event listener, then request the effort level the user asked for. For Lite:

   ```sh
   gh api --method POST \
     repos/riedel/007droid/pulls/<PR>/copilot-code-review \
     -f review_effort=lite
   ```

   A `409` means a review is already pending; do not send duplicates. The review request may not appear in ordinary `reviewRequests`. After the event, fetch fresh reviews/comments and loop from step 2.

8. **Stop only when resolved.** Confirm the latest review is for the latest pushed head, has no active actionable findings, all relevant threads are addressed, and checks for that head pass. If the user asked for asynchronous work, keep the watcher/task active with event listeners and completion notifications rather than sleeping or polling.

## 7. Screenshot workflow and permissions

For screenshot automation, prefer the least-privilege route that actually meets the user’s goal:

- Artifact-only output does not update checked-in README screenshots.
- A bot-created screenshot PR requires the repository to permit Actions to create PRs and a `pull-requests: write` grant.
- A direct bot commit avoids PR creation but writes to the default branch. Use it only when requested, with narrowly staged screenshot paths and existing `contents: write`; verify branch rules/rulesets rather than assuming a `404` from the classic branch-protection endpoint means no protections exist.
- If direct push is blocked by branch policy, report the blocker. Do not silently add permissions, bypass a ruleset, or switch to a more privileged token.

For any generated screenshot or artifact path, compare producer, download, and staging names. Check whether each destination is tracked on the checked-out default branch before deciding whether `.gitignore` applies.
