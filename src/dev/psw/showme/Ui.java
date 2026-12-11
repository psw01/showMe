package dev.psw.showme;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

// Quiet dark card UI, built in code (no XML). Plain Java: no lambdas/anonymous classes (d8 34 + javac 21).
final class Ui {
    static final int BG = 0xFF111215, CARD = 0xFF1B1D22, LINE = 0xFF2A2D33,
            TEXT = 0xFFE9E6DF, MUTED = 0xFF8C9099, ACCENT = 0xFFD8A55A;

    static int px(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** Root column painted BG with matching system bars. Add content, then a bar(), then setContentView. */
    static LinearLayout screen(Activity a) {
        a.getWindow().setStatusBarColor(BG);
        a.getWindow().setNavigationBarColor(BG);
        LinearLayout root = column(a);
        root.setBackgroundColor(BG);
        return root;
    }

    /** Scrolling content column with page padding; already added to root with weight 1. */
    static LinearLayout scrollBody(LinearLayout root) {
        Context c = root.getContext();
        ScrollView scroll = new ScrollView(c);
        LinearLayout body = column(c);
        body.setPadding(px(c, 16), px(c, 28), px(c, 16), px(c, 16));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
        return body;
    }

    /** Raised bottom action bar. Add buttons with weight(). */
    static LinearLayout bar(LinearLayout root) {
        Context c = root.getContext();
        LinearLayout bar = new LinearLayout(c);
        bar.setPadding(px(c, 16), px(c, 10), px(c, 16), px(c, 14));
        bar.setBackgroundColor(CARD);
        bar.setElevation(px(c, 8));
        root.addView(bar);
        return bar;
    }

    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** Big page title with an optional small button on the right. */
    static LinearLayout header(LinearLayout body, String title, Button right) {
        Context c = body.getContext();
        LinearLayout h = new LinearLayout(c);
        h.setGravity(android.view.Gravity.CENTER_VERTICAL);
        h.addView(text(c, title, 26, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1f));
        if (right != null) h.addView(right, new LinearLayout.LayoutParams(-2, px(c, 38)));
        body.addView(h);
        return h;
    }

    /** Amber small-caps label followed by a raised card; returns the card. */
    static LinearLayout section(LinearLayout body, String name) {
        Context c = body.getContext();
        TextView h = text(c, name.toUpperCase(), 12, ACCENT, true);
        h.setLetterSpacing(0.12f);
        h.setPadding(px(c, 4), px(c, 22), 0, px(c, 8));
        body.addView(h);
        LinearLayout card = card(c);
        body.addView(card);
        return card;
    }

    static LinearLayout card(Context c) {
        LinearLayout card = column(c);
        card.setPadding(px(c, 14), px(c, 6), px(c, 14), px(c, 6));
        card.setBackground(shape(c, CARD, 14, LINE));
        card.setElevation(px(c, 3));
        return card;
    }

    /** Muted key over selectable monospace value. Null values are skipped. */
    static void row(LinearLayout card, String key, String value) {
        if (value == null) return;
        Context c = card.getContext();
        LinearLayout r = column(c);
        r.setPadding(0, px(c, 8), 0, px(c, 8));
        r.addView(text(c, key, 12, MUTED, false));
        TextView v = text(c, value, 14, TEXT, false);
        v.setTypeface(Typeface.MONOSPACE);
        v.setTextIsSelectable(true);
        r.addView(v);
        card.addView(r);
    }

    static TextView text(Context c, String s, int sp, int color, boolean medium) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setLineSpacing(0, 1.15f);
        if (medium) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    /** Primary = amber fill, dark text. Secondary = card fill, hairline border. */
    static Button button(Context c, String label, boolean primary, View.OnClickListener l) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(primary ? BG : TEXT);
        b.setBackground(shape(c, primary ? ACCENT : CARD, 10, primary ? 0 : LINE));
        b.setStateListAnimator(null);
        b.setPadding(px(c, 14), 0, px(c, 14), 0);
        b.setOnClickListener(l);
        return b;
    }

    static void enable(View v, boolean on) {
        v.setEnabled(on);
        v.animate().alpha(on ? 1f : 0.4f).setDuration(180).start();
    }

    /** Equal-width slot in a bar, with a gap after it unless last. */
    static LinearLayout.LayoutParams weight(Context c, boolean last) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(c, 48), 1f);
        if (!last) lp.setMarginEnd(px(c, 10));
        return lp;
    }

    static GradientDrawable shape(Context c, int fill, int radiusDp, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(px(c, radiusDp));
        if (stroke != 0) g.setStroke(Math.max(1, px(c, 1)), stroke);
        return g;
    }

    /** Fade + rise on content change. */
    static void enter(View v) {
        v.setAlpha(0f);
        v.setTranslationY(px(v.getContext(), 12));
        v.animate().alpha(1f).translationY(0f).setDuration(280)
                .setInterpolator(new DecelerateInterpolator()).start();
    }
}
