"""Writes down what every extracted voice line says, with faster-whisper on an NVIDIA card.

Usage: python transcribe.py <work folder>

Reads <work folder>/audio and writes <work folder>/transcript.json ({key: English text}). Lines already
in that file are kept as they are.
"""
import json
import os
import sys
from pathlib import Path

# The CUDA libraries installed with pip are not on the search path by default.
for library in ("cublas", "cudnn"):
    folder = Path(sys.prefix) / "Lib" / "site-packages" / "nvidia" / library / "bin"
    if folder.is_dir():
        os.add_dll_directory(str(folder))
        os.environ["PATH"] = f"{folder}{os.pathsep}{os.environ['PATH']}"

from faster_whisper import WhisperModel

NAMES = ("Legacy of Kain. Kain, Umah, Vorador, the Sarafan, the Sarafan Lord, Sebastian, Faustus, "
         "Marcus, Janos Audron, Meridian, Nosgoth, the Cabal, Glyph magic, Hylden, the Sanctuary, "
         "Soul Reaver, the Nexus Stone, the Device, vampires.")


def main():
    work = Path(sys.argv[1])
    model = WhisperModel(str(work / "models" / "large-v3"), device="cuda", compute_type="float16")
    output = work / "transcript.json"
    result = json.loads(output.read_text(encoding="utf-8")) if output.is_file() else {}
    for audio in sorted((work / "audio").glob("*.ogg")):
        if audio.stem in result:
            continue
        segments, _ = model.transcribe(str(audio), language="en", initial_prompt=NAMES,
                                       condition_on_previous_text=False, beam_size=5)
        result[audio.stem] = " ".join(s.text.strip() for s in segments).strip()
    output.write_text(json.dumps(result, indent=1, ensure_ascii=False), encoding="utf-8")
    print(len(result), "lines transcribed")


if __name__ == "__main__":
    main()
