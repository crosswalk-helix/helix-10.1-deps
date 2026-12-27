#!/usr/bin/env python3
"""Gives a pom an explicit <version> (the parent's) when it inherits it, so versions:set can change it.

usage: ensure-own-version.py <pom.xml>
Maven allows a project to repeat its parent's version. The project's own <artifactId> and <version> are looked for
in the text before <packaging>/<name>/<properties>/... with the <parent> block blanked out, so the order of the
elements doesn't matter.
"""
import re, sys
p = sys.argv[1]
s = open(p, encoding='utf-8').read()
pm = re.search(r'<parent>(.*?)</parent>', s, re.S)
if not pm:
    print('no parent: nothing to do'); sys.exit(0)
pv = re.search(r'<version>([^<]+)</version>', pm.group(1))
blank = s[:pm.start()] + ' ' * (pm.end() - pm.start()) + s[pm.end():]      # same offsets, no parent block
start = blank.index('<project')
stop = re.search(r'<(properties|modules|dependencyManagement|dependencies|build|profiles|licenses|scm|name|description)\b',
                 blank[start:])
head_end = start + (stop.start() if stop else len(blank) - start)
head = blank[start:head_end]
if '<version>' in head:
    print('already has its own version'); sys.exit(0)
am = re.search(r'(\n[ \t]*)<artifactId>[^<]*</artifactId>', head)
if not am or not pv:
    sys.exit('cannot find the artifactId or the parent version in ' + p)
ins = start + am.end()
s = s[:ins] + am.group(1) + '<version>' + pv.group(1) + '</version>' + s[ins:]
open(p, 'w', encoding='utf-8').write(s)
print('added <version>%s</version> to %s' % (pv.group(1), p))
