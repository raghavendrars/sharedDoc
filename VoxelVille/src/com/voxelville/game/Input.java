package com.voxelville.game;

/** Touch input written by the UI thread and read by the GL thread. */
final class Input {
    volatile float moveX, moveY;
    volatile boolean jump, down, breakHeld, placeHeld;
    volatile int selected;

    private float lookX, lookY;
    private boolean breakPressed, placePressed, flyToggle;

    synchronized void addLook(float dx, float dy) {
        lookX += dx;
        lookY += dy;
    }

    synchronized void consumeLook(float[] out) {
        out[0] = lookX;
        out[1] = lookY;
        lookX = lookY = 0;
    }

    synchronized void pressBreak() { breakPressed = true; }
    synchronized void pressPlace() { placePressed = true; }
    synchronized void toggleFly() { flyToggle = true; }

    synchronized boolean consumeBreak() { boolean b = breakPressed; breakPressed = false; return b; }
    synchronized boolean consumePlace() { boolean b = placePressed; placePressed = false; return b; }
    synchronized boolean consumeFlyToggle() { boolean b = flyToggle; flyToggle = false; return b; }

    void releaseAll() {
        moveX = moveY = 0;
        jump = down = breakHeld = placeHeld = false;
        synchronized (this) {
            lookX = lookY = 0;
            breakPressed = placePressed = false;
        }
    }
}
