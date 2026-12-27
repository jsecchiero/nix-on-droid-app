package com.termux.terminal;

import android.graphics.Bitmap;
import android.graphics.Color;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(manifest = Config.NONE, sdk = 28)
public class SixelTest {
    @Test
    public void decodesColorsAcrossCellsAndResumesText() {
        TerminalEmulator terminal = new TerminalEmulator(
            new TerminalTestCase.MockTerminalOutput(), 8, 3, 8, 16, 100, null);

        // Split the repeat command and the string terminator across input reads.
        for (String part : new String[] {"\033Pq#1;2;100;0;0!", "8~#2;2;0;100;0!8~\033", "\\OK"}) {
            byte[] data = part.getBytes(StandardCharsets.US_ASCII);
            terminal.append(data, data.length);
        }

        TerminalBuffer screen = terminal.getScreen();
        long left = screen.getStyleAt(0, 0);
        long right = screen.getStyleAt(0, 1);
        assertTrue(TextStyle.isTerminalBitmap(left));
        assertTrue(TextStyle.isTerminalBitmap(right));
        Bitmap image = screen.getSixelBitmap(left);
        assertSame(image, screen.getSixelBitmap(right));
        assertEquals(Color.RED, image.getPixel(7, 5));
        assertEquals(Color.GREEN, image.getPixel(8, 5));
        assertEquals("OK", screen.getSelectedText(0, 1, 1, 1));
    }
}
