package dev.cek32.bo2launcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SaveBackupTest {

    @TempDir Path temp;
    Path saves;
    SaveBackup backup;

    @BeforeEach
    void setUp() {
        saves = temp.resolve("Blood Omen 2");
        backup = new SaveBackup(saves, temp.resolve("copies"));
    }

    private void save(String file, String text) throws IOException {
        Path path = saves.resolve(file);
        Files.createDirectories(path.getParent());
        Files.writeString(path, text);
    }

    @Test
    void nothingToCopyWithoutSaves() throws IOException {
        backup.backup();
        Files.createDirectories(saves);
        backup.backup();
        assertEquals(List.of(), backup.list());
    }

    @Test
    void copiesOnlyWhenSomethingChanged() throws IOException {
        save("Save 01/game.bo2", "one");
        backup.backup();
        backup.backup();
        assertEquals(1, backup.list().size());
        save("Save 01/game.bo2", "two");
        backup.backup();
        assertEquals(2, backup.list().size());
        assertEquals("two", Files.readString(backup.list().get(0).resolve("Save 01/game.bo2")));
    }

    @Test
    void restoringBringsTheOldSavesBackAndKeepsTheCurrentOnes() throws IOException {
        save("Save 01/game.bo2", "one");
        backup.backup();
        Path first = backup.list().get(0);
        save("Save 01/game.bo2", "broken");
        save("Save 02/game.bo2", "new");
        backup.restore(first);
        assertEquals("one", Files.readString(saves.resolve("Save 01/game.bo2")));
        assertFalse(Files.exists(saves.resolve("Save 02/game.bo2")));
        Path replaced = backup.list().get(0);
        assertEquals("broken", Files.readString(replaced.resolve("Save 01/game.bo2")));
        assertEquals("new", Files.readString(replaced.resolve("Save 02/game.bo2")));
    }

    @Test
    void exportsAnIndependentCopy() throws IOException {
        assertFalse(backup.hasSaves());
        save("Save 01/game.bo2", "one");
        assertTrue(backup.hasSaves());
        Path copy = backup.export(Files.createDirectories(temp.resolve("USB á")));
        save("Save 01/game.bo2", "two");
        assertEquals("one", Files.readString(copy.resolve("Save 01/game.bo2")));
        assertEquals(List.of(), backup.list());
        assertThrows(IOException.class, () -> backup.export(saves));
    }

    @Test
    void oldCopiesAreRemoved() throws IOException {
        for (int i = 0; i < SaveBackup.KEPT + 3; i++) {
            save("game.bo2", "save " + i);
            backup.backup();
        }
        assertEquals(SaveBackup.KEPT, backup.list().size());
        assertEquals("save " + (SaveBackup.KEPT + 2), Files.readString(backup.list().get(0).resolve("game.bo2")));
    }

    @Test
    void listsOnlyItsOwnCopies() throws IOException {
        save("slot1", "one");
        backup.backup();
        Files.createDirectories(temp.resolve("copies").resolve("mine"));
        assertEquals(1, backup.list().size());
    }

    @Test
    void copiesOfTheSameMinuteLookDifferent() {
        assertEquals("2026-12-31 15:05:10", SaveBackup.label(Path.of("2026-12-31 15.05.10.000")));
        assertNotEquals(SaveBackup.label(Path.of("2026-12-31 15.05.10.000")),
                SaveBackup.label(Path.of("2026-12-31 15.05.40.000")));
    }
}
