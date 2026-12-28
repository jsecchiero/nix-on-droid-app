package com.termux.view;

import com.termux.terminal.TerminalEmulator;
import com.termux.terminal.TerminalOutput;

import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

public class TouchMouseTest {
    private final StringBuilder reports = new StringBuilder();
    private final TerminalOutput output = new TerminalOutput() {
        @Override public void write(byte[] data, int offset, int count) {
            reports.append(new String(data, offset, count, StandardCharsets.UTF_8));
        }
        @Override public void titleChanged(String oldTitle, String newTitle) {}
        @Override public void onCopyTextToClipboard(String text) {}
        @Override public void onPasteTextFromClipboard() {}
        @Override public void onBell() {}
        @Override public void onColorsChanged() {}
    };
    private final TerminalEmulator terminal = new TerminalEmulator(output, 80, 24, 10, 20, 100, null);
    private TouchMouse touch;

    private void enter(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        terminal.append(bytes, bytes.length);
    }

    @Before public void down() {
        enter("\033[?1002h\033[?1006h");
        touch = new TouchMouse(terminal, 8, 25, 50, new int[]{2, 2});
    }

    @Test public void onlyButtonMotionEnablesDrags() {
        assertTrue(terminal.isMouseDragTrackingActive());
        enter("\033[?1000h");
        assertTrue(terminal.isMouseTrackingActive());
        assertFalse(terminal.isMouseDragTrackingActive());
        enter("\033[?1000l");
        assertFalse(terminal.isMouseTrackingActive());
    }

    @Test public void tapClicksOnceDespiteJitter() {
        touch.move(27, 52, new int[]{2, 2});
        assertEquals("", reports.toString());
        touch.up(25, 50, new int[]{2, 2});
        assertEquals("\033[<0;3;3M\033[<0;3;3m", reports.toString());
    }

    @Test public void dragReportsOnlyChangedCellsIncludingFinalPosition() {
        touch.move(45, 50, new int[]{4, 2});
        touch.move(48, 52, new int[]{4, 2});
        touch.up(48, 75, new int[]{4, 3});
        assertEquals("\033[<0;3;3M\033[<32;5;3M\033[<32;5;4M\033[<0;5;4m", reports.toString());
    }

    @Test public void cancelReleasesOnceAtLastCell() {
        touch.move(45, 50, new int[]{4, 2});
        touch.cancel();
        touch.up(25, 50, new int[]{2, 2});
        assertEquals("\033[<0;3;3M\033[<32;5;3M\033[<0;5;3m", reports.toString());
    }

    @Test public void longPressDoesNotClick() {
        touch.cancel();
        touch.up(25, 50, new int[]{2, 2});
        assertEquals("", reports.toString());
    }

    @Test public void secondFingerEndsDragAndWheelKeepsFractionalRows() {
        touch.move(45, 50, new int[]{4, 2});
        touch.secondFinger(100, 120);
        touch.movePair(75, 122);
        touch.movePair(60, 122);
        touch.movePair(80, 120);
        touch.cancel();
        touch.move(70, 50, new int[]{7, 2});
        touch.up(70, 50, new int[]{7, 2});
        assertEquals("\033[<0;3;3M\033[<32;5;3M\033[<0;5;3m" +
            "\033[<65;5;3M\033[<65;5;3M\033[<64;5;3M", reports.toString());
    }

    @Test public void parallelSwipeScrollsWithoutClickingOrZooming() {
        touch.secondFinger(100, 120);
        touch.movePair(103, 124);
        touch.movePair(120, 123);
        touch.movePair(140, 180);
        assertFalse(touch.isPinching());
        touch.cancel();
        touch.up(25, 50, new int[]{2, 2});
        assertEquals("\033[<64;3;3M\033[<64;3;3M", reports.toString());
    }

    @Test public void pinchSuppressesWheelAndClick() {
        touch.secondFinger(100, 120);
        touch.movePair(110, 150);
        touch.movePair(150, 155);
        assertTrue(touch.isPinching());
        touch.cancel();
        touch.up(25, 50, new int[]{2, 2});
        assertEquals("", reports.toString());
    }

    @Test public void disabledTrackingDoesNotSendReleaseToShell() {
        touch.move(45, 50, new int[]{4, 2});
        enter("\033[?1002l");
        touch.cancel();
        assertEquals("\033[<0;3;3M\033[<32;5;3M", reports.toString());
    }
}
