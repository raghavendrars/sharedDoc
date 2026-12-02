package com.voxelville.game;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

/** Dialogs that ask for, recover and change the parent PIN. */
final class PinDialog {
    interface Callback {
        void onResult(boolean ok);
    }

    private PinDialog() {}

    /** Asks for the parent PIN. The callback receives true on success or false if cancelled. */
    static void ask(final Activity a, final ParentalControl pc, String title, final Callback cb) {
        final EditText pin = Ui.pinField(a, "Parent PIN");
        LinearLayout box = Ui.column(a, 20);
        box.addView(pin);
        final AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(title)
                .setMessage("Enter the parent PIN to continue.")
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("Unlock", null)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Forgot PIN?", null)
                .create();
        d.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface di) {
                d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        long wait = pc.lockoutRemainingMs();
                        if (wait > 0) {
                            pin.setError("Too many wrong tries. Wait " + (wait / 1000 + 1) + " s.");
                            return;
                        }
                        if (pc.checkPin(pin.getText().toString())) {
                            d.dismiss();
                            cb.onResult(true);
                        } else {
                            pin.setText("");
                            pin.setError(pc.lockoutRemainingMs() > 0
                                    ? "Too many wrong tries. Locked for 60 s." : "Wrong PIN");
                        }
                    }
                });
                d.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        d.dismiss();
                        cb.onResult(false);
                    }
                });
                d.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        d.dismiss();
                        recover(a, pc, cb);
                    }
                });
            }
        });
        showWithKeyboard(d);
    }

    /** Asks the recovery question; a correct answer lets the parent set a new PIN. */
    private static void recover(final Activity a, final ParentalControl pc, final Callback cb) {
        final EditText answer = new EditText(a);
        answer.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        answer.setHint("Answer");
        answer.setSingleLine(true);
        LinearLayout box = Ui.column(a, 20);
        box.addView(answer);
        final AlertDialog d = new AlertDialog.Builder(a)
                .setTitle("Reset parent PIN")
                .setMessage(pc.recoveryQuestion())
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("Check", null)
                .setNegativeButton("Cancel", null)
                .create();
        d.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface di) {
                d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        long wait = pc.lockoutRemainingMs();
                        if (wait > 0) {
                            answer.setError("Too many wrong tries. Wait " + (wait / 1000 + 1) + " s.");
                        } else if (pc.checkRecoveryAnswer(answer.getText().toString())) {
                            d.dismiss();
                            changePin(a, pc, cb);
                        } else {
                            answer.setError("That answer is not right.");
                        }
                    }
                });
                d.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        d.dismiss();
                        cb.onResult(false);
                    }
                });
            }
        });
        showWithKeyboard(d);
    }

    /** Lets the parent choose a new PIN. Callback gets true once it is saved. */
    static void changePin(final Activity a, final ParentalControl pc, final Callback cb) {
        final EditText pin = Ui.pinField(a, "New PIN (4-8 digits)");
        final EditText again = Ui.pinField(a, "Repeat new PIN");
        LinearLayout box = Ui.column(a, 20);
        box.addView(pin);
        box.addView(again);
        final AlertDialog d = new AlertDialog.Builder(a)
                .setTitle("Choose a new parent PIN")
                .setView(box)
                .setCancelable(false)
                .setPositiveButton("Save", null)
                .setNegativeButton("Cancel", null)
                .create();
        d.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface di) {
                d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String p1 = pin.getText().toString(), p2 = again.getText().toString();
                        if (!ParentalControl.isValidPin(p1)) {
                            pin.setError("Use 4 to 8 digits.");
                        } else if (!p1.equals(p2)) {
                            again.setError("The PINs do not match.");
                        } else {
                            pc.changePin(p1);
                            d.dismiss();
                            Toast.makeText(a, "Parent PIN changed", Toast.LENGTH_SHORT).show();
                            cb.onResult(true);
                        }
                    }
                });
                d.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        d.dismiss();
                        cb.onResult(false);
                    }
                });
            }
        });
        showWithKeyboard(d);
    }

    private static void showWithKeyboard(AlertDialog d) {
        if (d.getWindow() != null) {
            d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        d.show();
    }
}
