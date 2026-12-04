package com.kidslearn.app;

import android.content.Intent;

/**
 * The grown-ups' apps that live inside ThinkPhonics: Expense Tracker (the PocketLedger app, which also keeps its own
 * password) and Interview Desk. Both open only after the parent PIN, and in their own screens, so a child pressing
 * Back lands on the children's home, never in the parents area.
 */
final class GrownUps {
    static final int LEDGER = 0xFF00695C, DESK = 0xFF283593;

    private GrownUps() {
    }

    static Runnable ledger(final MainActivity a) {
        return () -> ParentScreen.askPin(a, "Expense Tracker", () -> launch(a, com.pocketledger.app.MainActivity.class));
    }

    static Runnable desk(final MainActivity a) {
        return () -> ParentScreen.askPin(a, "Interview Desk", () -> launch(a, DeskActivity.class));
    }

    private static void launch(MainActivity a, Class<?> screen) {
        a.home();
        a.startActivity(new Intent(a, screen));
    }
}
