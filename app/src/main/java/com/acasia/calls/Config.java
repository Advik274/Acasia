package com.acasia.calls;
import android.content.*;
import java.util.UUID;
final class Config {
 static final String PREFIX="com.acasia.calls.";
 static final String TASKER="net.dinglisch.android.taskerm";
 static android.content.SharedPreferences prefs(Context c){android.content.SharedPreferences p=c.getSharedPreferences("acasia",Context.MODE_PRIVATE);if(!p.getBoolean("direct_commands_v043",false))p.edit().putBoolean("wake_required",false).putBoolean("direct_commands_v043",true).remove("voice_engine").apply();if(!p.getBoolean("safe_phrases_v045",false)){var edit=p.edit().putBoolean("safe_phrases_v045",true);if(Commands.LEGACY_DECLINE.equals(p.getString("DECLINE",null)))edit.putString("DECLINE",Commands.DEFAULTS[1]);edit.apply();}return p;}
 static synchronized String token(Context c){String t=prefs(c).getString("token",null);if(t==null){t=UUID.randomUUID().toString();prefs(c).edit().putString("token",t).commit();}return t;}
 static boolean authorized(Context c,Intent i){return token(c).equals(i.getStringExtra("token"));}
 static String[] aliases(Context c){String[] a=Commands.DEFAULTS.clone();for(int j=0;j<a.length;j++)a[j]=prefs(c).getString(Commands.ACTIONS[j],a[j]);return a;}
}
