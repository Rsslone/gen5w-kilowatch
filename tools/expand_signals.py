#!/usr/bin/env python3
"""Whole lines again from Kilowatch's signals.csv, which since 0.2.3 mostly holds only what changed (core/RawLog).

Usage: python3 -I tools/expand_signals.py signals.1.csv signals.csv > whole.csv     (the older file first)
Files from before 0.2.3 come out as they are. Changes with no whole line before them (a file cut off) are left out.
"""
import sys


def expand(lines):
    now = None
    for l in lines:
        p = l.rstrip("\n").split(",", 2)
        if len(p) < 3 or not p[0].isdigit():
            continue
        words = p[2].split()
        if not words or words[0] != "+":
            now = dict(w.split("=", 1) for w in words if "=" in w)
        elif now is None:
            continue
        else:
            for w in words[1:]:
                if "=" in w:
                    k, v = w.split("=", 1)
                    now[k] = v
                elif w.startswith("-"):
                    now.pop(w[1:], None)
        yield p[0] + "," + p[1] + "," + " ".join(k + "=" + v for k, v in now.items())


if __name__ == "__main__":
    def every():
        for f in sys.argv[1:]:
            with open(f, encoding="utf-8", errors="replace") as h:
                yield from h
    for x in expand(every()):
        print(x)
