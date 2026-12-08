package com.acasia.calls;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.UUID;

public class TraceHistoryTest {
    @Test public void roundtripPreservesAttemptTimingDecisionAndActionOrigin(){TraceHistory h=new TraceHistory();String id=UUID.randomUUID().toString();h.begin(id,"CELLULAR",123,1000);h.event(id,2,1450,TraceHistory.Stage.ACTION,"origin","VOICE","action","ANSWER","outcome","REQUESTED_UNVERIFIED");String report=TraceHistory.decode(h.encode()).report();assertTrue(report.contains("+450ms a2 ACTION"));assertTrue(report.contains("origin=VOICE"));assertTrue(report.contains("outcome=REQUESTED_UNVERIFIED"));}
    @Test public void unknownOrSpeechFieldsAreNeverPersisted(){TraceHistory h=new TraceHistory();String id=UUID.randomUUID().toString();h.begin(id,"TEST",0,0);h.event(id,1,1,TraceHistory.Stage.RECOGNITION,"transcript","SecretWords","caller","SecretName","reason","not safe words","engine","STANDARD");String report=TraceHistory.decode(h.encode()).report();assertFalse(report.contains("Secret"));assertFalse(report.contains("not safe"));assertTrue(report.contains("engine=STANDARD"));}
    @Test public void historyRetainsAtMostTwentyCallsAndNinetySixEventsEach(){TraceHistory h=new TraceHistory();String first="";for(int i=0;i<21;i++){String id=UUID.randomUUID().toString();if(i==0)first=id;h.begin(id,"TEST",i,0);for(int j=0;j<100;j++)h.event(id,j,j,TraceHistory.Stage.RETRY,"reason","NO_MATCH");}String report=TraceHistory.decode(h.encode()).report();assertFalse(report.contains(first));assertEquals(20,report.split("start_ms=",-1).length-1);assertEquals(20*96,report.split(" RETRY",-1).length-1);}
    @Test public void corruptHistoryFailsClosed(){assertEquals("No call traces yet.",TraceHistory.decode("not-base64").report());assertEquals("No call traces yet.",TraceHistory.decode(java.util.Base64.getEncoder().encodeToString(new byte[]{0,0,0,99})).report());}
    @Test public void aLateEventCannotRecreateClearedHistory(){TraceHistory h=new TraceHistory();h.event(UUID.randomUUID().toString(),1,1,TraceHistory.Stage.ACTION,"action","ANSWER");assertEquals("No call traces yet.",h.report());}
}
