package com.acasia.calls;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyCallback;
import android.telephony.TelephonyManager;
import java.util.List;
import android.telephony.SubscriptionInfo;

/** Main-thread only. No polling, wake lock, permanent receiver or service. */
final class CallStateMonitor implements AutoCloseable {
    private final Context context;
    private TelephonyManager phone;
    private SubscriptionManager subscriptions;
    private Callback callback;
    private SubscriptionManager.OnSubscriptionsChangedListener subscriptionListener;
    private int subscriptionId = SubscriptionManager.INVALID_SUBSCRIPTION_ID;
    private boolean active;
    CallStateMonitor(Context context) { this.context = context; }
    private static int singleSubscription(Context c) {
        if (c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED)
            return SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        try {
            List<SubscriptionInfo> list = c.getSystemService(SubscriptionManager.class).getActiveSubscriptionInfoList();
            return list != null && list.size() == 1 ? list.get(0).getSubscriptionId() : SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        } catch (RuntimeException e) { return SubscriptionManager.INVALID_SUBSCRIPTION_ID; }
    }
    static boolean isRinging(Context c) {
        if (c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return false;
        int id = singleSubscription(c);
        if (id == SubscriptionManager.INVALID_SUBSCRIPTION_ID) return false;
        try { return c.getSystemService(TelephonyManager.class).createForSubscriptionId(id)
                    .getCallStateForSubscription() == TelephonyManager.CALL_STATE_RINGING; }
        catch (RuntimeException e) { return false; }
    }
    boolean ringing() {
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return false;
        if (!active || singleSubscription(context) != subscriptionId) return false;
        try { return phone.getCallStateForSubscription() == TelephonyManager.CALL_STATE_RINGING; }
        catch (RuntimeException e) { return false; }
    }
    boolean start(Runnable ended) {
        if (active) return false;
        if (context.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) != PackageManager.PERMISSION_GRANTED) return false;
        subscriptionId = singleSubscription(context);
        if (subscriptionId == SubscriptionManager.INVALID_SUBSCRIPTION_ID) return false;
        try {
            phone = context.getSystemService(TelephonyManager.class).createForSubscriptionId(subscriptionId);
            subscriptions = context.getSystemService(SubscriptionManager.class);
            active = true;
            callback = new Callback(ended);
            phone.registerTelephonyCallback(context.getMainExecutor(), callback);
            subscriptionListener = new SubscriptionManager.OnSubscriptionsChangedListener() {
                @Override public void onSubscriptionsChanged() { if (active && !ringing()) ended.run(); }
            };
            subscriptions.addOnSubscriptionsChangedListener(context.getMainExecutor(), subscriptionListener);
            if (ringing()) return true;
        } catch (RuntimeException ignored) { }
        close();
        return false;
    }
    private final class Callback extends TelephonyCallback implements TelephonyCallback.CallStateListener {
        private final Runnable ended;
        Callback(Runnable ended) { this.ended = ended; }
        @Override public void onCallStateChanged(int state) {
            if (active && (state != TelephonyManager.CALL_STATE_RINGING || !ringing())) ended.run();
        }
    }
    @Override public void close() {
        active = false;
        if (phone != null && callback != null) try { phone.unregisterTelephonyCallback(callback); } catch (RuntimeException ignored) { }
        if (subscriptions != null && subscriptionListener != null) try { subscriptions.removeOnSubscriptionsChangedListener(subscriptionListener); } catch (RuntimeException ignored) { }
        callback = null; phone = null; subscriptionListener = null; subscriptions = null;
    }
}
