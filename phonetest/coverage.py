"""Prints the coverage per package from a JaCoCo XML report: python coverage.py report.xml [package ...]"""
import sys
import xml.etree.ElementTree as ET

report = ET.parse(sys.argv[1]).getroot()


def lines(node):
    for c in node.findall("counter"):
        if c.get("type") == "LINE":
            return int(c.get("covered")), int(c.get("covered")) + int(c.get("missed"))
    return 0, 0


def show(name, node):
    hit, total = lines(node)
    if total:
        print(f"{100 * hit / total:5.1f}%  {hit:6}/{total:<6} {name}")


show("ALL", report)
for p in sorted(report.findall("package"), key=lambda p: -lines(p)[1]):
    show(p.get("name"), p)
    if any(p.get("name").endswith(w) for w in sys.argv[2:]):
        for f in sorted(p.findall("sourcefile"), key=lambda f: -lines(f)[1]):
            show("    " + f.get("name"), f)
