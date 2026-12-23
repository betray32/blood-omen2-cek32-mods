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
        Strings.use(settings.getProperty("ui", Strings.systemLanguage()));

        Optional<Path> steamDir = SteamInstall.steamDir(runner);
        // Steam's launch options name the game; otherwise look for it in the Steam libraries.
        Optional<Path> found = args.length > 0 ? Optional.of(Path.of(args[0]).toAbsolutePath())
                : steamDir.isPresent() ? SteamInstall.findGame(steamDir.get()) : Optional.empty();
        Optional<Path> chosen = GameLocator.locate(settings.getProperty("game"), found, Main::askForGame);
        while (chosen.isPresent()) {
            settings.setProperty("game", chosen.get().toString());
            save(settings, settingsFile);
            GameCommand game = GameCommand.from(args, chosen.get());
            if (!play(game, runner, settings, settingsFile, steamDir)) {
                return;
            }
            Optional<Path> other = chooseGame();
            if (other.isPresent() && !GameLocator.isGame(other.get())) {
                throw new IOException("That is not bo2.exe:\n" + other.get());
            }
            chosen = other.isPresent() ? other : chosen;
        }
    }

    /** Shows the window and starts the game. Returns true if the player asked for another folder. */
    private static boolean play(GameCommand game, CommandRunner runner, Properties settings,
                                Path settingsFile, Optional<Path> steamDir) throws Exception {
        Path stateDir = settingsFile.getParent();
        Path launcherDir = launcherDir();
        RegistryVideoSettings video = new RegistryVideoSettings(runner);
        TextLanguage language = new TextLanguage(game.gameDir());
        List<DisplayMode> modes = GameModes.detect(runner);
        List<Resolution> choices = modes.stream().map(DisplayMode::resolution).toList();
        Resolution selected = video.read().filter(choices::contains)
                .filter(r -> settings.containsKey("language"))
                .orElse(choices.contains(Resolution.QHD) ? Resolution.QHD : choices.get(0));

        List<String> languages = new ArrayList<>();
        languages.add(TextLanguage.ENGLISH);
        if (language.isSupported()) {
            languages.add(TextLanguage.SPANISH);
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
        String textLanguage = settings.getProperty("language", TextLanguage.ENGLISH);

        AtomicReference<Optional<LauncherWindow.Choice>> answer = new AtomicReference<>();
        LauncherWindow.Setup setup = new LauncherWindow.Setup(choices, selected, desktop, style,
                languages, textLanguage, settings.getProperty("subtitles", textLanguage),
                Map.of(GameMod.REVAMPED, revamped, GameMod.RETUNER, fasterBlood,
                        GameMod.SUBTITLES, showSubtitles, GameMod.SKIP_INTROS, skipIntros),
                video.readOptions(), false, game.gameDir().toString());
        SwingUtilities.invokeAndWait(() -> answer.set(
                new LauncherWindow(setup, CoverArt.load(launcherDir, steamDir)).ask()));
        // The launcher's language is kept even if the player leaves without playing.
        settings.setProperty("ui", Strings.language());
        save(settings, settingsFile);
        if (answer.get().isEmpty()) {
            return false;
        }
        LauncherWindow.Choice choice = answer.get().get();
        if (choice.changeFolder()) {
            return true;
        }

        if (language.isSupported()) {
            language.apply(choice.language());
        }
        if (showSubtitles.available()) {
            if (choice.mods().contains(GameMod.SUBTITLES)) {
                subtitles.enable(choice.subtitles());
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
        settings.setProperty("subtitles", choice.subtitles());
        save(settings, settingsFile);

        // Wait for the game so Steam keeps counting play time.
        new ProcessBuilder(game.withSetup(choice.originalSetup()))
                .directory(game.gameDir().toFile())
                .inheritIO()
                .start()
                .waitFor();
        return false;
    }

    /** First run only: confirm the game that was found, or choose it. */
    private static Optional<Path> askForGame(Optional<Path> found) {
        if (found.isPresent() && GameLocator.isGame(found.get())) {
            Object[] options = {Strings.get("folder.use"), Strings.get("folder.other")};
            int answer = JOptionPane.showOptionDialog(null,
                    Strings.get("folder.confirm", found.get().getParent()), "CEK32 Launcher",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            if (answer == 0) {
                return found;
            }
            return answer == 1 ? chooseGame() : Optional.empty();
        }
        JOptionPane.showMessageDialog(null, Strings.get("folder.missing"),
                "CEK32 Launcher", JOptionPane.INFORMATION_MESSAGE);
        return chooseGame();
    }

    private static Optional<Path> chooseGame() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(Strings.get("folder.choose"));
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
