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
    @Test public void lowAndInvalidScoresNeverGetConfirmation(){assertEquals("NONE",decide("Acasia answer",new float[]{.2f}).action);assertEquals("NONE",decide("Acasia answer",new float[]{Float.NaN}).action);assertEquals("NONE",decide("Acasia answer",new float[]{2}).action);}
    @Test public void unknownScoreRequiresWakeAndConfirmation(){assertEquals(VoiceCommandPolicy.Reason.CONFIRM,decide("Acasia answer",null).reason);assertEquals(VoiceCommandPolicy.Reason.CONFIRM,decide("Acasia answer",new float[]{-1}).reason);assertEquals("NONE",VoiceCommandPolicy.evaluate(Arrays.asList("answer"),null,Commands.DEFAULTS,false).action);}
    @Test public void missingExtraScoresDoNotInvalidateGoodTopResult(){assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,VoiceCommandPolicy.evaluate(Arrays.asList("Acasia answer","Acasia pick up"),new float[]{.95f},Commands.DEFAULTS,true).reason);}
    @Test public void closeConflictingAlternativesReject(){assertEquals(VoiceCommandPolicy.Reason.AMBIGUOUS,VoiceCommandPolicy.evaluate(Arrays.asList("Acasia answer","Acasia reject"),new float[]{.9f,.8f},Commands.DEFAULTS,true).reason);}
    @Test public void clearlyLowerAlternativeDoesNotVetoTop(){assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,VoiceCommandPolicy.evaluate(Arrays.asList("Acasia answer","Acasia reject"),new float[]{.95f,.66f},Commands.DEFAULTS,true).reason);}
    @Test public void missingScoreNeedsTwoIndependentUtterances(){VoiceConfirmation c=new VoiceConfirmation();assertEquals(VoiceConfirmation.Outcome.CONFIRM,c.accept(decide("Acasia answer",null),1,18000));assertEquals(VoiceConfirmation.Outcome.EXECUTE,c.accept(decide("Acasia answer",null),2000,18000));}
    @Test public void differentOrLateConfirmationDoesNotExecute(){VoiceConfirmation c=new VoiceConfirmation();c.accept(decide("Acasia answer",null),1,18000);assertEquals(VoiceConfirmation.Outcome.REJECT,c.accept(decide("Acasia reject",null),2000,18000));c=new VoiceConfirmation();c.accept(decide("Acasia answer",null),1,18000);assertEquals(VoiceConfirmation.Outcome.REJECT,c.accept(decide("Acasia answer",null),8000,18000));}
    @Test public void canceledConfirmationCannotLoop(){VoiceConfirmation c=new VoiceConfirmation();c.accept(decide("Acasia answer",null),1,18000);c.cancel();assertEquals(VoiceConfirmation.Outcome.REJECT,c.accept(decide("Acasia answer",null),2000,18000));}
}
