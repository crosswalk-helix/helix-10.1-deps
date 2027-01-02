#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
"""Which rows of sources.yml a push builds, stage by stage (CWBA-1324).

usage: detect-changes.py [--root <repository root>] diff <base commit> <head commit>
       detect-changes.py [--root <repository root>] rows "<name> <name> ..."
       detect-changes.py [--root <repository root>] stages

diff  compares <base> and <head> (git commits of this repository). A row is changed when
      - it is new, or one of its build inputs differs in sources.yml (repository, ref, commit, modules, jdk,
        properties, release_version), or
      - patches/<name>.patch changed, or, for an ours/* row, a file under ours/<name>/ changed.
      Comments, stage, exception and needs are not build inputs: changing only them builds nothing. A removed row
      builds nothing. Files outside sources.yml, patches/ and ours/ build nothing.
rows  takes the named rows as changed (the manual path of the chain).
Then dependents are added: a row whose `needs` (space-separated row names, each in an earlier stage) names a selected
row is selected too, transitively, but only when its version is replaceable (a SNAPSHOT). A release version is
uploaded once and its inputs did not change, so rebuilding it could only give the same files or a refused upload;
such dependents are reported and left out. To rebuild one, change its row (a new version).

Output (stdout, for $GITHUB_OUTPUT): one line `plan=<json>` with {"<stage>": "<names>", ...} for every stage of the
chain ("" when nothing to build), and `any=true|false`. A table of the decisions goes to stderr.
stages prints the stage order of the chain.
"""
import json, os, re, subprocess, sys

# the chain (.github/workflows/chain.yml) has one job per stage, in this order; scripts/test-detect-changes.sh checks
# that the two agree and that every stage in sources.yml is here
STAGES = ['0', '1', '2', '2b', '3', '3b', '4', '4b', '4c', '5', '6', '7', '8', '9']
INPUTS = ('repository', 'ref', 'commit', 'modules', 'jdk', 'properties', 'release_version')

args = sys.argv[1:]
root = '.'
if args[:1] == ['--root']:
    root, args = args[1], args[2:]
if not args or (args[0], len(args)) not in (('diff', 3), ('rows', 2), ('stages', 1)):
    sys.exit(__doc__)


def parse(text):
    out, cur = {}, None
    for line in text.splitlines():
        m = re.match(r'\s*- name: (\S+)', line)
        if m:
            cur = out.setdefault(m.group(1), {'name': m.group(1)}); continue
        m = re.match(r'\s+(\w+): "?([^"#\n]*)"?', line)
        if m and cur is not None:
            cur[m.group(1)] = m.group(2).strip()
    return out


def git(*a):
    return subprocess.run(['git', '-C', root, *a], check=True, capture_output=True, text=True).stdout


def show(commit, path):
    r = subprocess.run(['git', '-C', root, 'show', f'{commit}:{path}'], capture_output=True, text=True)
    return r.stdout if r.returncode == 0 else ''


if args[0] == 'stages':
    print(' '.join(STAGES)); sys.exit(0)

if args[0] == 'diff':
    base, head = args[1:]
    if re.fullmatch(r'0+', base) or subprocess.run(['git', '-C', root, 'cat-file', '-e', base + '^{commit}'],
                                                   capture_output=True).returncode:
        sys.exit(f'cannot diff: base {base} is not in the history; start the chain by hand with its rows input')
    rows = parse(show(head, 'sources.yml'))
    old = parse(show(base, 'sources.yml'))
    why = {}
    for name, r in rows.items():
        if name not in old:
            why[name] = 'new row'
        else:
            diff = [k for k in INPUTS if r.get(k, '') != old[name].get(k, '')]
            if diff:
                why[name] = 'changed: ' + ', '.join(diff)
    for path in git('diff', '--name-only', base, head, '--', 'patches', 'ours').splitlines():
        m = re.fullmatch(r'patches/(.+)\.patch', path) or re.match(r'ours/([^/]+)/', path)
        if m and m.group(1) in rows and (path.startswith('patches/') or rows[m.group(1)].get('repository') == 'ours'):
            why.setdefault(m.group(1), 'changed: ' + ('patch' if path.startswith('patches/') else 'ours/ files'))
else:
    rows = parse(open(os.path.join(root, 'sources.yml')).read())
    why = {}
    for name in args[1].split():
        if name not in rows:
            sys.exit(f'{name}: not a row of sources.yml')
        why[name] = 'named by hand'

errors = []
for name, r in rows.items():
    if r.get('stage') not in STAGES:
        errors.append(f'{name}: stage {r.get("stage")!r} is not in the chain ({" ".join(STAGES)})')
    for n in r.get('needs', '').split():
        if n not in rows:
            errors.append(f'{name}: needs {n}, which is not a row')
        elif r.get('stage') in STAGES and rows[n].get('stage') in STAGES \
                and STAGES.index(rows[n]['stage']) >= STAGES.index(r['stage']):
            errors.append(f'{name}: needs {n}, which is not in an earlier stage')
if errors:
    sys.exit('\n'.join(errors))


def version(r):
    if r.get('release_version'):
        return r['release_version']
    if r.get('repository') == 'ours':
        p = os.path.join(root, 'ours', r['name'], 'VERSION')
        return open(p).read().strip() if os.path.isfile(p) else ''
    lock = os.path.join(root, 'versions.lock')
    if os.path.isfile(lock):
        for e in json.load(open(lock))['rows']:
            if e['name'] == r['name'] and e['version']['from'] == 'upstream':
                return e['version']['value']
    return '-SNAPSHOT'   # unknown: treat as replaceable


left_out = {}
grew = True
while grew:
    grew = False
    for name, r in rows.items():
        if name in why or name in left_out:
            continue
        hit = [n for n in r.get('needs', '').split() if n in why]
        if hit:
            if version(r).endswith('-SNAPSHOT'):
                why[name] = 'needs ' + ', '.join(hit); grew = True
            else:
                left_out[name] = f'needs {", ".join(hit)}, but {version(r)} is a release version (not rebuilt)'

plan = {s: ' '.join(n for n in rows if n in why and rows[n]['stage'] == s) for s in STAGES}
for name in rows:
    if name in why or name in left_out:
        print(f'{rows[name]["stage"]:>3}  {name:<32} {why.get(name) or left_out[name]}', file=sys.stderr)
if not why:
    print('nothing to build', file=sys.stderr)
print('plan=' + json.dumps(plan))
print('any=' + ('true' if why else 'false'))
