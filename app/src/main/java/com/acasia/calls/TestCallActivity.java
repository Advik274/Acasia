package com.acasia.calls;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.DynamicColors;

/** A labeled incoming-call scene and event controls; never a real dialer. */
public final class TestCallActivity extends AppCompatActivity {
    private LinearLayout layout;
    private TextView result;
    private final Runnable onChange=this::refresh;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable expire=()->TestCallProvider.end(this,"Simulated caller disconnected after timeout");
    @Override public void onCreate(Bundle saved){
        DynamicColors.applyToActivityIfAvailable(this);super.onCreate(saved);getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ScrollView scroll=new ScrollView(this);layout=new LinearLayout(this);layout.setOrientation(LinearLayout.VERTICAL);layout.setGravity(Gravity.CENTER_HORIZONTAL);layout.setPadding(dp(20),dp(20),dp(20),dp(20));scroll.addView(layout);setContentView(scroll);
        ViewCompat.setOnApplyWindowInsetsListener(scroll,(v,insets)->{androidx.core.graphics.Insets bars=insets.getInsets(WindowInsetsCompat.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});
        label("ACASIA CALL TEST LAB",22);
        label("SIMULATION · real phone calls are never answered, declined or dialed here.",15);
        TextView caller=label("Incoming test call\n\nDemo caller\nTest device",26);caller.setPadding(0,dp(16),0,dp(100));
        result=label(TestCallProvider.outcome(),16);
        button("Start overlay preview · microphone OFF",()->begin(false));
        button("Start test call + microphone",()->{
            if(!PermissionManager.has(this,Manifest.permission.RECORD_AUDIO)){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},8);return;}
            begin(true);
        });
        label("The microphone test is optional and starts only after your tap. It uses installed offline recognition for up to the configured session timeout. No audio is stored.",14);
        button("Locked-screen test in 8 seconds - microphone OFF",()->scheduleLocked(false));
        button("Locked-screen test in 8 seconds + microphone",()->scheduleLocked(true));
        button("Simulate answer in Phone",()->end("Simulated answer in underlying call screen"));
        button("Simulate decline in Phone",()->end("Simulated decline in underlying call screen"));
        button("Simulate missed call / caller disconnect",()->end("Simulated caller disconnected"));
        button("Send duplicate incoming event",()->{if(TestCallProvider.ringing())CallSessionManager.offer(this,"TEST",null);refresh();});
        button("Open device dial pad · no call placed",()->{try{startActivity(new Intent(Intent.ACTION_DIAL));}catch(RuntimeException e){result.setText("Dial pad unavailable");}});
        button("Refresh test outcome",this::refresh);
        button("Stop test and dismiss overlay",()->end("Test stopped"));
        label("With display-over-apps permission, the overlay should remain while you open the dial pad or another app. Authorize Shizuku for the automatic locked-screen test, then press power during its countdown. Sandbox tests do not establish real-call control or noisy speech accuracy.",14);
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView label(String text,int size){TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setGravity(Gravity.CENTER);v.setPadding(0,dp(8),0,dp(8));layout.addView(v);return v;}
    private void button(String text,Runnable run){MaterialButton b=new MaterialButton(this);b.setText(text);b.setOnClickListener(v->run.run());layout.addView(b,new LinearLayout.LayoutParams(-1,-2));}
    private void begin(boolean microphone){
        if(!TestCallProvider.start(this,microphone)){result.setText("Test refused: enable Acasia and end any existing real/test call first.");return;}
        handler.removeCallbacks(expire);handler.postDelayed(expire,SettingsRepository.timeout(this)*1000L);
        startActivity(CallSessionManager.intent(this));refresh();
    }
    private void scheduleLocked(boolean microphone){
        if(microphone&&!PermissionManager.has(this,Manifest.permission.RECORD_AUDIO)){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},8);return;}
        end("Preparing locked-screen test. Press the power button to lock now.");
        handler.postDelayed(()->{if(TestCallProvider.start(this,microphone)){handler.postDelayed(expire,SettingsRepository.timeout(this)*1000L);CallSessionManager.present(this);}else result.setText("Test refused while another call is active");},8000);
    }
    private void end(String reason){handler.removeCallbacksAndMessages(null);TestCallProvider.end(this,reason);refresh();}
    private void refresh(){if(result!=null)result.setText(TestCallProvider.outcome());}
    @Override protected void onStart(){super.onStart();TestCallProvider.watch(onChange);}
    @Override protected void onStop(){TestCallProvider.unwatch(onChange);super.onStop();}
    @Override protected void onResume(){super.onResume();refresh();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(!isChangingConfigurations())TestCallProvider.end(this,"Test lab closed");super.onDestroy();}
}
