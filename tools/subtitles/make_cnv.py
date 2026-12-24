"""Writes one caption file per level archive, in English and Spanish, for your own copy of the game.

Usage: python make_cnv.py <work folder> <repository folder>

Needs <work folder>/lines.json and transcript.json, plus es.txt (one "key|Spanish text" per line).
Only lines that have a translation are written, which leaves grunts and screams without captions.
An optional en-fixes.json corrects what the transcription heard wrong. Lines that already have text
in subtitles/<language> keep it. The result goes to subtitles/local, which is never committed.
"""
import json
import sys
import textwrap
from pathlib import Path

LABELS = {
    "en": {"kain": "kain", "umah": "umah", "ffn": "woman", "ffw": "woman", "mfn": "man", "mfw": "man",
           "mcn": "thug", "fcn": "thug", "msh": "marshal", "msn": "sarafan", "lord": "sarafan lord",
           "fsn": "sarafan", "ffh": "woman", "mfh": "man", "mch": "man", "mcw": "man", "hyld": "hylden",
           "vora": "vorador", "janos": "janos", "seba": "sebastian", "marc": "marcus", "bish": "bishop",
           "beast": "beast", "buld": "builder", "ward": "warden", "magn": "magnus", "madv": "magnus", "faust": "faustus", "seer": "seer", "spdvm": "sebastian", "mvp": "vampire", "fn": "woman"},
    "es": {"kain": "kain", "umah": "umah", "ffn": "mujer", "ffw": "mujer", "mfn": "hombre", "mfw": "hombre",
           "mcn": "matón", "fcn": "matona", "msh": "alguacil", "msn": "sarafan", "lord": "señor sarafan",
           "fsn": "sarafan", "ffh": "mujer", "mfh": "hombre", "mch": "hombre", "mcw": "hombre", "hyld": "hylden",
           "vora": "vorador", "janos": "janos", "seba": "sebastian", "marc": "marcus", "bish": "obispo",
           "beast": "bestia", "buld": "constructor", "ward": "carcelero", "magn": "magnus", "madv": "magnus", "faust": "faustus", "seer": "vidente", "spdvm": "sebastian", "mvp": "vampira", "fn": "mujer"},
}


def speaker(key, language):
    if key.startswith("epam_madv"):
        return "prisoner" if language == "en" else "preso"
    for part in key.split("_"):
        for code, label in LABELS[language].items():
            if part.startswith(code):
                return label
    raise SystemExit("unknown speaker: " + key)


def existing(folder):
    """Records already in the pack: {key: (label, text)}."""
    records = {}
    for file in folder.glob("*.cnv"):
        for block in file.read_text(encoding="utf-8").replace("\r", "").strip().split("\n\n"):
            head, *lines = block.split("\n")
            key, label = head.split(" ", 1)
            records[key] = (label.strip('"'), " ".join(lines))
    return records


def main():
    work, repo = Path(sys.argv[1]), Path(sys.argv[2])
    levels = json.loads((work / "lines.json").read_text())
    english = json.loads((work / "transcript.json").read_text(encoding="utf-8"))
    fixes = work / "en-fixes.json"
    if fixes.is_file():
        english.update(json.loads(fixes.read_text(encoding="utf-8")))
    spanish = dict(line.split("|", 1) for line in (work / "es.txt").read_text(encoding="utf-8").splitlines() if line)
    for language, texts in (("en", english), ("es", spanish)):
        packed = existing(repo / "subtitles" / language)
        out = repo / "subtitles" / "local" / language
        out.mkdir(parents=True, exist_ok=True)
        for level, keys in levels.items():
            blocks = []
            for key in keys:
                if key in packed:
                    label, text = packed[key]
                elif key in spanish:
                    label, text = speaker(key, language), texts[key].lower().replace("—", "-")
                else:
                    continue
                # The parser ends a record at a line shorter than 3 characters.
                lines = textwrap.wrap(text, 200, break_long_words=False)
                if len(lines) > 1 and len(lines[-1]) < 3:
                    lines[-2:] = [" ".join(lines[-2:])]
                blocks.append("\n".join([f'{key} "{label}"', *lines]))
            if not blocks:
                continue
            (out / f"{level}.cnv").write_text("\n\n".join(blocks) + "\n", encoding="utf-8")
            print(language, level, len(blocks))


if __name__ == "__main__":
    main()
