package com.acasia.calls;

import android.content.Context;
import android.os.Binder;
import java.util.concurrent.TimeUnit;

/** Shizuku UserService: fixed own-package operations, no arbitrary shell execution API. */
public final class PrivilegedCallBridge extends IPrivilegedBridge.Stub {
    private final int appUid;
    public PrivilegedCallBridge(Context context){appUid=context.getApplicationInfo().uid;}
    private void enforceCaller(){if(Binder.getCallingUid()!=appUid)throw new SecurityException("Caller is not Acasia");}
    private int user(){return appUid/100000;}
    private int run(String...args){
        try{
            Process p=new ProcessBuilder(args).redirectErrorStream(true).start();
            if(!p.waitFor(5,TimeUnit.SECONDS)){p.destroyForcibly();return -2;}
            p.getInputStream().close();return p.exitValue();
        }catch(Exception e){return -1;}
    }
    public int launchCallPanel(String episode){
        enforceCaller();if(episode==null||!episode.matches("[a-f0-9-]{36}"))return -3;
        return run("/system/bin/am","start","--user",Integer.toString(user()),"-n","com.acasia.calls/.LockedCallActivity","-a","com.acasia.calls.NATIVE","--es","episode",episode,"-f","0x10000000");
    }
    public int grantCallPermissions(){
        enforceCaller();int failures=0;
        for(String permission:new String[]{"android.permission.READ_PHONE_STATE","android.permission.ANSWER_PHONE_CALLS","android.permission.RECORD_AUDIO","android.permission.POST_NOTIFICATIONS"}){
            if(run("/system/bin/pm","grant","--user",Integer.toString(user()),"com.acasia.calls",permission)!=0)failures++;
        }
        if(run("/system/bin/cmd","appops","set","--user",Integer.toString(user()),"com.acasia.calls","SYSTEM_ALERT_WINDOW","allow")!=0)failures++;
        return failures;
    }
    public void destroy(){System.exit(0);}
}
