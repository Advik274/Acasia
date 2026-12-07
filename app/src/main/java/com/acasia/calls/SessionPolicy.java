package com.acasia.calls;

/** A call episode can acquire capture and execution only once, even after dismissal. */
public final class SessionPolicy {
    public enum State { IDLE, RINGING, ANNOUNCING, LISTENING, EXECUTING, CLEANUP }
    private String episode;
    private boolean opened, executed;
    private State state = State.IDLE;
    public boolean offer(String id) {
        if (id.equals(episode)) return false;
        if (episode != null) return false;
        episode = id; opened = false; executed = false; state = State.RINGING; return true;
    }
    public boolean open(String id) {
        if (!id.equals(episode) || opened || state != State.RINGING) return false;
        opened = true; return true;
    }
    public boolean execute(String id) {
        if (!id.equals(episode) || executed || state == State.CLEANUP || state == State.IDLE) return false;
        executed = true; state = State.EXECUTING; return true;
    }
    public void state(State next) { if (episode != null && state != State.CLEANUP && state != State.EXECUTING) state = next; }
    public void cleanup() { if (episode != null) state = State.CLEANUP; }
    public void ended() { cleanup(); episode = null; state = State.IDLE; }
    public State state() { return state; }
}
