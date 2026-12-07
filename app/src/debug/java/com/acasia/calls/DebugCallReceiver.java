package com.acasia.calls;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Debug APK only. Signature-protected shell entry into the sandbox, never real controls. */
public final class DebugCallReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        String action=i.getAction();
        if("com.acasia.calls.DEBUG_STOP".equals(action)){TestCallProvider.end(c,"ADB sandbox test stopped");return;}
        if(!"com.acasia.calls.DEBUG_PREVIEW".equals(action)&&!"com.acasia.calls.DEBUG_MIC".equals(action))return;
        if(TestCallProvider.start(c,"com.acasia.calls.DEBUG_MIC".equals(action)))CallSessionManager.present(c);
    }
}
