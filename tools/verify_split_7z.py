#!/usr/bin/env python3
"""Join split 7z volumes and validate the 7z start/next-header CRCs.

Usage:
  python3 tools/verify_split_7z.py /path/to/call-of-duty-zombies.7z.001 --output /path/to/joined.7z

This does not extract or modify the source volumes.
"""
from __future__ import annotations
import argparse
import glob
import os
import struct
import zlib

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("first_volume")
    parser.add_argument("--output", required=True)
    args = parser.parse_args()
    prefix = args.first_volume[:-4] if args.first_volume.endswith(".001") else args.first_volume
    volumes = sorted(glob.glob(prefix + ".*"))
    if not volumes or volumes[0] != args.first_volume:
        raise SystemExit("Could not find the first volume and its numbered siblings.")
    expected = [f"{prefix}.{i:03d}" for i in range(1, len(volumes) + 1)]
    if volumes != expected:
        raise SystemExit("Volume sequence has a gap or unexpected filename.")

    total = sum(os.path.getsize(p) for p in volumes)
    with open(volumes[0], "rb") as f:
        start = f.read(32)
    if len(start) != 32 or start[:6] != bytes.fromhex("377abcaf271c"):
        raise SystemExit("Missing 7z signature/header.")
    if zlib.crc32(start[12:32]) & 0xffffffff != struct.unpack("<I", start[8:12])[0]:
        raise SystemExit("7z start-header CRC mismatch.")
    offset, size, next_crc = struct.unpack("<QQI", start[12:32])
    if 32 + offset + size != total:
        raise SystemExit("The 7z next-header range does not match the combined volume size.")

    with open(volumes[-1], "rb") as f:
        tail_size = min(size, os.path.getsize(volumes[-1]))
        f.seek(os.path.getsize(volumes[-1]) - tail_size)
        tail = f.read(tail_size)
    if len(tail) != size or zlib.crc32(tail) & 0xffffffff != next_crc:
        raise SystemExit("7z next-header CRC mismatch or header spans unsupported volume boundary.")

    out_dir = os.path.dirname(os.path.abspath(args.output))
    os.makedirs(out_dir, exist_ok=True)
    with open(args.output, "wb") as out:
        for path in volumes:
            with open(path, "rb") as part:
                while True:
                    block = part.read(8 * 1024 * 1024)
                    if not block:
                        break
                    out.write(block)
    print(f"Volumes: {len(volumes)}")
    print(f"Combined size: {total} bytes")
    print(f"Start-header CRC: OK")
    print(f"Next-header CRC: OK")
    print(f"Joined archive: {args.output}")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
