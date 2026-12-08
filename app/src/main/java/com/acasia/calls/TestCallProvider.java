package com.acasia.calls;

import android.content.Context;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.Set;

/** Explicitly initiated sandbox. Never invokes Telecom, Tasker or notification actions. */
final class TestCallProvider {
    private static boolean ringing, microphone, profileMode;
    private static String outcome = "No test running";
    private static final Set<Runnable> listeners = new HashSet<>();
    private static final Set<Runnable> observers = new HashSet<>();
    static void watch(Runnable observer){observers.add(observer);}
    static void unwatch(Runnable observer){observers.remove(observer);}
    private static void changed(){for(Runnable observer:new ArrayList<>(observers))observer.run();}
    static boolean start(Context c, boolean withMicrophone) {
        CallSessionManager.reconcile(c,false);
        if (!CallSessionManager.id(c).isEmpty() && !"TEST".equals(CallSessionManager.source(c))) return false;
        for (int state : CellularCallProvider.snapshot(c).states) if (state != 0) return false;
        end(c, "Previous test ended");
        ringing = true; microphone = withMicrophone; outcome = "Simulated incoming call";
        if (!CallSessionManager.prepare(c, "TEST")) { ringing=false; return false; }
        DiagnosticsManager.set(c,"event","TEST incoming call; real call controls disabled");changed();
        return true;
    }
    static boolean ringing() { return ringing; }
    static boolean available(Context c,String action){String route=CallPolicy.route(SettingsRepository.mode(c),action,"ANSWER".equals(action)||"DECLINE".equals(action));return "NATIVE".equals(route)||"TASKER".equals(route)&&TaskerBridge.installed(c);}
    static boolean microphone() { return microphone; }
    static void useProfile(){profileMode=true;}
    static boolean profileMode(){return profileMode;}
    static String outcome() { return outcome; }
    static void end(Context c, String reason) {
        ringing = false; microphone = false; profileMode=false; outcome = reason;
        for (Runnable listener : new ArrayList<>(listeners)) listener.run();
        CallSessionManager.ended(c, "TEST");changed();
    }
    static String execute(Context c, String action) {
        if (!ringing) return "Test already ended";
        String result = "Simulated " + action + " · no real call action sent";
        TestTrace.performed(action);
        end(c, result); return result;
    }
    static CallMonitor monitor() {
        return new CallMonitor() {
            Runnable listener;
            public boolean ringing() { return TestCallProvider.ringing(); }
            public boolean start(Runnable ended) { listener=ended; listeners.add(ended); return ringing(); }
            public void close() { if(listener!=null)listeners.remove(listener); listener=null; }
        };
    }
}
