# Changelog

All notable changes to this project will be documented in this file.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), newest version first.
The `[Unreleased]` section is shown as the plugin's change notes and is renamed to the version on release
(`./gradlew patchChangelog`).

## Unreleased

### Added
- Review priority levels (High / Medium / Low) in Understand; the exact score stays in its own column.
- Hotspot map: shaded "Needs attention" zone (high churn, mostly written by AI).
- Agent hooks as the primary signal: when the hook log exists, attribution follows what the agents report, and disk
  changes no hook explains (formatter, Git) count as the developer's own tools. Can be turned off in the settings.
- Tools | Set Up SmartLens Agent Hooks…: installs a portable hook script and a Claude Code `PostToolUse` hook (local
  files only) and copies the Codex configuration to the clipboard. The hook also logs shell commands, whose file
  changes the edit tools do not report.

### Changed
- "Skills" are now called "features" (APIs, language features, annotations), to avoid confusion with agent skills.
- Overview shows three headline numbers, one per view; the agent-assisted commit share moved out of the dashboard.

### Fixed
- Typing right after an agent changed a file on disk was lost (a 3 s time window hid it); document reloads are now
  detected exactly.

### Removed

## 0.2.1 - 2026-12-23

### Fixed

- Opening a file from a SmartLens view no longer uses `FileEditorManager.openFile(VirtualFile, boolean)`, which is
  deprecated in IntelliJ IDEA 2026.3 (Marketplace verification warning).

## 0.2.0 - 2026-11-01

### Added

- Overview tab: a dashboard with headline numbers, pending changes by origin, the new skills agents used most, and a
  hotspot map (commits vs. share written by AI, bubble size = risk). Charts have tooltips and open files on click;
  the Learn, Understand and Risk tables remain for exact values and sorting.
- Settings: "Your other Git e-mails" to recognize your own commits made with other identities (e.g. GitHub no-reply addresses).
- End-to-end test that runs the plugin in a headless IDE against a real Git repository.
- Opt-in studies (attribution scenarios, mining of open-source repositories, tool-window renderer), excluded from the default test run.

### Changed

- Licensed under the Apache License, Version 2.0 (previously CC BY-ND 4.0 headers).
- Tables keep the ranking computed by the analysis (highest priority/risk first) until a column header is clicked.
- File columns show the file name first, then its directory; numeric columns use a fixed, compact width.
- Untracked files are read directly from Git, so files an agent has just created show up immediately.
- Learn no longer reports imports of the project's own packages as new skills.
- Risk ignores dotfiles (e.g. `.gitignore`) and Markdown documents.
- Risk summary shows the primary developer e-mail and the number of aliases instead of every address.

### Fixed

- Understand and Risk listed the lowest priority/risk first.
- New files created by an agent were missing from Understand until the IDE's change list refreshed.
- The agent hook log (`.smartlens/agent-edits.jsonl`) appeared as an agent change when it was not git-ignored.

## 0.1.0 - 2026-10-15

### Added

- Attribution of pending changes to an AI agent, the developer, or both, from external file changes, editor edits,
  an optional agent hook log, and `Co-authored-by` trailers in the Git history.
- SmartLens tool window (Tools | SmartLens) with three tabs: Learn, Understand and Risk.
- Settings page (Settings | Tools | SmartLens): agent identities, hook log path, code file extensions, number of
  commits to analyze, and the Git quiet period.
- Refresh and Reset Attribution actions.
