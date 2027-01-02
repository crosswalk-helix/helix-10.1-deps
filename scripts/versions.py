#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
"""Versions from the source: versions.lock and ours/<name>/VERSION (CWBA-1322).

usage: versions.py [--root <repository root>] check
       versions.py [--root <repository root>] list
       versions.py [--root <repository root>] update

Every row of sources.yml has an entry in versions.lock. The entry records the build inputs of the row (repository,
commit, modules, JDK, Maven properties, sha256 of patches/<name>.patch, and for ours/* rows the sha256 of the
module's files) and where its version comes from:
- {"from": "helix", "base": "10.1.0.0", "n": 1}: an upstream-derived row published under <base>-helix<n>.
  sources.yml's release_version must be exactly that.
- {"from": "ours"}: an ours/* row. The version is ours/<name>/VERSION (scripts/check-ours-versions.py checks the
  file against the pom and sources.yml).
- {"from": "upstream", "value": "10.1.0.0-SNAPSHOT"}: a row without release_version, published under the version of
  the upstream pom at the pinned commit. The value is recorded for the version list; the build does not change it.

check  fails when sources.yml and versions.lock disagree: a row without an entry, an entry without a row, a build input
       that differs, a release_version that is not <base>-helix<n>, or an ours/* module whose files changed while its
       VERSION (a release version) stayed the same.
list   prints "name<TAB>version" for every row, in sources.yml order.
update rewrites versions.lock from sources.yml, and release_version in sources.yml from the lock. A helix row whose
       inputs changed gets the next free n: one more than the highest n of any row that builds from the same upstream
       repository name with the same base (rows of one repository share artifact ids, so they never share a new
       version). A new row takes its n from the release_version typed in sources.yml. update never lowers a version.
"""
import hashlib, json, os, re, sys

args = sys.argv[1:]
root = '.'
if args[:1] == ['--root']:
    root, args = args[1], args[2:]
if args not in (['check'], ['list'], ['update']):
    sys.exit(__doc__)
mode = args[0]
LOCK = os.path.join(root, 'versions.lock')
SOURCES = os.path.join(root, 'sources.yml')
HELIX = re.compile(r'^([0-9]+(?:\.[0-9]+)*)-helix([1-9][0-9]*)$')
INPUTS = ('repository', 'commit', 'modules', 'jdk', 'properties')


def rows():
    out, cur = [], None
    for line in open(SOURCES):
        m = re.match(r'\s*- name: (\S+)', line)
        if m:
            cur = {'name': m.group(1)}; out.append(cur); continue
        m = re.match(r'\s+(\w+): "?([^"#\n]*)"?', line)
        if m and cur is not None:
            cur[m.group(1)] = m.group(2).strip()
    return out


def file_sha(path):
    return hashlib.sha256(open(path, 'rb').read()).hexdigest() if os.path.isfile(path) else None


def tree_sha(d):
    """sha256 over the sorted (path, sha256) of every file of an ours/* module (build output left out)."""
    h = hashlib.sha256()
    for dirpath, dirs, files in os.walk(d):
        dirs[:] = sorted(x for x in dirs if x != 'target')
        for f in sorted(files):
            p = os.path.join(dirpath, f)
            h.update(f'{os.path.relpath(p, d)}\0{file_sha(p)}\n'.encode())
    return h.hexdigest()


def inputs(row):
    e = {k: row.get(k, '') for k in INPUTS}
    e['patch_sha256'] = file_sha(os.path.join(root, 'patches', row['name'] + '.patch'))
    if row.get('repository') == 'ours':
        e['ours_sha256'] = tree_sha(os.path.join(root, 'ours', row['name']))
    return e


def ours_version(name):
    p = os.path.join(root, 'ours', name, 'VERSION')
    return open(p).read().strip() if os.path.isfile(p) else None


def version_of(row, entry):
    v = entry['version']
    if v['from'] == 'helix':
        return f"{v['base']}-helix{v['n']}"
    if v['from'] == 'ours':
        return ours_version(row['name'])
    return v['value']


def family(row):
    r = row.get('repository', '')
    return 'ours/' + row['name'] if r == 'ours' else r.split('/')[-1]


def load_lock():
    if not os.path.isfile(LOCK):
        return {}
    return {e['name']: e for e in json.load(open(LOCK))['rows']}


