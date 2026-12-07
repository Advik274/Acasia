package com.acasia.calls;

/** Pure fail-closed session policy; monitor supplies verified single-subscription ringing. */
final class CallGate {
    static boolean allows(boolean ringing, boolean visible, boolean closed, long now, long deadline) {
        return ringing && visible && !closed && now < deadline;
    }
}
