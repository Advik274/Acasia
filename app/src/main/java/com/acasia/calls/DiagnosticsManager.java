package com.acasia.calls;
import android.content.Context;
/** Fixed-size, redacted local status. No caller names, phrases, numbers, audio or tokens. */
final class DiagnosticsManager {
    static void set(Context c, String key, String status) { c.getSharedPreferences("diagnostics",0).edit().putString(key,status).apply(); }
    static String get(Context c, String key) { return c.getSharedPreferences("diagnostics",0).getString(key,"None"); }
    static void clear(Context c) { c.getSharedPreferences("diagnostics",0).edit().clear().apply(); }
}
