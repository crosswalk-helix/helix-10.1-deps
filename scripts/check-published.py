#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
"""Asks the registry which files of a release row are already published, so a published version is never replaced.

usage: check-published.py [--base <url or directory>] [--root <repository root>] before <name> <version>
       check-published.py [--base <url or directory>] [--root <repository root>] plan <name> <version> <maven log> <local repository> <out>

A release version is uploaded once and never changes. The record of what a row published is its manifest,
manifests/<name>-<version>.json (docs/manifest.md), with one sha256 per file.

before (run before the build; only reads the manifest and the registry). The last line printed is the result:
- build       there is no manifest, or none of its files is in the registry.
- up-to-date  every file of the manifest is in the registry with the recorded sha256: the row is skipped.
- exit 1      a file of the manifest is in the registry with another sha256, or only some of its files are there.

plan (run after `mvn install`, before anything is uploaded). The installed files are read from the Maven log
("Installing <file> to <local repository>/<path>") and grouped by group:artifact. For each one the registry is asked
for its .pom at this version:
- not there: the artifact is written to <out> to be uploaded, one line per artifact with tab-separated fields for
  deploy:deploy-file: pomFile, file, files, classifiers, types (the last three comma-separated, empty when none).
- there, and every installed file has the registry's sha256: up to date, not uploaded.
- there with other content: if the row names the artifact (sources.yml `modules`, or the whole repository when
  `modules` is empty), exit 1. Otherwise it was built only because a named module needs it (-am) and another row
  published it: it is left as published, not uploaded, and reported.
A SNAPSHOT version is not checked (snapshots are replaced by design), and --base may be a local directory laid out as
a Maven repository (self-test). The registry is read with GITHUB_TOKEN; GitHub Packages needs a token even to read.
"""
import base64, hashlib, json, os, re, sys, urllib.error, urllib.request
import xml.etree.ElementTree as ET

BASE = 'https://maven.pkg.github.com/crosswalk-helix/helix-10.1-deps'
NS = '{http://maven.apache.org/POM/4.0.0}'

args = sys.argv[1:]
base, root = BASE, '.'
while args and args[0] in ('--base', '--root'):
    if args[0] == '--base':
        base = args[1]
    else:
        root = args[1]
    args = args[2:]
if not args or (args[0], len(args)) not in (('before', 3), ('plan', 6)):
    sys.exit(__doc__)
mode, name, version = args[:3]
sha = lambda b: hashlib.sha256(b).hexdigest()


def fetch(rel):
    """The file's bytes, or None when the registry does not have it."""
    if '://' not in base:
        p = os.path.join(base, rel)
        return open(p, 'rb').read() if os.path.isfile(p) else None
    req = urllib.request.Request(f'{base}/{rel}')
    token = os.environ.get('GITHUB_TOKEN')
    if token:
        actor = os.environ.get('GITHUB_ACTOR', 'x')
        req.add_header('Authorization', 'Basic ' + base64.b64encode(f'{actor}:{token}'.encode()).decode())
    try:
        with urllib.request.urlopen(req, timeout=300) as r:
            return r.read()
    except urllib.error.HTTPError as e:
        if e.code in (404, 410):
            return None
        sys.exit(f'check-published: the registry answered {e.code} for {rel}; nothing is uploaded')


def rel(group, artifact, file):
    return f'{group.replace(".", "/")}/{artifact}/{version}/{file}'


if version.endswith('-SNAPSHOT'):
    print(f'{name} {version}: a snapshot, not checked')
    print('build')
    sys.exit(0)

