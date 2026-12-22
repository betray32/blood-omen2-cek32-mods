package dev.cek32.bo2launcher;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The command Steam hands us through %command%, or the default install if opened by hand. */
public record GameCommand(List<String> command) {

    private static final String DEFAULT_EXE =
            "C:\\Program Files (x86)\\Steam\\steamapps\\common\\Blood Omen 2 Legacy of Kain\\bo2.exe";

    public static GameCommand from(String[] args) {
        return new GameCommand(args.length > 0 ? List.of(args) : List.of(DEFAULT_EXE));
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
