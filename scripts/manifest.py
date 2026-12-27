#!/usr/bin/env python3
"""Writes the manifest of one build (docs/manifest.md).

usage: manifest.py <sources.yml entry name> <checks json> <maven log> <checkout dir> <out json>
The deployed files are read from Maven's "Uploaded to helix-10.1-deps: <url>" lines; each file's sha256 is taken
from the local repository copy of what was uploaded.
"""
import hashlib, json, os, re, sys, datetime

name, checks_path, log_path, src, out = sys.argv[1:6]
entry = None
cur = None
for line in open('sources.yml'):
    m = re.match(r'\s*- name: (\S+)', line)
    if m:
        cur = {'name': m.group(1)}
        if cur['name'] == name:
            entry = cur
        continue
    m = re.match(r'\s+(\w+): "?([^"#\n]*)"?', line)
    if m and cur is not None:
        cur[m.group(1)] = m.group(2).strip()
if entry is None:
    sys.exit(f'{name} not in sources.yml')

checks = json.load(open(checks_path))
url_re = re.compile(r'Uploaded to helix-10\.1-deps: (\S+)')
base = 'https://maven.pkg.github.com/crosswalk-helix/helix-10.1-deps/'
local = os.path.expanduser('~/.m2/repository/')
artifacts = []
for line in open(log_path, errors='replace'):
    m = url_re.search(line)
    if not m or not m.group(1).startswith(base):
        continue
    rel = m.group(1)[len(base):]
    if rel.endswith(('.sha1', '.md5', 'maven-metadata.xml')):
        continue
    parts = rel.split('/')
    fname, version, artifact = parts[-1], parts[-2], parts[-3]
    group = '.'.join(parts[:-3])
    path = os.path.join(local, rel)
    sha = hashlib.sha256(open(path, 'rb').read()).hexdigest() if os.path.exists(path) else None
    artifacts.append({'gav': f'{group}:{artifact}:{version}', 'file': fname, 'sha256': sha})

doc = {
    'format': 1,
    'name': name,
    'source': {
        'repository': 'https://github.com/' + (os.environ.get('GITHUB_REPOSITORY', '') + '/tree/' + os.environ.get('OURS_COMMIT', '') + '/ours/' + name
                                               if entry['repository'] == 'ours' else entry['repository']),
        'ref': entry.get('ref') or None,
        'commit': os.environ.get('OURS_COMMIT') if entry['repository'] == 'ours' else entry['commit'],
        'tag': None,
        'licence_file': checks.get('licence_file'),
        'licence': checks.get('licence'),
        'licence_sha256': checks.get('licence_sha256'),
    },
    'checks': {k: checks[k] for k in ('licence_allowed', 'bsl_text_in_history', 'bsl_text_in_tree')},
    'exceptions': [checks['exception']] if checks.get('exception') else [],
    'build': {
        'workflow_run': os.environ.get('RUN_URL'),
        'jdk': entry.get('jdk'),
        'maven_args': entry.get('modules') or '(whole repository)',
        'release_version': entry.get('release_version') or None,
        'started': datetime.datetime.utcnow().strftime('%Y-%m-%dT%H:%M:%SZ'),
    },
    'artifacts': artifacts,
}
pf = f'patches/{name}.patch'
if os.path.exists(pf):
    doc['patch'] = {'file': pf, 'sha256': hashlib.sha256(open(pf, 'rb').read()).hexdigest(),
                    'why': open('patches/README.md').read().split(f'## {name}', 1)[1].split('##', 1)[0].strip()
                    if os.path.exists('patches/README.md') and f'## {name}' in open('patches/README.md').read() else None}
json.dump(doc, open(out, 'w'), indent=2)
print(f'{name}: {len(artifacts)} files in the manifest')
