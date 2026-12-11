package dev.psw.showme;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

// One activity, two states: the list (with settings) and a detail view of one entry.
public class HistoryActivity extends Activity implements View.OnClickListener {
    LinearLayout body;
    Button less, more, clear, copy, keep, send, delete;
    String openKey; // null = list view
    int openIdx;
    JSONObject open;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = Ui.screen(this);
        body = Ui.scrollBody(root);
        setContentView(root);
        showList();
    }

    @Override
    public void onBackPressed() {
        if (openKey != null) showList(); else super.onBackPressed();
    }

    void showList() {
        openKey = null;
        body.removeAllViews();
        Ui.header(body, "History", null);

        int limit = Store.limit(this);
        LinearLayout c = Ui.section(body, "Settings");
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, Ui.px(this, 8), 0, Ui.px(this, 8));
        r.addView(Ui.text(this, "Keep the last " + limit + " shares", 14, Ui.TEXT, false),
                new LinearLayout.LayoutParams(0, -2, 1f));
        less = Ui.button(this, "Fewer", false, this);
        more = Ui.button(this, "More", false, this);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, Ui.px(this, 38));
        lp.setMarginEnd(Ui.px(this, 8));
        r.addView(less, lp);
        r.addView(more, new LinearLayout.LayoutParams(-2, Ui.px(this, 38)));
        c.addView(r);
        Ui.enable(less, limit > Store.LIMITS[0]);
        Ui.enable(more, limit < Store.LIMITS[Store.LIMITS.length - 1]);

        list(Store.SAVED, "Saved", "Nothing saved. Tap Save on any share to keep it here for good.");
        list(Store.RECENT, "Recent", "Shares to ShowMe land here automatically.");

        if (Store.get(this, Store.RECENT).length() > 0) {
            clear = Ui.button(this, "Clear recent", false, this);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, Ui.px(this, 44));
            cl.topMargin = Ui.px(this, 18);
            body.addView(clear, cl);
        }
        Ui.enter(body);
    }

    void list(String key, String label, String empty) {
        JSONArray a = Store.get(this, key);
        LinearLayout c = Ui.section(body, label + " (" + a.length() + ")");
        if (a.length() == 0) {
            TextView t = Ui.text(this, empty, 14, Ui.MUTED, false);
            t.setPadding(0, Ui.px(this, 10), 0, Ui.px(this, 10));
            c.addView(t);
            return;
        }
        for (int i = 0; i < a.length(); i++) {
            JSONObject e = a.optJSONObject(i);
            if (e == null) continue;
            LinearLayout item = Ui.column(this);
            item.setPadding(0, Ui.px(this, 10), 0, Ui.px(this, 10));
            item.setBackground(new RippleDrawable(ColorStateList.valueOf(0x22FFFFFF), null, null));
            TextView t = Ui.text(this, e.optString("title"), 15, Ui.TEXT, false);
            t.setMaxLines(2);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            item.addView(t);
            item.addView(Ui.text(this, when(e), 12, Ui.MUTED, false));
            item.setTag(key + ":" + i);
            item.setOnClickListener(this);
            c.addView(item);
        }
    }

    void showDetail(String key, int idx) {
        JSONObject e = Store.get(this, key).optJSONObject(idx);
        if (e == null) { showList(); return; }
        openKey = key;
        openIdx = idx;
        open = e;
        body.removeAllViews();
        Ui.header(body, Store.SAVED.equals(key) ? "Saved share" : "Recent share", null);
        body.addView(Ui.text(this, when(e), 14, Ui.MUTED, false));

        LinearLayout actions = new LinearLayout(this);
        actions.setPadding(0, Ui.px(this, 16), 0, 0);
        copy = Ui.button(this, "Copy", false, this);
        keep = Ui.button(this, "Save", false, this);
        delete = Ui.button(this, "Delete", false, this);
        send = Ui.button(this, "Send again", true, this);
        actions.addView(Store.SAVED.equals(key) ? delete : keep, Ui.weight(this, false));
        actions.addView(copy, Ui.weight(this, false));
        actions.addView(send, Ui.weight(this, true));
        body.addView(actions);

        LinearLayout c = Ui.section(body, "Record");
        Ui.row(c, "Report", e.optString("report"));
        TextView note = Ui.text(this, "Text and links resend in full. Files and images were only lent to ShowMe "
                + "at the time, so resending them later may arrive empty.", 12, Ui.MUTED, false);
        note.setPadding(Ui.px(this, 4), Ui.px(this, 14), Ui.px(this, 4), 0);
        body.addView(note);
        Ui.enter(body);
    }

    String when(JSONObject e) {
        long t = e.optLong("t");
        long now = System.currentTimeMillis();
        CharSequence rel = now - t < DateUtils.MINUTE_IN_MILLIS ? "Just now"
                : DateUtils.getRelativeTimeSpanString(t, now, DateUtils.MINUTE_IN_MILLIS);
        return rel + ", " + DateUtils.formatDateTime(this, t, DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME);
    }

    void stepLimit(int dir) {
        int cur = Store.limit(this), next = cur;
        int[] L = Store.LIMITS;
        if (dir > 0) { for (int v : L) if (v > cur) { next = v; break; } }
        else { for (int i = L.length - 1; i >= 0; i--) if (L[i] < cur) { next = L[i]; break; } }
        Store.setLimit(this, next);
        showList();
    }

    @Override
    public void onClick(View v) {
        if (v.getTag() instanceof String) {
            String[] p = ((String) v.getTag()).split(":");
            showDetail(p[0], Integer.parseInt(p[1]));
        } else if (v == less) stepLimit(-1);
        else if (v == more) stepLimit(1);
        else if (v == clear) { Store.put(this, Store.RECENT, new JSONArray()); showList(); }
        else if (v == copy) MainActivity.copy(this, open.optString("report"));
        else if (v == keep) {
            Store.add(this, Store.SAVED, open, 0);
            Ui.enable(keep, false);
            keep.setText("Saved");
        } else if (v == delete) { Store.remove(this, openKey, openIdx); showList(); }
        else if (v == send) {
            try {
                MainActivity.sendOn(this, Intent.parseUri(open.optString("intent"), Intent.URI_INTENT_SCHEME));
            } catch (Exception ex) {
                Toast.makeText(this, "This one can't be resent", Toast.LENGTH_LONG).show();
            }
        }
    }
}
