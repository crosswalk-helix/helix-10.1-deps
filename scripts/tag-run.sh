#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Tags the manifests a run committed as registry-YYYYMMDD-N (docs/tags.md, CWBA-1325). Off unless the workflow asks:
# tagging is a release step and needs the user's policy yes first.
# usage: tag-run.sh <run id> <run url> [--dry-run]
# Run inside a full clone of this repository with origin reachable. A run that committed no manifest gets no tag.
set -euo pipefail
run="$1"; url="$2"; dry="${3:-}"
git fetch -q --tags origin main
commit="$(git log origin/main --format=%H --grep="^Manifests of run ${run}\$" -1)"
if [ -z "$commit" ]; then echo "run $run committed no manifest: no tag"; exit 0; fi
files="$(git log origin/main --format= --name-only --grep="^Manifests of run ${run}\$" | sort -u | sed '/^$/d')"
for attempt in 1 2 3; do
  name="$(git tag -l 'registry-*' | python3 "$(dirname "$0")/next-tag.py" "$(date -u +%Y%m%d)")"
  msg="$(printf 'Registry run %s\n%s\n\nManifests committed by this run:\n%s\n' "$run" "$url" "$files")"
  if [ "$dry" = --dry-run ]; then echo "would tag $commit as $name"; echo "$msg"; exit 0; fi
  git -c user.name="helix-10.1-deps builder" -c user.email="builder@users.noreply.github.com" tag -a "$name" -m "$msg" "$commit"
  if git push -q origin "refs/tags/$name"; then echo "tagged $commit as $name"; exit 0; fi
  # another run took the name: drop ours, read the tags again, take the next
  git tag -d "$name" >/dev/null; git fetch -q --tags origin
done
echo "::error::could not push a run tag"; exit 1
