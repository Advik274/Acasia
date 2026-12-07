package com.acasia.calls;
import android.content.*;
import android.service.voice.*;
import androidx.core.content.ContextCompat;
public class AcasiaAssistantService extends VoiceInteractionService {
 private static AcasiaAssistantService selected;
 private boolean registered;
 private final BroadcastReceiver trigger=new BroadcastReceiver(){public void onReceive(Context c,Intent i){if(Config.authorized(c,i)&&!"NATIVE".equals(SettingsRepository.mode(c))&&SettingsRepository.cellular(c)&&CallStateMonitor.isRinging(c))CallSessionManager.offer(c,"CELLULAR",null);}};
 static boolean showIncoming(Context c){if(selected==null||!CallSession.verified(c))return false;try{if(!c.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()&&CallOverlayService.eligible(c)&&CallOverlayService.launch(selected,CallSessionManager.id(c),null))return true;selected.showSession(CallSessionManager.args(c),0);return true;}catch(RuntimeException e){DiagnosticsManager.set(c,"error","Assistant display refused; notification fallback");return false;}}
 @Override public void onReady(){super.onReady();selected=this;try{setDisabledShowContext(VoiceInteractionSession.SHOW_WITH_ASSIST|VoiceInteractionSession.SHOW_WITH_SCREENSHOT);}catch(RuntimeException ignored){}
  ContextCompat.registerReceiver(this,trigger,new IntentFilter(Config.PREFIX+"START_ASSISTANT"),ContextCompat.RECEIVER_EXPORTED);registered=true;CellularCallProvider.event(this);if(CallSessionManager.valid(this,CallSessionManager.id(this))&&!Config.prefs(this).getBoolean("episode_opened",false))showIncoming(this);
 }
 private void cleanup(){if(selected==this)selected=null;if(registered){registered=false;unregisterReceiver(trigger);}CallSession.invalidate();}
 @Override public void onShutdown(){cleanup();super.onShutdown();}
 @Override public void onDestroy(){cleanup();super.onDestroy();}
}
