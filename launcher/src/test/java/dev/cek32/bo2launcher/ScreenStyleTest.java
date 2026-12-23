package dev.cek32.bo2launcher;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScreenStyleTest {

    private static final Resolution DESKTOP = Resolution.QHD;
    private static final Resolution FHD = new Resolution(1920, 1080);
    private static final List<Resolution> CHOICES = List.of(DESKTOP, new Resolution(1920, 1440), FHD);

    @Test
    void picksAResolutionThatProducesTheStyle() {
        assertEquals(DESKTOP, ScreenStyle.BORDERLESS.fit(FHD, DESKTOP, CHOICES));
        assertEquals(FHD, ScreenStyle.WINDOW.fit(DESKTOP, DESKTOP, CHOICES));
        assertEquals(FHD, ScreenStyle.WINDOW.fit(FHD, DESKTOP, CHOICES));
        assertEquals(DESKTOP, ScreenStyle.FULLSCREEN.fit(DESKTOP, DESKTOP, CHOICES));
    }

    @Test
    void readsTheStyleBack() {
        assertEquals(ScreenStyle.BORDERLESS, ScreenStyle.current(true, DESKTOP, DESKTOP, true));
        assertEquals(ScreenStyle.WINDOW, ScreenStyle.current(true, FHD, DESKTOP, true));
        assertEquals(ScreenStyle.FULLSCREEN, ScreenStyle.current(false, DESKTOP, DESKTOP, true));
    }
}
