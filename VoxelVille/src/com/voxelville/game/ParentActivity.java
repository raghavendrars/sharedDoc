package com.voxelville.game;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

/** PIN-protected play-time settings. */
public final class ParentActivity extends Activity {
    private static final String EXTRA_UNLOCKED = "unlocked";
    private static boolean pendingUnlock; // only set in-process, right after setup

    private ParentalControl pc;
    private int start, end;
    private TextView today;

    static void openUnlocked(Activity from) {
        pendingUnlock = true;
        from.startActivity(new Intent(from, ParentActivity.class).putExtra(EXTRA_UNLOCKED, true));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pc = new ParentalControl(this);
        setContentView(new View(this));
        boolean unlocked = pendingUnlock && getIntent().getBooleanExtra(EXTRA_UNLOCKED, false);
        pendingUnlock = false;
        if (unlocked) {
            build();
        } else {
            PinDialog.ask(this, pc, "Parental Controls", new PinDialog.Callback() {
                @Override
                public void onResult(boolean ok) {
                    if (ok) build(); else finish();
                }
            });
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        // Leaving the screen locks it again.
        if (!isFinishing() && !isChangingConfigurations()) finish();
    }

    private void section(LinearLayout col, String title) {
        col.addView(Ui.text(this, title, 20, 0xFF1D4E89, true), Ui.matchWidth(this, 24));
    }

    private LinearLayout row(LinearLayout col, String label, View v) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        TextView t = Ui.text(this, label, 16, 0xFF333333, false);
        r.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        r.addView(v);
        col.addView(r, Ui.matchWidth(this, 6));
        return r;
    }

    private void build() {
        LinearLayout col = Ui.column(this, 20);
        start = pc.hoursStart();
        end = pc.hoursEnd();

        col.addView(Ui.text(this, "Parental Controls", 26, 0xFF222222, true));

        section(col, "Today");
        today = Ui.text(this, "", 16, 0xFF333333, false);
        col.addView(today, Ui.matchWidth(this, 4));
        LinearLayout todayButtons = new LinearLayout(this);
        Button bonus = Ui.button(this, "+15 min today", Ui.GREEN);
        Button reset = Ui.button(this, "Reset today", Ui.GREY);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        half.rightMargin = Ui.dp(this, 8);
        todayButtons.addView(bonus, half);
        todayButtons.addView(reset, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        col.addView(todayButtons, Ui.matchWidth(this, 8));
        bonus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pc.addBonusMinutes(15);
                refreshToday();
            }
        });
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pc.resetToday();
                refreshToday();
            }
        });

        section(col, "Daily time limit");
        final Switch limitOn = new Switch(this);
        limitOn.setChecked(pc.limitOn());
        row(col, "Limit play time each day", limitOn);
        final EditText weekday = Ui.numberField(this, pc.weekdayLimit());
        final EditText weekend = Ui.numberField(this, pc.weekendLimit());
        row(col, "Monday - Friday (minutes)", weekday);
        row(col, "Saturday - Sunday (minutes)", weekend);

        section(col, "Allowed play hours");
        final Switch hoursOn = new Switch(this);
        hoursOn.setChecked(pc.hoursOn());
        row(col, "Only allow play between set hours", hoursOn);
        final Button from = Ui.button(this, TimeRules.clock(start), Ui.BLUE);
        final Button to = Ui.button(this, TimeRules.clock(end), Ui.BLUE);
        row(col, "From", from);
        row(col, "Until", to);
        from.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new TimePickerDialog(ParentActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker tp, int h, int m) {
                        start = h * 60 + m;
                        from.setText(TimeRules.clock(start));
                    }
                }, start / 60, start % 60, true).show();
            }
        });
        to.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new TimePickerDialog(ParentActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker tp, int h, int m) {
                        end = h * 60 + m;
                        to.setText(TimeRules.clock(end));
                    }
                }, end / 60, end % 60, true).show();
            }
        });

        section(col, "Break reminders");
        final EditText breakEvery = Ui.numberField(this, pc.breakEvery());
        row(col, "Remind to take a break every (minutes, 0 = off)", breakEvery);

        section(col, "Security");
        Button changePin = Ui.button(this, "Change parent PIN", Ui.ORANGE);
        col.addView(changePin, Ui.matchWidth(this, 6));
        changePin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PinDialog.changePin(ParentActivity.this, pc, new PinDialog.Callback() {
                    @Override
                    public void onResult(boolean ok) {}
                });
            }
        });

        Button save = Ui.button(this, "Save settings", Ui.GREEN);
        col.addView(save, Ui.matchWidth(this, 28));
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int wd = Ui.parseInt(weekday, -1), we = Ui.parseInt(weekend, -1), br = Ui.parseInt(breakEvery, -1);
                if (wd < 1 || wd > 1440) { weekday.setError("1 - 1440"); return; }
                if (we < 1 || we > 1440) { weekend.setError("1 - 1440"); return; }
                if (br < 0 || br > 600) { breakEvery.setError("0 - 600"); return; }
                if (hoursOn.isChecked() && start == end) {
                    Toast.makeText(ParentActivity.this, "Start and end time must be different",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                pc.saveSettings(limitOn.isChecked(), wd, we, hoursOn.isChecked(), start, end, br);
                Toast.makeText(ParentActivity.this, "Settings saved", Toast.LENGTH_SHORT).show();
                finish();
            }
        });

        col.addView(Ui.text(this,
                "Tip: for extra protection, use Android's app pinning or a family-safety app "
                        + "so the game's data cannot be cleared from the system settings.",
                13, 0xFF777777, false), Ui.matchWidth(this, 20));

        ScrollView s = new ScrollView(this);
        s.addView(col);
        setContentView(s);
        refreshToday();
    }

    private void refreshToday() {
        long left = pc.remainingMs();
        today.setText("Played today: " + TimeRules.format(pc.usedTodayMs())
                + "\nBonus time today: " + pc.bonusTodayMin() + " min"
                + "\nTime left now: " + (left >= TimeRules.UNLIMITED / 2 ? "unlimited" : TimeRules.format(left)));
    }
}
