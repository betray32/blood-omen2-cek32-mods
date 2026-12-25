package dev.cek32.bo2launcher;

/** The mods in the pack, in display order. Their texts are in the strings_*.properties files. */
public enum GameMod {

    REVAMPED,
    RETUNER,
    SUBTITLES,
    SKIP_INTROS;

    String title() {
        return Strings.get("mod." + name() + ".title");
    }

    String summary() {
        return Strings.get("mod." + name() + ".summary");
    }

    String tooltip() {
        return "<html><body style='width:240px; padding:4px'><b>" + title() + "</b><br><br>"
                + Strings.get("mod." + name() + ".details")
                + "</body></html>";
    }
}
