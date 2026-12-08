package com.acasia.calls;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import androidx.core.app.NotificationCompat;
import java.util.UUID;

/** Main-thread episode ownership persisted before launching or dispatching an action. */
final class CallSessionManager {
    static final int NOTICE=40;
    static String source(Context c) {return Config.prefs(c).getString("episode_source","");}
    static String id(Context c) {return Config.prefs(c).getString("episode","");}
    static boolean valid(Context c,String id) {return !id.isEmpty()&&id.equals(id(c))&&!Config.prefs(c).getBoolean("episode_closed",true)&&SettingsRepository.enabled(c);}
    static Bundle args(Context c) {Bundle b=new Bundle();b.putString("episode",id(c));return b;}
    static boolean prepare(Context c,String source) {
        reconcile(c,"CELLULAR".equals(source)&&CallStateMonitor.isRinging(c));
        if(!SettingsRepository.enabled(c)||!id(c).isEmpty())return false;
        boolean saved=Config.prefs(c).edit().putString("episode",UUID.randomUUID().toString()).putString("episode_source",source).putBoolean("episode_opened",false).putBoolean("episode_closed",false).putBoolean("episode_executed",false).commit();
        if(saved)DiagnosticsManager.begin(c,id(c),source);
        DiagnosticsManager.set(c,"event",source+" incoming call detected");
        DiagnosticsManager.set(c,"keyguard","Not yet presented");DiagnosticsManager.set(c,"overlay","No overlay yet");DiagnosticsManager.set(c,"speech","No recognition result");DiagnosticsManager.set(c,"capture","No recognizer callbacks");DiagnosticsManager.set(c,"shizuku","Not used for this episode");DiagnosticsManager.set(c,"command","None");DiagnosticsManager.set(c,"error","None");DiagnosticsManager.set(c,"microphone","Off");DiagnosticsManager.set(c,"speaker","Not checked this episode");
        return saved;
    }
    static void reconcile(Context c,boolean cellularRing){
        String previous=id(c),source=source(c);if(previous.isEmpty())return;
        boolean known=false,ringing=false;
        if("TEST".equals(source)){known=true;ringing=TestCallProvider.ringing();}
        else if("CELLULAR".equals(source)){CellularCallProvider.Snapshot s=CellularCallProvider.snapshot(c);known=s.states.length>0;for(int state:s.states)if(state<0)known=false;ringing=s.ringingId()>=0;}
        else if("WHATSAPP".equals(source)){known=WhatsAppCallProvider.snapshotKnown()||!SettingsRepository.whatsapp(c);ringing=WhatsAppCallProvider.ringing(c);}
        reconcile(c,previous,known,ringing,cellularRing);
    }
    static void reconcile(Context c,String previous,boolean known,boolean ringing,boolean cellularRing){
        if(previous.isEmpty()||!previous.equals(id(c))||!EpisodeRecovery.expire(CallSession.live(previous),known,ringing,"WHATSAPP".equals(source(c)),cellularRing))return;
        DiagnosticsManager.trace(c,previous,0,TraceHistory.Stage.STALE,"reason","NOT_RINGING");CallSession.invalidate(previous);
        c.getSystemService(NotificationManager.class).cancel(NOTICE);
        Config.prefs(c).edit().remove("episode").remove("episode_source").putBoolean("episode_closed",true).apply();
    }
    static void offer(Context c,String source,String caller) {
        if(!prepare(c,source))return;
        present(c);
    }
    static void present(Context c){
        if(!valid(c,id(c))||!CallSession.verified(c))return;
        VoiceEnrollment.interrupt();
        Runnable ordinaryLaunch=()->{
            boolean assistantShown=AcasiaAssistantService.showIncoming(c);
            if(!assistantShown&&CallOverlayService.eligible(c)) {try{c.startActivity(intent(c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(RuntimeException e){DiagnosticsManager.set(c,"error","Automatic display blocked; use notification");}}
        };
        if(!c.getSystemService(KeyguardManager.class).isKeyguardLocked()||!ShizukuBridge.launch(c,id(c),ordinaryLaunch))ordinaryLaunch.run();
        NotificationManager n=c.getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("incoming","Incoming call assistant",NotificationManager.IMPORTANCE_HIGH));
        PendingIntent pending=PendingIntent.getActivity(c,40,intent(c),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        try {n.notify(NOTICE,new NotificationCompat.Builder(c,"incoming").setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle("Acasia · Incoming call").setContentText("Tap for offline call commands").setContentIntent(pending).setAutoCancel(true).build());}
        catch(SecurityException e){DiagnosticsManager.set(c,"error","Notifications blocked; open assistant during ringing");}
    }
    static Intent intent(Context c) {return new Intent(c,c.getSystemService(KeyguardManager.class).isKeyguardLocked()?LockedCallActivity.class:ListenActivity.class).setAction(Config.PREFIX+"NATIVE").putExtra("episode",id(c));}
    static boolean open(Context c,String id) {
        if(!valid(c,id)||Config.prefs(c).getBoolean("episode_opened",false))return false;
        return Config.prefs(c).edit().putBoolean("episode_opened",true).commit();
    }
    static boolean execute(Context c,String id) {
        if(!valid(c,id)||Config.prefs(c).getBoolean("episode_executed",false))return false;
        return Config.prefs(c).edit().putBoolean("episode_executed",true).commit();
    }
    static void closed(Context c,String id) {if(id.equals(id(c))){Config.prefs(c).edit().putBoolean("episode_closed",true).apply();c.getSystemService(NotificationManager.class).cancel(NOTICE);}}
    static void ended(Context c,String source) {
        if(!source.equals(source(c)))return;
        CallSession.invalidate();c.getSystemService(NotificationManager.class).cancel(NOTICE);
        Config.prefs(c).edit().remove("episode").remove("episode_source").putBoolean("episode_closed",true).apply();
        DiagnosticsManager.set(c,"state","IDLE");
    }
}
