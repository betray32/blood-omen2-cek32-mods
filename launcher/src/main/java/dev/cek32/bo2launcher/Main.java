package dev.cek32.bo2launcher;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.filechooser.FileSystemView;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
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
        // Asked once: the player confirms one of the copies found, and it is remembered.
        Optional<Path> chosen = GameLocator.locate(settings.getProperty("game"), found,
                game -> askForGame(game, steamDir));
        while (chosen.isPresent()) {
            settings.setProperty("game", chosen.get().toString());
            save(settings, settingsFile);
            GameCommand game = GameCommand.from(args, chosen.get());
            Next next = play(game, runner, settings, settingsFile, steamDir);
            if (next == Next.CLOSE) {
                return;
            }
            if (next == Next.REOPEN) {
                continue;
            }
            Optional<Path> other = FolderDialog.browse();
            if (other.isPresent() && !GameLocator.isGame(other.get())) {
                throw new IOException("That is not bo2.exe:\n" + other.get());
            }
            chosen = other.isPresent() ? other : chosen;
        }
    }

    private enum Next { CLOSE, REOPEN, CHANGE_FOLDER }

    /** Shows the window, then starts the game or does what the player asked for instead. */
    private static Next play(GameCommand game, CommandRunner runner, Properties settings,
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

        SaveBackup saves = new SaveBackup(FileSystemView.getFileSystemView().getDefaultDirectory().toPath()
                .resolve("Blood Omen 2"), stateDir.resolve("saves"));
        List<Path> copies = saves.list();
        Textures textures = new Textures(launcherDir, game.gameDir());

        AtomicReference<Optional<LauncherWindow.Choice>> answer = new AtomicReference<>();
        LauncherWindow.Setup setup = new LauncherWindow.Setup(choices, selected, desktop, style,
                languages, textLanguage, settings.getProperty("subtitles", textLanguage),
                Integer.parseInt(settings.getProperty("captionSize", String.valueOf(CaptionSize.DEFAULT))),
                Map.of(GameMod.REVAMPED, revamped, GameMod.RETUNER, fasterBlood,
                        GameMod.SUBTITLES, showSubtitles, GameMod.SKIP_INTROS, skipIntros),
                video.readOptions(), false, game.gameDir().toString(),
                Boolean.parseBoolean(settings.getProperty("backupSaves", "true")),
                copies.stream().map(SaveBackup::label).toList(),
                partState(textures, Textures.Part.TEXTURES), partState(textures, Textures.Part.LETTERS),
                new ButtonPrompts(game.gameDir()).isSupported()
                        ? Optional.of(promptStyle(settings)) : Optional.empty(),
                saves.hasSaves() ? Optional.of(saves::export) : Optional.empty());
        SwingUtilities.invokeAndWait(() -> answer.set(
                new LauncherWindow(setup, CoverArt.load(launcherDir)).ask()));
        // The launcher's language is kept even if the player leaves without playing.
        settings.setProperty("ui", Strings.language());
        save(settings, settingsFile);
        if (answer.get().isEmpty()) {
            return Next.CLOSE;
        }
        LauncherWindow.Choice choice = answer.get().get();
        Path videoBackup = stateDir.resolve("video-original.reg");
        switch (choice.action()) {
            case CHANGE_FOLDER -> {
                return Next.CHANGE_FOLDER;
            }
            case RESTORE_SAVES -> {
                saves.restore(copies.get(choice.saveCopy()));
                return Next.REOPEN;
            }
            case RESTORE_GAME -> {
                OriginalGame.restore(launcherDir, game.gameDir());
                video.restore(videoBackup);
                settings.setProperty("language", TextLanguage.ENGLISH);
                settings.setProperty("prompts", ButtonPrompts.Style.ORIGINAL.name());
                save(settings, settingsFile);
                return Next.REOPEN;
            }
            case PLAY -> { }
        }

        if (language.isSupported()) {
            language.apply(choice.language());
        }
        if (showSubtitles.available()) {
            if (choice.mods().contains(GameMod.SUBTITLES)) {
                subtitles.enable(choice.subtitles(), choice.captionSize());
            } else {
                subtitles.disable();
            }
        }
        if (fasterBlood.available()) {
            retuner.setEnabled(choice.mods().contains(GameMod.RETUNER));
        }
        try {
            ButtonPrompts.set(game.gameDir(), runner, choice.prompts(), choice.language());
        } catch (IOException | RuntimeException e) {
            // The game is as it was; without its hints it can still be played.
            JOptionPane.showMessageDialog(null, Strings.get("prompts.failed") + "\n" + e.getMessage(),
                    "CEK32 Launcher", JOptionPane.WARNING_MESSAGE);
        }
        video.backupOnce(videoBackup);
        video.write(modes.get(choices.indexOf(choice.resolution())));
        patch.setEnabled(choice.mods().contains(GameMod.REVAMPED));
        textures.enable(choice.sharper());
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
        settings.setProperty("captionSize", String.valueOf(choice.captionSize()));
        settings.setProperty("prompts", choice.prompts().name());
        settings.setProperty("backupSaves", String.valueOf(choice.backupSaves()));
        save(settings, settingsFile);
        if (choice.backupSaves()) {
            backup(saves);
        }

        // Wait for the game so Steam keeps counting play time.
        new ProcessBuilder(game.withSetup(choice.originalSetup()))
                .directory(game.gameDir().toFile())
                .inheritIO()
                .start()
                .waitFor();
        if (choice.backupSaves()) {
            backup(saves);
        }
        return Next.CLOSE;
    }

    /** A failed copy is reported, but it does not keep anyone from playing. */
    private static void backup(SaveBackup saves) {
        try {
            saves.backup();
        } catch (IOException | UncheckedIOException e) {
            JOptionPane.showMessageDialog(null, Strings.get("saves.failed") + "\n" + e.getMessage(),
                    "CEK32 Launcher", JOptionPane.WARNING_MESSAGE);
        }
    }

    private static Optional<Path> askForGame(Optional<Path> found, Optional<Path> steamDir) {
        try {
            return new FolderDialog(GameScanner.scan(found, steamDir,
                    FileSystems.getDefault().getRootDirectories())).ask();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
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

    private static ButtonPrompts.Style promptStyle(Properties settings) {
        try {
            return ButtonPrompts.Style.valueOf(settings.getProperty("prompts", "AUTOMATIC"));
        } catch (IllegalArgumentException unknown) {
            return ButtonPrompts.Style.ORIGINAL;
        }
    }

    private static LauncherWindow.Toggle partState(Textures textures, Textures.Part part) throws IOException {
        return new LauncherWindow.Toggle(textures.available().contains(part), textures.enabled().contains(part));
    }
}
