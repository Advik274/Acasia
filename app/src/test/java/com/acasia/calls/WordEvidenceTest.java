package com.acasia.calls;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class WordEvidenceTest {
    @Test public void highWordEvidenceCanReplaceUnavailableWholeUtteranceQuality(){int q=WordEvidencePolicy.level("answer",Arrays.asList("Answer","purple","pineapple"),new int[]{5,1,1});assertEquals(5,q);assertEquals("ANSWER",VoiceCommandPolicy.evaluate(Arrays.asList("answer"),new float[]{0},Commands.DEFAULTS,false,q).action);}
    @Test public void lowWordEvidenceDoesNotPassEvenWithHighOverallScore(){assertEquals("NONE",VoiceCommandPolicy.evaluate(Arrays.asList("answer"),new float[]{.99f},Commands.DEFAULTS,false,1).action);}
    @Test public void differentWordsCannotSupplyConfidenceForTheCommand(){assertEquals(0,WordEvidencePolicy.level("answer",Arrays.asList("decline"),new int[]{5}));}
    @Test public void confidenceMustCoverTheWholeMultiwordPhrase(){assertEquals(1,WordEvidencePolicy.level("utha le",Arrays.asList("utha","le"),new int[]{5,1}));assertEquals(0,WordEvidencePolicy.level("utha le",Arrays.asList("utha"),new int[]{5}));}
    @Test public void invalidLevelsDoNotBecomeStrongEvidence(){assertEquals(0,WordEvidencePolicy.level("answer",Arrays.asList("answer"),new int[]{9}));assertEquals(0,WordEvidencePolicy.level("answer",Arrays.asList("answer"),new int[]{0}));}
    @Test public void conflictingAlternativesStillRejectStrongWords(){assertEquals(VoiceCommandPolicy.Reason.AMBIGUOUS,VoiceCommandPolicy.evaluate(Arrays.asList("answer","decline"),new float[]{0,0},Commands.DEFAULTS,false,5).reason);}
    @Test public void corruptOverallScoresAreNotRescued(){assertEquals("NONE",VoiceCommandPolicy.evaluate(Arrays.asList("answer"),new float[]{Float.NaN},Commands.DEFAULTS,false,5).action);}
}
