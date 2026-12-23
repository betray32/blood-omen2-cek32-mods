package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Function;

/** Decides where the game is. The player is asked once and the answer is remembered. */
public final class GameLocator {

    private GameLocator() {}

    /**
     * @param remembered path the player chose before, or null
     * @param found      the game Steam or the launch options point to, offered as a suggestion
     * @param askPlayer  only called when there is no remembered game; empty means they cancelled
     */
    public static Optional<Path> locate(String remembered, Optional<Path> found,
                                        Function<Optional<Path>, Optional<Path>> askPlayer) throws IOException {
        if (remembered != null && Files.isRegularFile(Path.of(remembered))) {
            return Optional.of(Path.of(remembered));
        }
        Optional<Path> picked = askPlayer.apply(found);
        if (picked.isPresent() && !isGame(picked.get())) {
            throw new IOException("That is not bo2.exe:\n" + picked.get());
        }
        return picked;
    }

    static boolean isGame(Path file) {
        return Files.isRegularFile(file) && file.getFileName().toString().equalsIgnoreCase("bo2.exe");
    }
}
