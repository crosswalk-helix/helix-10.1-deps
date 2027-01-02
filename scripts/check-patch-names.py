#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2026 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
"""Checks that every recorded patch belongs to a source.

usage: check-patch-names.py [repository root]

The build workflow applies patches/<name>.patch, where <name> is the source's `name` in sources.yml. A patch file whose
name matches no source is never applied, and the build silently runs without it. The check fails when
1. a patches/*.patch file has no source of the same name in sources.yml, or
2. patches/README.md has no "## <name>" section for a patch.
"""
import os, re, sys

root = sys.argv[1] if len(sys.argv) > 1 else '.'
with open(os.path.join(root, 'sources.yml')) as f:
    names = set(re.findall(r'^\s*- name:\s*(\S+)', f.read(), re.M))
with open(os.path.join(root, 'patches', 'README.md')) as f:
    sections = set(re.findall(r'^## (\S+)\s*$', f.read(), re.M))

problems = []
for fn in sorted(os.listdir(os.path.join(root, 'patches'))):
    if not fn.endswith('.patch'):
        continue
    name = fn[:-len('.patch')]
    if name not in names:
        problems.append(f'patches/{fn}: no source named "{name}" in sources.yml, so the build never applies it')
    if name not in sections:
        problems.append(f'patches/{fn}: no "## {name}" section in patches/README.md')

for p in problems:
    print(p)
print(f'{len(problems)} problem(s)')
sys.exit(1 if problems else 0)
