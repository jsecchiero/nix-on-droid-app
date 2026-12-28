package com.termux.view;

import com.termux.terminal.TerminalEmulator;

/** One touchscreen gesture while the terminal is reporting button motion. */
final class TouchMouse {
    private enum State { PENDING, DRAG, TWO_FINGERS, WHEEL, PINCH, DONE }

    private final TerminalEmulator terminal;
    private final int slop;
    private final float startX, startY;
    private int column, row;
    private float wheelY, initialSpan;
    private State state = State.PENDING;

    TouchMouse(TerminalEmulator terminal, int slop, float x, float y, int[] cell) {
        this.terminal = terminal;
        this.slop = slop;
        startX = x;
        startY = y;
        column = cell[0] + 1;
        row = cell[1] + 1;
    }

    private void press() {
        terminal.sendMouseEvent(TerminalEmulator.MOUSE_LEFT_BUTTON, column, row, true);
        state = State.DRAG;
    }

    void move(float x, float y, int[] cell) {
        if (state == State.PENDING) {
            // Delay the press so a pinch or long press does not click.
            if (Math.hypot(x - startX, y - startY) <= slop) return;
            press();
        }
        if (state != State.DRAG || (column == cell[0] + 1 && row == cell[1] + 1)) return;
        column = cell[0] + 1;
        row = cell[1] + 1;
        terminal.sendMouseEvent(TerminalEmulator.MOUSE_LEFT_BUTTON_MOVED, column, row, true);
    }

    void up(float x, float y, int[] cell) {
        move(x, y, cell);
        if (state == State.PENDING) press();
        cancel();
    }

    void cancel() {
        if (state == State.DRAG && terminal.isMouseTrackingActive()) {
            terminal.sendMouseEvent(TerminalEmulator.MOUSE_LEFT_BUTTON, column, row, false);
        }
        state = State.DONE;
    }

    void secondFinger(float centerY, float span) {
        if (state != State.PENDING && state != State.DRAG) return;
        cancel();
        wheelY = centerY;
        initialSpan = span;
        state = State.TWO_FINGERS;
    }

    void movePair(float centerY, float span) {
        float distance = wheelY - centerY;
        if (state == State.TWO_FINGERS) {
            // Lock in one gesture until both fingers lift.
            float spread = Math.abs(span - initialSpan);
            if (Math.max(spread, Math.abs(distance)) <= slop) return;
            state = spread >= Math.abs(distance) ? State.PINCH : State.WHEEL;
        }
        if (state != State.WHEEL) return;

        int height = terminal.getCellHeightPixels();
        int rows = (int) (distance / height);
        wheelY -= rows * height;
        int button = rows < 0 ? TerminalEmulator.MOUSE_WHEELUP_BUTTON : TerminalEmulator.MOUSE_WHEELDOWN_BUTTON;
        for (int i = 0; i < Math.abs(rows); i++) {
            terminal.sendMouseEvent(button, column, row, true);
        }
    }

    boolean isPinching() {
        return state == State.PINCH;
    }
}
