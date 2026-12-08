package com.acasia.calls;

import android.Manifest;
import android.content.Intent;
import android.os.*;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.DynamicColors;

/** Voice-first sandbox with an ephemeral explanation of recognition, decision and simulated outcome. */
public final class TestCallActivity extends AppCompatActivity {
    private TextView heard,matched,performed,detail,state;
    private LinearLayout live;
    private MaterialButton start;
    private CallSession session;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable traceChanged=this::refresh;
    @Override public void onCreate(Bundle saved){
        DynamicColors.applyToActivityIfAvailable(this);super.onCreate(saved);LinearLayout body=ScreenUi.column(this);
        ScreenUi.text(body,"Voice lab",32,true);ScreenUi.text(body,"See what it heard and what happened.",16,false);
        LinearLayout controls=ScreenUi.card(body);ScreenUi.text(controls,"SANDBOX · NO REAL CALL ACTIONS",12,true);state=ScreenUi.text(controls,"Ready when you are",21,true);
        live=ScreenUi.column(this);controls.addView(live);
        start=ScreenUi.button(controls,"Start voice test",false,()->{if(session!=null)stopLocal("Test stopped");else begin(false);});
        ScreenUi.text(controls,"Say Answer, utha le or call kaat do. Controls mirror the configured mode; unsupported actions keep listening. Words stay on this screen only. Redacted technical metadata appears in Diagnostics.",14,false);
        LinearLayout words=ScreenUi.card(body);ScreenUi.text(words,"1 · HEARD",12,true);heard=ScreenUi.text(words,"",26,true);heard.setTextIsSelectable(true);
        LinearLayout decisions=ScreenUi.card(body);ScreenUi.text(decisions,"2 · COMMAND",12,true);matched=ScreenUi.text(decisions,"",22,true);ScreenUi.text(decisions,"3 · PERFORMED",12,true);performed=ScreenUi.text(decisions,"",18,false);detail=ScreenUi.text(decisions,"",14,false);
        ScreenUi.button(body,"Clear test results",true,TestTrace::clear);
        LinearLayout display=ScreenUi.column(this);display.setVisibility(View.GONE);
        ScreenUi.button(body,"Overlay and lock-screen tests",true,()->display.setVisibility(display.getVisibility()==View.VISIBLE?View.GONE:View.VISIBLE));body.addView(display);
        ScreenUi.text(display,"Display tests use the same isolated call simulator. No real call is placed or controlled.",14,false);
        ScreenUi.button(display,"Preview overlay · microphone off",true,()->present(false,false));
        ScreenUi.button(display,"Lock-screen preview in 8 seconds",true,()->present(false,true));
        ScreenUi.button(display,"Lock-screen voice test in 8 seconds",true,()->present(true,true));
        ScreenUi.button(display,"Open Phone dial pad",true,()->{try{startActivity(new Intent(Intent.ACTION_DIAL));}catch(RuntimeException e){TestTrace.status("Phone dial pad unavailable");}});
        ScreenUi.button(display,"Stop display test",true,()->{handler.removeCallbacksAndMessages(null);TestCallProvider.end(this,"Display test stopped");});
        setContentView(AppNavigation.wrap(this,ScreenUi.scroll(this,body),"LAB"));refresh();
    }
    private boolean microphonePermission(){if(PermissionManager.has(this,Manifest.permission.RECORD_AUDIO))return true;requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},8);TestTrace.status("Grant microphone access, then start the test again.");return false;}
    private void begin(boolean supplied){
        if(!microphonePermission())return;stopLocal("Previous test ended");TestTrace.clear();
        if(!TestCallProvider.start(this,true)){TestTrace.status("Test unavailable. Enable Acasia and end any active call first.");return;}
        if(supplied)TestCallProvider.useProfile();
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);session=new CallSession(this,"Demo caller",()->{session=null;live.removeAllViews();getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);start.setText("Start voice test");refresh();});live.addView(session.view(true));start.setText("Stop test");session.start();refresh();
    }
    private void stopLocal(String reason){if(session!=null){session.dispose();session=null;live.removeAllViews();}getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);TestCallProvider.end(this,reason);if(start!=null)start.setText("Start voice test");}
    private void present(boolean mic,boolean locked){
        if(mic&&!microphonePermission())return;stopLocal("Preparing display test");handler.removeCallbacksAndMessages(null);
        Runnable show=()->{if(TestCallProvider.start(this,mic))CallSessionManager.present(this);};
        if(locked){TestTrace.status("Press power to lock now. The test starts in 8 seconds.");handler.postDelayed(show,8000);}else show.run();
    }
    private void refresh(){if(heard==null)return;heard.setText(TestTrace.heard);matched.setText(TestTrace.matched);performed.setText(TestTrace.performed);detail.setText(TestTrace.detail);state.setText(session!=null?"Voice test running":Config.prefs(this).getBoolean("owner_voice",false)?"Your voice profile is enabled":"Ready · voice matching off");}
    @Override protected void onStart(){super.onStart();TestTrace.open(traceChanged);refresh();}
    @Override protected void onPause(){if(session!=null)stopLocal("Voice test stopped when leaving the screen");super.onPause();}
    @Override protected void onStop(){TestTrace.close(traceChanged);super.onStop();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(session!=null)stopLocal("Voice lab closed");super.onDestroy();}
}
