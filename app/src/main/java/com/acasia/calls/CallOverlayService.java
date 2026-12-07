package com.acasia.calls;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.DynamicColors;

/** Visible, non-focusable overlay owned by a bounded incoming-call microphone FGS. */
public final class CallOverlayService extends Service {
    private static final int NOTICE=41;
    private WindowManager windows;
    private View panel;
    private CallSession session;
    private boolean stopping;
    private String episode="";
    private String stopReason="session ended";
    private AppOpsManager appOps;
    private final AppOpsManager.OnOpChangedListener overlayPermission=(op,pkg)->{
        if(getPackageName().equals(pkg)&&!Settings.canDrawOverlays(this))new Handler(Looper.getMainLooper()).post(this::finishSession);
    };
    static boolean eligible(Context c) {return PresentationPolicy.overlay(Settings.canDrawOverlays(c),PermissionManager.has(c,Manifest.permission.RECORD_AUDIO));}
    static boolean launch(Context c,String episode,ResultReceiver ready) {
        if(!eligible(c)||!CallSessionManager.valid(c,episode)||!CallSession.verified(c))return false;
        DiagnosticsManager.set(c,"overlay","Start requested from visible UI or selected assistant");
        Intent i=new Intent(c,CallOverlayService.class).putExtra("episode",episode);
        if(ready!=null)i.putExtra("ready",ready);
        try{ContextCompat.startForegroundService(c,i);return true;}
        catch(RuntimeException e){DiagnosticsManager.set(c,"error","Overlay service start refused; use visible assistant fallback");return false;}
    }
    @Override public IBinder onBind(Intent i){return null;}
    @Override public int onStartCommand(Intent i,int flags,int startId) {
        if(i==null){finishSession();return START_NOT_STICKY;}
        String requested=i.getStringExtra("episode");
        if("STOP".equals(i.getAction())){if(episode.equals(requested))finishSession();return START_NOT_STICKY;}
        ResultReceiver ready=i.getParcelableExtra("ready");
        if(session!=null){if(ready!=null)ready.send(1,Bundle.EMPTY);return START_NOT_STICKY;}
        if(stopping||requested==null||!eligible(this)||!CallSessionManager.valid(this,requested)||!CallSession.verified(this)){
            if(ready!=null)ready.send(0,Bundle.EMPTY);finishSession();return START_NOT_STICKY;
        }
        episode=requested;DiagnosticsManager.set(this,"overlay","Service started");
        try{
            NotificationManager notifications=getSystemService(NotificationManager.class);
            notifications.createNotificationChannel(new NotificationChannel("active-call-assistant","Active incoming-call assistant",NotificationManager.IMPORTANCE_LOW));
            Intent stop=new Intent(this,CallOverlayService.class).setAction("STOP").putExtra("episode",episode);
            PendingIntent dismiss=PendingIntent.getService(this,41,stop,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            Notification notice=new NotificationCompat.Builder(this,"active-call-assistant").setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle("TEST".equals(CallSessionManager.source(this))?"Acasia · Test call overlay":"Acasia · Incoming call overlay").setContentText("Offline controls active during this call session").setOngoing(true).addAction(android.R.drawable.ic_menu_close_clear_cancel,"Dismiss",dismiss).build();
            startForeground(NOTICE,notice,ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            Context windowContext=createDisplayContext(getSystemService(android.hardware.display.DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY)).createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,null);
            Context themed=DynamicColors.wrapContextIfAvailable(new ContextThemeWrapper(windowContext,R.style.Theme_Acasia));
            windows=windowContext.getSystemService(WindowManager.class);
            MaterialCardView card=new MaterialCardView(themed){
                private boolean attached,seenVisible;
                @Override protected void onAttachedToWindow(){super.onAttachedToWindow();attached=true;}
                @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();if(attached&&!stopping){stopReason="window detached";finishSession();}}
                @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)seenVisible=true;else if(attached&&seenVisible&&!stopping){stopReason="window hidden";finishSession();}}
            };
            card.setRadius(dp(24));card.setCardElevation(dp(8));
            session=new CallSession(themed,"TEST".equals(CallSessionManager.source(this))?"Demo caller":null,this::finishSession);
            card.addView(session.view());panel=card;
            android.graphics.Rect bounds=windows.getCurrentWindowMetrics().getBounds();
            WindowManager.LayoutParams lp=new WindowManager.LayoutParams(Math.min(bounds.width()-dp(24),dp(440)),WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,PixelFormat.TRANSLUCENT);
            lp.setTitle("Acasia call overlay");lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.y=bounds.height()/4;
            windows.addView(panel,lp);
            appOps=getSystemService(AppOpsManager.class);appOps.startWatchingMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,getPackageName(),overlayPermission);
            panel.post(()->{
                if(stopping||panel==null)return;
                if(!panel.isAttachedToWindow()||!panel.isShown()||!CallSession.verified(this)){stopReason="window not ready or call invalid";if(ready!=null)ready.send(0,Bundle.EMPTY);finishSession();return;}
                session.start();if(!stopping)DiagnosticsManager.set(this,"overlay","Visible; session active");
                if(ready!=null)ready.send(1,Bundle.EMPTY);
            });
        }catch(RuntimeException e){
            stopReason="Android refused overlay: "+e.getClass().getSimpleName();DiagnosticsManager.set(this,"error",stopReason);
            if(ready!=null)ready.send(0,Bundle.EMPTY);
            finishSession();
        }
        return START_NOT_STICKY;
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private void finishSession(){
        if(stopping)return;stopping=true;DiagnosticsManager.set(this,"overlay","Stopped: "+stopReason);
        if(session!=null){CallSession old=session;session=null;old.dispose();}
        if(panel!=null){View old=panel;panel=null;try{windows.removeViewImmediate(old);}catch(RuntimeException ignored){}}
        if(appOps!=null){try{appOps.stopWatchingMode(overlayPermission);}catch(RuntimeException ignored){}appOps=null;}
        stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onTaskRemoved(Intent rootIntent){stopReason="task removed";finishSession();}
    @Override public void onDestroy(){finishSession();super.onDestroy();}
}
