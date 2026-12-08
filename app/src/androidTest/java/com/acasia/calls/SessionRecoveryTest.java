package com.acasia.calls;

import android.content.*;
import android.os.*;
import android.speech.*;
import android.view.*;
import android.widget.*;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import static org.junit.Assert.*;
import java.io.File;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Injected callbacks only: no real AudioRecord, ASR, incoming call or owner enrollment. */
public class SessionRecoveryTest {
    private Context isolated,themed;
    private final Handler main=new Handler(Looper.getMainLooper());
    private CallSession session;
    private LinearLayout view;
    private final CountDownLatch done=new CountDownLatch(1);
    private final AtomicInteger attempts=new AtomicInteger(),closed=new AtomicInteger();
    private final Runnable observer=()->{};
    private interface Script {void start(RecognitionListener listener,int attempt);}
    @Before public void setup(){
        Context target=InstrumentationRegistry.getInstrumentation().getTargetContext();
        isolated=new ContextWrapper(target){
            @Override public Context getApplicationContext(){return this;}
            @Override public android.content.SharedPreferences getSharedPreferences(String n,int mode){return super.getSharedPreferences("recovery-test-"+n,mode);}
            @Override public File getNoBackupFilesDir(){File dir=new File(getCacheDir(),"recovery-profile");dir.mkdirs();return dir;}
        };
        themed=new ContextThemeWrapper(isolated,R.style.Theme_Acasia);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            Config.prefs(isolated).edit().clear().commit();DiagnosticsManager.clear(isolated);VoiceProfileStore.delete(isolated);
            isolated.startActivity(new Intent(isolated,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT|Intent.FLAG_ACTIVITY_SINGLE_TOP));
        });
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
    }
    @After public void cleanup(){InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
        main.removeCallbacksAndMessages(null);if(session!=null)session.dispose();TestCallProvider.end(themed,"Injected test ended");TestTrace.close(observer);VoiceProfileStore.delete(isolated);DiagnosticsManager.clear(isolated);Config.prefs(isolated).edit().clear().commit();
    });}
    private Bundle result(String... phrases){Bundle b=new Bundle();b.putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION,new ArrayList<>(Arrays.asList(phrases)));float[] scores=new float[phrases.length];Arrays.fill(scores,.9f);b.putFloatArray(SpeechRecognizer.CONFIDENCE_SCORES,scores);b.putBoolean(ProfileSpeechEngine.SOURCE_VERIFIED,true);b.putBoolean(ProfileSpeechEngine.OWNER_VERIFIED,true);return b;}
    private void start(Script script,boolean owner,int timeout)throws Exception{
        if(owner){float[] embedding=new float[VoiceProfilePolicy.DIMENSION];embedding[0]=1;VoiceProfileStore.save(isolated,embedding);}
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            Config.prefs(themed).edit().putString("mode","NATIVE").putInt("timeout",timeout).putBoolean("owner_voice",owner).commit();TestTrace.open(observer);TestTrace.clear();assertTrue("Sandbox requires idle cellular state",TestCallProvider.start(themed,true));
            session=new CallSession(themed,"Synthetic",done::countDown,(context,listener,required)->{
                int number=attempts.incrementAndGet();assertEquals(owner,required);
                return new SpeechEngine(){public boolean suppliedAudio(){return owner;}public void start(Intent i){listener.onReadyForSpeech(new Bundle());script.start(listener,number);}public void close(){closed.incrementAndGet();}};
            });view=session.view();session.start();
        });
    }
    private void completed()throws Exception{boolean finished=done.await(35,TimeUnit.SECONDS);assertTrue("Session did not finish. Attempts="+attempts.get()+"\n"+DiagnosticsManager.report(isolated),finished);assertEquals("ANSWER",DiagnosticsManager.get(isolated,"command"));assertTrue(TestTrace.performed.startsWith("Simulated ANSWER"));assertEquals("Off",DiagnosticsManager.get(isolated,"microphone"));}
    @Test public void unsupportedNativeActionDoesNotConsumeLatchOrStopListening()throws Exception{
        start((listener,n)->main.postDelayed(()->listener.onResults(result(n==1?"silence":"answer")),30),false,10);completed();assertEquals(2,attempts.get());String report=DiagnosticsManager.report(isolated);assertTrue(report.contains("reason=UNSUPPORTED"));assertTrue(report.contains("origin=VOICE"));assertFalse(report.contains("action=SILENCE origin=VOICE outcome=LATCHED"));
    }
    @Test public void sourceFailureRetriesWithOwnerGateStillEnabled()throws Exception{
        start((listener,n)->main.postDelayed(()->{if(n==1)listener.onError(SpeechRecognizer.ERROR_CLIENT);else listener.onResults(result("answer"));},30),true,10);completed();assertEquals(2,attempts.get());assertTrue(DiagnosticsManager.report(isolated).contains("reason=ERROR_5"));assertFalse(DiagnosticsManager.report(isolated).contains("engine=STANDARD"));
    }
    @Test public void moreThanThreeRejectionsStillReachAnswer()throws Exception{
        start((listener,n)->main.postDelayed(()->{
            if(n<=4)listener.onError(n%2==0?SpeechRecognizer.ERROR_SPEECH_TIMEOUT:SpeechRecognizer.ERROR_NO_MATCH);
            else if(n==5){Bundle b=result("answer");b.putFloatArray(SpeechRecognizer.CONFIDENCE_SCORES,new float[]{.2f});listener.onResults(b);}
            else if(n==6)listener.onResults(result("answer","decline"));
            else listener.onResults(result("answer"));
        },30),false,30);completed();assertEquals(7,attempts.get());String report=DiagnosticsManager.report(isolated);assertTrue(report.contains("LOW_CONFIDENCE"));assertTrue(report.contains("AMBIGUOUS"));
    }
    @Test public void oldAttemptCannotDispatchDuringNewAttempt()throws Exception{
        RecognitionListener[] old={null};
        start((listener,n)->{if(n==1){old[0]=listener;main.postDelayed(()->listener.onError(7),20);}else{main.postDelayed(()->old[0].onResults(result("decline")),20);main.postDelayed(()->listener.onResults(result("answer")),80);}},false,10);
        completed();assertEquals(2,attempts.get());assertFalse(DiagnosticsManager.report(isolated).contains("action=DECLINE"));
    }
    private View find(View root,String text){if(root instanceof TextView t&&text.contentEquals(t.getText()))return root;if(root instanceof ViewGroup group)for(int i=0;i<group.getChildCount();i++){View found=find(group.getChildAt(i),text);if(found!=null)return found;}return null;}
    @Test public void listenAgainCanReplaceAnActiveAttempt()throws Exception{
        start((listener,n)->{if(n==1)main.postDelayed(()->{View button=find(view,"Listen again");assertNotNull(button);assertTrue(button.isEnabled());button.performClick();},50);else main.postDelayed(()->listener.onResults(result("answer")),30);},false,10);completed();assertEquals(2,attempts.get());assertEquals(2,closed.get());assertTrue(DiagnosticsManager.report(isolated).contains("reason=MANUAL"));
    }
    @Test public void deadlineReleasesAttemptAndRejectsLateCallback()throws Exception{
        start((listener,n)->main.postDelayed(()->listener.onResults(result("answer")),5400),false,5);assertTrue(done.await(8,TimeUnit.SECONDS));Thread.sleep(650);assertEquals("None",DiagnosticsManager.get(isolated,"command"));assertEquals(1,attempts.get());assertEquals(1,closed.get());assertTrue(DiagnosticsManager.report(isolated).contains("reason=DEADLINE"));assertFalse(DiagnosticsManager.report(isolated).contains("outcome=LATCHED"));
    }
    @Test public void expiredPersistedWhatsAppRecordAllowsNewCellularEpisode(){
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{String old=UUID.randomUUID().toString();Config.prefs(isolated).edit().putString("episode",old).putString("episode_source","WHATSAPP").putBoolean("episode_closed",false).putBoolean("episode_opened",true).commit();CallSessionManager.reconcile(isolated,old,false,false,true);assertEquals("",CallSessionManager.id(isolated));assertTrue(CallSessionManager.prepare(isolated,"CELLULAR"));assertEquals("CELLULAR",CallSessionManager.source(isolated));assertNotEquals(old,CallSessionManager.id(isolated));CallSessionManager.ended(isolated,"CELLULAR");});
    }
}
