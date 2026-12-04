package com.kidslearn.app;

import android.content.Context;
import android.content.res.AssetManager;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.fonts.Font;
import android.graphics.fonts.FontFamily;
import android.os.Build;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.WeakHashMap;

/**
 * The app's letters.
 * <p>
 * 1. The rounded app font (Baloo 2 for English and Hindi, Baloo Tamma 2 for Kannada; SIL Open Font License, in
 * assets/www/fonts). On by default; a parent can switch back to the phone's own font.
 * <p>
 * 2. Kannada and Hindi on phones that have no font for them. Android does not let an app install fonts for the whole
 * phone, so ThinkPhonics carries its own (the rounded fonts above, plus Noto Sans Kannada and Noto Sans Devanagari)
 * and uses them on any text that contains those letters.
 * <p>
 * Works by watching every screen and giving each text view the right typeface; text drawn on canvases (games) keeps
 * the phone's font.
 */
final class Fonts {
    static final String KN = "www/fonts/NotoSansKannada-Regular.ttf";
    static final String HI = "www/fonts/NotoSansDevanagari-Regular.ttf";
    static final String UI = "www/fonts/Baloo2.ttf", UI_KN = "www/fonts/BalooTamma2.ttf";

    private static Boolean phoneKn, phoneHi;
    /** Noto fallbacks, and both together (Android 10+). */
    private static Typeface kn, hi, both;
    /** Rounded app font: [0] regular, [1] bold; uiKn has Kannada; uiAll chains both (Android 10+). */
    private static final Typeface[] ui = new Typeface[2], uiKn = new Typeface[2], uiAll = new Typeface[2];
    private static boolean forced, rounded;
    private static final float TIGHT = 0.82f;
    /** Every text view we have looked at, with its own typeface from before we touched it. */
    private static final WeakHashMap<TextView, Typeface> seen = new WeakHashMap<>();

    private Fonts() {
    }

    /** True when the phone itself can draw Kannada letters (including joined letters). */
    static boolean phoneHasKannada() {
        if (phoneKn == null) phoneKn = new Paint().hasGlyph("ಕ") && new Paint().hasGlyph("ಕ್ಷ");
        return phoneKn;
    }

    static boolean phoneHasHindi() {
        if (phoneHi == null) phoneHi = new Paint().hasGlyph("क") && new Paint().hasGlyph("क्ष");
        return phoneHi;
    }

    static void setForced(boolean on) {
        forced = on;
    }

    static boolean rounded() {
        return rounded && ui[0] != null;
    }

    /** Turn the rounded app font on or off; screens built afterwards follow. */
    static void setRounded(boolean on) {
        rounded = on;
    }

    /** The rounded app font for drawing on a canvas (falls back to the phone's font). */
    static Typeface canvas(boolean bold) {
        if (!rounded()) return bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
        Typeface[] set = uiAll[0] != null ? uiAll : ui;
        return set[bold ? 1 : 0];
    }

    /** A regular-weight font that has this language's letters (the rounded app font when available), for model writing. */
    static Typeface script(String lang) {
        if (lang.equals("kn")) {
            if (uiKn[0] != null) return uiKn[0];
            if (kn != null && !phoneHasKannada()) return kn;
        } else {
            if (ui[0] != null) return ui[0];
            if (lang.equals("hi") && hi != null && !phoneHasHindi()) return hi;
        }
        return Typeface.DEFAULT;
    }

    private static boolean active() {
        return rounded() || forced || !phoneHasKannada() || !phoneHasHindi();
    }

