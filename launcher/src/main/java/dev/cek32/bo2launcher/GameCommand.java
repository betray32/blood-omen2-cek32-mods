package dev.cek32.bo2launcher;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** What to start: the chosen game, with any extra arguments Steam handed us through %command%. */
public record GameCommand(List<String> command) {

    public static GameCommand from(String[] args, Path game) {
        List<String> command = new ArrayList<>(List.of(game.toString()));
        if (args.length > 1) {
            command.addAll(Arrays.asList(args).subList(1, args.length));
        }
        return new GameCommand(command);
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
