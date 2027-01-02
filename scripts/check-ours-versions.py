#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
"""Checks the versions of the modules in ours/.

usage: check-ours-versions.py [repository root]

Each ours/<name>/ has a VERSION file: one line, the version the module is published under. The check fails when
1. VERSION is missing, has more than one line, or is not a plain version string;
2. VERSION disagrees with where the version really comes from: release_version of the module's row in sources.yml,
   or, without one, the version in ours/<name>/pom.xml (its own, else its parent's);
3. the version is a bare upstream-style number (MAJOR.MINOR.PATCH, optionally -rc.N) on a group an upstream project
   could also publish under. Our own groups (BARE_OK_GROUPS) can't clash with an upstream coordinate, so a bare
   number is allowed there.
"""
import os, re, sys
import xml.etree.ElementTree as ET

root = sys.argv[1] if len(sys.argv) > 1 else '.'
BARE = re.compile(r'^[0-9]+\.[0-9]+\.[0-9]+(-rc\.[0-9]+)?$')
BARE_OK_GROUPS = ('com.crosswalkdata', 'com.crosswalkdata.', 'org.pentaho.helix.patched')   # prefix or exact group, our own namespaces
NS = '{http://maven.apache.org/POM/4.0.0}'

rows, cur = {}, None
for line in open(os.path.join(root, 'sources.yml')):
    m = re.match(r'\s*- name: (\S+)', line)
    if m:
        cur = rows.setdefault(m.group(1), {}); continue
    m = re.match(r'\s+(\w+): "?([^"#\n]*)"?', line)
    if m and cur is not None:
        cur[m.group(1)] = m.group(2).strip()

errors = []
ours = os.path.join(root, 'ours')
for name in sorted(os.listdir(ours)):
    d = os.path.join(ours, name)
    if not os.path.isdir(d):
        continue
    def err(msg): errors.append(f'ours/{name}: {msg}')
    vf = os.path.join(d, 'VERSION')
    if not os.path.isfile(vf):
        err('no VERSION file'); continue
    lines = open(vf).read().splitlines()
    if len(lines) != 1 or not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9._-]*', lines[0]):
        err('VERSION must be one line with a plain version string'); continue
    version = lines[0]

    pom = ET.parse(os.path.join(d, 'pom.xml')).getroot()
    def text(path):
        e = pom.find(path)
        return e.text.strip() if e is not None and e.text else None
    group = text(NS + 'groupId') or text(f'{NS}parent/{NS}groupId')
    pom_version = text(NS + 'version') or text(f'{NS}parent/{NS}version')
    release = rows.get(name, {}).get('release_version')
    if name not in rows:
        err('no row in sources.yml')
    expected = release or pom_version
    if expected != version:
        err(f'VERSION is {version} but the published version is {expected} '
            f'({"release_version in sources.yml" if release else "the pom"})')
    if BARE.match(version) and not any(group == g or (g.endswith('.') and group.startswith(g)) for g in BARE_OK_GROUPS):
        err(f'version {version} on group {group} looks like a bare upstream number')

if errors:
    print('\n'.join(errors), file=sys.stderr)
    sys.exit(1)
print('ours/* versions ok')
