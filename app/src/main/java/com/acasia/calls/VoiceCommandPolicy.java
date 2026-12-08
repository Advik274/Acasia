package com.acasia.calls;

import java.util.List;

/** Exact configured phrases, optional call-only wake prefix and explicit rejection reasons. */
final class VoiceCommandPolicy {
    enum Reason { ACCEPTED, CONFIRM, EMPTY, WAKE_REQUIRED, NOT_COMMAND, LOW_CONFIDENCE, INVALID_CONFIDENCE, AMBIGUOUS }
    static final class Decision {
        final String action;
        final Reason reason;
        Decision(String action,Reason reason){this.action=action;this.reason=reason;}
    }
    private static final String[] WAKE={"acasia ","acacia ","akasia ","अकासिया ","अकाशिया "};
    static String stripWake(String s){for(String prefix:WAKE)if(s.startsWith(prefix))return s.substring(prefix.length()).trim();return s;}
    static boolean hasWake(String s){return !stripWake(s).equals(s);}
    static Decision evaluate(List<String> results,float[] scores,String[] aliases,boolean requireWake){
        return evaluate(results,scores,aliases,requireWake,0);
    }
    static Decision evaluate(List<String> results,float[] scores,String[] aliases,boolean requireWake,int wordQuality){
        if(results==null||results.isEmpty())return new Decision("NONE",Reason.EMPTY);
        String phrase=Commands.normalize(results.get(0));boolean wake=hasWake(phrase);
        if(requireWake&&!wake)return new Decision("NONE",Reason.WAKE_REQUIRED);
        String action=Commands.parse(stripWake(phrase),aliases);
        if("NONE".equals(action))return new Decision("NONE",Reason.NOT_COMMAND);
        float score=scores==null||scores.length==0?-1:scores[0];
        if(!Float.isFinite(score)||score>1||(score<0&&score!=-1))return new Decision("NONE",Reason.INVALID_CONFIDENCE);
        // Some recognizers return zero placeholders for every hypothesis. Require a matching repeat.
        boolean zeroVector=wordQuality==0&&scores!=null&&scores.length>=results.size();
        if(zeroVector)for(float value:scores)if(value!=0){zeroVector=false;break;}
        if(zeroVector)score=-1;
        boolean strongWords=wordQuality>=4&&wordQuality<=5;
        if((wordQuality>0&&wordQuality<4)||(score>=0&&score<.65f&&!strongWords))return new Decision("NONE",Reason.LOW_CONFIDENCE);
        for(int i=1;i<results.size();i++){
            String alternative=Commands.normalize(results.get(i));if(requireWake&&!hasWake(alternative))continue;
            String other=Commands.parse(stripWake(alternative),aliases);
            if("NONE".equals(other)||other.equals(action))continue;
            if(strongWords)return new Decision("NONE",Reason.AMBIGUOUS);
            float otherScore=!zeroVector&&scores!=null&&i<scores.length?scores[i]:-1;
            if(!Float.isFinite(otherScore)||otherScore>1||otherScore<0 || score<0 || (otherScore>=.65f&&score-otherScore<.15f))return new Decision("NONE",Reason.AMBIGUOUS);
        }
        // Missing model confidence is not permission to act on a single uncertain utterance.
        if(score<0&&!strongWords)return new Decision(action,Reason.CONFIRM);
        return new Decision(action,Reason.ACCEPTED);
    }
    static String message(Reason reason){
        switch(reason){
            case WAKE_REQUIRED:return "Say Acasia, followed by your command.";
            case NOT_COMMAND:return "No exact configured command heard. Try Answer or utha le.";
            case LOW_CONFIDENCE:return "Speech confidence too low; no action taken.";
            case INVALID_CONFIDENCE:return "Recognizer confidence unavailable; repeat when prompted or use a button.";
            case AMBIGUOUS:return "Conflicting call commands heard; no action taken.";
            default:return "No command heard. Try again or use a button.";
        }
    }
}
