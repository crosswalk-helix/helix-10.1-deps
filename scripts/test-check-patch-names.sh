#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of check-patch-names.py on throw-away trees. Run: bash scripts/test-check-patch-names.sh
set -uo pipefail
here=$(cd "$(dirname "$0")" && pwd)
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
fail=0
mk() { # dir source-names...
  local d=$1; shift
  mkdir -p "$tmp/$d/patches"; : > "$tmp/$d/patches/README.md"
  { echo "sources:"; for n in "$@"; do echo "  - name: $n"; done; } > "$tmp/$d/sources.yml"
}
check() { # description expected(pass|fail) root
  local got=fail
  if python3 "$here/check-patch-names.py" "$3" >"$tmp/log" 2>&1; then got=pass; fi
  if [ "$got" = "$2" ]; then echo "ok   $1 ($got)"; else echo "FAIL $1: wanted $2, got $got"; sed 's/^/     /' "$tmp/log"; fail=1; fi
}

mk a alpha beta
: > "$tmp/a/patches/alpha.patch"; printf '## alpha\ntext\n' >> "$tmp/a/patches/README.md"
check "patch named after its source, with a README section" pass "$tmp/a"

mk b pentaho-commons-xul-swing
: > "$tmp/b/patches/commons-xul-swing.patch"; printf '## commons-xul-swing\n' >> "$tmp/b/patches/README.md"
check "patch whose name matches no source" fail "$tmp/b"

mk c alpha
: > "$tmp/c/patches/alpha.patch"
check "patch without a README section" fail "$tmp/c"

check "the real repository" pass "$here/.."
exit $fail
