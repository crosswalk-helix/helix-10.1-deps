#!/usr/bin/env bash
# Checks an upstream checkout before it is built. Usage: check-source.sh <checkout-dir> <commit> <out-json>
# Fails (exit 1) when a licence file at <commit> is not on the allow-list, or when the Business Source License text
# was ever added in <commit>'s history or is in its tree. Prints only what it found, never file contents.
# A root licence file that only points to the modules' own files ("each module holds its own") is skipped, and
# every other licence file in the tree is checked instead.
# Reviewed exception: scripts/bsl-allowlist.txt names commits and paths where the phrase may appear, per source repository
# (SOURCE_REPOSITORY, e.g. rmansoor/pentaho-platform). Only the entries for that repository apply, and only exactly as
# written (full commit hash, exact path). Without SOURCE_REPOSITORY nothing is allowed. BSL_ALLOWLIST overrides the file (self-test).
set -euo pipefail
dir=$1 commit=$2 out=$3
here=$(cd "$(dirname "$0")" && pwd)
allowlist=${BSL_ALLOWLIST:-$here/bsl-allowlist.txt}
repo_name=${SOURCE_REPOSITORY:-}
if [ -f "$allowlist" ]; then
  # every entry: kind|repository|commit-or-path|reason (kind is commit or path; a commit is a full 40-digit hash; the reason is not empty)
  bad=$(awk -F'|' '/^[[:space:]]*#/||/^[[:space:]]*$/{next} !(NF==4 && ($1=="commit"||$1=="path") && $2!="" && $3!="" && $4!="" && ($1=="path" || $3 ~ /^[0-9a-f]{40}$/))' "$allowlist" || true)
  if [ -n "$bad" ]; then echo "check-source: malformed entry in $allowlist (kind|repository|full-commit-or-path|reason)" >&2; exit 2; fi
fi
allow_lines=""
if [ -n "$repo_name" ] && [ -f "$allowlist" ]; then
  allow_lines=$(awk -F'|' -v r="$repo_name" '/^[[:space:]]*#/||/^[[:space:]]*$/{next} $2==r' "$allowlist")
fi
ok_commits=$(printf '%s\n' "$allow_lines" | awk -F'|' '$1=="commit"{print $3}')
ok_paths=$(printf '%s\n' "$allow_lines" | awk -F'|' '$1=="path"{print $3}')
cd "$dir"

kind() { # licence kind of a text on stdin
  local text; text=$(tr '\n' ' ' | tr -s ' ')
  case "$text" in
    *"Business Source License"*) echo BSL ;;
    *"each module holds its own"*) echo pointer ;;
    *"Apache License"*"2.0"*) echo Apache-2.0 ;;
    # MPL before the GNU licences: the MPL 2.0 text names the GPL, LGPL 2.1 and AGPL 3.0 as its "Secondary Licenses".
    *"Mozilla Public License"*"2.0"*) echo MPL-2.0 ;;
    *"SUN PUBLIC LICENSE"*|*"Sun Public License"*) echo SPL-1.0 ;;
    *"Mozilla Public License"*"Version 1.0"*|*"MOZILLA PUBLIC LICENSE"*"Version 1.0"*) echo MPL-1.0 ;;
    *"Mozilla Public License"*) echo MPL-1.1 ;;
    # LGPL 3 first: its texts and headers also contain the LGPL 2.1 phrases below, and it is not on the allow-list.
    *"GNU LESSER GENERAL PUBLIC LICENSE"*"Version 3"*|*"GNU Lesser General Public License"*"ersion 3"*|*"Lesser General Public License"*"either version 3"*) echo LGPL-3.0 ;;
    *"GNU LESSER GENERAL PUBLIC LICENSE"*|*"GNU Lesser General Public License"*) echo LGPL-2.1 ;;
    *"Eclipse Public License"*"2.0"*) echo EPL-2.0 ;;
    *"Eclipse Public License"*) echo EPL-1.0 ;;
    *"GNU GENERAL PUBLIC LICENSE"*[Cc]"lasspath"*[Ee]"xception"*|*[Cc]"lasspath"*[Ee]"xception"*"GNU GENERAL PUBLIC LICENSE"*) echo GPL-2.0-with-classpath-exception ;;
    *"GNU GENERAL PUBLIC LICENSE"*) echo GPL-2.0 ;;
    *"Permission is hereby granted, free of charge"*|*"MIT License"*) echo MIT ;;
    *"Redistribution and use in source and binary forms"*) echo BSD ;;
    *) echo unknown ;;
  esac
}
sha() { { sha256sum 2>/dev/null || shasum -a 256; } | cut -d' ' -f1; }

