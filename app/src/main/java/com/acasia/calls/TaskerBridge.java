package com.acasia.calls;
import android.content.*;
final class TaskerBridge {
    static boolean installed(Context c) { try {c.getPackageManager().getPackageInfo(Config.TASKER,0);return true;}catch(Exception e){return false;} }
    static boolean dispatch(Context c,String action) {
        if(!"CELLULAR".equals(CallSessionManager.source(c)))return false;
        if(!installed(c))return false;
        c.sendBroadcast(new Intent(Config.PREFIX+action).setPackage(Config.TASKER).putExtra("token",Config.token(c)));
        return true;
    }
}
