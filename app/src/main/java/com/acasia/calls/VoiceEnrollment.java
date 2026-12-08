package com.acasia.calls;

import android.content.Context;
import android.os.*;
import java.util.Arrays;

/** Explicit foreground capture: up to eight seconds, or the user's Finish tap. No saved PCM. */
final class VoiceEnrollment implements AutoCloseable {
    interface Result {void finished(float[] embedding,String error);}
    interface Progress {void recording(float seconds,float rms,float peak);}
    private static VoiceEnrollment active;
    private final Context context;
    private final Result result;
    private final Progress progress;
    private final Handler main=new Handler(Looper.getMainLooper());
    private volatile boolean cancelled,finish;
    private VoiceCapture capture;
    private float[] pending;
    VoiceEnrollment(Context c,Result result,Progress progress){context=c.getApplicationContext();this.result=result;this.progress=progress;}
    static synchronized void interrupt(){if(active!=null)active.cancel("A call interrupted this sample. Your completed samples are kept; retry after the call.");}
    void finish(){finish=true;}
    void start(){
        synchronized(VoiceEnrollment.class){if(active!=null)throw new IllegalStateException("Voice setup already active");active=this;}
        new Thread(this::record,"acasia-voice-enrollment").start();
    }
    private void record(){
        float[] pcm=new float[16000*8],embedding=null;SpeakerEncoder speaker=null;String error=null;
        try{
            speaker=new SpeakerEncoder(context);
            synchronized(this){if(cancelled)return;capture=new VoiceCapture(context);}
            int offset=0;long deadline=SystemClock.elapsedRealtime()+10000;
            notifyProgress(0,0,0);
            while(!cancelled&&!finish&&offset<pcm.length&&SystemClock.elapsedRealtime()<deadline){
                float[] chunk=capture.read();if(chunk==null)break;
                try{
                    int count=Math.min(chunk.length,pcm.length-offset);double energy=0;float peak=0;
                    for(int i=0;i<count;i++){energy+=chunk[i]*chunk[i];peak=Math.max(peak,Math.abs(chunk[i]));}
                    System.arraycopy(chunk,0,pcm,offset,count);offset+=count;
                    notifyProgress(offset/16000f,(float)Math.sqrt(energy/Math.max(1,count)),peak);
                }finally{Arrays.fill(chunk,0);}
            }
            synchronized(this){if(capture!=null){capture.close();capture=null;}}
            if(cancelled)return;
            float[] sample=Arrays.copyOf(pcm,offset);
            try{
                error=VoiceProfilePolicy.enrollmentProblem(sample);
                if(error==null){embedding=speaker.encode(sample);if(embedding==null)error="Not enough clear speech for a voice fingerprint. Read the whole phrase normally and try again.";}
            }finally{Arrays.fill(sample,0);}
        }catch(RuntimeException|LinkageError e){if(!cancelled)error="Microphone or local voice model unavailable. Check microphone access, then retry this sample.";}
        finally{
            Arrays.fill(pcm,0);synchronized(this){if(capture!=null){capture.close();capture=null;}}
            if(speaker!=null)speaker.close();
            synchronized(VoiceEnrollment.class){if(active==this)active=null;}
        }
        deliver(embedding,error);
    }
    private void notifyProgress(float seconds,float rms,float peak){main.post(()->{if(!cancelled)progress.recording(seconds,rms,peak);});}
    private synchronized void deliver(float[] embedding,String error){
        if(cancelled){if(embedding!=null)Arrays.fill(embedding,0);return;}
        pending=embedding;
        main.post(()->{
            float[] value;
            synchronized(this){if(cancelled)return;value=pending;pending=null;}
            result.finished(value,error);
        });
    }
    private void cancel(String reason){close();main.post(()->result.finished(null,reason));}
    @Override public synchronized void close(){
        cancelled=true;main.removeCallbacksAndMessages(null);
        if(capture!=null)capture.close();if(pending!=null){Arrays.fill(pending,0);pending=null;}
    }
}
