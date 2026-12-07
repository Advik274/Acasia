package com.acasia.calls;

import org.junit.Test;
import static org.junit.Assert.*;

public class PresentationTest {
    @Test public void overlayRequiresBothPermissions(){
        assertTrue(PresentationPolicy.overlay(true,true));
        assertFalse(PresentationPolicy.overlay(true,false));
        assertFalse(PresentationPolicy.overlay(false,true));
        assertFalse(PresentationPolicy.overlay(false,false));
    }
    @Test public void changingAppsDoesNotEndServiceOwnedOverlay(){
        assertFalse(PresentationPolicy.stopOnActivityPause(true));
        assertTrue(PresentationPolicy.stopOnActivityPause(false));
    }
    @Test public void testsNeverRouteToRealCallActions(){
        assertEquals("SIMULATION",PresentationPolicy.actionTarget("TEST"));
        assertEquals("CELLULAR",PresentationPolicy.actionTarget("CELLULAR"));
        assertEquals("WHATSAPP",PresentationPolicy.actionTarget("WHATSAPP"));
        assertEquals("NONE",PresentationPolicy.actionTarget("unexpected"));
    }
    @Test public void noMatchIsNotReportedAsMissingOfflineModel(){
        assertTrue(SpeechFeedback.message(7).contains("Didn't catch"));
        assertFalse(SpeechFeedback.message(7).contains("not installed"));
        assertTrue(SpeechFeedback.message(13).contains("not installed"));
    }
    @Test public void onlyTransientErrorsOfferManualRetry(){
        assertTrue(SpeechFeedback.retryable(7));
        assertTrue(SpeechFeedback.retryable(6));
        assertFalse(SpeechFeedback.retryable(9));
        assertFalse(SpeechFeedback.retryable(13));
    }
}
