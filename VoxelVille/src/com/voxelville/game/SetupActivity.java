package com.voxelville.game;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** First launch: the parent creates a PIN and a recovery question. */
public final class SetupActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final ParentalControl pc = new ParentalControl(this);
        LinearLayout col = Ui.column(this, 24);

        col.addView(Ui.text(this, "Welcome, parent!", 26, 0xFF222222, true));
        col.addView(Ui.text(this,
                "Create a parent PIN. It protects the play-time settings, so children cannot change "
                        + "them. By default play is limited to 60 minutes on weekdays and 90 minutes at "
                        + "weekends; you can change this next.", 16, 0xFF444444, false), Ui.matchWidth(this, 8));

        final EditText pin = Ui.pinField(this, "Parent PIN (4-8 digits)");
        final EditText again = Ui.pinField(this, "Repeat PIN");
        col.addView(pin, Ui.matchWidth(this, 20));
        col.addView(again, Ui.matchWidth(this, 4));

        TextView q = Ui.text(this, "Recovery question (used if you forget the PIN)", 16, 0xFF222222, true);
        col.addView(q, Ui.matchWidth(this, 24));
        final EditText question = new EditText(this);
        question.setText("What is the name of my first pet?");
        question.setSingleLine(true);
        col.addView(question, Ui.matchWidth(this, 4));
        final EditText answer = new EditText(this);
        answer.setHint("Answer (keep it secret)");
        answer.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        answer.setSingleLine(true);
        col.addView(answer, Ui.matchWidth(this, 4));

        Button save = Ui.button(this, "Save and continue", Ui.GREEN);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String p1 = pin.getText().toString(), p2 = again.getText().toString();
                String qs = question.getText().toString().trim(), an = answer.getText().toString().trim();
                if (!ParentalControl.isValidPin(p1)) { pin.setError("Use 4 to 8 digits."); return; }
                if (!p1.equals(p2)) { again.setError("The PINs do not match."); return; }
                if (qs.isEmpty()) { question.setError("Enter a question."); return; }
                if (an.length() < 2) { answer.setError("Enter an answer."); return; }
                pc.setUp(p1, qs, an);
                Toast.makeText(SetupActivity.this, "Parent PIN saved", Toast.LENGTH_SHORT).show();
                ParentActivity.openUnlocked(SetupActivity.this);
                finish();
            }
        });
        col.addView(save, Ui.matchWidth(this, 24));

        ScrollView s = new ScrollView(this);
        s.addView(col);
        setContentView(s);
    }

    @Override
    public void onBackPressed() {
        // Setup is required before the game can be used.
        finishAffinity();
    }
}
