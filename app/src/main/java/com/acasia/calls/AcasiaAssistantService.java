package com.acasia.calls;

import android.content.*;
import android.os.Bundle;
import android.service.voice.VoiceInteractionService;
import android.service.voice.VoiceInteractionSession;
import androidx.core.content.ContextCompat;

/** Optional Android-managed assistant. No microphone, timer or telephony listener at idle. */
public class AcasiaAssistantService extends VoiceInteractionService {
    private boolean registered;
    private final BroadcastReceiver trigger = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            if (!Config.authorized(c, i) || !CallStateMonitor.isRinging(c)) return;
            Bundle args = new Bundle();
            args.putString("token", i.getStringExtra("token"));
            args.putString("caller", i.getStringExtra("caller"));
            try { showSession(args, 0); } catch (RuntimeException ignored) { }
        }
    };
    @Override public void onReady() {
        super.onReady();
        try { setDisabledShowContext(VoiceInteractionSession.SHOW_WITH_ASSIST | VoiceInteractionSession.SHOW_WITH_SCREENSHOT); } catch (RuntimeException ignored) { }
        if (!registered) {
            IntentFilter f = new IntentFilter(Config.PREFIX + "START_ASSISTANT");
            ContextCompat.registerReceiver(this, trigger, f, ContextCompat.RECEIVER_EXPORTED);
            registered = true;
        }
    }
    private void removeTrigger() { if (registered) { registered = false; unregisterReceiver(trigger); } }
    @Override public void onShutdown() { removeTrigger(); super.onShutdown(); }
    @Override public void onDestroy() { removeTrigger(); super.onDestroy(); }
}
