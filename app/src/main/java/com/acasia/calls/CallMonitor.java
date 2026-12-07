package com.acasia.calls;
interface CallMonitor extends AutoCloseable {
    boolean ringing();
    boolean start(Runnable ended);
    void close();
}
