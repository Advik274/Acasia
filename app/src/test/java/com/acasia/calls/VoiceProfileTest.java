package com.acasia.calls;

import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class VoiceProfileTest {
    private float[] voice(int index){float[] v=new float[192];v[index]=1;return v;}
    @Test public void sameVoiceDirectionMatchesDespiteScale(){float[] a=voice(0),b=voice(0);b[0]=14;assertTrue(VoiceProfilePolicy.matches(a,b));}
    @Test public void differentDirectionIsRejected(){assertFalse(VoiceProfilePolicy.matches(voice(0),voice(1)));}
    @Test public void missingAndInvalidEmbeddingsFailClosed(){assertFalse(VoiceProfilePolicy.matches(null,voice(0)));float[] bad=voice(0);bad[10]=Float.NaN;assertFalse(VoiceProfilePolicy.matches(bad,voice(0)));assertNull(VoiceProfilePolicy.normalize(new float[192]));assertNull(VoiceProfilePolicy.normalize(new float[10000]));}
    @Test public void modelDimensionMismatchFailsClosed(){assertFalse(VoiceProfilePolicy.matches(voice(0),new float[256]));}
    @Test public void consistentEnrollmentProducesNormalizedProfile(){float[] p=VoiceProfilePolicy.average(Arrays.asList(voice(0),voice(0),voice(0)));assertNotNull(p);assertTrue(VoiceProfilePolicy.matches(p,voice(0)));}
    @Test public void mixedSpeakersCannotCreateProfile(){assertNull(VoiceProfilePolicy.average(Arrays.asList(voice(0),voice(0),voice(1))));}
    @Test public void incompleteEnrollmentCannotCreateProfile(){assertNull(VoiceProfilePolicy.average(Arrays.asList(voice(0),voice(0))));}
    @Test public void rawBuffersAreNotMutatedByNormalization(){float[] v=voice(0);v[0]=4;VoiceProfilePolicy.normalize(v);assertEquals(4,v[0],0);}
    @Test public void silenceClippingAndVeryShortSamplesAreRejected(){assertFalse(VoiceProfilePolicy.usableAudio(new float[64000]));float[] loud=new float[64000];Arrays.fill(loud,1);assertFalse(VoiceProfilePolicy.usableAudio(loud));assertFalse(VoiceProfilePolicy.usableAudio(new float[200]));}
    @Test public void usableAmplitudePassesWithoutClaimingSpeechIdentity(){float[] wave=new float[64000];for(int i=0;i<wave.length;i++)wave[i]=(float)(.1*Math.sin(i*.1));assertTrue(VoiceProfilePolicy.usableAudio(wave));}
    @Test public void softAudibleSpeechIsNotRejectedByOldEnergyFloor(){float[] wave=new float[16000*3];for(int i=0;i<wave.length;i++)wave[i]=(float)(.008*Math.sin(i*.1));assertTrue(VoiceProfilePolicy.usableAudio(wave));}
    @Test public void eightSecondEnrollmentIsAllowed(){float[] wave=new float[16000*8];for(int i=0;i<wave.length;i++)wave[i]=(float)(.04*Math.sin(i*.1));assertTrue(VoiceProfilePolicy.usableAudio(wave));}
    @Test public void missingVoiceDetectionPreservesWholeUtterance(){assertEquals(64000,VoiceProfilePolicy.recognitionEnd(64000,0));assertEquals(16640,VoiceProfilePolicy.recognitionEnd(64000,16000));assertEquals(64000,VoiceProfilePolicy.recognitionEnd(64000,63999));}
    @Test public void qualityFeedbackDistinguishesClippingAndQuiet(){float[] clipped=new float[32000];Arrays.fill(clipped,1);assertTrue(VoiceProfilePolicy.enrollmentProblem(clipped).contains("clipping"));assertTrue(VoiceProfilePolicy.enrollmentProblem(new float[32000]).contains("audible speech"));}
}
