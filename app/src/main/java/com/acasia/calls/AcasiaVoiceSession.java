package com.acasia.calls;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.voice.VoiceInteractionSession;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.DynamicColors;

/** System assistant window; normal assistant invocation is deliberately microphone-free. */
final class AcasiaVoiceSession extends VoiceInteractionSession {
    private final Context themed;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout root;
    private CallSession session;
    AcasiaVoiceSession(Context context) {
        super(context);
        themed = DynamicColors.wrapContextIfAvailable(new ContextThemeWrapper(context, R.style.Theme_Acasia));
    }
    @Override public View onCreateContentView() {
        root = new FrameLayout(themed);
        return root;
    }
    private void panel(LinearLayout contents) {
        root.removeAllViews();
        int margin = (int)(16 * themed.getResources().getDisplayMetrics().density);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        lp.setMargins(margin, margin, margin, margin);
        com.google.android.material.card.MaterialCardView card = new com.google.android.material.card.MaterialCardView(themed);
        card.addView(contents);
        root.addView(card, lp);
    }
    @Override public void onShow(Bundle args, int flags) {
        super.onShow(args, flags);
        if (session != null) return;
        if (args != null && CallSessionManager.valid(themed,args.getString("episode", "")) && CallSession.verified(themed)) {
            CallSession next = new CallSession(themed, "WHATSAPP".equals(CallSessionManager.source(themed))?WhatsAppCallProvider.caller():null, this::hide);
            session = next;
            panel(next.view());
            // onShow precedes window display; defer capture until the attached window is showing.
            handler.post(() -> {
                if (session != next) return;
                if (root.isAttachedToWindow() && root.isShown() && getWindow() != null && getWindow().isShowing()) next.start();
                else hide();
            });
        } else {
            LinearLayout idle = new LinearLayout(themed); idle.setOrientation(LinearLayout.VERTICAL);
            int p = (int)(20 * themed.getResources().getDisplayMetrics().density); idle.setPadding(p,p,p,p);
            TextView text = new TextView(themed); text.setText("Acasia â€¢ Offline assistant\nMicrophone off. Call automation starts only from a verified incoming-call event."); idle.addView(text);
            MaterialButton close = new MaterialButton(themed); close.setText("Close"); close.setOnClickListener(v -> hide()); idle.addView(close);
            panel(idle);
        }
    }
    private void release() { handler.removeCallbacksAndMessages(null); if (session != null) { session.dispose(); session = null; } }
    @Override public void onHide() { release(); super.onHide(); }
    @Override public void onDestroy() { release(); super.onDestroy(); }
}