# The root licence file, in any letter case (LICENSE.txt, License.txt, license.txt ...), in this order of names.
root=""
top=$(git ls-tree --name-only "$commit")
for f in license.txt license license.md license.html copying; do
  root=$(printf '%s\n' "$top" | awk -v n="$f" 'tolower($0)==n{print; exit}')
  [ -n "$root" ] && break
done
files=()
if [ -n "$root" ] && [ "$(git show "$commit:$root" | kind)" != pointer ]; then
  files=("$root")
else
  while IFS= read -r f; do files+=("$f"); done < <(git ls-tree -r --name-only "$commit" | grep -E '(^|/)(LICENSE|LICENCE|COPYING)(\.[A-Za-z]+)?$' | grep -v '^\.' || true)
fi

allowed=true; kinds=(); entries=()
for f in "${files[@]}"; do
  k=$(git show "$commit:$f" | kind)
  [ "$k" = pointer ] && continue
  s=$(git show "$commit:$f" | sha)
  kinds+=("$k"); entries+=("{\"file\": \"$f\", \"licence\": \"$k\", \"sha256\": \"$s\"}")
  case "$k" in Apache-2.0|LGPL-2.1|EPL-1.0|EPL-2.0|MPL-1.0|MPL-1.1|MPL-2.0|SPL-1.0|GPL-2.0-with-classpath-exception|MIT|BSD) ;; *) allowed=false ;; esac
done
# No licence file at all: the root pom's <licenses> is the only declaration; use it, and record that.
if [ ${#entries[@]} -eq 0 ] && git cat-file -e "$commit:pom.xml" 2>/dev/null; then
  names=$(git show "$commit:pom.xml" | tr '\n' ' ' | grep -o '<licenses>.*</licenses>' | grep -o '<name>[^<]*</name>' | sed 's/<[^>]*>//g' || true)
  if [ -n "$names" ]; then
    k=$(echo "$names" | kind)
    kinds+=("$k"); entries+=("{\"file\": \"pom.xml <licenses>\", \"licence\": \"$k\", \"declared\": \"$(echo $names)\"}")
    case "$k" in Apache-2.0|LGPL-2.1|EPL-1.0|EPL-2.0|MPL-1.0|MPL-1.1|MPL-2.0|SPL-1.0|GPL-2.0-with-classpath-exception|MIT|BSD) ;; *) allowed=false ;; esac
    first="pom.xml"
  fi
