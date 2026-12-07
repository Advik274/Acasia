package com.acasia.calls;

import android.os.*;
import android.view.*;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.color.DynamicColors;

/** Visible launch bridge for the overlay FGS, or a foreground-only fallback panel. */
public class ListenActivity extends AppCompatActivity {
    private CallSession session;
    private boolean launching, serviceOwned, lockedPanel;
    @Override public void onCreate(Bundle saved){
        lockedPanel=this instanceof LockedCallActivity||getSystemService(android.app.KeyguardManager.class).isKeyguardLocked();if(lockedPanel)setTheme(R.style.Theme_Acasia);DynamicColors.applyToActivityIfAvailable(this);super.onCreate(saved);
        String action=getIntent().getAction();
        if((Config.PREFIX+"START").equals(action)){
            if(!Config.authorized(this,getIntent())||"NATIVE".equals(SettingsRepository.mode(this))||!SettingsRepository.cellular(this)||!CallStateMonitor.isRinging(this)){finish();return;}
            CallSessionManager.prepare(this,"CELLULAR");
            if(!"CELLULAR".equals(CallSessionManager.source(this))){finish();return;}
        }else if(!(Config.PREFIX+"NATIVE").equals(action)||!CallSessionManager.valid(this,getIntent().getStringExtra("episode")==null?"":getIntent().getStringExtra("episode"))){finish();return;}
        if(!CallSession.verified(this)){finish();return;}
        setShowWhenLocked(true);setTurnScreenOn(true);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);getWindow().setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL);setFinishOnTouchOutside(false);
        TextView launching=new TextView(this);launching.setText("Opening Acasia call overlay…");launching.setPadding(24,24,24,24);setContentView(launching);
    }
    @Override protected void onResume(){
        super.onResume();if(isFinishing())return;
        if(session!=null){session.start();return;}
        if(launching)return;
        if(getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()){launching=true;DiagnosticsManager.set(this,"keyguard","Call panel above keyguard; deviceLocked="+getSystemService(android.app.KeyguardManager.class).isDeviceLocked());fallback();return;}
        launching=true;
        ResultReceiver ready=new ResultReceiver(new Handler(Looper.getMainLooper())){
            @Override protected void onReceiveResult(int result,Bundle data){
                if(isDestroyed())return;
                if(result==1){serviceOwned=true;finish();}
                else if(!isFinishing())fallback();
            }
        };
        if(!CallOverlayService.launch(this,CallSessionManager.id(this),ready))fallback();
    }
    private void fallback(){
        if(session!=null||!CallSession.verified(this)||!CallSessionManager.valid(this,CallSessionManager.id(this))){finish();return;}
        session=new CallSession(this,getIntent().getStringExtra("caller"),this::finish);
        if(lockedPanel){
            android.widget.FrameLayout root=new android.widget.FrameLayout(this);
            com.google.android.material.card.MaterialCardView card=new com.google.android.material.card.MaterialCardView(this);card.setRadius(24*getResources().getDisplayMetrics().density);card.addView(session.view());
            int width=Math.min((int)(getResources().getDisplayMetrics().widthPixels*.92),(int)(440*getResources().getDisplayMetrics().density));
            root.addView(card,new android.widget.FrameLayout.LayoutParams(width,-2,Gravity.CENTER));setContentView(root);getWindow().setGravity(Gravity.FILL);getWindow().setLayout(-1,-1);
        }else{setContentView(session.view());getWindow().setLayout((int)(getResources().getDisplayMetrics().widthPixels*.92),WindowManager.LayoutParams.WRAP_CONTENT);}
        if(getLifecycle().getCurrentState().isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))session.start();
    }
    @Override protected void onPostResume(){super.onPostResume();if(session!=null&&!isFinishing())session.start();}
    @Override protected void onPause(){
        if(PresentationPolicy.stopOnActivityPause(serviceOwned)&&session!=null){session.dispose();finish();}
        super.onPause();
    }
    @Override protected void onDestroy(){if(session!=null)session.dispose();super.onDestroy();}
}
