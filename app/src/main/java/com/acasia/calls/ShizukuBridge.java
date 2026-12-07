package com.acasia.calls;

import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.widget.Toast;
import rikka.shizuku.Shizuku;
import java.util.function.IntConsumer;

/** Optional user-authorized, one-shot bridge. No persistent shell daemon or general command API. */
final class ShizukuBridge {
    private static boolean busy;
    static boolean available(){try{return Shizuku.pingBinder()&&Shizuku.checkSelfPermission()==PackageManager.PERMISSION_GRANTED;}catch(RuntimeException e){return false;}}
    static String status(){try{return !Shizuku.pingBinder()?"Not running / binder unavailable":available()?"Authorized (UID "+Shizuku.getUid()+")":"Running; authorize Acasia";}catch(RuntimeException e){return "Unavailable";}}
    static void request(Context c){
        try{if(!Shizuku.pingBinder()){Toast.makeText(c,"Start Shizuku, then return to Acasia",Toast.LENGTH_LONG).show();return;}Shizuku.requestPermission(42);}
        catch(RuntimeException e){Toast.makeText(c,"Shizuku authorization unavailable",Toast.LENGTH_LONG).show();}
    }
    interface Operation {int run(IPrivilegedBridge remote)throws RemoteException;}
    private static void call(Context context,Operation operation,IntConsumer result){
        Context c=context.getApplicationContext();
        if(!available()||busy){result.accept(-1);return;}
        busy=true;Handler main=new Handler(Looper.getMainLooper());
        Shizuku.UserServiceArgs args=new Shizuku.UserServiceArgs(new ComponentName(c,PrivilegedCallBridge.class)).tag("acasia-fixed-call-bridge").version(6).daemon(false).processNameSuffix("call_shell").debuggable(false);
        class Binding implements ServiceConnection {
            boolean finished;
            final Runnable timeout=()->finish(-2);
            void finish(int code){if(finished)return;finished=true;main.removeCallbacks(timeout);busy=false;try{Shizuku.unbindUserService(args,this,true);}catch(RuntimeException ignored){}result.accept(code);}
            public void onServiceConnected(ComponentName name,IBinder binder){
                main.removeCallbacks(timeout);main.postDelayed(timeout,30000);
                new Thread(()->{int code;try{code=operation.run(IPrivilegedBridge.Stub.asInterface(binder));}catch(Exception e){code=-1;}int value=code;main.post(()->finish(value));},"acasia-one-shot-shizuku").start();
            }
            public void onServiceDisconnected(ComponentName name){finish(-1);}
        }
        Binding connection=new Binding();
        // Timeout covers binding; each fixed remote operation has its own bounded process wait.
        try{Shizuku.bindUserService(args,connection);main.postDelayed(connection.timeout,8000);}
        catch(RuntimeException e){busy=false;result.accept(-1);}
    }
    static void grant(Context c){call(c,IPrivilegedBridge::grantCallPermissions,code->{DiagnosticsManager.set(c,"shizuku",code==0?"Required Acasia permissions granted":"Permission setup returned "+code);Toast.makeText(c,code==0?"Acasia permissions granted":"Permission setup incomplete; check diagnostics",Toast.LENGTH_LONG).show();});}
    static boolean launch(Context c,String episode,Runnable fallback){
        if(!available()||!Config.prefs(c).getBoolean("shizuku_launch",true)||busy)return false;
        call(c,remote->CallSessionManager.valid(c,episode)&&CallSession.verified(c)?remote.launchCallPanel(episode):-3,code->{DiagnosticsManager.set(c,"shizuku",code==0?"Call panel launch requested":"Call panel launch refused: "+code);if(code!=0&&CallSessionManager.valid(c,episode))fallback.run();});
        return true;
    }
}
