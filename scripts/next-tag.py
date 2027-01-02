#!/usr/bin/env python3
# SPDX-FileCopyrightText: 2027 CrossWalk Data
# SPDX-License-Identifier: Apache-2.0
"""The name of the next run tag, registry-YYYYMMDD-N (docs/tags.md, CWBA-1325).

usage: git tag -l 'registry-*' | next-tag.py <YYYYMMDD>
N is one more than the highest N of that day's tags (1 for the first). Other tags are ignored.
"""
import re, sys

if len(sys.argv) != 2 or not re.fullmatch(r'20[0-9]{6}', sys.argv[1]):
    sys.exit(__doc__)
day = sys.argv[1]
pat = re.compile(rf'^registry-{day}-([1-9][0-9]*)$')
n = max([int(m.group(1)) for m in map(pat.match, sys.stdin.read().split()) if m] or [0])
print(f'registry-{day}-{n + 1}')