    /** Watches the app's screens and gives text views the app's fonts. */
    static void install(MainActivity a) {
        forced = a.prefs.getBoolean("ownFonts", false);
        rounded = a.prefs.getBoolean("uiFont", true);
        load(a);
        a.root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
            if (active()) walk(a.root);
        });
    }

    private static void load(Context c) {
        if (kn != null || hi != null) return;
        AssetManager am = c.getAssets();
        try {
            kn = Typeface.createFromAsset(am, KN);
            hi = Typeface.createFromAsset(am, HI);
            if (Build.VERSION.SDK_INT >= 29) {
                FontFamily fk = new FontFamily.Builder(new Font.Builder(am, KN).build()).build();
                FontFamily fh = new FontFamily.Builder(new Font.Builder(am, HI).build()).build();
                both = new Typeface.CustomFallbackBuilder(fk).addCustomFallback(fh).setSystemFallback("sans-serif").build();
            }
        } catch (Exception e) {
            // a missing or broken font file must never stop the app; the phone's own fonts are used instead
        }
        try {
            for (int b = 0; b < 2; b++) {
                int w = b == 0 ? 450 : 700;
                String axis = "'wght' " + w;
                ui[b] = new Typeface.Builder(am, UI).setFontVariationSettings(axis).build();
                uiKn[b] = new Typeface.Builder(am, UI_KN).setFontVariationSettings(axis).build();
                if (Build.VERSION.SDK_INT >= 29) {
                    FontFamily f1 = new FontFamily.Builder(new Font.Builder(am, UI).setFontVariationSettings(axis).setWeight(w).build()).build();
                    FontFamily f2 = new FontFamily.Builder(new Font.Builder(am, UI_KN).setFontVariationSettings(axis).setWeight(w).build()).build();
                    uiAll[b] = new Typeface.CustomFallbackBuilder(f1).addCustomFallback(f2).setSystemFallback("sans-serif")
                            .setStyle(new android.graphics.fonts.FontStyle(w, android.graphics.fonts.FontStyle.FONT_SLANT_UPRIGHT)).build();
                }
            }
        } catch (Exception e) {
            ui[0] = ui[1] = uiKn[0] = uiKn[1] = uiAll[0] = uiAll[1] = null;
        }
    }

    private static void walk(View v) {
        if (v instanceof TextView) watch((TextView) v);
        else if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) walk(g.getChildAt(i));
        }
    }

    private static void watch(final TextView t) {
        if (seen.containsKey(t)) return;
        seen.put(t, t.getTypeface());
        apply(t);
        t.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                apply(t);
            }
        });
    }

    /** Bit 1: Kannada letters, bit 2: Devanagari letters. */
    private static int scripts(CharSequence s) {
        int r = 0;
        for (int i = 0; i < s.length() && r != 3; i++) {
            char ch = s.charAt(i);
            if (ch >= 0x0C80 && ch <= 0x0CFF) r |= 1;
            else if ((ch >= 0x0900 && ch <= 0x097F) || (ch >= 0xA8E0 && ch <= 0xA8FF)) r |= 2;
        }
        return r;
    }

    private static boolean ours(Typeface tf) {
        if (tf == null) return false;
        if (tf == kn || tf == hi || tf == both) return true;
        for (int b = 0; b < 2; b++) if (tf == ui[b] || tf == uiKn[b] || tf == uiAll[b]) return true;
        return false;
    }

    private static void apply(TextView t) {
        if (!seen.containsKey(t)) return;
        Typeface own = seen.get(t), cur = t.getTypeface();
        boolean bold = own != null && own.isBold();
        if (own == Typeface.MONOSPACE || (own != null && own.equals(Typeface.MONOSPACE))) return;
        int need = scripts(t.getText());
        Typeface tf;
        if (rounded()) {
            int b = bold ? 1 : 0;
            if (uiAll[b] != null) tf = uiAll[b];
            else tf = (need & 1) != 0 ? uiKn[b] : ui[b];
            if (cur != tf) t.setTypeface(tf);
            // Baloo keeps tall room above and below for Indian scripts; English lines can sit closer together
            float mult = t.getLineSpacingMultiplier();
            if (need == 0 && mult == 1f) {
                t.setLineSpacing(t.getLineSpacingExtra(), TIGHT);
                t.setIncludeFontPadding(false);
            } else if (need != 0 && mult == TIGHT) {
                t.setLineSpacing(t.getLineSpacingExtra(), 1f);
                t.setIncludeFontPadding(true);
            }
            return;
        }
        boolean wantKn = (need & 1) != 0 && kn != null && (forced || !phoneHasKannada());
        boolean wantHi = (need & 2) != 0 && hi != null && (forced || !phoneHasHindi());
        if (!wantKn && !wantHi) {
            if (ours(cur)) t.setTypeface(own);
            return;
        }
        tf = both != null ? both : wantKn ? kn : hi;
        if (cur == tf) return;
        t.setTypeface(tf, bold ? Typeface.BOLD : Typeface.NORMAL); // the Noto fonts are regular weight; Android thickens bold
    }
}
