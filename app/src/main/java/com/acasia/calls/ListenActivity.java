package com.acasia.calls;
import android.os.Bundle;
import android.view.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.color.DynamicColors;
public class ListenActivity extends AppCompatActivity {
 private CallSession session;
 @Override public void onCreate(Bundle b){DynamicColors.applyToActivityIfAvailable(this);super.onCreate(b);
  String action=getIntent().getAction();
  if((Config.PREFIX+"START").equals(action)){
   if(!Config.authorized(this,getIntent())||"NATIVE".equals(SettingsRepository.mode(this))||!SettingsRepository.cellular(this)||!CallStateMonitor.isRinging(this)){finish();return;}
   CallSessionManager.prepare(this,"CELLULAR");if(!"CELLULAR".equals(CallSessionManager.source(this))){finish();return;}
  }else if(!(Config.PREFIX+"NATIVE").equals(action)||!CallSessionManager.valid(this,getIntent().getStringExtra("episode")==null?"":getIntent().getStringExtra("episode"))){finish();return;}
  if(!CallSession.verified(this)){finish();return;}
  setShowWhenLocked(true);getWindow().clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);getWindow().setGravity(Gravity.TOP|Gravity.CENTER_HORIZONTAL);setFinishOnTouchOutside(false);
  session=new CallSession(this,getIntent().getStringExtra("caller"),this::finish);setContentView(session.view());getWindow().setLayout((int)(getResources().getDisplayMetrics().widthPixels*.90),WindowManager.LayoutParams.WRAP_CONTENT);
 }
 @Override protected void onResume(){super.onResume();if(session!=null&&!isFinishing())session.start();}
 @Override protected void onPause(){if(session!=null)session.dispose();finish();super.onPause();}
 @Override protected void onDestroy(){if(session!=null)session.dispose();super.onDestroy();}
}
