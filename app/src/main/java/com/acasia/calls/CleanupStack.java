package com.acasia.calls;
import java.util.ArrayDeque;
/** Releases every owned resource exactly once, even when another release fails. */
final class CleanupStack implements AutoCloseable {
    private final ArrayDeque<Runnable> tasks=new ArrayDeque<>();
    private boolean closed;
    void add(Runnable task){if(closed)task.run();else tasks.push(task);}
    public void close(){if(closed)return;closed=true;while(!tasks.isEmpty()){try{tasks.pop().run();}catch(RuntimeException ignored){}}}
}
