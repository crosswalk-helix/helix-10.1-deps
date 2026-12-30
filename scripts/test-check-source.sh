#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2026 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of the Business Source License allow-list in check-source.sh, on throw-away repositories. Run: bash scripts/test-check-source.sh
set -uo pipefail
here=$(cd "$(dirname "$0")" && pwd)
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
phrase="Business Source License"
fail=0
git_() { git -c user.name=t -c user.email=t@localhost "$@"; }
mk() { # new repository in $tmp/$1 with an Apache licence file
  mkdir -p "$tmp/$1"; git -C "$tmp/$1" init -q; printf 'Apache License\nVersion 2.0\n' > "$tmp/$1/LICENSE"
  git_ -C "$tmp/$1" add -A; git_ -C "$tmp/$1" commit -q -m base
}
add() { # add repo file text -> commit hash
  mkdir -p "$(dirname "$tmp/$1/$2")"; printf '%s\n' "$3" > "$tmp/$1/$2"; git_ -C "$tmp/$1" add -A; git_ -C "$tmp/$1" commit -q -m "$4"; git -C "$tmp/$1" rev-parse HEAD
}
drop() { git_ -C "$tmp/$1" rm -q "$2"; git_ -C "$tmp/$1" commit -q -m "drop $2"; }
check() { # name expected(pass|fail) repo source-repository allowlist
  local name=$1 want=$2 repo=$3 src=$4 list=$5 got=fail
  if SOURCE_REPOSITORY="$src" BSL_ALLOWLIST="$list" bash "$here/check-source.sh" "$tmp/$repo" HEAD "$tmp/out.json" >"$tmp/log" 2>&1; then got=pass; fi
  if [ "$got" = "$want" ]; then echo "ok   $name ($got)"; else echo "FAIL $name: wanted $want, got $got"; sed 's/^/     /' "$tmp/log"; fail=1; fi
}

# Repository A: one listed commit adds the phrase to a script, a later listed commit removes it; the tree holds it in one listed path.
mk a
c1=$(add a tools/run.sh "# $phrase header" "add header")
drop a tools/run.sh; c2=$(git -C "$tmp/a" rev-parse HEAD)
add a scanner/scan.py "PATTERN = '$phrase'" "scanner" >/dev/null
list="$tmp/list.txt"
printf '# test\ncommit|org/a|%s|adds\ncommit|org/a|%s|removes\npath|org/a|scanner/scan.py|pattern\n' "$c1" "$c2" > "$list"
check "listed commits and path pass"                         pass a org/a  "$list"
check "same list, other source repository fails"             fail a org/b  "$list"
check "same list, no source repository fails"                fail a ""     "$list"
check "no list entries fail"                                 fail a org/a  /dev/null

# Another commit that adds the phrase is not covered, even in a listed path or by a listed repository.
c3=$(add a docs/note.txt "see $phrase" "other commit"); drop a docs/note.txt
check "an unlisted commit in history fails"                  fail a org/a  "$list"

# Repository B: the phrase in an unlisted path of the tree.
mk b; printf '# test\npath|org/b|scanner/scan.py|pattern\n' > "$tmp/list-b.txt"
add b scanner/scan.py "PATTERN = '$phrase'" "scanner" >/dev/null
check "listed path alone passes"                             pass b org/b  "$tmp/list-b.txt"
add b src/Other.java "// $phrase" "other path" >/dev/null
check "an unlisted path in the tree fails"                   fail b org/b  "$tmp/list-b.txt"

# A short hash or a missing reason is refused.
printf 'commit|org/a|%s|x\n' "${c1:0:10}" > "$tmp/short.txt";  check "a short hash in the list is refused" fail a org/a "$tmp/short.txt"
printf 'path|org/b|scanner/scan.py|\n' > "$tmp/noreason.txt"; check "an entry without a reason is refused" fail b org/b "$tmp/noreason.txt"

# The root licence file is found in any letter case.
i=0
for name in LICENSE.txt License.txt license.TXT LICENSE; do
  i=$((i+1)); d="$tmp/case-$i"; mkdir -p "$d"; git -C "$d" init -q; printf 'Apache License\nVersion 2.0\n' > "$d/$name"
  git_ -C "$d" add -A; git_ -C "$d" commit -q -m base
  if SOURCE_REPOSITORY=org/c BSL_ALLOWLIST=/dev/null bash "$here/check-source.sh" "$d" HEAD "$tmp/case.json" >/dev/null 2>&1 && grep -q "\"licence_file\": \"$name\"" "$tmp/case.json"; then echo "ok   root licence file $name"; else echo "FAIL root licence file $name not found"; fail=1; fi
done

# Licence kinds of known texts (kind() in check-source.sh).
eval "$(sed -n '/^kind() {/,/^}/p' "$here/check-source.sh")"
kind_is() { local got; got=$(printf '%s' "$2" | kind); if [ "$got" = "$3" ]; then echo "ok   kind: $1 ($got)"; else echo "FAIL kind: $1: wanted $3, got $got"; fail=1; fi; }
kind_is "MPL 2.0 text with its Secondary Licenses" 'Mozilla Public License Version 2.0 ... "Secondary License" means either the GNU General Public License, Version 2.0, the GNU Lesser General Public License, Version 2.1, the GNU Affero General Public License, Version 3.0, or any later versions of those licenses.' MPL-2.0
kind_is "MPL 1.1 text" 'MOZILLA PUBLIC LICENSE Version 1.1 ... The contents of this file are subject to the Mozilla Public License' MPL-1.1
kind_is "LGPL 3 or later header" 'is free software: you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License as published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version.' LGPL-3.0
kind_is "LGPL 3 licence text" 'GNU LESSER GENERAL PUBLIC LICENSE Version 3, 29 June 2007' LGPL-3.0
kind_is "LGPL 2.1 header" 'This program is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General Public License, version 2.1 as published by the Free Software Foundation.' LGPL-2.1
kind_is "LGPL 2.1 licence text" 'GNU LESSER GENERAL PUBLIC LICENSE Version 2.1, February 1999' LGPL-2.1
kind_is "Apache 2.0 text" 'Apache License Version 2.0, January 2004' Apache-2.0

# The reviewed list itself: exactly 4 commits (full hashes) and 3 paths, all for rmansoor/pentaho-platform, each with a reason.
real="$here/bsl-allowlist.txt"
n_c=$(grep -c '^commit|rmansoor/pentaho-platform|[0-9a-f]\{40\}|.\+' "$real"); n_p=$(grep -c '^path|rmansoor/pentaho-platform|[^|]\+|.\+' "$real")
n_all=$(grep -vc '^[[:space:]]*\(#\|$\)' "$real")
if [ "$n_c" = 4 ] && [ "$n_p" = 3 ] && [ "$n_all" = 7 ]; then echo "ok   reviewed list: 4 commits, 3 paths, nothing else"; else echo "FAIL reviewed list has $n_c commits, $n_p paths, $n_all entries"; fail=1; fi
exit $fail
