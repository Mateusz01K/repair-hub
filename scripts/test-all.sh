#!/usr/bin/env bash
# Runs every test suite: Java API, TypeScript panel, Python agent, C++ bench.
set -uo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
failed=()

suite() {
  local name="$1"; shift
  echo; echo "=== $name ==="
  if ! (cd "$root/$1" && shift && eval "$*"); then failed+=("$name"); fi
}

suite "API (JUnit + Testcontainers)" api "./mvnw -q test"
suite "Web (Vitest)" web "[ -d node_modules ] || npm ci; npm run typecheck && npm test"
suite "Agent (pytest)" agent "python3 -m pytest -q"
suite "Bench (doctest)" . "./scripts/bench.sh"

if [ ${#failed[@]} -gt 0 ]; then echo; echo "FAILED: ${failed[*]}"; exit 1; fi
echo; echo "All test suites passed."
