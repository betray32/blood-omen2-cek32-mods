#!/usr/bin/env python3
"""Builds faster-sucking.patch from an unmodified copy of the game. It never writes to the game.

    python make_patch.py <game dir>/DATA <Retuner source dir> > faster-sucking.patch

Reproduces the "03 Faster Sucking" preset of Blood Omen 2 Retuner by suloku
(https://github.com/suloku/BO2_patcher). The level list, creature list and offsets come from its
source code, so this script and its output are under the same license, GPL-3.0.

Output: "file <name> <size>" followed by "value <offset> <old bytes> <new bytes>", all in hex except size.
"""
import os
import re
import struct
import sys

WIPE_CHANCE, LORE_LEVELS = 0x500, 0x8B8          # kain.tunedata
SUCK_SPEED, MAX_BLOOD = 0x43C, 0x440             # creature .tunedata


def names(path, array):
    text = open(path, encoding="utf-8", errors="replace").read()
    body = re.search(re.escape(array) + r"\[\] = \{(.*?)\n\};", text, re.S).group(1)
    return re.findall(r'"([^"]+)"', re.sub(r"//.*", "", body))


def entries(data):
    """Yields (type, name, offset, length) for each file in a .big archive."""
    assert data[:8] == b"goefile\0" and data[16:24] == b"symlist\0"
    main_length = struct.unpack_from("<i", data, 24)[0]
    symbols = data[0x24:16 + main_length].split(b"\0")
    at = 16 + main_length
    while at + 32 <= len(data) and data[at]:
        kind = data[at:at + 8].split(b"\0")[0].decode("latin-1")
        length, _, name = struct.unpack_from("<iIi", data, at + 8)
        assert length > 0 and data[at + 20:at + 28] == b"symlist\0", hex(at)
        size_at = at + 20 + struct.unpack_from("<i", data, at + 28)[0]
        size = struct.unpack_from("<i", data, size_at)[0]
        label = symbols[name].decode("latin-1") if 0 <= name < len(symbols) else ""
        yield kind, label, (size_at + 4 + 15) & ~15, size
        at += length


def suck_speed(blood):
    for limit, seconds in ((50, 1.0), (75, 1.25), (125, 1.5), (150, 1.75)):
        if blood <= limit:
            return blood / seconds
    return blood / 2.0


def main(data_dir, source):
    creatures = set(names(os.path.join(source, "Enemies.h"), "npcFilesToModNames"))
    archives = [(n, True) for n in names(os.path.join(source, "kain.h"), "kain_big_files")]
    archives += [(n, False) for n in names(os.path.join(source, "Levels.h"), "levels_bigfile_names")]
    for archive, is_kain in archives:
        path = os.path.join(data_dir, archive)
        if not os.path.isfile(path):
            print("missing:", archive, file=sys.stderr)
            continue
        data = open(path, "rb").read()
        values = {}
        for kind, name, offset, _ in entries(data):
            if kind != "tunedata":
                continue
            if is_kain and name == "kain":
                values[offset + WIPE_CHANCE] = struct.pack("<f", 5.0)
                values[offset + LORE_LEVELS] = struct.pack("<i", 20)
            elif not is_kain and name in creatures:
                blood = struct.unpack_from("<f", data, offset + MAX_BLOOD)[0]
                values[offset + SUCK_SPEED] = struct.pack("<f", suck_speed(blood))
        changed = [(o, data[o:o + 4], v) for o, v in sorted(values.items()) if data[o:o + 4] != v]
        if changed:
            print("file", archive, len(data))
            for offset, old, new in changed:
                print("value %x %s %s" % (offset, old.hex(), new.hex()))


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
