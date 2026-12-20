# SmartLens

An IntelliJ IDEA plugin for developers who work with AI agents. It works out which pending changes came from an
agent and which came from you. From that it shows three views:

| Tab | Question it answers |
|---|---|
| **Learn** | Which features (APIs, language features, annotations) did AI agents use that never appear in *your own* commits? |
| **Understand** | Which pending changes should I review first? Double-click a row to open the diff. |
| **Risk** | Which files changed often, were mostly written by AI, and are ones I barely know (regression hotspots)? |

Open it from **Tools | SmartLens**. Settings are in **Settings | Tools | SmartLens**. If you commit with several
Git identities (e.g. a GitHub no-reply address), list them under *Your other Git e-mails* so your own commits count
as yours.

## How attribution works

SmartLens works in one of two modes, per project.

**With agent hooks (recommended, primary signal).** Run **Tools | Set Up SmartLens Agent Hooks…** once per
project. Each agent tool call is then logged to `.smartlens/agent-edits.jsonl`, and attribution follows that log:

| Evidence | Attributed to |
|---|---|
| A hook entry names the file | AI agent |
| A disk change followed by a hooked agent's shell command (within 2 min) | AI agent |
| Editor edits just before a hook entry that no disk change explains (an agent working through the IDE editor) | AI agent |
| Disk changes that no hook explains (formatter, code generator, Git) | Developer (own tools) |
| Other edits typed in the IDE editor | Developer |

**Without hooks (heuristics).** Used when no hook log exists, or when *Use agent hooks as the primary signal* is
off in the settings:

| Signal | Attributed to |
|---|---|
| A file changes on disk from outside the IDE (VFS refresh), e.g. by Claude Code, Codex or Aider | AI agent |
| Edits typed in the IDE editor | Developer |
| Entries in the agent hook log, if any | AI agent (extra signal) |

In both modes, commits whose author or `Co-authored-by` trailer matches an agent identity count as agent work in
the history. A file edited by both is **Mixed**: it scores below agent-only changes and above developer-only
changes. Document reloads after a change on disk are never counted as typing. Without hooks, disk changes made while
Git works (checkout, rebase, merge, ...) are ignored for a short quiet period after HEAD moves. Attribution is kept
in the workspace file (`.idea/workspace.xml`), so it stays private, and is reset for a file once the file has no
pending changes left.

### Agent hooks

The setup action writes only local files:

- `.smartlens/hooks/smartlens-hook.sh`: the hook. POSIX `sh`, no `jq` needed; it logs the file path (never file
  contents) and never makes the agent's tool call fail.
- `.claude/settings.local.json`: a Claude Code `PostToolUse` hook for `Edit|Write|MultiEdit|NotebookEdit|Bash`
  (personal settings, not committed). `Bash` is included because files changed by shell commands are not
  reported by the edit tools.
- `.git/info/exclude`: keeps `.smartlens/` out of Git.

For **Codex**, the action copies this snippet to the clipboard; paste it into `~/.codex/config.toml` or a trusted
project's `.codex/config.toml` (Codex runs project hooks only for trusted projects). Codex reports its edits as
`apply_patch` calls, and the hook reads the file paths from the patch, which is best effort.

```toml
[features]
hooks = true

[[hooks.PostToolUse]]
matcher = "^(apply_patch|Edit|Write|Bash)$"
[[hooks.PostToolUse.hooks]]
type = "command"
command = 'sh "$(git rev-parse --show-toplevel)/.smartlens/hooks/smartlens-hook.sh" codex'
timeout = 10
```

Any other agent can write the same format, one JSON object per line: `agent`, `tool`, `ts` (epoch seconds) and,
for file edits, `file` (absolute or project-relative). A line without `file` records a call such as a shell
command.

## Scores

```
familiarity = lines you added to the file / all lines added to it        (from git history)

review priority = 100 * (0.5 * originScore + 0.3 * size + 0.2 * (1 - familiarity))
    originScore: agent 1.0, mixed 0.6, unknown 0.3, developer 0.0
    size        = min(1, log(1 + added + deleted) / log(301))

risk = 100 * churn * (0.4 + 0.3 * agentShare + 0.3 * (1 - familiarity)) * (0.85 + 0.15 * min(1, (authors - 1) / 4))
    churn = log(1 + commits) / log(1 + maxCommits)
```

The features in **Learn** are those found in lines added by agent commits and agent-made pending changes,
minus the features found in lines added by your own commits (matched by `git config user.email`).

## Known limitations

- AI assistants that edit *inside* the IDE editor (e.g. Copilot or JetBrains AI applying a suggestion) count as
  developer edits unless they report through a hook.
- Without hooks, external formatters or code generators that run outside the IDE count as agent edits. With hooks,
  they are recognized, unless they run while a hooked agent's shell command does.
- Commits are attributed as a whole. A commit co-authored by an agent counts as agent work.
- Feature extraction is lexical and tuned for Java and Kotlin.

## Build

```bash
./gradlew test          # unit + light platform tests
./gradlew runIde        # sandbox IDE with the plugin
./gradlew buildPlugin   # build/distributions/SmartLens-<version>.zip
./gradlew verifyPlugin  # JetBrains Plugin Verifier
```

## Releasing

`CHANGELOG.md` is the single source of the release notes: its `[Unreleased]` section becomes the plugin's
change notes (shown in the IDE and on the Marketplace).

1. During development, add every user-visible change under `## [Unreleased]` (Added / Changed / Fixed / Removed).
2. Keep `version` in `build.gradle.kts` at the *next* release (e.g. `0.2.0`) until you publish it.
3. To release, run `./gradlew patchChangelog` (renames `[Unreleased]` to `[<version>] - <date>`), then
   `./gradlew buildPlugin verifyPlugin`, commit, and tag `v<version>`.
4. Bump `version` to the next release and start a new `[Unreleased]` section.

## License

SmartLens is licensed under the [Apache License, Version 2.0](LICENSE).
