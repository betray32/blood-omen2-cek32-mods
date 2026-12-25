package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Set;

/** Switches off everything the launcher can change in the game folder. */
final class OriginalGame {

    private OriginalGame() {}

    /** Files the launcher does not recognise, such as other mods, are left alone. Saves are not touched. */
    static void restore(Path launcherDir, Path gameDir) throws IOException {
        Subtitles subtitles = new Subtitles(launcherDir, gameDir);
        if (subtitles.isSupported()) {
            subtitles.disable();
        }
        Retuner retuner = new Retuner(launcherDir, gameDir);
        if (retuner.isSupported()) {
            retuner.setEnabled(false);
        }
        IntroVideos intros = new IntroVideos(gameDir);
        if (intros.isSupported()) {
            intros.setSkipped(false);
        }
        TextLanguage language = new TextLanguage(gameDir);
        if (language.isSupported()) {
            language.apply(TextLanguage.ENGLISH);
        }
        new ButtonPrompts(gameDir).restore();
        new Textures(launcherDir, gameDir).enable(Set.of());
        new Revamped(launcherDir, gameDir).setEnabled(false);
    }
}
