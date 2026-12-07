package com.acasia.calls;
import android.content.*;
import android.telephony.TelephonyManager;
public final class PhoneStateReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i) {
        if(TelephonyManager.ACTION_PHONE_STATE_CHANGED.equals(i.getAction())) CellularCallProvider.event(c);
    }
}
