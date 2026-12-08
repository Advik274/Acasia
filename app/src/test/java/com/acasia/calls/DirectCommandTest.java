package com.acasia.calls;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class DirectCommandTest {
    @Test public void directEnglishHinglishAndHindiNeedNoWake(){for(String phrase:new String[]{"Answer","utha le","उठा ले","call kaat do","कॉल काट दो"})assertNotEquals(phrase,"NONE",VoiceCommandPolicy.evaluate(Arrays.asList(phrase),new float[]{.9f},Commands.DEFAULTS,false).action);}
    @Test public void negationAndEmbeddedWordsAreIgnored(){for(String phrase:new String[]{"don't answer","do not answer","please tell him to answer","answer the question","utha le mat","answer decline"})assertEquals(phrase,"NONE",VoiceCommandPolicy.evaluate(Arrays.asList(phrase),new float[]{.99f},Commands.DEFAULTS,false).action);}
    @Test public void directUnscoredCommandRequiresOneMatchingRepeat(){VoiceConfirmation c=new VoiceConfirmation();VoiceCommandPolicy.Decision d=VoiceCommandPolicy.evaluate(Arrays.asList("utha le"),null,Commands.DEFAULTS,false);assertEquals(VoiceConfirmation.Outcome.CONFIRM,c.accept(d,0,15000));assertEquals(VoiceConfirmation.Outcome.EXECUTE,c.accept(d,2000,15000));}
    @Test public void sourceProofMissingOrWrongRandomMarkerFailsClosed(){assertFalse(SpeechSourcePolicy.extract(Arrays.asList(new SpeechSourcePolicy.Part(Arrays.asList("answer"),null)),0).verified());assertFalse(SpeechSourcePolicy.extract(Arrays.asList(new SpeechSourcePolicy.Part(Arrays.asList("answer silver watermelon"),null)),0).verified());}
    @Test public void sourceProofIsRemovedWithoutChangingDirectCommand(){SpeechSourcePolicy.Result r=SpeechSourcePolicy.extract(Arrays.asList(new SpeechSourcePolicy.Part(Arrays.asList("Answer, purple pineapple."),new float[]{.9f})),0);assertTrue(r.verified());assertEquals("answer",r.text.get(0));assertEquals(.9f,r.confidences()[0],0);}
    @Test public void hindiSourceAndCommandRemainHindi(){SpeechSourcePolicy.Result r=SpeechSourcePolicy.extract(Arrays.asList(new SpeechSourcePolicy.Part(Arrays.asList("उठा ले ऑरेंज चॉकलेट"),null)),2);assertTrue(r.verified());assertEquals("उठा ले",r.text.get(0));assertEquals(-1,r.confidences()[0],0);}
    @Test public void sourceMarkerAloneCannotBecomeCallCommand(){SpeechSourcePolicy.Result r=SpeechSourcePolicy.extract(Arrays.asList(new SpeechSourcePolicy.Part(Arrays.asList("purple pineapple"),null)),0);assertEquals("",r.text.get(0));assertEquals("NONE",VoiceCommandPolicy.evaluate(r.text,r.confidences(),Commands.DEFAULTS,false).action);}
    @Test public void splitSegmentsPreserveExtraWordsAndAlternatives(){SpeechSourcePolicy.Result r=SpeechSourcePolicy.extract(Arrays.asList(new SpeechSourcePolicy.Part(Arrays.asList("do not answer"),null),new SpeechSourcePolicy.Part(Arrays.asList("purple pineapple"),null)),0);assertEquals("do not answer",r.text.get(0));assertEquals("NONE",VoiceCommandPolicy.evaluate(r.text,r.confidences(),Commands.DEFAULTS,false).action);}
    @Test public void conflictingDirectHypothesesAreRejected(){SpeechSourcePolicy.Result r=SpeechSourcePolicy.extract(Arrays.asList(new SpeechSourcePolicy.Part(Arrays.asList("answer purple pineapple","decline purple pineapple"),new float[]{.9f,.85f})),0);assertEquals(VoiceCommandPolicy.Reason.AMBIGUOUS,VoiceCommandPolicy.evaluate(r.text,r.confidences(),Commands.DEFAULTS,false).reason);}
    @Test public void invalidSourceConfidenceDoesNotBecomeARepeat(){assertFalse(SpeechSourcePolicy.extract(Arrays.asList(new SpeechSourcePolicy.Part(Arrays.asList("answer purple pineapple"),new float[]{Float.NaN})),0).verified());}
}
