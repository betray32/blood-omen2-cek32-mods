package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The command Steam hands us through %command%, or the installed game if opened by hand. */
public record GameCommand(List<String> command) {

    public static GameCommand from(String[] args, Optional<Path> installedGame) throws IOException {
        if (args.length > 0) {
            return new GameCommand(List.of(args));
        }
        Path exe = installedGame.orElseThrow(() -> new IOException(
                "Blood Omen 2 was not found in any Steam library."));
        return new GameCommand(List.of(exe.toString()));
    }

    public Path executable() {
        return Path.of(command.get(0)).toAbsolutePath();
    }

    public Path gameDir() {
        return executable().getParent();
    }

    public List<String> withSetup(boolean setup) {
        List<String> result = new ArrayList<>(command);
        if (setup) {
            result.add("-setup");
        }
        return result;
    }
}
