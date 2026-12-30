#!/usr/bin/env python3
"""Verify integrity, magic bytes, sizes, and duplicate SHA-256 parity of sample-data/m2/."""
import hashlib
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
PACK = os.path.join(ROOT, "sample-data", "m2")

EXPECTED_FILES = {
    "inst001_fire_noc_valid.pdf": b"%PDF-",
    "inst001_fire_noc_expired.pdf": b"%PDF-",
    "inst001_fire_noc_mismatch_name.pdf": b"%PDF-",
    "inst001_fire_noc_duplicate.pdf": b"%PDF-",
    "inst001_fire_noc_blurry_scan.png": b"\x89PNG\r\n\x1a\n",
}


def sha256(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def main() -> int:
    if not os.path.isdir(PACK):
        print(f"FAIL: missing directory {PACK}", file=sys.stderr)
        return 1

    digests = {}
    for name, magic in EXPECTED_FILES.items():
        path = os.path.join(PACK, name)
        if not os.path.isfile(path):
            print(f"FAIL: missing fixture {name}", file=sys.stderr)
            return 1
        size = os.path.getsize(path)
        if size <= 0 or size > 10 * 1024 * 1024:
            print(f"FAIL: invalid size for {name}: {size} bytes", file=sys.stderr)
            return 1
        with open(path, "rb") as f:
            head = f.read(len(magic))
        if head != magic:
            print(f"FAIL: bad signature for {name}: {head!r}", file=sys.stderr)
            return 1
        digests[name] = sha256(path)
        print(f"OK  {name:36s} {size:7d} bytes  sha256={digests[name]}")

    if digests["inst001_fire_noc_valid.pdf"] != digests["inst001_fire_noc_duplicate.pdf"]:
        print("FAIL: duplicate PDF does not match valid PDF byte-for-byte", file=sys.stderr)
        return 1
    print("OK  duplicate SHA-256 matches valid PDF")

    if digests["inst001_fire_noc_valid.pdf"] == digests["inst001_fire_noc_expired.pdf"]:
        print("FAIL: expired PDF should differ from valid PDF", file=sys.stderr)
        return 1
    if digests["inst001_fire_noc_valid.pdf"] == digests["inst001_fire_noc_mismatch_name.pdf"]:
        print("FAIL: mismatch PDF should differ from valid PDF", file=sys.stderr)
        return 1

    print("PASS: all 5 M2 synthetic fixtures verified")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
