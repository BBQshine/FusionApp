package net.fusionapp.editor.ui.activity;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Persistent content and order of the code editor's bottom quick-insert bar.
 * With no saved customization the exact original EditorConfig symbol array is
 * returned, in its original order.
 */
public final class QuickFunctionBarStore {

    public static final int MAX_ITEMS = 200;
    public static final int MAX_LENGTH = 64;
    private static final String PREFS = "quick_function_bar";
    private static final String KEY_ITEMS = "items_v1";
    private static final AtomicInteger GENERATION = new AtomicInteger();

    private QuickFunctionBarStore() {
    }

    public static ArrayList<String> defaults() {
        return new ArrayList<>(Arrays.asList(net.fusionapp.e.b.b.d.b()));
    }

    public static synchronized ArrayList<String> load(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String saved = prefs.getString(KEY_ITEMS, null);
        if (saved == null) {
            return defaults();
        }
        try {
            JSONArray array = new JSONArray(saved);
            ArrayList<String> result = new ArrayList<>();
            for (int i = 0; i < array.length() && result.size() < MAX_ITEMS; i++) {
                Object value = array.opt(i);
                if (value instanceof String && !((String) value).isEmpty()) {
                    result.add((String) value);
                }
            }
            // An explicitly saved empty array means the user removed every item.
            return result;
        } catch (JSONException | RuntimeException ignored) {
            return defaults();
        }
    }

    /** Saves a snapshot in display order and tells live editor fragments to reload. */
    public static synchronized boolean save(Context context, List<String> items) {
        if (context == null || items == null) {
            return false;
        }
        JSONArray array = new JSONArray();
        int count = 0;
        for (String item : items) {
            if (item == null || item.isEmpty() || count >= MAX_ITEMS) {
                continue;
            }
            array.put(item);
            count++;
        }
        boolean ok = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_ITEMS, array.toString()).commit();
        if (ok) {
            GENERATION.incrementAndGet();
        }
        return ok;
    }

    /** Removes the customization so the original EditorConfig symbols return. */
    public static synchronized boolean reset(Context context) {
        boolean ok = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .remove(KEY_ITEMS).commit();
        if (ok) {
            GENERATION.incrementAndGet();
        }
        return ok;
    }

    public static int generation() {
        return GENERATION.get();
    }
}
