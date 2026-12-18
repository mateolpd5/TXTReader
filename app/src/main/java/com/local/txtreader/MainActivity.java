package com.local.txtreader;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.SpannableString;
import android.text.TextWatcher;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int PICK_TXT = 41;
    private static final String PREFS = "txt_reader_local";
    private static final String HISTORY = "recent_files";
    private static final String DARK = "dark_mode";

    private SharedPreferences prefs;
    private boolean dark;
    private boolean reading = false;
    private String currentText = "";
    private String currentName = "";
    private Uri currentUri;
    private ScrollView readerScroll;
    private TextView documentView;
    private TextView matchCount;
    private EditText searchInput;
    private int nextMatch = 0;

    private int bg, panel, text, secondary, accent, line, field;

    @Override public void onCreate(Bundle state) {
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        dark = prefs.getBoolean(DARK, false);
        setTheme(dark ? R.style.AppTheme_Dark : R.style.AppTheme);
        super.onCreate(state);
        applyPalette();
        showHome();
    }

    private void applyPalette() {
        bg = dark ? Color.rgb(21,22,26) : Color.rgb(247,247,250);
        panel = dark ? Color.rgb(31,33,39) : Color.WHITE;
        text = dark ? Color.rgb(239,240,245) : Color.rgb(28,29,34);
        secondary = dark ? Color.rgb(160,164,176) : Color.rgb(111,114,124);
        accent = dark ? Color.rgb(168,180,255) : Color.rgb(82,103,216);
        line = dark ? Color.rgb(57,59,68) : Color.rgb(229,230,235);
        field = dark ? Color.rgb(40,42,49) : Color.rgb(239,240,244);
        Window w = getWindow();
        w.setStatusBarColor(bg);
        w.setNavigationBarColor(bg);
        w.getDecorView().setSystemUiVisibility(dark ? 0 : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
    }

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    private GradientDrawable rounded(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(22), dp(18), dp(22), dp(20));
        l.setBackgroundColor(bg);
        return l;
    }

    private TextView label(String value, float size, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    private LinearLayout.LayoutParams lp(int width, int height) {
        return new LinearLayout.LayoutParams(width < 0 ? width : dp(width), height < 0 ? height : dp(height));
    }

    private void gap(LinearLayout parent, int height) {
        View v = new View(this);
        parent.addView(v, lp(1, height));
    }

    private Button button(String title, boolean primary) {
        Button b = new Button(this);
        b.setText(title);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        b.setTextColor(primary ? Color.WHITE : text);
        b.setBackground(rounded(primary ? accent : panel, 14));
        b.setMinHeight(dp(50));
        b.setPadding(dp(16), 0, dp(16), 0);
        return b;
    }

    private EditText edit(String hint) {
        EditText e = new EditText(this);
        e.setSingleLine(true);
        e.setTextSize(15);
        e.setTextColor(text);
        e.setHintTextColor(secondary);
        e.setHint(hint);
        e.setPadding(dp(15), 0, dp(15), 0);
        e.setBackground(rounded(field, 13));
        return e;
    }

    private void showHome() {
        reading = false;
        applyPalette();
        LinearLayout root = column();
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = label("Lector TXT", 23, true, text);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button theme = button(dark ? "☀  Claro" : "☾  Oscuro", false);
        theme.setTextSize(13);
        theme.setMinHeight(dp(42));
        top.addView(theme, lp(-2, 42));
        theme.setOnClickListener(v -> {
            dark = !dark;
            prefs.edit().putBoolean(DARK, dark).apply();
            recreate();
        });
        root.addView(top);
        gap(root, 8);
        root.addView(label("Tus documentos", 15, false, secondary));
        gap(root, 22);

        Button open = button("＋   Abrir archivo TXT", true);
        root.addView(open, lp(-1, 54));
        open.setOnClickListener(v -> pickFile());
        gap(root, 28);

        LinearLayout historyHeader = new LinearLayout(this);
        historyHeader.setGravity(Gravity.CENTER_VERTICAL);
        historyHeader.addView(label("Recientes", 17, true, text), new LinearLayout.LayoutParams(0, -2, 1));
        TextView clear = label("Borrar historial", 13, false, accent);
        historyHeader.addView(clear);
        root.addView(historyHeader);
        clear.setOnClickListener(v -> confirmClearHistory());
        gap(root, 12);

        List<HistoryItem> items = readHistory();
        if (items.isEmpty()) {
            LinearLayout empty = new LinearLayout(this);
            empty.setOrientation(LinearLayout.VERTICAL);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(dp(18), dp(42), dp(18), dp(42));
            empty.setBackground(rounded(panel, 16));
            empty.addView(label("Todavía no hay archivos", 15, true, text));
            gap(empty, 6);
            empty.addView(label("Los documentos que abras aparecerán aquí.", 13, false, secondary));
            root.addView(empty, lp(-1, -2));
        } else {
            for (HistoryItem item : items) {
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(15), dp(13), dp(15), dp(13));
                row.setBackground(rounded(panel, 14));
                LinearLayout info = new LinearLayout(this);
                info.setOrientation(LinearLayout.VERTICAL);
                info.addView(label("TXT", 11, true, accent));
                gap(info, 3);
                TextView name = label(item.name, 15, true, text);
                name.setMaxLines(1);
                name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
                info.addView(name);
                row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
                row.addView(label("›", 27, false, secondary));
                root.addView(row, lp(-1, -2));
                row.setOnClickListener(v -> openUri(Uri.parse(item.uri), item.name));
                gap(root, 8);
            }
        }
        setContentView(root);
    }

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(intent, PICK_TXT); }
        catch (Exception e) { Toast.makeText(this, "No se pudo abrir el explorador de archivos.", Toast.LENGTH_LONG).show(); }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_TXT && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) { }
            openUri(uri, getDisplayName(uri));
        }
    }

    private String getDisplayName(Uri uri) {
        String name = "documento.txt";
        try (Cursor c = getContentResolver().query(uri, null, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (i >= 0) name = c.getString(i);
            }
        } catch (Exception ignored) { }
        return name;
    }

    private void openUri(Uri uri, String name) {
        try {
            String content;
            try (InputStream in = getContentResolver().openInputStream(uri);
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                if (in == null) throw new Exception("No se pudo leer el archivo");
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
                content = new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
            currentUri = uri;
            currentName = name;
            currentText = content;
            addHistory(uri.toString(), name);
            showReader();
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo leer este archivo. Comprueba que siga disponible.", Toast.LENGTH_LONG).show();
        }
    }

    private void showReader() {
        reading = true;
        LinearLayout root = column();
        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        Button back = button("‹", false);
        back.setTextSize(25);
        back.setMinWidth(dp(48));
        back.setPadding(0, 0, 0, 0);
        header.addView(back, lp(48, 46));
        back.setOnClickListener(v -> showHome());
        TextView name = label(currentName, 16, true, text);
        name.setMaxLines(1);
        name.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0, -2, 1);
        nameLp.leftMargin = dp(12);
        header.addView(name, nameLp);
        root.addView(header);
        gap(root, 16);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        searchInput = edit("Buscar en el documento");
        searchRow.addView(searchInput, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button next = button("Buscar", true);
        next.setTextSize(13);
        LinearLayout.LayoutParams nextLp = lp(-2, 48);
        nextLp.leftMargin = dp(8);
        searchRow.addView(next, nextLp);
        root.addView(searchRow);
        gap(root, 5);
        matchCount = label(" ", 12, false, secondary);
        root.addView(matchCount);
        gap(root, 8);

        readerScroll = new ScrollView(this);
        readerScroll.setFillViewport(true);
        documentView = label(currentText, 16, false, text);
        documentView.setTextIsSelectable(true);
        documentView.setLineSpacing(dp(3), 1.0f);
        documentView.setPadding(dp(17), dp(18), dp(17), dp(24));
        documentView.setBackground(rounded(panel, 15));
        readerScroll.addView(documentView);
        root.addView(readerScroll, new LinearLayout.LayoutParams(-1, 0, 1));

        next.setOnClickListener(v -> findNext());
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { nextMatch = 0; highlightMatches(s.toString(), false); }
            @Override public void afterTextChanged(Editable e) { }
        });
        setContentView(root);
    }

    private void highlightMatches(String query, boolean move) {
        SpannableString span = new SpannableString(currentText);
        if (query == null || query.trim().isEmpty()) {
            documentView.setText(span);
            matchCount.setText(" ");
            return;
        }
        String haystack = currentText.toLowerCase(Locale.ROOT);
        String needle = query.toLowerCase(Locale.ROOT);
        int count = 0, first = -1, index = 0;
        while ((index = haystack.indexOf(needle, index)) >= 0) {
            if (first < 0) first = index;
            span.setSpan(new BackgroundColorSpan(dark ? Color.rgb(104,83,25) : Color.rgb(255,229,130)), index, index + needle.length(), 0);
            span.setSpan(new ForegroundColorSpan(dark ? Color.WHITE : Color.BLACK), index, index + needle.length(), 0);
            count++;
            index += Math.max(1, needle.length());
        }
        documentView.setText(span);
        matchCount.setText(count == 0 ? "Sin coincidencias" : count + (count == 1 ? " coincidencia" : " coincidencias"));
        final int firstPosition = first;
        if (move && firstPosition >= 0) documentView.post(() -> {
            android.text.Layout layout = documentView.getLayout();
            if (layout != null) readerScroll.smoothScrollTo(0, layout.getLineTop(layout.getLineForOffset(firstPosition)));
        });
    }

    private void findNext() {
        String q = searchInput.getText().toString().trim();
        if (q.isEmpty()) return;
        String h = currentText.toLowerCase(Locale.ROOT);
        String n = q.toLowerCase(Locale.ROOT);
        int count = 0, idx = 0;
        while ((idx = h.indexOf(n, idx)) >= 0) { count++; idx += Math.max(1, n.length()); }
        if (count == 0) { highlightMatches(q, false); return; }
        int target = nextMatch % count;
        idx = 0;
        for (int i = 0; i <= target; i++) idx = h.indexOf(n, idx) + (i == target ? 0 : Math.max(1, n.length()));
        final int position = idx;
        nextMatch = (target + 1) % count;
        documentView.post(() -> {
            android.text.Layout layout = documentView.getLayout();
            if (layout != null) readerScroll.smoothScrollTo(0, layout.getLineTop(layout.getLineForOffset(position)));
        });
        highlightMatches(q, false);
    }

    private static class HistoryItem {
        String uri, name;
        HistoryItem(String u, String n) { uri = u; name = n; }
    }

    private List<HistoryItem> readHistory() {
        ArrayList<HistoryItem> result = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs.getString(HISTORY, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i);
                result.add(new HistoryItem(o.getString("uri"), o.getString("name")));
            }
        } catch (Exception ignored) { }
        return result;
    }

    private void addHistory(String uri, String name) {
        List<HistoryItem> old = readHistory();
        JSONArray a = new JSONArray();
        try {
            JSONObject current = new JSONObject();
            current.put("uri", uri); current.put("name", name); a.put(current);
            for (HistoryItem item : old) {
                if (!item.uri.equals(uri) && a.length() < 50) {
                    JSONObject o = new JSONObject(); o.put("uri", item.uri); o.put("name", item.name); a.put(o);
                }
            }
            prefs.edit().putString(HISTORY, a.toString()).apply();
        } catch (Exception ignored) { }
    }

    private void confirmClearHistory() {
        new AlertDialog.Builder(this)
            .setTitle("Borrar historial")
            .setMessage("Se quitarán los archivos de la lista de recientes. Los archivos originales no se eliminarán.")
            .setNegativeButton("Cancelar", (d, w) -> d.dismiss())
            .setPositiveButton("Borrar", (d, w) -> {
                prefs.edit().remove(HISTORY).apply();
                showHome();
            }).show();
    }

    @Override public void onBackPressed() {
        if (reading) showHome();
        else super.onBackPressed();
    }
}
