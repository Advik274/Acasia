package com.acasia.calls;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.Arrays;

public class VoiceCommandPolicyTest {
    private VoiceCommandPolicy.Decision decide(String phrase,float[] score){return VoiceCommandPolicy.evaluate(Arrays.asList(phrase),score,Commands.DEFAULTS,true);}
    @Test public void ambientKeywordDoesNotAct(){assertEquals(VoiceCommandPolicy.Reason.WAKE_REQUIRED,decide("answer",new float[]{.99f}).reason);}
    @Test public void exactWakeCommandAccepts(){assertEquals("ANSWER",decide("Acasia, answer!",new float[]{.92f}).action);assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,decide("Acasia pick up",new float[]{.9f}).reason);}
    @Test public void hindiWakeAndCommandAccept(){assertEquals("DECLINE",decide("अकासिया फोन काट दो",new float[]{.9f}).action);}
    @Test public void chatterAndNegationAreRejected(){for(String phrase:new String[]{"Acasia don't answer","we should answer the phone","Acasia answer decline","Acasia tell him to answer"})assertEquals("NONE",decide(phrase,new float[]{.99f}).action);}
    @Test public void lowAndInvalidScoresRemainRejected(){assertEquals("NONE",decide("Acasia answer",new float[]{.2f}).action);assertEquals("NONE",decide("Acasia answer",new float[]{Float.NaN}).action);assertEquals("NONE",decide("Acasia answer",new float[]{2}).action);}
    @Test public void exactCommandsAcceptMissingConfidence(){assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,decide("Acasia answer",null).reason);assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,decide("Acasia answer",new float[]{-1}).reason);assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,VoiceCommandPolicy.evaluate(Arrays.asList("answer"),null,Commands.DEFAULTS,false).reason);}
    @Test public void missingExtraScoresDoNotInvalidateGoodTopResult(){assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,VoiceCommandPolicy.evaluate(Arrays.asList("Acasia answer","Acasia pick up"),new float[]{.95f},Commands.DEFAULTS,true).reason);}
    @Test public void closeConflictingAlternativesReject(){assertEquals(VoiceCommandPolicy.Reason.AMBIGUOUS,VoiceCommandPolicy.evaluate(Arrays.asList("Acasia answer","Acasia reject"),new float[]{.9f,.8f},Commands.DEFAULTS,true).reason);}
    @Test public void clearlyLowerAlternativeDoesNotVetoTop(){assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,VoiceCommandPolicy.evaluate(Arrays.asList("Acasia answer","Acasia reject"),new float[]{.95f,.66f},Commands.DEFAULTS,true).reason);}
    @Test public void zeroPlaceholderScoresAcceptOneExactUnambiguousCommand(){VoiceCommandPolicy.Decision d=VoiceCommandPolicy.evaluate(Arrays.asList("answer","pick up"),new float[]{0,0},Commands.DEFAULTS,false);assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,d.reason);assertEquals("ANSWER",d.action);}
    @Test public void zeroPlaceholderScoresDoNotResolveConflictingCommands(){assertEquals(VoiceCommandPolicy.Reason.AMBIGUOUS,VoiceCommandPolicy.evaluate(Arrays.asList("answer","decline"),new float[]{0,0},Commands.DEFAULTS,false).reason);}
    @Test public void actualLowScoresAndLowWordQualityRemainRejected(){assertEquals(VoiceCommandPolicy.Reason.LOW_CONFIDENCE,VoiceCommandPolicy.evaluate(Arrays.asList("answer"),new float[]{.1f},Commands.DEFAULTS,false).reason);assertEquals(VoiceCommandPolicy.Reason.LOW_CONFIDENCE,VoiceCommandPolicy.evaluate(Arrays.asList("answer"),new float[]{0},Commands.DEFAULTS,false,1).reason);assertEquals(VoiceCommandPolicy.Reason.LOW_CONFIDENCE,VoiceCommandPolicy.evaluate(Arrays.asList("answer","pick up"),new float[]{0,.1f},Commands.DEFAULTS,false).reason);}
    @Test public void absentConfidenceCannotResolveOppositeActions(){assertEquals(VoiceCommandPolicy.Reason.AMBIGUOUS,VoiceCommandPolicy.evaluate(Arrays.asList("answer","decline"),null,Commands.DEFAULTS,false).reason);}
    @Test public void absentConfidenceDoesNotTurnChatterIntoCommands(){for(String phrase:new String[]{"don't answer","please tell him to answer","answer decline"})assertEquals("NONE",VoiceCommandPolicy.evaluate(Arrays.asList(phrase),null,Commands.DEFAULTS,false).action);}
}
