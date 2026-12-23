# Blood Omen 2 Retuner: "Faster Sucking" preset

The preset is the work of **suloku**: https://github.com/suloku/BO2_patcher (version 0.2.2, GPL-3.0).

- `faster-sucking.patch` lists the 376 values the preset changes in the retail PC game, with their
  original values. It was generated with `make_patch.py`; the Retuner program itself is not included.
- `make_patch.py` is a port of the parts of the Retuner that locate and compute those values.
- Both files are derived from the Retuner and are under the [GPL-3.0](LICENSE), not this repository's
  MIT license. The launcher only reads the patch as data.

What it changes: drinking blood takes 1 to 2 seconds, Kain wipes his mouth 5% of the time instead of
always, and the maximum lore level is 20 instead of 26, which avoids the "Lore Overflow" bug.
