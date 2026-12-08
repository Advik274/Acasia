package com.acasia.calls;

import android.content.*;
import android.media.AudioFormat;
import android.os.*;
import android.speech.*;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import static org.junit.Assert.*;
import java.io.*;
import java.nio.*;
import java.util.*;
import java.util.concurrent.*;

/** Compatibility proof: the on-device recognizer must decode a supplied synthetic stream. */
public class InjectedSpeechTest {
    @Test public void onDeviceRecognizerHonorsSuppliedPcm()throws Exception{
        Context c=InstrumentationRegistry.getInstrumentation().getTargetContext();
        if(!SpeechRecognizer.isOnDeviceRecognitionAvailable(c))return;
        ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();CountDownLatch done=new CountDownLatch(1);StringBuilder text=new StringBuilder();int[] error={0};SpeechRecognizer[] recognizer={null};
        InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{
            c.startActivity(new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            recognizer[0]=SpeechRecognizer.createOnDeviceSpeechRecognizer(c);recognizer[0].setRecognitionListener(new RecognitionListener(){
                private void collect(Bundle b){ArrayList<String> words=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(words!=null&&!words.isEmpty())text.append(words.get(0)).append(' ');}
                public void onResults(Bundle b){collect(b);done.countDown();}public void onSegmentResults(Bundle b){collect(b);}public void onEndOfSegmentedSession(){done.countDown();}public void onError(int e){error[0]=e;done.countDown();}
                public void onReadyForSpeech(Bundle b){}public void onBeginningOfSpeech(){}public void onRmsChanged(float f){}public void onBufferReceived(byte[] b){}public void onEndOfSpeech(){}public void onPartialResults(Bundle b){}public void onEvent(int t,Bundle b){}
            });
            Intent request=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM).putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-IN").putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE,pipe[0]).putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT,1).putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING,AudioFormat.ENCODING_PCM_16BIT).putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE,16000).putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION,RecognizerIntent.EXTRA_AUDIO_SOURCE);
            recognizer[0].startListening(request);
        });
        try{
            try(InputStream in=InstrumentationRegistry.getInstrumentation().getContext().getAssets().open("voice-fixtures/answer.wav");OutputStream out=new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])){
                byte[] wav=in.readAllBytes();ByteBuffer b=ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);b.position(12);
                while(b.remaining()>=8){byte[] id=new byte[4];b.get(id);int n=b.getInt();if(new String(id,java.nio.charset.StandardCharsets.US_ASCII).equals("data")){out.write(wav,b.position(),n);out.write(new byte[16000]);break;}b.position(b.position()+n+(n%2));}
            }
            assertTrue("Supplied source timed out",done.await(20,TimeUnit.SECONDS));assertEquals("Recognition error",0,error[0]);assertTrue("Recognizer did not decode supplied synthetic phrase",Commands.normalize(text.toString()).contains("answer"));
        }finally{pipe[0].close();InstrumentationRegistry.getInstrumentation().runOnMainSync(()->{recognizer[0].cancel();recognizer[0].destroy();});}
    }
}
