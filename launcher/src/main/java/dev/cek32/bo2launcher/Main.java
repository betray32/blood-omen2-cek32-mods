package dev.cek32.bo2launcher;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;

public final class Main {

    public static void main(String[] args) {
        try {
            run(GameCommand.from(args));
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "Launcher CEK32", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        System.exit(0);
    }

    private static void run(GameCommand game) throws Exception {
        if (!Files.isRegularFile(game.executable())) {
            throw new IOException("No encuentro el juego en:\n" + game.executable()
                    + "\n\nRevisa las opciones de lanzamiento de Steam.");
        }
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());

        Path launcherDir = launcherDir();
        Path stateDir = stateDir();
        RegistryVideoSettings video = new RegistryVideoSettings(CommandRunner.system());
        LanguagePacks packs = new LanguagePacks(launcherDir.resolve("languages"), game.gameDir(), stateDir);
        Path settingsFile = stateDir.resolve("launcher.properties");
        Properties settings = load(settingsFile);

        List<Resolution> modes = Arrays.stream(GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .getDefaultScreenDevice().getDisplayModes())
                .map(m -> new Resolution(m.getWidth(), m.getHeight()))
                .toList();
        List<Resolution> choices = Resolution.choices(modes);
        Resolution selected = video.read().filter(choices::contains)
                .filter(r -> settings.containsKey("language"))
                .orElse(choices.contains(Resolution.QHD) ? Resolution.QHD : choices.get(0));

        boolean spanishReady = packs.isAvailable("es");
        List<LauncherWindow.Language> languages = List.of(
                new LauncherWindow.Language(LanguagePacks.ORIGINAL, "English (original)"),
                new LauncherWindow.Language("es", spanishReady ? "Español" : "Español (paquete pendiente)"));

        AtomicReference<Optional<LauncherWindow.Choice>> answer = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> answer.set(new LauncherWindow(choices, selected, languages,
                settings.getProperty("language", LanguagePacks.ORIGINAL),
                CoverArt.load(launcherDir, game.gameDir())).ask()));
        if (answer.get().isEmpty()) {
            return;
        }
        LauncherWindow.Choice choice = answer.get().get();

        List<String> skipped = packs.apply(choice.language());
        if (!skipped.isEmpty()) {
            JOptionPane.showMessageDialog(null,
                    "Estos archivos cambiaron desde la última vez y no se restauraron:\n"
                            + String.join("\n", skipped));
        }
        video.backupOnce(stateDir.resolve("video-original.reg"));
        video.write(choice.resolution());
        if (choice.originalSetup()) {
            video.enableExtendedDialog();
        }
        settings.setProperty("language", choice.language());
        save(settings, settingsFile);

        // Wait for the game so Steam keeps counting play time.
        new ProcessBuilder(game.withSetup(choice.originalSetup()))
                .directory(game.gameDir().toFile())
                .inheritIO()
                .start()
                .waitFor();
    }

    private static Path launcherDir() {
        String exe = System.getProperty("jpackage.app-path");
        return exe != null ? Path.of(exe).getParent() : Path.of("").toAbsolutePath();
    }

    private static Path stateDir() {
        String local = System.getenv("LOCALAPPDATA");
        Path base = local != null ? Path.of(local) : Path.of(System.getProperty("user.home"));
        return base.resolve("BO2Launcher");
    }

    private static Properties load(Path file) throws IOException {
        Properties properties = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        }
        return properties;
    }

    private static void save(Properties properties, Path file) throws IOException {
        Files.createDirectories(file.getParent());
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            properties.store(writer, null);
        }
    }
}
