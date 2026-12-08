package com.acasia.calls;
import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.color.DynamicColors;

/** Home presents readiness and the next useful action; configuration has its own screen. */
public class MainActivity extends AppCompatActivity {
    private TextView headline,readiness,permissions,profile,lockscreen;
    @Override public void onCreate(Bundle saved){
        DynamicColors.applyToActivityIfAvailable(this);super.onCreate(saved);LinearLayout body=ScreenUi.column(this);
        ScreenUi.text(body,"Acasia",34,true);ScreenUi.text(body,"Hands-free calls, on your phone.",16,false);
        LinearLayout[] pair=ScreenUi.responsivePair(body);LinearLayout hero=ScreenUi.card(pair[0]);ImageView symbol=new ImageView(this);symbol.setImageResource(R.drawable.ic_mic);symbol.setImageTintList(android.content.res.ColorStateList.valueOf(com.google.android.material.color.MaterialColors.getColor(hero,com.google.android.material.R.attr.colorPrimary)));symbol.setContentDescription("Acasia voice assistant");hero.addView(symbol,new LinearLayout.LayoutParams(ScreenUi.dp(this,52),ScreenUi.dp(this,64)));ScreenUi.text(hero,"ON-DEVICE CALL ASSISTANT",12,true);headline=ScreenUi.text(hero,"Acasia is on",28,true);readiness=ScreenUi.text(hero,"",16,false);
        ScreenUi.button(hero,"Test my voice",false,()->AppNavigation.open(this,TestCallActivity.class));ScreenUi.text(hero,"The microphone stays off while idle. Listening starts during an incoming call or a test you start.",13,false);
        LinearLayout quick=ScreenUi.card(pair[1]);ScreenUi.text(quick,"Just say it",22,true);ScreenUi.text(quick,"“Answer”   ·   “utha le”\n“Decline”   ·   “call kaat do”",20,false);ScreenUi.text(quick,"No assistant name needed. Exact saved phrases are used; uncertain speech may need one repeat.",14,false);ScreenUi.button(quick,"Set up my voice profile",true,()->AppNavigation.open(this,VoiceProfileActivity.class));
        ScreenUi.text(body,"Your setup",20,true);LinearLayout setup=ScreenUi.card(body);permissions=ScreenUi.text(setup,"",16,true);profile=ScreenUi.text(setup,"",15,false);lockscreen=ScreenUi.text(setup,"",15,false);ScreenUi.button(setup,"Manage permissions and settings",true,()->AppNavigation.open(this,SettingsActivity.class));ScreenUi.text(body,"Local processing. No saved recordings. Your phone stays your dialer.",13,false);
        setContentView(AppNavigation.wrap(this,ScreenUi.scroll(this,body),"HOME"));
    }
    @Override protected void onResume(){super.onResume();CellularCallProvider.event(this);if(headline==null)return;boolean granted=PermissionManager.has(this,Manifest.permission.RECORD_AUDIO)&&PermissionManager.has(this,Manifest.permission.READ_PHONE_STATE)&&PermissionManager.has(this,Manifest.permission.ANSWER_PHONE_CALLS);
        headline.setText(!SettingsRepository.enabled(this)?"Acasia is paused":granted?"Ready for your next call":"Finish your setup");readiness.setText(!SettingsRepository.enabled(this)?"Turn Acasia on in Settings when you’re ready.":granted?"Try a voice test to check this device’s offline recognition.":"Grant phone and microphone access in Settings to use call commands.");permissions.setText(granted?"✓ Phone and microphone permissions ready":"Phone or microphone access needed");profile.setText(Config.prefs(this).getBoolean("owner_voice",false)?"Personal voice · enabled":VoiceProfileStore.load(this)!=null?"Personal voice · saved, matching off":"Personal voice · optional setup");lockscreen.setText("Lock-screen helper · "+(ShizukuBridge.available()?"Shizuku authorized":"optional setup in Settings"));
    }
}