if mode == 'before':
    manifest = os.path.join(root, 'manifests', f'{name}-{version}.json')
    if not os.path.isfile(manifest):
        print(f'{name} {version}: no manifest; the registry is checked per artifact after the build')
        print('build')
        sys.exit(0)
    files = [a for a in json.load(open(manifest)).get('artifacts', []) if a['gav'].split(':')[-1] == version]
    same, other, missing = [], [], []
    for a in files:
        g, aid = a['gav'].split(':')[:2]
        data = fetch(rel(g, aid, a['file']))
        (missing if data is None else same if sha(data) == a['sha256'] else other).append(a['file'])
    for f in other:
        print(f'check-published: {f} is in the registry with a sha256 other than {os.path.basename(manifest)} records', file=sys.stderr)
    if other:
        sys.exit(1)
    if same and missing:
        print(f'check-published: only {len(same)} of {len(files)} files of {os.path.basename(manifest)} are in the registry; '
              f'missing: {", ".join(missing[:5])}', file=sys.stderr)
        sys.exit(1)
    if same:
        print(f'{name} {version}: all {len(files)} files are in the registry with the sha256 of {os.path.basename(manifest)}')
        print('up-to-date')
    else:
        print(f'{name} {version}: none of the {len(files)} files of {os.path.basename(manifest)} is in the registry')
        print('build')
    sys.exit(0)

# plan
log, local, out = args[3:]
local = os.path.realpath(local) + os.sep
installed = {}   # (group, artifact) -> {file name: path in the local repository}
for line in open(log, errors='replace'):
    m = re.search(r'Installing \S+ to (\S+)', line)
    if not m:
        continue
    p = os.path.realpath(m.group(1))
    if not p.startswith(local):
        continue
    parts = p[len(local):].split(os.sep)
    if len(parts) < 4 or parts[-2] != version or parts[-1].endswith(('.sha1', '.md5', 'maven-metadata-local.xml')):
        continue
    installed.setdefault(('.'.join(parts[:-3]), parts[-3]), {})[parts[-1]] = p
if not installed:
    sys.exit(f'check-published: the log names no installed file of version {version}')

modules, cur = '', None
for line in open(os.path.join(root, 'sources.yml')):
    m = re.match(r'\s*- name: (\S+)', line)
    if m:
        cur = m.group(1); continue
    m = re.match(r'\s+modules: "?([^"#\n]*)"?', line)
    if m and cur == name:
        modules = m.group(1).strip()
named = {s.strip().split(':')[-1] for s in modules.split(',') if s.strip()}
owned = lambda aid: not named or aid in named

upload, errors = [], []
for (g, aid), files in sorted(installed.items()):
    pom = f'{aid}-{version}.pom'
    if pom not in files:
        errors.append(f'{g}:{aid}: no pom installed'); continue
    published = fetch(rel(g, aid, pom))
    if published is None:
        p = ET.parse(files[pom]).getroot().find(NS + 'packaging')
        packaging = p.text.strip() if p is not None else 'jar'
        main, extra = None, []   # extra: (classifier, type, path)
        for f, path in sorted(files.items()):
            if f == pom:
                continue
            rest = f[len(f'{aid}-{version}'):]
            if rest.startswith('.'):
                if main is not None:
                    errors.append(f'{g}:{aid}: two main files ({os.path.basename(main)}, {f})')
                main = path
            elif rest.startswith('-') and '.' in rest:
                cls, ext = rest[1:].split('.', 1)
                extra.append((cls, ext, path))
            else:
                errors.append(f'{g}:{aid}: cannot read the classifier of {f}')
        if main is None:
            if packaging != 'pom':
                errors.append(f'{g}:{aid}: packaging {packaging} but no main file installed'); continue
            main = files[pom]
        upload.append('\t'.join([files[pom], main, ','.join(e[2] for e in extra), ','.join(e[0] for e in extra),
                                 ','.join(e[1] for e in extra)]))
        print(f'{g}:{aid}: not in the registry, to upload ({len(files)} files)')
        continue
    differ = [f for f, p in sorted(files.items()) if (d := (published if f == pom else fetch(rel(g, aid, f)))) is None
              or sha(d) != sha(open(p, 'rb').read())]
    if not differ:
        print(f'{g}:{aid}: up to date in the registry')
    elif owned(aid):
        errors.append(f'{g}:{aid} {version} is already in the registry with other content ({", ".join(differ[:3])}); '
                      'a published version is never replaced: choose a new version')
    else:
        print(f'{g}:{aid}: built only as a dependency here; the registry holds it from another row, left as published')
if errors:
    print('\n'.join('check-published: ' + e for e in errors), file=sys.stderr)
    sys.exit(1)
with open(out, 'w') as f:
    f.write(''.join(u + '\n' for u in upload))
print(f'{name} {version}: {len(upload)} of {len(installed)} artifacts to upload')
