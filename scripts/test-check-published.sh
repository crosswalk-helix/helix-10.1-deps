#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of scripts/check-published.py against a made-up registry directory (no network).
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
t="$(cd "$(mktemp -d)" && pwd -P)"; trap 'rm -rf "$t"' EXIT
V=10.1.0.0-helix2
cp "$here/sources.yml" "$t/"; mkdir "$t/manifests" "$t/reg" "$t/m2"
cp_=(python3 "$here/scripts/check-published.py" --base "$t/reg" --root "$t")
last() { "${cp_[@]}" "$@" 2>"$t/err" | tail -1; }
expect() { got=$(last "${@:2}"); [ "$got" = "$1" ] || { echo "expected '$1', got '$got': ${*:2}"; cat "$t/err"; exit 1; }; }
expect_fail() {   # expect_fail <part of the message> <arguments>
  if "${cp_[@]}" "${@:2}" >/dev/null 2>"$t/err"; then echo "expected a failure: ${*:2}"; exit 1; fi
  grep -qF "$1" "$t/err" || { echo "expected '$1' in: $(cat "$t/err")"; exit 1; }; }
put() { mkdir -p "$(dirname "$1")"; printf '%s' "$2" > "$1"; }   # put <path> <content>
sha() { shasum -a 256 "$1" | cut -d' ' -f1; }
X=org/pentaho/commons-xul-swt/$V; P=org/pentaho/commons-xul/$V; C=org/pentaho/commons-xul-core/$V

# before: no manifest, a snapshot
expect build before pentaho-commons-xul-swt $V
expect build before pentaho-commons-xul-swt 10.1.0.0-SNAPSHOT
# before: a manifest, and the registry holds none, all (same sha256), one other, or part of its files
put "$t/m2/$X/commons-xul-swt-$V.jar" jar; put "$t/m2/$X/commons-xul-swt-$V.pom" '<project/>'
cat > "$t/manifests/pentaho-commons-xul-swt-$V.json" <<EOF
{"artifacts": [
 {"gav": "org.pentaho:commons-xul-swt:$V", "file": "commons-xul-swt-$V.jar", "sha256": "$(sha "$t/m2/$X/commons-xul-swt-$V.jar")"},
 {"gav": "org.pentaho:commons-xul-swt:$V", "file": "commons-xul-swt-$V.pom", "sha256": "$(sha "$t/m2/$X/commons-xul-swt-$V.pom")"}]}
EOF
expect build before pentaho-commons-xul-swt $V
put "$t/reg/$X/commons-xul-swt-$V.jar" jar
expect_fail "only 1 of 2 files" before pentaho-commons-xul-swt $V
put "$t/reg/$X/commons-xul-swt-$V.pom" '<project/>'
expect up-to-date before pentaho-commons-xul-swt $V
put "$t/reg/$X/commons-xul-swt-$V.jar" other
expect_fail "with a sha256 other than" before pentaho-commons-xul-swt $V
rm -rf "$t/reg" "$t/manifests"; mkdir "$t/reg" "$t/manifests"

# plan: the xul-swt row builds the parent and core too (-am). The parent is published with the same bytes, core with
# other bytes by another row; swt is not published. Only swt (with its sources jar) is uploaded.
pom() { printf '<project xmlns="http://maven.apache.org/POM/4.0.0"><artifactId>%s</artifactId><packaging>%s</packaging></project>' "$1" "$2"; }
put "$t/m2/$P/commons-xul-$V.pom" "$(pom commons-xul pom)"; put "$t/reg/$P/commons-xul-$V.pom" "$(pom commons-xul pom)"
put "$t/m2/$C/commons-xul-core-$V.pom" "$(pom commons-xul-core jar)"; put "$t/m2/$C/commons-xul-core-$V.jar" rebuilt
put "$t/reg/$C/commons-xul-core-$V.pom" "$(pom commons-xul-core jar)"; put "$t/reg/$C/commons-xul-core-$V.jar" published
put "$t/m2/$X/commons-xul-swt-$V.pom" "$(pom commons-xul-swt jar)"; put "$t/m2/$X/commons-xul-swt-$V-sources.jar" src
{ for f in "$P/commons-xul-$V.pom" "$C/commons-xul-core-$V.pom" "$C/commons-xul-core-$V.jar" \
           "$X/commons-xul-swt-$V.pom" "$X/commons-xul-swt-$V.jar" "$X/commons-xul-swt-$V-sources.jar"; do
    echo "[INFO] Installing /build/$(basename "$f") to $t/m2/$f"; done
  echo "[INFO] Installing /build/x.pom to $t/m2/org/other/x/1.0/x-1.0.pom"; } > "$t/log"
"${cp_[@]}" plan pentaho-commons-xul-swt $V "$t/log" "$t/m2" "$t/up.tsv" >/dev/null
[ "$(wc -l < "$t/up.tsv" | tr -d ' ')" = 1 ] || { echo "expected one upload"; cat "$t/up.tsv"; exit 1; }
IFS=$'\t' read -r p f fs cl ty < "$t/up.tsv"
[ "$p" = "$t/m2/$X/commons-xul-swt-$V.pom" ] && [ "$f" = "$t/m2/$X/commons-xul-swt-$V.jar" ] \
  && [ "$fs" = "$t/m2/$X/commons-xul-swt-$V-sources.jar" ] && [ "$cl" = sources ] && [ "$ty" = jar ] \
  || { echo "wrong upload line: $(cat "$t/up.tsv")"; exit 1; }
# swt itself published with other content: the row fails
put "$t/reg/$X/commons-xul-swt-$V.pom" "$(pom commons-xul-swt jar)"; put "$t/reg/$X/commons-xul-swt-$V.jar" old
expect_fail "commons-xul-swt 10.1.0.0-helix2 is already in the registry with other content" plan pentaho-commons-xul-swt $V "$t/log" "$t/m2" "$t/up.tsv"
# swt published with the same bytes: nothing to upload
cp "$t/m2/$X/"* "$t/reg/$X/"; rm "$t/reg/$X/commons-xul-swt-$V.jar"; cp "$t/m2/$X/commons-xul-swt-$V.jar" "$t/reg/$X/"
"${cp_[@]}" plan pentaho-commons-xul-swt $V "$t/log" "$t/m2" "$t/up.tsv" >/dev/null
[ ! -s "$t/up.tsv" ] || { echo "expected no upload"; exit 1; }
# a row that builds its whole repository owns every artifact: core with other content fails it
expect_fail "commons-xul-core 10.1.0.0-helix2 is already in the registry with other content" plan pentaho-mongo-utils $V "$t/log" "$t/m2" "$t/up.tsv"
# a log without any installed file of the version
echo "[INFO] nothing" > "$t/log"
expect_fail "names no installed file" plan pentaho-commons-xul-swt $V "$t/log" "$t/m2" "$t/up.tsv"
echo "check-published self-test ok"
