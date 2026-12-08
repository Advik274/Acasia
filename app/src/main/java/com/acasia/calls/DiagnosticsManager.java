package com.acasia.calls;
import android.content.Context;
/** Redacted status and bounded metadata trace. No caller identity, phrases, audio or tokens. */
final class DiagnosticsManager {
    private static final java.util.Map<android.content.SharedPreferences,TraceHistory> histories=new java.util.WeakHashMap<>();
    private static TraceHistory history(Context c){var p=c.getSharedPreferences("call_trace",0);return histories.computeIfAbsent(p,key->TraceHistory.decode(key.getString("history","")));}
    private static void save(Context c){c.getSharedPreferences("call_trace",0).edit().putString("history",history(c).encode()).apply();}
    static synchronized void begin(Context c,String id,String source){history(c).begin(id,source,System.currentTimeMillis(),android.os.SystemClock.elapsedRealtime());String version="unknown";try{version=c.getPackageManager().getPackageInfo(c.getPackageName(),0).versionName;}catch(android.content.pm.PackageManager.NameNotFoundException ignored){}trace(c,id,0,TraceHistory.Stage.EPISODE,"version",version);}
    static synchronized void trace(Context c,String id,int attempt,TraceHistory.Stage stage,String... fields){history(c).event(id,attempt,android.os.SystemClock.elapsedRealtime(),stage,fields);save(c);}
    static synchronized String report(Context c){return history(c).report();}
    static void set(Context c, String key, String status) { c.getSharedPreferences("diagnostics",0).edit().putString(key,status).apply(); }
    static String get(Context c, String key) { return c.getSharedPreferences("diagnostics",0).getString(key,"None"); }
    static synchronized void clear(Context c) { c.getSharedPreferences("diagnostics",0).edit().clear().apply();var p=c.getSharedPreferences("call_trace",0);histories.remove(p);p.edit().clear().apply(); }
}
