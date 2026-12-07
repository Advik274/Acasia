package com.acasia.calls;
import android.content.Context;
import android.telephony.*;
import java.util.*;
/** Temporary callbacks on every active SIM; no idle service or recurring checks. */
final class CallStateMonitor implements CallMonitor {
 private final Context context;
 private final List<TelephonyManager> phones=new ArrayList<>();
 private final List<Callback> callbacks=new ArrayList<>();
 private SubscriptionManager subscriptions;
 private SubscriptionManager.OnSubscriptionsChangedListener listener;
 private int selected=-1;
 private boolean active;
 CallStateMonitor(Context c){context=c;}
 static boolean isRinging(Context c){return CellularCallProvider.snapshot(c).ringingId()>=0;}
 public boolean ringing(){return active&&CellularCallProvider.snapshot(context).ringingId()==selected;}
 public boolean start(Runnable ended){
  selected=CellularCallProvider.snapshot(context).ringingId();if(selected<0)return false;
  try{
   active=true;
   for(int id:CellularCallProvider.snapshot(context).ids){
    TelephonyManager phone=context.getSystemService(TelephonyManager.class).createForSubscriptionId(id);
    Callback cb=new Callback(ended);phones.add(phone);callbacks.add(cb);
    phone.registerTelephonyCallback(context.getMainExecutor(),cb);
   }
   subscriptions=context.getSystemService(SubscriptionManager.class);
   listener=new SubscriptionManager.OnSubscriptionsChangedListener(){@Override public void onSubscriptionsChanged(){if(active&&!ringing())ended.run();}};
   subscriptions.addOnSubscriptionsChangedListener(context.getMainExecutor(),listener);
   if(ringing())return true;
  }catch(RuntimeException e){DiagnosticsManager.set(context,"error","Phone callback registration failed");}
  close();return false;
 }
 private final class Callback extends TelephonyCallback implements TelephonyCallback.CallStateListener{
  final Runnable ended;Callback(Runnable r){ended=r;}
  public void onCallStateChanged(int state){if(active&&!ringing())ended.run();}
 }
 public void close(){active=false;for(int i=0;i<phones.size();i++)try{phones.get(i).unregisterTelephonyCallback(callbacks.get(i));}catch(RuntimeException ignored){}
  if(subscriptions!=null&&listener!=null)try{subscriptions.removeOnSubscriptionsChangedListener(listener);}catch(RuntimeException ignored){}
  phones.clear();callbacks.clear();listener=null;subscriptions=null;
 }
}
