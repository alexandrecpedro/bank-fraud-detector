---
name: check-step
description: Check the file the user has just written and give the commit commands.
argument-hint: "[file]"
disable-model-invocation: true
---

Check $ARGUMENTS (or, without it, what `git status` shows as changed). Do not edit project code.

1. Read only the changed files.
2. Run `.claude/scripts/mvn-quiet.sh test-compile`, or `test -Dtest=<related tests> -Djacoco.skip=true` if there are any.
3. Report problems as `file:line` with the fix. If it is correct, say so in one line.
4. Give the `git add` and `git commit` commands (Conventional Commits in English). Do not run them.
