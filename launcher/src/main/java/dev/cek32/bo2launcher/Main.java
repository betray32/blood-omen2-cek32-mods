package dev.cek32.bo2launcher;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicReference;

public final class Main {

    public static void main(String[] args) {
        try {
            run(args);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, e.getMessage(), "CEK32 Launcher", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
        System.exit(0);
    }

    private static void run(String[] args) throws Exception {
        CommandRunner runner = CommandRunner.system();
        UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        Path stateDir = stateDir();
        Path settingsFile = stateDir.resolve("launcher.properties");
        Properties settings = load(settingsFile);

        Optional<Path> steamDir = SteamInstall.steamDir(runner);
        Optional<Path> installed = Optional.empty();
        if (args.length == 0) {
            Optional<Path> detected = steamDir.isPresent()
                    ? SteamInstall.findGame(steamDir.get())
                    : Optional.empty();
            installed = GameLocator.locate(settings.getProperty("game"), detected, Main::askForGame);
            if (installed.isEmpty()) {
                return;
            }
            settings.setProperty("game", installed.get().toString());
            save(settings, settingsFile);
        }
        GameCommand game = GameCommand.from(args, installed);
        if (!Files.isRegularFile(game.executable())) {
            throw new IOException("Game not found at:\n" + game.executable()
                    + "\n\nCheck the Steam launch options.");
        }

        Path launcherDir = launcherDir();
        RegistryVideoSettings video = new RegistryVideoSettings(runner);
        TextLanguage language = new TextLanguage(game.gameDir());
        List<DisplayMode> modes = GameModes.detect(runner);
        List<Resolution> choices = modes.stream().map(DisplayMode::resolution).toList();
        Resolution selected = video.read().filter(choices::contains)
                .filter(r -> settings.containsKey("language"))
                .orElse(choices.contains(Resolution.QHD) ? Resolution.QHD : choices.get(0));

        List<LauncherWindow.Language> languages = new ArrayList<>();
        languages.add(new LauncherWindow.Language(TextLanguage.ENGLISH, "English (original)"));
        if (language.isSupported()) {
            languages.add(new LauncherWindow.Language(TextLanguage.SPANISH, "Spanish"));
        }

        Revamped patch = new Revamped(launcherDir, game.gameDir());
        // Offered switched on the first time, because it is what stops the flickering.
        boolean useRevamped = patch.isInstalled()
                || patch.canToggle() && !settings.containsKey("language");
        LauncherWindow.Toggle revamped = new LauncherWindow.Toggle(patch.canToggle(), useRevamped);
        Subtitles subtitles = new Subtitles(launcherDir, game.gameDir());
        LauncherWindow.Toggle showSubtitles =
                new LauncherWindow.Toggle(subtitles.isSupported(), subtitles.isEnabled());
        Retuner retuner = new Retuner(launcherDir, game.gameDir());
        LauncherWindow.Toggle fasterBlood = new LauncherWindow.Toggle(retuner.isSupported(), retuner.isEnabled());
        IntroVideos intros = new IntroVideos(game.gameDir());
        LauncherWindow.Toggle skipIntros = new LauncherWindow.Toggle(intros.isSupported(), intros.isSkipped());
        java.awt.DisplayMode screen = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDisplayMode();
        Resolution desktop = new Resolution(screen.getWidth(), screen.getHeight());

        ScreenStyle style = ScreenStyle.current(video.isWindowed(), selected, desktop, useRevamped);

        AtomicReference<Optional<LauncherWindow.Choice>> answer = new AtomicReference<>();
        LauncherWindow.Setup setup = new LauncherWindow.Setup(choices, selected, desktop, style,
                languages, settings.getProperty("language", TextLanguage.ENGLISH),
                Map.of(GameMod.REVAMPED, revamped, GameMod.RETUNER, fasterBlood,
                        GameMod.SUBTITLES, showSubtitles, GameMod.SKIP_INTROS, skipIntros),
                video.readOptions());
        SwingUtilities.invokeAndWait(() -> answer.set(
                new LauncherWindow(setup, CoverArt.load(launcherDir, steamDir)).ask()));
        if (answer.get().isEmpty()) {
            return;
        }
        LauncherWindow.Choice choice = answer.get().get();

        if (language.isSupported()) {
            language.apply(choice.language());
        }
        if (showSubtitles.available()) {
            if (choice.mods().contains(GameMod.SUBTITLES)) {
                subtitles.enable(choice.language());
            } else {
                subtitles.disable();
            }
        }
        if (fasterBlood.available()) {
            retuner.setEnabled(choice.mods().contains(GameMod.RETUNER));
        }
        video.backupOnce(stateDir.resolve("video-original.reg"));
        video.write(modes.get(choices.indexOf(choice.resolution())));
        patch.setEnabled(choice.mods().contains(GameMod.REVAMPED));
        video.setWindowed(choice.style().windowed());
        video.writeOptions(choice.options());
        if (intros.isSupported()) {
            intros.setSkipped(choice.mods().contains(GameMod.SKIP_INTROS));
        }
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

    private static Optional<Path> askForGame() {
        JOptionPane.showMessageDialog(null,
                "Blood Omen 2 was not found. Select bo2.exe in the game folder.",
                "CEK32 Launcher", JOptionPane.INFORMATION_MESSAGE);
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select bo2.exe");
        chooser.setFileFilter(new FileNameExtensionFilter("Blood Omen 2 (bo2.exe)", "exe"));
        return chooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION
                ? Optional.of(chooser.getSelectedFile().toPath())
                : Optional.empty();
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
