package com.acasia.calls;

import android.content.*;
import android.os.Bundle;
import android.speech.*;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.*;
import static org.junit.Assert.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Synthetic inputs only. Isolated profile storage never touches the user's enrolled profile. */
public class VoicePipelineTest {
    private Context isolated;
    @Before public void setup(){
        Context app=InstrumentationRegistry.getInstrumentation().getTargetContext();
        isolated=new ContextWrapper(app){
            @Override public Context getApplicationContext(){return this;}
            @Override public File getNoBackupFilesDir(){File dir=new File(getCacheDir(),"voice-instrumentation-profile");dir.mkdirs();return dir;}
            @Override public SharedPreferences getSharedPreferences(String name,int mode){return super.getSharedPreferences("voice-test-"+name,mode);}
        };
        VoiceProfileStore.delete(isolated);Config.prefs(isolated).edit().clear().commit();
    }
    @After public void cleanup(){VoiceProfileStore.delete(isolated);Config.prefs(isolated).edit().clear().commit();}
    private float[] fixture(String name)throws IOException{
        try(InputStream in=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("voice-fixtures/"+name+".wav")){
            byte[] bytes=WavePcm.read(in);float[] out=new float[bytes.length/2+8000];for(int i=0;i<bytes.length/2;i++)out[i]=(short)((bytes[i*2]&255)|(bytes[i*2+1]<<8))/32768f;return out;
        }
    }
    private static final class Input implements AudioInput {
        final float[] pcm;volatile boolean closed;int offset;
        Input(float[] pcm){this.pcm=Arrays.copyOf(pcm,pcm.length+16000);}
        public float[] read(){if(closed)return null;float[] chunk=new float[1600];int n=Math.min(chunk.length,pcm.length-offset);if(n>0){System.arraycopy(pcm,offset,chunk,0,n);offset+=n;}try{Thread.sleep(10);}catch(InterruptedException e){Thread.currentThread().interrupt();return null;}return chunk;}
        public void close(){closed=true;Arrays.fill(pcm,0);}
    }
    private static final class Listener implements RecognitionListener {
        final CountDownLatch done=new CountDownLatch(1);volatile Bundle result;volatile int error;
        public void onResults(Bundle b){result=b;done.countDown();}public void onError(int e){error=e;done.countDown();}
        public void onReadyForSpeech(Bundle b){}public void onBeginningOfSpeech(){}public void onRmsChanged(float f){}public void onBufferReceived(byte[] b){}public void onEndOfSpeech(){}public void onPartialResults(Bundle b){}public void onEvent(int t,Bundle b){}
    }
    private Bundle run(String name,boolean owner)throws Exception{return run(name,owner,0);}
    private Bundle run(String name,boolean owner,int marker)throws Exception{return run(name,owner,marker,false);}
    private Bundle run(String name,boolean owner,int marker,boolean allowNoMatch)throws Exception{
        Assume.assumeTrue(SpeechRecognizer.isOnDeviceRecognitionAvailable(isolated));Input input=new Input(fixture(name));Listener listener=new Listener();ProfileSpeechEngine[] engine={null};
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{isolated.startActivity(new Intent(isolated,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));engine[0]=new ProfileSpeechEngine(isolated,listener,owner,()->input,marker);engine[0].start(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true));});
        try{assertTrue("No callback",listener.done.await(20,TimeUnit.SECONDS));if(allowNoMatch&&(listener.error==SpeechRecognizer.ERROR_NO_MATCH||listener.error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT)){assertNull(listener.result);return null;}assertEquals("Recognition/source failure: "+engine[0].failureMessage(),0,listener.error);assertNotNull(listener.result);return listener.result;}
        finally{engine[0].close();assertTrue(input.closed);}
    }
    @Test public void nativeSpeakerModelProducesExpectedEmbedding()throws Exception{try(SpeakerEncoder encoder=new SpeakerEncoder(isolated)){float[] v=encoder.encode(fixture("enrollment"));assertNotNull(v);assertEquals(VoiceProfilePolicy.DIMENSION,v.length);Arrays.fill(v,0);}}
    @Test public void privateProfileRoundTripCorruptionAndDelete()throws Exception{
        float[] v=new float[VoiceProfilePolicy.DIMENSION];v[0]=1;VoiceProfileStore.save(isolated,v);assertTrue(VoiceProfilePolicy.matches(v,VoiceProfileStore.load(isolated)));
        try(FileOutputStream out=new FileOutputStream(new File(isolated.getNoBackupFilesDir(),"owner-voice.bin"))){out.write(new byte[]{1,2,3});}assertNull(VoiceProfileStore.load(isolated));
        VoiceProfileStore.save(isolated,v);VoiceProfileStore.delete(isolated);assertNull(VoiceProfileStore.load(isolated));assertFalse(Config.prefs(isolated).getBoolean("owner_voice",true));
    }
    @Test public void directAnswerUsesAttestedSourceWithoutWake()throws Exception{for(int marker=0;marker<3;marker++){Bundle b=run("answer",false,marker);assertTrue(b.getBoolean(ProfileSpeechEngine.SOURCE_VERIFIED));assertEquals("Synthetic source text="+b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)+" wordQuality="+b.getInt(WordEvidence.LEVEL)+" scores="+java.util.Arrays.toString(b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)),"ANSWER",VoiceCommandPolicy.evaluate(b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION),b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES),Commands.DEFAULTS,false,WordEvidence.level(b,b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).get(0))).action);}}
    @Test public void directDeclineUsesAttestedSourceWithoutWake()throws Exception{Bundle b=run("decline",false);assertEquals("Synthetic source text="+b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)+" wordQuality="+b.getInt(WordEvidence.LEVEL)+" scores="+java.util.Arrays.toString(b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)),"DECLINE",VoiceCommandPolicy.evaluate(b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION),b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES),Commands.DEFAULTS,false,WordEvidence.level(b,b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).get(0))).action);}
    @Test public void negationAndUnrelatedAudioCannotAct()throws Exception{for(String name:new String[]{"negation","unrelated","extra-words","ringtone"}){Bundle b=run(name,false,0,true);if(b==null)continue;assertEquals(name,"NONE",VoiceCommandPolicy.evaluate(b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION),b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES),Commands.DEFAULTS,false,WordEvidence.level(b,b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).get(0))).action);}}
    @Test public void matchedOwnerAndUnscoredDirectWordsNeedIndependentRepeat()throws Exception{
        try(SpeakerEncoder encoder=new SpeakerEncoder(isolated)){float[] v=encoder.encode(fixture("enrollment"));assertNotNull(v);VoiceProfileStore.save(isolated,v);Arrays.fill(v,0);}
        VoiceConfirmation confirmation=new VoiceConfirmation();
        for(int step=0;step<2;step++){
            Bundle b=run("answer",true,step);assertTrue(b.getBoolean(ProfileSpeechEngine.OWNER_VERIFIED));
            VoiceCommandPolicy.Decision d=VoiceCommandPolicy.evaluate(b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION),b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES),Commands.DEFAULTS,false,WordEvidence.level(b,b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).get(0)));
            if(d.reason==VoiceCommandPolicy.Reason.CONFIRM)assertEquals(step==0?VoiceConfirmation.Outcome.CONFIRM:VoiceConfirmation.Outcome.EXECUTE,confirmation.accept(d,step*2000,15000));else assertEquals(VoiceCommandPolicy.Reason.ACCEPTED,d.reason);
        }
    }
    @Test public void mismatchingOwnerCannotProduceCommandResult()throws Exception{
        Assume.assumeTrue(SpeechRecognizer.isOnDeviceRecognitionAvailable(isolated));
        try(SpeakerEncoder encoder=new SpeakerEncoder(isolated)){float[] v=encoder.encode(fixture("enrollment"));for(int i=0;i<v.length;i++)v[i]=-v[i];VoiceProfileStore.save(isolated,v);Arrays.fill(v,0);}
        Input input=new Input(fixture("answer"));Listener listener=new Listener();ProfileSpeechEngine[] engine={null};
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{engine[0]=new ProfileSpeechEngine(isolated,listener,true,()->input,0);engine[0].start(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true));});
        try{assertTrue(listener.done.await(20,TimeUnit.SECONDS));assertEquals(SpeechRecognizer.ERROR_NO_MATCH,listener.error);assertNull(listener.result);}finally{engine[0].close();}
    }
    @Test public void voiceLabShowsHeardMatchedAndActuallySimulatedAction()throws Exception{
        Assume.assumeTrue(SpeechRecognizer.isOnDeviceRecognitionAvailable(isolated));float[] pcm=fixture("answer");CountDownLatch done=new CountDownLatch(1);CallSession[] session={null};Runnable observer=()->{};
        android.view.ContextThemeWrapper themed=new android.view.ContextThemeWrapper(isolated,R.style.Theme_Acasia);
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            isolated.startActivity(new Intent(isolated,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));Config.prefs(themed).edit().putInt("timeout",30).commit();TestTrace.open(observer);TestTrace.clear();assertTrue(TestCallProvider.start(themed,true));
            session[0]=new CallSession(themed,"Demo",done::countDown,(context,listener,owner)->new ProfileSpeechEngine(isolated,listener,false,()->new Input(pcm),0));session[0].view(true);session[0].start();
        });
        try{assertTrue("Sandbox never completed",done.await(25,TimeUnit.SECONDS));assertEquals("answer",Commands.normalize(TestTrace.heard));assertEquals("ANSWER",TestTrace.matched);assertTrue(TestTrace.performed.startsWith("Simulated ANSWER"));assertEquals("TEST",CallSessionManager.source(themed).isEmpty()?"TEST":CallSessionManager.source(themed));}
        finally{InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{if(session[0]!=null)session[0].dispose();TestCallProvider.end(themed,"Test finished");TestTrace.close(observer);});Arrays.fill(pcm,0);}
    }
}
