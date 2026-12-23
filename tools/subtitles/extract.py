"""Copies the voice lines of some levels out of your own copy of the game.

Usage: python extract.py <game DATA folder> <work folder> <level prefix> ...

Writes <work folder>/audio/<key>.ogg and <work folder>/lines.json, which maps each level archive to
the phrase keys it uses. The format of pc.rkv was documented by Grupa Polonizacyjna Nosgothica
(https://github.com/Grupa-Polonizacyjna-Nosgothica/blood-omen-2-pl). The game is only read.
"""
import json
import mmap
import re
import struct
import sys
from pathlib import Path


def voices(m):
    """Yields (phrase key, Ogg bytes) for every voice line in pc.rkv."""
    offset = 12

    def number():
        nonlocal offset
        value = struct.unpack_from("<I", m, offset)[0]
        offset += 4
        return value

    def text():
        nonlocal offset
        length = number()
        value = m[offset:offset + length].decode("latin-1").rstrip("\0")
        offset += length
        return value

    text()  # language
    entries = []
    for _ in range(number()):
        text()  # section
        count = number()
        number()
        for _ in range(count):
            name = text()
            number()
            sector, size = number(), number()
            number()
            entries.append((name, sector, size))
    # The data starts at the first Ogg page after the index.
    start = m.find(b"OggS", offset) - min(sector for _, sector, _ in entries) * 2048
    for name, sector, size in entries:
        if name.lower().startswith("vo/"):
            data = m[start + sector * 2048:start + sector * 2048 + size]
            if data.startswith(b"OggS"):
                yield name.split("/")[-1].lower(), data


def references(archive):
    """The phrase keys a level archive mentions, in order."""
    with open(archive, "rb") as f, mmap.mmap(f.fileno(), 0, access=mmap.ACCESS_READ) as m:
        found = (x.group(1).decode().lower() for x in re.finditer(rb"vo/SND/([A-Za-z0-9_]+)\x00", m))
        return list(dict.fromkeys(found))


def main():
    data, work, prefixes = Path(sys.argv[1]), Path(sys.argv[2]), sys.argv[3:]
    levels = {}
    for archive in sorted(data.glob("*.big")):
        if any(re.fullmatch(prefix + r"\d*", archive.stem.lower()) for prefix in prefixes):
            levels[archive.stem.lower()] = references(archive)
    wanted = {key for keys in levels.values() for key in keys}
    (work / "audio").mkdir(parents=True, exist_ok=True)
    written = set()
    with open(data / "pc.rkv", "rb") as f, mmap.mmap(f.fileno(), 0, access=mmap.ACCESS_READ) as m:
        for key, ogg in voices(m):
            if key in wanted:
                (work / "audio" / f"{key}.ogg").write_bytes(ogg)
                written.add(key)
    levels = {level: [k for k in keys if k in written] for level, keys in levels.items()}
    (work / "lines.json").write_text(json.dumps({k: v for k, v in levels.items() if v}, indent=1))
    print(len(written), "lines from", ", ".join(levels))


if __name__ == "__main__":
    main()
