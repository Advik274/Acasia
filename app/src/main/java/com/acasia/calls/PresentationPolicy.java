package com.acasia.calls;

/** Presentation ownership must survive unrelated Activity pauses only for service overlays. */
final class PresentationPolicy {
    static boolean overlay(boolean displayPermission, boolean microphonePermission) {
        return displayPermission && microphonePermission;
    }
    static boolean stopOnActivityPause(boolean serviceOwned) { return !serviceOwned; }
    static String actionTarget(String source) {
        if ("TEST".equals(source)) return "SIMULATION";
        if ("CELLULAR".equals(source)) return "CELLULAR";
        if ("WHATSAPP".equals(source)) return "WHATSAPP";
        return "NONE";
    }
}
