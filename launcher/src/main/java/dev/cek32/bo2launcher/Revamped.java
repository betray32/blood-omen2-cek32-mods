package dev.cek32.bo2launcher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Installs or removes Blood Omen 2: Re-vamped, by Classic REbirth (CC BY-NC-ND 4.0), which ships
 * unmodified with the launcher. A {@code d3d8.dll} that is not that exact file is never touched.
 */
public final class Revamped {

    private static final String LICENSE_COPY = "re-vamped-license.txt";

    private final Path bundled;
    private final Path installed;

    public Revamped(Path launcherDir, Path gameDir) {
        this.bundled = launcherDir.resolve("revamped");
        this.installed = gameDir.resolve("d3d8.dll");
    }

    /** Some d3d8.dll is in the game folder, ours or not. */
    public boolean isInstalled() {
        return Files.isRegularFile(installed);
    }

    /** True when the launcher can switch it on and off. */
    public boolean canToggle() throws IOException {
        Path ours = bundled.resolve("d3d8.dll");
        return Files.isRegularFile(ours) && (!isInstalled() || Files.mismatch(ours, installed) < 0);
    }

    public void setEnabled(boolean enabled) throws IOException {
        if (!canToggle() || enabled == isInstalled()) {
            return;
        }
        if (enabled) {
            Files.copy(bundled.resolve("license.txt"), installed.resolveSibling(LICENSE_COPY),
                    StandardCopyOption.REPLACE_EXISTING);
            Files.copy(bundled.resolve("d3d8.dll"), installed);
        } else {
            Files.delete(installed);
            Files.deleteIfExists(installed.resolveSibling(LICENSE_COPY));
        }
    }
}
