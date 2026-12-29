"""PreToolUse guard: blocks secrets, edits to applied migrations and verbose Maven runs.

Exit code 2 blocks the tool call and stderr is shown to the model. Anything unexpected allows it.
"""

import json
import os
import re
import subprocess
import sys

VERBOSE_MAVEN = re.compile(
    r"(?:^|[;&|]\s*)(?:\w+=\S+\s+)*\./mvnw\b[^;&|]*\s(?:test|verify|package|install)(?=$|[\s;&|])"
)
QUOTED = re.compile(r"'[^']*'|\"[^\"]*\"")
MIGRATION = re.compile(r"src/main/resources/db/migration/V\d+__.*\.sql$")


def is_committed(path):
    result = subprocess.run(
        ["git", "-C", os.path.dirname(path), "cat-file", "-e", "HEAD:./" + os.path.basename(path)],
        capture_output=True,
    )
    return result.returncode == 0


def check_file(tool, path):
    if os.path.basename(path) == ".env":
        return ".env holds secrets; use .env.example."
    if tool != "Read" and MIGRATION.search(path) and is_committed(path):
        return "Applied Flyway migrations are immutable; create a new V<n>__description.sql."
    return None


def check_command(command):
    if VERBOSE_MAVEN.search(QUOTED.sub("''", command)):
        return "Use .claude/scripts/mvn-quiet.sh with the same goals: it prints only results and failures."
    return None


CHECKS = {
    "Bash": lambda tool, data: check_command(data.get("command", "")),
    "Read": lambda tool, data: check_file(tool, data.get("file_path", "")),
    "Edit": lambda tool, data: check_file(tool, data.get("file_path", "")),
    "Write": lambda tool, data: check_file(tool, data.get("file_path", "")),
}


def main():
    try:
        event = json.load(sys.stdin)
        tool = event.get("tool_name", "")
        check = CHECKS.get(tool)
        reason = check(tool, event.get("tool_input", {})) if check else None
    except Exception:
        return 0
    if reason:
        print(reason, file=sys.stderr)
        return 2
    return 0


sys.exit(main())
