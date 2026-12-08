package com.acasia.calls;
import android.app.*;
import android.content.*;
import android.service.notification.*;
import java.util.*;
/** Processes only explicit incoming CallStyle metadata, never message text. */
public final class WhatsAppCallProvider extends NotificationListenerService {
 private static WhatsAppCallProvider service;
 private static StatusBarNotification incoming;
 private static boolean snapshotReady;
 private final Map<String,StatusBarNotification> candidates=new HashMap<>();
 private static final Set<Runnable> ended=new HashSet<>();
 static boolean ringing(Context c){return SettingsRepository.whatsapp(c)&&service!=null&&incoming!=null;}
 static boolean snapshotKnown(){return service!=null&&snapshotReady;}
 static boolean matches(StatusBarNotification s){
  if(!"com.whatsapp".equals(s.getPackageName())&&!"com.whatsapp.w4b".equals(s.getPackageName()))return false;
  if(android.os.Build.VERSION.SDK_INT<34)return false;
  Notification n=s.getNotification();
  return CallPolicy.whatsapp(s.getPackageName(),Notification.CATEGORY_CALL.equals(n.category),Notification.CallStyle.class.getName().equals(n.extras.getString(Notification.EXTRA_TEMPLATE)),n.extras.getInt(Notification.EXTRA_CALL_TYPE,0));
 }
 static String caller(){if(incoming==null)return "Unknown caller";Person p=incoming.getNotification().extras.getParcelable(Notification.EXTRA_CALL_PERSON);return p!=null&&p.getName()!=null?p.getName().toString():"Unknown caller";}
 static boolean video(){return incoming!=null&&incoming.getNotification().extras.getBoolean(Notification.EXTRA_CALL_IS_VIDEO,false);}
 static PendingIntent action(String a){if(incoming==null)return null;String extra="ANSWER".equals(a)?Notification.EXTRA_ANSWER_INTENT:"DECLINE".equals(a)?Notification.EXTRA_DECLINE_INTENT:null;if(extra==null)return null;PendingIntent pi=incoming.getNotification().extras.getParcelable(extra);return pi!=null&&incoming.getPackageName().equals(pi.getCreatorPackage())?pi:null;}
 static boolean available(String a){return action(a)!=null;}
 static String execute(Context c,String a){if(!ringing(c))return "WhatsApp incoming call ended";PendingIntent pi=action(a);if(pi==null)return "WhatsApp did not provide this action";try{pi.send();return "WhatsApp action requested; outcome unverified";}catch(PendingIntent.CanceledException|SecurityException e){return "WhatsApp action unavailable";}}
 private void clear(){incoming=null;for(Runnable r:new ArrayList<>(ended))r.run();CallSessionManager.ended(this,"WHATSAPP");}
 @Override public void onListenerConnected(){service=this;snapshotReady=false;incoming=null;candidates.clear();try{if(SettingsRepository.whatsapp(this))for(StatusBarNotification s:getActiveNotifications())if(matches(s))candidates.put(s.getKey(),s);snapshotReady=true;if(!candidates.isEmpty()&&"TEST".equals(CallSessionManager.source(this)))TestCallProvider.end(this,"Real WhatsApp call interrupted the test");reconcile();}catch(RuntimeException e){snapshotReady=false;clear();}}
 @Override public void onNotificationPosted(StatusBarNotification s){
  if(!SettingsRepository.whatsapp(this)) {candidates.clear();clear();return;}
  if(!"com.whatsapp".equals(s.getPackageName())&&!"com.whatsapp.w4b".equals(s.getPackageName()))return;
  if(matches(s)){if("TEST".equals(CallSessionManager.source(this)))TestCallProvider.end(this,"Real WhatsApp call interrupted the test");candidates.put(s.getKey(),s);}else candidates.remove(s.getKey());
  reconcile();
 }
 private void reconcile(){
  if(candidates.size()!=1){clear();if(candidates.size()>1)DiagnosticsManager.set(this,"error","Multiple WhatsApp calls; automation paused");return;}
  StatusBarNotification next=candidates.values().iterator().next();
  if(incoming!=null&&!incoming.getKey().equals(next.getKey()))clear();
  incoming=next;CallSessionManager.offer(this,"WHATSAPP",null);
 }
 @Override public void onNotificationRemoved(StatusBarNotification s){if(candidates.remove(s.getKey())!=null)reconcile();}

 @Override public void onListenerDisconnected(){snapshotReady=false;candidates.clear();clear();service=null;}
 @Override public void onDestroy(){snapshotReady=false;candidates.clear();clear();service=null;super.onDestroy();}
 static CallMonitor monitor(Context c){return new CallMonitor(){Runnable callback;public boolean ringing(){return WhatsAppCallProvider.ringing(c);}public boolean start(Runnable r){callback=r;ended.add(r);return ringing();}public void close(){if(callback!=null)ended.remove(callback);callback=null;}};}
}
