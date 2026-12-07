package com.acasia.calls;
import android.content.Context;
final class SettingsRepository {
    static boolean enabled(Context c) { return Config.prefs(c).getBoolean("enabled",true); }
    static String mode(Context c) { return Config.prefs(c).getString("mode","NATIVE"); }
    static boolean cellular(Context c) { return enabled(c) && Config.prefs(c).getBoolean("cellular",true); }
    static boolean whatsapp(Context c) { return enabled(c) && Config.prefs(c).getBoolean("whatsapp",false); }
    static int timeout(Context c) { return Math.max(5,Math.min(30,Config.prefs(c).getInt("timeout",18))); }
}
