#!/usr/bin/env python3
"""Regression guard: no jadx 'Method not decompiled' stub may stay in the compiled source set.

Those stubs throw UnsupportedOperationException at runtime.  If one lands in
app/src/main/java it silently replaces the real jar bytecode and crashes at the
first call (e.g. clicking a Lua dialog button went through
com.luajava.LuaInvocationHandler.invoke).  Any hit here means the file must move
to decompiled/java so the original jar bytecode is used instead.
"""
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'app', 'src', 'main', 'java')
MARKERS = ('Method not decompiled', 'UnsupportedOperationException("Method not decompiled')

bad = []
for dirpath, _dirnames, filenames in os.walk(SRC):
    for name in filenames:
        if not name.endswith('.java'):
            continue
        path = os.path.join(dirpath, name)
        with open(path, encoding='utf-8', errors='replace') as fh:
            text = fh.read()
        for m in MARKERS:
            if m in text:
                bad.append(os.path.relpath(path, ROOT))
                break

if bad:
    print('STUB SOURCES FOUND (move them to decompiled/java):')
    for b in bad:
        print('  ' + b)
    sys.exit(1)

print('OK: no jadx "Method not decompiled" stubs in app/src/main/java')