def check():
    errors = []
    lock = load_lock()
    srcs = rows()
    names = [r['name'] for r in srcs]
    if len(set(names)) != len(names):
        errors.append('sources.yml: a name is used twice')
    for name in sorted(set(lock) - set(names)):
        errors.append(f'{name}: in versions.lock but not in sources.yml')
    for r in srcs:
        name = r['name']
        def err(msg): errors.append(f'{name}: {msg}')
        e = lock.get(name)
        if e is None:
            err('no entry in versions.lock (run scripts/versions.py update)'); continue
        now = inputs(r)
        for k, v in now.items():
            if e.get(k) != v:
                if k == 'ours_sha256':
                    err('the files of ours/%s changed since versions.lock was written' % name)
                else:
                    err(f'{k} is {v!r} in sources.yml/patches but {e.get(k)!r} in versions.lock')
        kind = e['version']['from']
        release = r.get('release_version', '')
        if kind == 'helix':
            want = version_of(r, e)
            if release != want:
                err(f'release_version is {release!r} but versions.lock gives {want} (run scripts/versions.py update)')
        elif kind == 'ours':
            if r.get('repository') != 'ours':
                err('version from ours/ on a row that does not build ours/')
            v = ours_version(name)
            if v is None:
                err('no ours/%s/VERSION' % name)
            elif release and release != v:
                err(f'release_version {release} differs from ours/{name}/VERSION {v}')
            if v != e['version'].get('recorded'):
                err(f'ours/{name}/VERSION is {v} but versions.lock recorded {e["version"].get("recorded")}')
        elif kind == 'upstream':
            if release:
                err(f'release_version {release} on a row whose lock entry says the upstream version is used')
        else:
            err(f'unknown version source {kind!r}')
    if errors:
        print('\n'.join(errors), file=sys.stderr)
        sys.exit(1)
    print(f'versions.lock matches sources.yml ({len(srcs)} rows)')


def update():
    lock = load_lock()
    srcs = rows()
    out, changed = [], {}
    # the highest n per (repository name, base), over the lock and the typed versions
    top = {}
    def note(fam, base, n): top[(fam, base)] = max(top.get((fam, base), 0), n)
    for r in srcs:
        e = lock.get(r['name'])
        if e and e['version']['from'] == 'helix':
            note(family(r), e['version']['base'], e['version']['n'])
        m = HELIX.match(r.get('release_version', ''))
        if m:
            note(family(r), m.group(1), int(m.group(2)))
    for r in srcs:
        name, e, now = r['name'], lock.get(r['name']), inputs(r)
        release = r.get('release_version', '')
        if r.get('repository') == 'ours':
            v = ours_version(name)
            if e and e['version']['from'] == 'ours' and e.get('ours_sha256') != now['ours_sha256'] \
                    and e['version'].get('recorded') == v and v and not v.endswith('-SNAPSHOT'):
                sys.exit(f'{name}: ours/{name} changed but its VERSION is still the published {v}; raise the VERSION first')
            version = {'from': 'ours', 'recorded': v}
        elif release:
            m = HELIX.match(release)
            same = e is not None and e['version']['from'] == 'helix' and all(e.get(k) == v for k, v in now.items())
            if same:
                version = e['version']
            elif e is not None and e['version']['from'] == 'helix':
                base = e['version']['base']
                n = top[(family(r), base)] + 1
                note(family(r), base, n)
                version = {'from': 'helix', 'base': base, 'n': n}
                changed[name] = f'{base}-helix{n}'
            elif m:
                version = {'from': 'helix', 'base': m.group(1), 'n': int(m.group(2))}
            else:
                sys.exit(f'{name}: release_version {release!r} is not <base>-helixN')
        else:
            if e is not None and e['version']['from'] == 'upstream':
                version = e['version']
                if any(e.get(k) != v for k, v in now.items()):
                    print(f'{name}: inputs changed; the upstream version stays {version["value"]}: confirm it in versions.lock')
            else:
                sys.exit(f'{name}: no release_version and no recorded upstream version; add it to versions.lock by hand '
                         '({"from": "upstream", "value": "<the pom version at the pinned commit>"})')
        out.append({'name': name, **now, 'version': version})
    with open(LOCK, 'w') as f:
        f.write(json.dumps({'format': 1, 'rows': out}, indent=2) + '\n')
    if changed:
        text = open(SOURCES).read().split('\n')
        cur = None
        for i, line in enumerate(text):
            m = re.match(r'\s*- name: (\S+)', line)
            if m:
                cur = m.group(1); continue
            if cur in changed and re.match(r'\s+release_version: ', line):
                text[i] = re.sub(r'release_version: "[^"]*"', f'release_version: "{changed[cur]}"', line)
        open(SOURCES, 'w').write('\n'.join(text))
        for k, v in changed.items():
            print(f'{k}: new version {v}')
    print(f'versions.lock written ({len(out)} rows)')


if mode == 'check':
    check()
elif mode == 'update':
    update()
else:
    lock = load_lock()
    for r in rows():
        e = lock.get(r['name'])
        print(f"{r['name']}\t{version_of(r, e) if e else '?'}")