fi
# Still nothing: the source headers, only if every .java file carries the same allowed licence header.
if [ ${#entries[@]} -eq 0 ]; then
  n=0; same=""; mixed=false; counts=""
  while IFS= read -r f; do
    k=$( { git show "$commit:$f" 2>/dev/null || true; } | head -40 | kind || true ); n=$((n+1)); counts="$counts$k\n"
    if [ -z "$same" ]; then same=$k; elif [ "$k" != "$same" ]; then mixed=true; fi
  done < <(git ls-tree -r --name-only "$commit" | grep -E '\.java$' || true)
  summary=$(printf "$counts" | sort | uniq -c | awk '{printf "%s%s %s", (NR>1?", ":""), $1, $2}')
  # A recorded exception (sources.yml "exception"): a mix is accepted only if every header is allowed or missing.
  if $mixed && [ -n "${EXCEPTION:-}" ]; then
    bad=$(printf "$counts" | sort -u | grep -vxE 'Apache-2.0|LGPL-2.1|EPL-1.0|EPL-2.0|MPL-1.0|MPL-1.1|MPL-2.0|SPL-1.0|GPL-2.0-with-classpath-exception|MIT|BSD|unknown' || true)
    if [ -z "$bad" ]; then
      echo "exception applied: $EXCEPTION (headers: $summary)"
      mixed=false; same=$(printf "$counts" | grep -v unknown | sort | uniq -c | sort -rn | awk 'NR==1{print $2}')
      exception_note="$EXCEPTION; headers: $summary"
    fi
  fi
  if [ "$n" -gt 0 ]; then
    kinds+=("$same")
    entries+=("{\"file\": \"source headers ($( $mixed && echo "mixed: $summary" || echo "${exception_note:+exception: }$( [ -n "${exception_note:-}" ] && echo "$summary" || echo "$n of $n")") files)\", \"licence\": \"$( $mixed && echo mixed || echo "$same")\"}")
    first="source headers"
    if $mixed; then allowed=false; fi
    case "$same" in Apache-2.0|LGPL-2.1|EPL-1.0|EPL-2.0|MPL-1.0|MPL-1.1|MPL-2.0|SPL-1.0|GPL-2.0-with-classpath-exception|MIT|BSD) ;; *) allowed=false ;; esac
  fi
fi
[ ${#entries[@]} -eq 0 ] && allowed=false
licence=$(printf '%s\n' "${kinds[@]:-none}" | sort -u | paste -sd, -)

# The phrase in history: every commit that adds or removes it must be on the allow-list for this repository. The
# allow-listed paths are left out of the search, so a commit that touches the phrase only there is not a finding.
excl=()
while IFS= read -r q; do [ -n "$q" ] && excl+=(":(exclude)$q"); done <<EOT
$ok_paths
EOT
in_history=false; hist_allowed=0
while IFS= read -r h; do
  [ -z "$h" ] && continue
  if printf '%s\n' "$ok_commits" | grep -qxF "$h"; then hist_allowed=$((hist_allowed+1)); else in_history=true; echo "check-source: Business Source License text added or removed in commit ${h:0:10}, not on the allow-list" >&2; fi
done < <(git log --format=%H -S'Business Source License' "$commit" -- . ${excl[@]+"${excl[@]}"})
# The phrase in the tree: every file that holds it must be an allow-listed path for this repository.
in_tree=false; tree_allowed=0
while IFS= read -r f; do
  [ -z "$f" ] && continue
  if printf '%s\n' "$ok_paths" | grep -qxF "$f"; then tree_allowed=$((tree_allowed+1)); else in_tree=true; echo "check-source: Business Source License text in $f, not on the allow-list" >&2; fi
done < <(git grep -l -I 'Business Source License' "$commit" -- . 2>/dev/null | sed "s/^${commit}://" || true)
[ $((hist_allowed+tree_allowed)) -gt 0 ] && echo "bsl allow-list applied for ${repo_name}: ${hist_allowed} commit(s), ${tree_allowed} path(s)"

first=${first:-${files[0]:-}}
cat > "$out" <<EOF
{"licence_file": "${first}", "licence": "${licence}", "licence_sha256": "$( [ -n "$first" ] && git cat-file -e "$commit:$first" 2>/dev/null && git show "$commit:$first" | sha )",
 "licence_files": [$(IFS=,; echo "${entries[*]:-}")],
 "exception": "${exception_note:-}",
 "bsl_allowlisted": {"commits": ${hist_allowed}, "paths": ${tree_allowed}},
 "licence_allowed": ${allowed}, "bsl_text_in_history": ${in_history}, "bsl_text_in_tree": ${in_tree}}
EOF
echo "licence=${licence} (${#entries[@]} file(s)) allowed=${allowed} bsl_text_in_history=${in_history} bsl_text_in_tree=${in_tree}"
if [ "$allowed" != true ] || [ "$in_history" != false ] || [ "$in_tree" != false ]; then
  echo "check-source: FAILED, not building" >&2
  exit 1
fi
