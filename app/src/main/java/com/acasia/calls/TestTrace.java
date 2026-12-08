package com.acasia.calls;
import java.util.*;

/** Lab-only transcript in RAM. Never persisted, logged or used to dispatch a real call. */
final class TestTrace {
    static String heard="Your words will appear here",matched="No command yet",performed="No action performed",detail="Microphone off";
    private static boolean enabled;private static final Set<Runnable> observers=new HashSet<>();
    static void open(Runnable observer){enabled=true;observers.add(observer);}
    static void close(Runnable observer){observers.remove(observer);enabled=false;clear();}
    static void clear(){heard="Your words will appear here";matched="No command yet";performed="No action performed";detail="Microphone off";changed();}
    static void heard(String text,boolean partial){if(!enabled)return;heard=text==null||text.isBlank()?"No speech recognized":text.substring(0,Math.min(300,text.length()));detail=partial?"Listening · interim text":"Recognized on device";changed();}
    static void decision(String action,String reason){if(!enabled)return;matched="NONE".equals(action)?"No matching command":action;detail=reason;changed();}
    static void performed(String action){if(!enabled)return;performed="Simulated "+action+" · no real call changed";changed();}
    static void status(String value){if(!enabled)return;detail=value;changed();}
    private static void changed(){for(Runnable observer:new ArrayList<>(observers))observer.run();}
}
