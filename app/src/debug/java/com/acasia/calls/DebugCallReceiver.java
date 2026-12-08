package com.acasia.calls;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Debug APK only. Signature-protected shell entry into the sandbox, never real controls. */
public final class DebugCallReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        String action=i.getAction();
        if("com.acasia.calls.DEBUG_STOP".equals(action)){TestCallProvider.end(c,"ADB sandbox test stopped");return;}
        boolean profile="com.acasia.calls.DEBUG_PROFILE_MIC".equals(action);
        if(!"com.acasia.calls.DEBUG_PREVIEW".equals(action)&&!"com.acasia.calls.DEBUG_MIC".equals(action)&&!profile)return;
        if(TestCallProvider.start(c,profile||"com.acasia.calls.DEBUG_MIC".equals(action))){if(profile)TestCallProvider.useProfile();CallSessionManager.present(c);}
    }
}
