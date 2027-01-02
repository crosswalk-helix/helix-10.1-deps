#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
"""After a publish: ask pentaho-platform helix-10.1 for a pin-bump PR (docs/pin-bump.md, CWBA-1326).

usage: notify-platform.py [--pins <registry-pins.txt>] [--dry-run] <run id> <run url>

Run in a full clone of this repository (origin/main fetched). It reads the manifests that the run committed
("Manifests of run <id>" commits on origin/main), keeps the release versions (a SNAPSHOT is never pinned), and
1. writes the registry-pins.txt lines of their jars (<groupId>:<artifactId>:<version>[:<classifier>]  <sha256>) to
   stdout and to $GITHUB_STEP_SUMMARY, marking the lines that replace a pin the platform has today (the manual path:
   change the version property and these lines together);
2. sends repository_dispatch (event type helix-10.1-deps-published) to rmansoor/pentaho-platform with the commit and
   the manifest paths, using the token in $HELIX_DISPATCH_TOKEN. Without the token (CWBA-1314), it says so and stops
   with success: the manual path above still works. Nothing is sent with --dry-run.
--pins reads the platform's current registry-pins.txt from a file instead of fetching it (public raw URL).
"""
import json, os, re, subprocess, sys, urllib.error, urllib.request

TARGET = 'rmansoor/pentaho-platform'
BRANCH = 'helix-10.1'
EVENT = 'helix-10.1-deps-published'
PINS_URL = f'https://raw.githubusercontent.com/{TARGET}/{BRANCH}/.github/ci/registry-pins.txt'

args = sys.argv[1:]
pins_file, dry = None, False
while args and args[0].startswith('--'):
    if args[0] == '--pins':
        pins_file, args = args[1], args[2:]
    elif args[0] == '--dry-run':
        dry, args = True, args[1:]
    else:
        sys.exit(__doc__)
if len(args) != 2:
    sys.exit(__doc__)
run, url = args


def git(*a):
    return subprocess.run(['git', *a], check=True, capture_output=True, text=True).stdout


def summary(text):
    print(text)
    if os.environ.get('GITHUB_STEP_SUMMARY'):
        with open(os.environ['GITHUB_STEP_SUMMARY'], 'a') as f:
            f.write(text + '\n')


grep = f'--grep=^Manifests of run {run}$'
head = git('log', 'origin/main', '--format=%H', grep, '-1').strip()
if not head:
    summary(f'Run {run} committed no manifest: no pin bump.')
    sys.exit(0)
paths = sorted({p for p in git('log', 'origin/main', '--format=', '--name-only', grep).split()
                if re.fullmatch(r'manifests/[A-Za-z0-9._-]+\.json', p)})
lines, manifests = [], []
for p in paths:
    doc = json.loads(git('show', f'{head}:{p}'))
    version = doc['build'].get('release_version')
    if not version:
        continue   # a SNAPSHOT is replaced by design and never pinned
    manifests.append(p)
    for a in doc['artifacts']:
        parts = a['gav'].split(':')
        group, artifact, v = parts[0], parts[1], parts[-1]
        stem, fname = f'{artifact}-{v}', a['file']
        if not fname.endswith('.jar') or not fname.startswith(stem) or not a.get('sha256'):
            continue
        rest = fname[len(stem):-len('.jar')]
        classifier = rest[1:] if rest.startswith('-') else ''
        if classifier in ('sources', 'javadoc'):
            continue
        lines.append((f'{group}:{artifact}:{v}' + (f':{classifier}' if classifier else ''), a['sha256']))

if not manifests:
    summary(f'Run {run} published no release version: no pin bump.')
    sys.exit(0)

# which of these replace a pin the platform has today (same group:artifact[:classifier], other version)
try:
    current = open(pins_file).read() if pins_file else urllib.request.urlopen(PINS_URL, timeout=60).read().decode()
except (OSError, urllib.error.URLError) as e:
    current = None
    print(f'could not read the platform pins ({e}); listing every jar', file=sys.stderr)
pinned = {}
for line in (current or '').splitlines():
    m = re.match(r'^([^#\s]+)\s+([0-9a-f]{64})\s*$', line)
    if m:
        c = m.group(1).split(':')
        pinned[(c[0], c[1], c[3] if len(c) > 3 else '')] = (c[2], m.group(2))

out = [f'### Pin bump for {TARGET} {BRANCH}', '',
       f'Run {url} published {len(manifests)} release manifest(s): ' + ', '.join(f'`{m}`' for m in manifests), '',
       'registry-pins.txt lines (change the version property in the poms and these lines together):', '```']
for gav, sha in lines:
    c = gav.split(':')
    was = pinned.get((c[0], c[1], c[3] if len(c) > 3 else ''))
    note = '' if current is None else ('   # new pin' if not was else
                                       '   # unchanged' if was == (c[2], sha) else f'   # was {was[0]}')
    out.append(f'{gav}  {sha}{note}')
out.append('```')
summary('\n'.join(out))

payload = {'event_type': EVENT, 'client_payload': {
    'repository': os.environ.get('GITHUB_REPOSITORY', 'crosswalk-helix/helix-10.1-deps'),
    'commit': head, 'run': url, 'branch': BRANCH, 'manifests': manifests}}
if dry:
    print('dry run, would send: ' + json.dumps(payload))
    sys.exit(0)
token = os.environ.get('HELIX_DISPATCH_TOKEN', '')
if not token:
    summary(f'HELIX_DISPATCH_TOKEN is not set (CWBA-1314), so no pin-bump PR was requested. Manual path: open a PR on '
            f'{TARGET} {BRANCH} with the version property and the lines above (docs/pin-bump.md).')
    print('::notice::HELIX_DISPATCH_TOKEN is not set: pin-bump dispatch skipped (manual path in the run summary)')
    sys.exit(0)
req = urllib.request.Request(f'https://api.github.com/repos/{TARGET}/dispatches', data=json.dumps(payload).encode(),
                             method='POST', headers={'Authorization': f'Bearer {token}',
                                                     'Accept': 'application/vnd.github+json',
                                                     'X-GitHub-Api-Version': '2022-11-28'})
try:
    with urllib.request.urlopen(req, timeout=60) as r:
        status = r.status
except urllib.error.HTTPError as e:
    sys.exit(f'::error::repository_dispatch to {TARGET} failed: HTTP {e.code}')
summary(f'Pin-bump request sent to {TARGET} (HTTP {status}); its workflow opens the PR. Nobody merges it automatically.')
