package com.acasia.calls;
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.*;
import java.util.*;

final class CellularCallProvider {
    static final class Snapshot {
        final int[] ids, states;
        Snapshot(int[] ids, int[] states) { this.ids=ids; this.states=states; }
        int ringingId() { int i=CallPolicy.ringingIndex(states); return i<0 ? -1 : ids[i]; }
        boolean idle() { if(states.length==0)return false; for(int s:states)if(s!=0)return false;return true; }
    }
    static Snapshot snapshot(Context c) {
        if(c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE)!=PackageManager.PERMISSION_GRANTED)return new Snapshot(new int[0],new int[0]);
        try {
            List<SubscriptionInfo> subs=c.getSystemService(SubscriptionManager.class).getActiveSubscriptionInfoList();
            if(subs==null)return new Snapshot(new int[0],new int[0]);
            int[] ids=new int[subs.size()],states=new int[subs.size()];
            for(int i=0;i<subs.size();i++) { ids[i]=subs.get(i).getSubscriptionId(); states[i]=c.getSystemService(TelephonyManager.class).createForSubscriptionId(ids[i]).getCallStateForSubscription(); }
            return new Snapshot(ids,states);
        } catch(RuntimeException e) { return new Snapshot(new int[0],new int[0]); }
    }
    static void event(Context c) {
        Snapshot s=snapshot(c);
        CallSessionManager.reconcile(c,s.ringingId()>=0);
        if(!s.idle())VoiceEnrollment.interrupt();
        if("TEST".equals(CallSessionManager.source(c)))for(int state:s.states)if(state!=0){TestCallProvider.end(c,"Real phone activity interrupted the test");break;}
        if(s.idle()) { CallSessionManager.ended(c,"CELLULAR"); return; }
        if(s.ringingId()<0) { CallSession.invalidate(); return; }
        if(SettingsRepository.cellular(c) && !"TASKER".equals(SettingsRepository.mode(c))) CallSessionManager.offer(c,"CELLULAR",null);
    }
}
