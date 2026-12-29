#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
"""No version in this registry may be a version crosswalk-data/pdi-build publishes for the same artifact id.

usage: check-pdi-build-collisions.py [--published <files.tsv> ...] [repository root]

pdi-build publishes the Pentaho components under their upstream group and artifact ids, with bare SemVer versions
(MAJOR.MINOR.PATCH and MAJOR.MINOR.PATCH-rc.N) and legacy four-part versions (9.4.0.0-346, 10.1.0.0-3). This registry
publishes the same artifact ids under <upstream base>-helixN or the upstream SNAPSHOT, so the two never overlap.

Shape check (always): the version of every row in sources.yml (release_version) and of every ours/<name>/VERSION must
not have a pdi-build shape, unless the artifact is listed in scripts/pdi-build-exceptions.txt ("<artifactId> <version>
<reason>", one per line). An exception is for an artifact pdi-build does not publish.
Exact check (when --published is given): every (artifact id, version) of an ours/ pom and of manifests/*.json (when the
directory exists) must be absent from the given pdi-build release file lists (releases/<v>/files.tsv, whose paths are
group/artifact/version/file). Exceptions don't apply to this check.
"""
import glob, json, os, re, sys
import xml.etree.ElementTree as ET

args = sys.argv[1:]
published = []
while args and args[0] == '--published':
    published.append(args[1]); args = args[2:]
root = args[0] if args else '.'

SHAPES = [re.compile(r) for r in (
    r'^[0-9]+\.[0-9]+\.[0-9]+(-rc\.[0-9]+)?$',   # pdi-build component versions
    r'^[0-9]+\.[0-9]+\.[0-9]+\.[0-9]+-[0-9]+$',   # legacy 9.4.0.0-346, 10.1.0.0-3
)]
shaped = lambda v: any(s.match(v) for s in SHAPES)

exceptions = set()
ef = os.path.join(root, 'scripts', 'pdi-build-exceptions.txt')
if os.path.isfile(ef):
    for line in open(ef):
        line = line.strip()
        if line and not line.startswith('#'):
            a, v = line.split()[:2]
            exceptions.add((a, v))

errors = []
registry = []   # (artifact id or row name, version, where)
cur = None
for line in open(os.path.join(root, 'sources.yml')):
    m = re.match(r'\s*- name: (\S+)', line)
    if m:
        cur = {'name': m.group(1)}; continue
    m = re.match(r'\s+release_version: "?([^"#\s]+)', line)
    if m and cur:
        registry.append((None, m.group(1), f'sources.yml row {cur["name"]}'))
NS = '{http://maven.apache.org/POM/4.0.0}'
ours = []
for d in sorted(glob.glob(os.path.join(root, 'ours', '*', ''))):
    name = os.path.basename(d.rstrip('/'))
    vf = os.path.join(d, 'VERSION')
    pom = ET.parse(os.path.join(d, 'pom.xml')).getroot()
    aid = pom.find(NS + 'artifactId').text.strip()
    if os.path.isfile(vf):
        v = open(vf).read().strip()
    else:
        e = pom.find(NS + 'version') if pom.find(NS + 'version') is not None else pom.find(f'{NS}parent/{NS}version')
        v = e.text.strip()
    registry.append((aid, v, f'ours/{name}'))
    ours.append((aid, v, f'ours/{name}'))

for aid, v, where in registry:
    if shaped(v) and (aid, v) not in exceptions:
        errors.append(f'{where}: version {v} has the shape of a pdi-build version')

if published:
    theirs = set()
    for f in published:
        for line in open(f):
            if line.startswith('#') or not line.strip():
                continue
            parts = line.split('\t')[0].split('/')
            if len(parts) >= 4:
                theirs.add((parts[-3], parts[-2]))
    mine = list(ours)
    for mf in glob.glob(os.path.join(root, 'manifests', '*.json')):
        for a in json.load(open(mf)).get('artifacts', []):
            g, aid, *_, v = a['gav'].split(':')
            mine.append((aid, v, os.path.relpath(mf, root)))
    for aid, v, where in mine:
        if (aid, v) in theirs:
            errors.append(f'{where}: {aid}:{v} is also published by pdi-build')
    print(f'exact check: {len(mine)} registry coordinates against {len(theirs)} pdi-build coordinates')

if errors:
    print('\n'.join(errors), file=sys.stderr)
    sys.exit(1)
print('no collision with pdi-build' + ('' if published else ' (shape check only)'))
