package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** Looks for copies of the game, so the player can be offered one instead of browsing for it. */
public final class GameScanner {

    /** Where stores and players usually put games, relative to the root of a drive. */
    private static final List<String> USUAL_FOLDERS = List.of(
            "Program Files (x86)/Steam/steamapps/common", "Steam/steamapps/common",
            "SteamLibrary/steamapps/common", "GOG Games", "Games",
            "Program Files (x86)/GOG Galaxy/Games", "Program Files (x86)/Crystal Dynamics");

    private GameScanner() {}

    /**
     * Every bo2.exe found, best candidate first: the one Steam is starting, then the Steam
     * libraries, then the usual folders of each drive. Only a few known folders are listed.
     */
    public static List<Path> scan(Optional<Path> launched, Optional<Path> steamDir, Iterable<Path> drives)
            throws IOException {
        Set<Path> found = new LinkedHashSet<>();
        launched.filter(GameLocator::isGame).ifPresent(found::add);
        if (steamDir.isPresent()) {
            found.addAll(SteamInstall.findGames(steamDir.get()));
        }
        for (Path drive : drives) {
            for (String folder : USUAL_FOLDERS) {
                found.addAll(gamesIn(drive.resolve(folder)));
            }
        }
        return List.copyOf(found);
    }

    private static List<Path> gamesIn(Path folder) {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        List<Path> games = new ArrayList<>();
        try (Stream<Path> children = Files.list(folder)) {
            children.filter(c -> c.getFileName().toString().toLowerCase(Locale.ROOT).startsWith("blood omen 2"))
                    .map(c -> c.resolve("bo2.exe")).filter(GameLocator::isGame).forEach(games::add);
        } catch (IOException e) {
            // A folder that cannot be read simply has nothing to offer.
        }
        return games;
    }
}
