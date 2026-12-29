#!/usr/bin/env bash
# Runs the Maven Wrapper and prints only what matters; the full log stays in a temporary file.
# Usage: .claude/scripts/mvn-quiet.sh <goals and options>
set -u

cd "$(dirname "$0")/../.." || exit 1
log=$(mktemp "${TMPDIR:-/tmp}/mvn-quiet.XXXXXX")

./mvnw -B "$@" >"$log" 2>&1
status=$?

if [ "$status" -ne 0 ]; then
  # Compilation errors, failed tests and failed checks.
  grep -E '^\[ERROR\]|<<< (FAILURE|ERROR)|Tests run: [0-9]+, Fail.*Skipped: [0-9]+$' "$log" \
    | sed -E 's/ -> \[Help [0-9]+\]//' \
    | grep -vE '^\[ERROR\] *$|\[Help|Re-run Maven|full stack trace|For more information' \
    | head -40
fi

grep -E 'Tests run: [0-9]+, Fail.*Skipped: [0-9]+$|BUILD (SUCCESS|FAILURE)|coverage checks' "$log" | tail -4
echo "exit=$status log=$log"
exit "$status"
