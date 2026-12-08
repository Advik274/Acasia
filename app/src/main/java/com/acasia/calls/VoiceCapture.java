package com.acasia.calls;

import android.media.*;
import android.media.audiofx.*;
import android.content.Context;
import android.content.pm.PackageManager;
import android.Manifest;
import java.util.concurrent.atomic.AtomicBoolean;

/** One owned capture supplies recognition and speaker matching; device echo/noise effects are best effort. */
final class VoiceCapture implements AudioInput {
    static final class Silenced extends IllegalStateException {}
    private static final AtomicBoolean OWNED=new AtomicBoolean();
    private AudioRecord record;
    private AcousticEchoCanceler echo;
    private NoiseSuppressor noise;
    private boolean closed;
    VoiceCapture(Context context){
        if(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)throw new SecurityException("Microphone permission missing");
        if(!OWNED.compareAndSet(false,true))throw new IllegalStateException("Voice capture already active");
        try{
            int minimum=AudioRecord.getMinBufferSize(16000,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
            if(minimum<=0)throw new IllegalStateException("Unsupported audio format");
            record=new AudioRecord.Builder().setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(16000).setChannelMask(AudioFormat.CHANNEL_IN_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(Math.max(minimum,16000)).build();
            if(record.getState()!=AudioRecord.STATE_INITIALIZED)throw new IllegalStateException("Microphone initialization failed");
            boolean echoOn=false,noiseOn=false;
            try{if(AcousticEchoCanceler.isAvailable()){echo=AcousticEchoCanceler.create(record.getAudioSessionId());echoOn=echo!=null&&echo.setEnabled(true)==AudioEffect.SUCCESS;}}catch(RuntimeException ignored){}
            try{if(NoiseSuppressor.isAvailable()){noise=NoiseSuppressor.create(record.getAudioSessionId());noiseOn=noise!=null&&noise.setEnabled(true)==AudioEffect.SUCCESS;}}catch(RuntimeException ignored){}
            DiagnosticsManager.set(context,"audio_processing","Device echo cancellation "+(echoOn?"enabled":"unavailable")+"; noise suppression "+(noiseOn?"enabled":"unavailable")+" (best effort)");
            record.startRecording();
            if(record.getRecordingState()!=AudioRecord.RECORDSTATE_RECORDING)throw new IllegalStateException("Microphone not recording");
        }catch(RuntimeException e){close();throw e;}
    }
    public float[] read(){
        AudioRecord current; synchronized(this){if(closed)return null;current=record;}
        AudioRecordingConfiguration config=current.getActiveRecordingConfiguration();
        if(config!=null&&config.isClientSilenced())throw new Silenced();
        short[] pcm=new short[1600];int n=current.read(pcm,0,pcm.length,AudioRecord.READ_BLOCKING);
        if(n<=0){synchronized(this){if(closed)return null;}throw new IllegalStateException("Audio read failed");}
        float[] result=new float[n];for(int i=0;i<n;i++){result[i]=pcm[i]/32768f;pcm[i]=0;}
        return result;
    }
    @Override public synchronized void close(){
        if(closed)return;closed=true;
        try{if(record!=null){try{record.stop();}catch(RuntimeException ignored){}if(echo!=null)try{echo.release();}catch(RuntimeException ignored){}if(noise!=null)try{noise.release();}catch(RuntimeException ignored){}record.release();}}
        finally{record=null;OWNED.set(false);}
    }
}
