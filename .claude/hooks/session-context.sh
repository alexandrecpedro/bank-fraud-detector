#!/usr/bin/env bash
# SessionStart: a short git snapshot, so the session does not spend a tool call on it.
cd "${CLAUDE_PROJECT_DIR:-.}" || exit 0
git rev-parse --is-inside-work-tree >/dev/null 2>&1 || exit 0
echo "Git:"
git status -sb | head -15
git log --oneline -3
