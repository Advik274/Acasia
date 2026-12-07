package com.acasia.calls;
import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telecom.TelecomManager;

/** No InCallService role, hidden API, or audio-routing workaround. */
final class NativeCallController {
    static boolean available(Context c,String action) {
        return ("ANSWER".equals(action)||"DECLINE".equals(action)) && PermissionManager.has(c,Manifest.permission.ANSWER_PHONE_CALLS);
    }
    @SuppressWarnings("deprecation")
    static String execute(Context c,String action) {
        if(!"CELLULAR".equals(CallSessionManager.source(c)))return "Native action refused outside cellular session";
        if(c.checkSelfPermission(Manifest.permission.ANSWER_PHONE_CALLS)!=PackageManager.PERMISSION_GRANTED)return "Call-control permission missing";
        if(!CallStateMonitor.isRinging(c))return "Call no longer safely ringing";
        try {
            TelecomManager t=c.getSystemService(TelecomManager.class);
            if("ANSWER".equals(action)) {t.acceptRingingCall();return "Answer requested; check Phone for outcome";}
            if("DECLINE".equals(action))return t.endCall()?"Decline requested":"Android refused decline";
            return "Native action unavailable";
        } catch(RuntimeException e) {return "Android refused native call action; no automatic retry";}
    }
}
