package dev.cek32.bo2launcher;

/** The mods in the pack, in display order. The window builds one switch for each. */
public enum GameMod {

    REVAMPED("Re-vamped", "Classic REbirth",
            "Stops the flickering and adds borderless, widescreen and a frame limit.",
            "Replaces the game's old graphics layer (d3d8.dll) with a modern one. "
                    + "Without it, borderless fullscreen and the frame limit are not available. "
                    + "Free, non-commercial use only."),
    RETUNER("Faster blood drinking", "suloku (BO2 Retuner)",
            "Drinking takes 1-2 seconds and Kain rarely stops to wipe his mouth.",
            "The Faster Sucking preset of Blood Omen 2 Retuner. It also fixes the lore overflow bug, "
                    + "which can kill Kain at the maximum level. Lore, health and damage stay the same."),
    SUBTITLES("Subtitles (preview)", "Grupa Polonizacyjna Nosgothica",
            "Shows captions for spoken lines. Only the opening scene has text so far.",
            "Switches on the caption system hidden in the PC game. Captions follow the text language. "
                    + "Changes bo2.exe and keeps a copy of the original, which is put back when you turn it off."),
    SKIP_INTROS("Skip intro logos", "CEK32",
            "Goes straight to the menu, without the company logos.",
            "Stops the three logo videos that play every time the game starts. "
                    + "The story videos still play. Turn it off to see the logos again.");

    final String title;
    final String author;
    final String summary;
    final String details;

    GameMod(String title, String author, String summary, String details) {
        this.title = title;
        this.author = author;
        this.summary = summary;
        this.details = details;
    }

    String tooltip() {
        return "<html><body style='width:240px; padding:4px'><b>" + title + "</b><br>by " + author
                + "<br><br>" + details + "</body></html>";
    }
}
