package com.acasia.calls;

/** Pure policy: one ringing subscription and no connected/unknown subscription. */
public final class CallPolicy {
    private CallPolicy() {}
    public static int ringingIndex(int[] states) {
        int selected = -1;
        for (int i = 0; i < states.length; i++) {
            if (states[i] == 1) { if (selected != -1) return -1; selected = i; }
            else if (states[i] != 0) return -1;
        }
        return selected;
    }
    public static boolean whatsapp(String pkg, boolean callCategory, boolean callStyle, int type) {
        return ("com.whatsapp".equals(pkg) || "com.whatsapp.w4b".equals(pkg)) && callCategory && callStyle && type == 1;
    }
    public static String route(String mode, String action, boolean nativeAvailable) {
        if ("TASKER".equals(mode)) return "TASKER";
        if (nativeAvailable) return "NATIVE";
        return "HYBRID".equals(mode) ? "TASKER" : "UNSUPPORTED";
    }
}
