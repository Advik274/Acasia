package com.acasia.calls;

/** At most one extra confirmation turn, within the existing incoming-session deadline. */
final class VoiceConfirmation {
    enum Outcome { EXECUTE, CONFIRM, REJECT }
    private String pending="NONE";
    private long until;
    private boolean used;
    Outcome accept(VoiceCommandPolicy.Decision decision,long now,long sessionDeadline){
        if(!"NONE".equals(pending)){
            String expected=pending;pending="NONE";
            return now<until&&now<sessionDeadline&&expected.equals(decision.action)&&(decision.reason==VoiceCommandPolicy.Reason.ACCEPTED||decision.reason==VoiceCommandPolicy.Reason.CONFIRM)?Outcome.EXECUTE:Outcome.REJECT;
        }
        if(decision.reason==VoiceCommandPolicy.Reason.ACCEPTED)return Outcome.EXECUTE;
        if(decision.reason==VoiceCommandPolicy.Reason.CONFIRM&&!used&&sessionDeadline-now>1500){used=true;pending=decision.action;until=Math.min(sessionDeadline,now+7000);return Outcome.CONFIRM;}
        return Outcome.REJECT;
    }
    boolean awaiting(){return !"NONE".equals(pending);}
    void cancel(){pending="NONE";}
    void reset(){cancel();used=false;}
}
