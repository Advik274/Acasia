package com.acasia.calls;
import org.junit.Test;
import static org.junit.Assert.*;

public class TestTraceTest {
    @Test public void leavingTheLabClearsWordsAndActions(){Runnable observer=()->{};TestTrace.open(observer);TestTrace.heard("answer",false);TestTrace.decision("ANSWER","Accepted");TestTrace.performed("ANSWER");assertTrue(TestTrace.performed.startsWith("Simulated"));TestTrace.close(observer);assertEquals("Your words will appear here",TestTrace.heard);assertEquals("No action performed",TestTrace.performed);}
    @Test public void transcriptCollectionIsDisabledOutsideLab(){Runnable observer=()->{};TestTrace.open(observer);TestTrace.close(observer);TestTrace.heard("private words",false);assertEquals("Your words will appear here",TestTrace.heard);}
    @Test public void displayedTestSpeechHasAFixedBound(){Runnable observer=()->{};try{TestTrace.open(observer);TestTrace.heard("a".repeat(1000),false);assertEquals(300,TestTrace.heard.length());}finally{TestTrace.close(observer);}}
}
