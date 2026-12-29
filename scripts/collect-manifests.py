#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
"""Copies the manifests of successful builds into manifests/<name>-<version>.json (docs/manifest.md).

usage: collect-manifests.py <download dir> <manifests dir>

<download dir> holds one folder per build artifact (manifest-<name>/). A folder counts only if it has the marker
file built.ok, which the build job writes after the Maven deploy succeeded, so a failed build is never recorded.
<version> is the row's release_version, or for a row published under its upstream SNAPSHOT version, the version
of its artifacts (it must be one version).
"""
import json, os, re, sys

src, dst = sys.argv[1:3]
os.makedirs(dst, exist_ok=True)
written = []
for d in sorted(os.listdir(src)):
    folder = os.path.join(src, d)
    if not (d.startswith('manifest-') and os.path.isfile(os.path.join(folder, 'built.ok'))):
        continue
    mf = os.path.join(folder, d + '.json')
    if not os.path.isfile(mf):
        print(f'{d}: no manifest file, skipped')
        continue
    doc = json.load(open(mf))
    name = doc['name']
    version = doc['build'].get('release_version')
    if not version:
        versions = {a['gav'].split(':')[-1] for a in doc['artifacts']}
        if len(versions) != 1:
            sys.exit(f'{name}: cannot pick one version from {sorted(versions)}')
        version = versions.pop()
    if not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9._-]*', name) or not re.fullmatch(r'[A-Za-z0-9][A-Za-z0-9._-]*', version):
        sys.exit(f'unsafe name or version: {name!r} {version!r}')
    out = os.path.join(dst, f'{name}-{version}.json')
    with open(out, 'w') as f:
        json.dump(doc, f, indent=2)
        f.write('\n')
    written.append(out)
    print(f'{name}: {out}')
if not written:
    print('no manifest to record')
