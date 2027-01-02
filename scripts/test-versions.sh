#!/usr/bin/env bash
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
# Self-test of scripts/versions.py: it must pass on this repository, fail when sources.yml and versions.lock disagree,
# and give a changed row the next free version.
set -euo pipefail
here="$(cd "$(dirname "$0")/.." && pwd)"
v() { python3 "$here/scripts/versions.py" --root "$t/r" "$@"; }
t="$(mktemp -d)"; trap 'rm -rf "$t"' EXIT
python3 "$here/scripts/versions.py" --root "$here" check >/dev/null
fresh() { rm -rf "$t/r"; mkdir "$t/r"; cp -R "$here/ours" "$here/patches" "$here/sources.yml" "$here/versions.lock" "$t/r/"; }
expect_fail() { if v check >/dev/null 2>&1; then echo "expected a failure: $1"; exit 1; fi; }
edit() { python3 - "$t/r/$1" "$2" "$3" <<'PY'
import sys; p, a, b = sys.argv[1:]; s = open(p).read(); assert a in s, a; open(p, 'w').write(s.replace(a, b, 1))
PY
}
xul=a1590614678791dbd7fbafe5f4adcbf2fdc466f3

# the version list is what is published today
fresh; v list | grep -qx $'pentaho-commons-xul-swt\t10.1.0.0-helix2'
v list | grep -qx $'pentaho-platform-helix-10.1\t10.1.0.0-helix3'
v list | grep -qx $'nbmdr-compile-stub\t1.0.0'
v list | grep -qx $'pentaho-reporting-libraries\t10.1.0.0-SNAPSHOT'

fresh; edit sources.yml 'release_version: "10.1.0.0-helix3"' 'release_version: "10.1.0.0-helix4"'; expect_fail "typed release_version"
fresh; edit sources.yml "commit: 6cc4bf72ac8e24b009f30a6c63424bb23e8e08f8" "commit: 0000000000000000000000000000000000000000"; expect_fail "commit moved without the lock"
fresh; echo "# changed" >> "$t/r/patches/pentaho-modeler.patch"; expect_fail "patch changed without the lock"
fresh; edit sources.yml 'jdk: "8"' 'jdk: "11"'; expect_fail "jdk changed without the lock"
fresh; echo "// changed" >> "$t/r/ours/nbmdr-compile-stub/src/main/java/org/netbeans/mdr/NBMDRepositoryImpl.java"; expect_fail "ours/ changed without the lock"
fresh; edit versions.lock '"name": "vfs-core"' '"name": "vfs-core-gone"'; expect_fail "lock and sources.yml name different rows"
fresh; edit sources.yml '    release_version: "10.1.0.0-helix1"   # fixed version: the platform pins' '    # fixed version: the platform pins'; expect_fail "release_version removed"

# update: a moved commit on xul-swing gives the next free n of pentaho-commons-xul (helix2 is xul-swt), and the check passes
fresh
python3 - "$t/r/sources.yml" <<'PY'
import sys, re; p = sys.argv[1]; s = open(p).read()
i = s.index('- name: pentaho-commons-xul-swing'); j = s.index('- name:', i + 1)
open(p, 'w').write(s[:i] + s[i:j].replace('a1590614678791dbd7fbafe5f4adcbf2fdc466f3', 'b' * 40) + s[j:])
PY
v update | grep -qx 'pentaho-commons-xul-swing: new version 10.1.0.0-helix3'
v check >/dev/null
v list | grep -qx $'pentaho-commons-xul-swing\t10.1.0.0-helix3'
v list | grep -qx $'pentaho-commons-xul\t10.1.0.0-helix1'
# update again changes nothing
cp "$t/r/versions.lock" "$t/lock1"; v update >/dev/null; cmp -s "$t/lock1" "$t/r/versions.lock"

# update: a changed ours/ module whose VERSION is a published release must raise its VERSION first
fresh; echo "// changed" >> "$t/r/ours/encryption-support/src/main/java/org/pentaho/support/utils/StringUtil.java"
if v update >/dev/null 2>&1; then echo "expected update to refuse an unchanged ours VERSION"; exit 1; fi
echo "versions self-test ok"
