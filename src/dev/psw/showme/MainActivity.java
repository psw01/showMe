package dev.psw.showme;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

// Plain Java on purpose: no lambdas or anonymous classes (d8 34 + javac 21 crash, see build notes).
public class MainActivity extends Activity implements View.OnClickListener {
    static final int PREVIEW_BYTES = 4096;

    LinearLayout body;
    Button forward, copy, save, history;
    final StringBuilder report = new StringBuilder();
    String name; // display name of the first shared file, for the history title

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = Ui.screen(this);
        body = Ui.scrollBody(root);
        LinearLayout bar = Ui.bar(root);
        save = Ui.button(this, "Save", false, this);
        copy = Ui.button(this, "Copy", false, this);
        forward = Ui.button(this, "Send it on", true, this);
        bar.addView(save, Ui.weight(this, false));
        bar.addView(copy, Ui.weight(this, false));
        bar.addView(forward, Ui.weight(this, true));
        setContentView(root);
        render(getIntent(), state == null); // don't re-log on rotation
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        render(intent, true);
    }

    void render(Intent in, boolean log) {
        body.removeAllViews();
        report.setLength(0);
        name = null;

        history = Ui.button(this, "History", false, this);
        Ui.header(body, "What came in", history);
        boolean launcher = Intent.ACTION_MAIN.equals(in.getAction());
        body.addView(Ui.text(this, launcher
                ? "Nothing yet. Share something to ShowMe from any app, or pick it in an \"Open with\" list."
                : "Everything the sending app handed over, exactly as received.", 14, Ui.MUTED, false));
        Ui.enable(forward, !launcher);
        Ui.enable(save, !launcher);

        LinearLayout c = section("Intent");
        row(c, "Action", in.getAction());
        row(c, "MIME type", in.getType());
        row(c, "Data", in.getDataString());
        row(c, "Scheme", in.getScheme());
        row(c, "Categories", in.getCategories() == null ? null : in.getCategories().toString());
        row(c, "Flags", "0x" + Integer.toHexString(in.getFlags()));
        Uri ref = getReferrer();
        row(c, "From", ref == null ? null : ref.toString());

        Bundle ex = in.getExtras();
        if (ex != null && !ex.isEmpty()) {
            c = section("Extras (" + ex.size() + ")");
            for (String k : ex.keySet()) {
                Object v;
                try { v = ex.get(k); } catch (Exception e) { v = "unreadable: " + e.getMessage(); }
                row(c, k, describe(v));
            }
        }

        ClipData clip = in.getClipData();
        if (clip != null) {
            c = section("Clip data (" + clip.getItemCount() + ")");
            row(c, "Types", clip.getDescription().toString());
            for (int i = 0; i < clip.getItemCount(); i++) {
                ClipData.Item it = clip.getItemAt(i);
                row(c, "#" + i + " text", it.getText() == null ? null : it.getText().toString());
                row(c, "#" + i + " uri", it.getUri() == null ? null : it.getUri().toString());
                row(c, "#" + i + " intent", it.getIntent() == null ? null : it.getIntent().toUri(0));
            }
        }

        for (Uri u : uris(in)) inspect(u);
        Ui.enter(body);

        if (log && !launcher) Store.add(this, Store.RECENT, entry(), Store.limit(this));
    }

    org.json.JSONObject entry() {
        Intent in = getIntent();
        return Store.entry(title(in), report.toString().trim(), in.toUri(Intent.URI_INTENT_SCHEME));
    }

    String title(Intent in) {
        CharSequence[] tries = {name, in.getCharSequenceExtra(Intent.EXTRA_SUBJECT),
                in.getCharSequenceExtra(Intent.EXTRA_TEXT), in.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT),
                in.getDataString(), in.getType(), in.getAction()};
        for (CharSequence t : tries) {
            if (t == null || t.toString().trim().isEmpty()) continue;
            String s = t.toString().trim().replace('\n', ' ');
            return s.length() > 90 ? s.substring(0, 90) + "..." : s;
        }
        return "Untitled";
    }

    // Every URI the intent points at: data, EXTRA_STREAM (one or many), and clip items.
    Set<Uri> uris(Intent in) {
        Set<Uri> out = new LinkedHashSet<Uri>();
        if (in.getData() != null) out.add(in.getData());
        try {
            Object s = in.getExtras() == null ? null : in.getExtras().get(Intent.EXTRA_STREAM);
            if (s instanceof Uri) out.add((Uri) s);
            if (s instanceof ArrayList) for (Object o : (ArrayList<?>) s) if (o instanceof Uri) out.add((Uri) o);
        } catch (Exception ignored) { }
        ClipData clip = in.getClipData();
        if (clip != null) for (int i = 0; i < clip.getItemCount(); i++) {
            if (clip.getItemAt(i).getUri() != null) out.add(clip.getItemAt(i).getUri());
        }
        return out;
    }

    void inspect(Uri u) {
        LinearLayout c = section("Content");
        row(c, "URI", u.toString());
        if (!"content".equals(u.getScheme()) && !"file".equals(u.getScheme())) return;
        String type = null;
        try {
            type = getContentResolver().getType(u);
            row(c, "Resolved type", type);
            Cursor cur = getContentResolver().query(u, null, null, null, null);
            if (cur != null) {
                try {
                    if (cur.moveToFirst()) {
                        int n = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                        int s = cur.getColumnIndex(OpenableColumns.SIZE);
                        if (n >= 0) {
                            row(c, "Name", cur.getString(n));
                            if (name == null) name = cur.getString(n);
                        }
                        if (s >= 0 && !cur.isNull(s)) row(c, "Size", size(cur.getLong(s)));
                    }
                } finally { cur.close(); }
            }
        } catch (Exception e) {
            row(c, "Metadata", "unreadable: " + e.getMessage());
        }
        if (type != null && (type.startsWith("text/") || type.contains("json") || type.contains("xml"))) {
            try {
                InputStream is = getContentResolver().openInputStream(u);
                if (is != null) {
                    try {
                        byte[] buf = new byte[PREVIEW_BYTES];
                        int n = 0, r;
                        while (n < buf.length && (r = is.read(buf, n, buf.length - n)) > 0) n += r;
                        row(c, "Preview", new String(buf, 0, n, "UTF-8") + (n == buf.length ? "\n..." : ""));
                    } finally { is.close(); }
                }
            } catch (Exception e) {
                row(c, "Preview", "unreadable: " + e.getMessage());
            }
        }
    }

    static String describe(Object v) {
        if (v == null) return "null";
        String cls = v.getClass().getSimpleName();
        String val;
        if (v instanceof Object[]) val = Arrays.deepToString((Object[]) v);
        else if (v instanceof int[]) val = Arrays.toString((int[]) v);
        else if (v instanceof long[]) val = Arrays.toString((long[]) v);
        else if (v instanceof byte[]) val = ((byte[]) v).length + " bytes";
        else if (v instanceof Intent) val = ((Intent) v).toUri(0);
        else val = String.valueOf(v);
        return val + "   [" + cls + "]";
    }

    static String size(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format("%.1f KB (%d B)", b / 1024.0, b);
        return String.format("%.1f MB (%d B)", b / 1048576.0, b);
    }

    @Override
    public void onClick(View v) {
        if (v == history) {
            startActivity(new Intent(this, HistoryActivity.class));
        } else if (v == copy) {
            copy(this, report.toString().trim());
        } else if (v == save) {
            Store.add(this, Store.SAVED, entry(), 0);
            Ui.enable(save, false);
            save.setText("Saved");
        } else if (v == forward) {
            Intent in = getIntent();
            Intent fwd = new Intent(in);
            // Keep only the URI grants; we pass on the read/write access the sender gave us.
            fwd.setFlags(in.getFlags() & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            sendOn(this, fwd);
        }
    }

    static void copy(Context c, String s) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("ShowMe", s));
        Toast.makeText(c, "Copied", Toast.LENGTH_SHORT).show();
    }

    /** Re-dispatch an intent through the system chooser, never back to ShowMe. */
    static void sendOn(Context c, Intent fwd) {
        fwd.setComponent(null);
        fwd.setPackage(null);
        fwd.setSelector(null);
        Intent chooser = Intent.createChooser(fwd, "Send to");
        chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS,
                new ComponentName[]{new ComponentName(c, MainActivity.class)});
        try {
            c.startActivity(chooser);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(c, "No other app takes this", Toast.LENGTH_LONG).show();
        }
    }

    // Ui wrappers that also build the plain-text report.
    LinearLayout section(String n) {
        report.append("\n== ").append(n).append(" ==\n");
        return Ui.section(body, n);
    }

    void row(LinearLayout c, String key, String value) {
        if (value == null) return;
        Ui.row(c, key, value);
        report.append(key).append(": ").append(value).append('\n');
    }
}
