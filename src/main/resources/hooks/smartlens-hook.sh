#!/bin/sh
# SmartLens agent hook - https://github.com/vahidetemadi/smartlens (Apache License 2.0)
#
# An AI agent runs this after each of its tool calls (Claude Code or Codex PostToolUse hook), with the call as
# JSON on stdin. It appends one line per edited file, or one line without a file for other calls such as shell
# commands, to .smartlens/agent-edits.jsonl. Only the file path is logged, never file contents.
# Needs sh, tr, grep, sed and date; it never makes the agent's tool call fail.
#
# Usage: sh smartlens-hook.sh <agent-name>

agent="${1:-agent}"
root="${CLAUDE_PROJECT_DIR:-$(git rev-parse --show-toplevel 2>/dev/null || pwd)}"
log="$root/.smartlens/agent-edits.jsonl"
input=$(tr -d '\r\n')
ts=$(date +%s)

# Value of a "key": "value" pair (JSON escapes are kept, so the value can be written back into JSON as is)
value() { sed -E 's/^"[^"]*"[[:space:]]*:[[:space:]]*"//; s/"$//'; }

tool=$(printf '%s' "$input" | grep -oE '"tool_name"[[:space:]]*:[[:space:]]*"[^"]*"' | head -n 1 | value)

# Claude Code: tool_input.file_path / notebook_path.
# Codex apply_patch: "*** Add File: p", "*** Update File: p", "*** Delete File: p", "*** Move to: p".
files=$( {
    printf '%s' "$input" | grep -oE '"(file_path|notebook_path)"[[:space:]]*:[[:space:]]*"[^"]*"' | value
    printf '%s' "$input" | grep -oE '\*\*\* (Add|Update|Delete) File: [^"\\]+|\*\*\* Move to: [^"\\]+' \
        | sed -E 's/^\*\*\* [^:]+: //; s/[[:space:]]+$//'
} | sort -u )

mkdir -p "$(dirname "$log")" 2>/dev/null || exit 0
if [ -z "$files" ]; then
    printf '{"agent":"%s","tool":"%s","ts":%s}\n' "$agent" "$tool" "$ts" >> "$log"
else
    printf '%s\n' "$files" | while IFS= read -r file; do
        [ -n "$file" ] && printf '{"agent":"%s","tool":"%s","ts":%s,"file":"%s"}\n' "$agent" "$tool" "$ts" "$file" >> "$log"
    done
fi
exit 0
