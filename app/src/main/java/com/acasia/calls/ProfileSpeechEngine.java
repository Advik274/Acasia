package com.acasia.calls;

import android.content.*;
import android.media.AudioFormat;
import android.os.*;
import android.speech.*;
import java.io.*;
import java.util.*;

/** One owned microphone supplies both Android offline recognition and local speaker verification. */
final class ProfileSpeechEngine implements SpeechEngine,RecognitionListener {
    static final int STATUS=4301;
    static final int TRANSCRIPT=4302;
    static final String SOURCE_VERIFIED="acasia.source.verified",OWNER_VERIFIED="acasia.owner.verified";
    private final Context context;
    private final RecognitionListener listener;
    private final boolean ownerRequired;
    private final java.util.function.Supplier<AudioInput> inputFactory;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final List<SpeechSourcePolicy.Part> parts=new ArrayList<>();
    private final int marker;
    private volatile boolean closed;
    private volatile boolean finished;
    private SpeechRecognizer recognizer;
    private Intent request;
    private ParcelFileDescriptor[] pipe;
    private AudioInput capture;
    private float[] audio,owner;
    private byte[] pendingInput;
    private volatile String failure;
    ProfileSpeechEngine(Context c,RecognitionListener listener,boolean ownerRequired){this(c,listener,ownerRequired,()->new VoiceCapture(c));}
    ProfileSpeechEngine(Context c,RecognitionListener listener,boolean ownerRequired,java.util.function.Supplier<AudioInput> factory){this(c,listener,ownerRequired,factory,new java.security.SecureRandom().nextInt(SpeechSourcePolicy.MARKERS.length));}
    ProfileSpeechEngine(Context c,RecognitionListener listener,boolean ownerRequired,java.util.function.Supplier<AudioInput> factory,int marker){if(marker<0||marker>=SpeechSourcePolicy.MARKERS.length)throw new IllegalArgumentException("Invalid source marker");this.marker=marker;this.context=c.getApplicationContext();this.listener=listener;this.ownerRequired=ownerRequired;inputFactory=factory;}
    @Override public String failureMessage(){return failure;}
    @Override public boolean suppliedAudio(){return true;}
    private void trace(TraceHistory.Stage stage,String... fields){if(!closed&&request!=null)DiagnosticsManager.trace(context,request.getStringExtra("acasia.trace.episode"),request.getIntExtra("acasia.trace.attempt",0),stage,fields);}
    private void post(Runnable callback){main.post(()->{if(!closed)callback.run();});}
    private void status(String message){post(()->{Bundle b=new Bundle();b.putString("message",message);listener.onEvent(STATUS,b);});}
    @Override public void start(Intent request){
        if(Build.VERSION.SDK_INT<33)throw new IllegalStateException("Voice profile calls require Android 13");
        if(this.request!=null)throw new IllegalStateException("Already started");
        if(ownerRequired){owner=VoiceProfileStore.load(context);if(owner==null)throw new IllegalStateException("No voice profile");}
        this.request=new Intent(request);
        main.postDelayed(()->fail(SpeechRecognizer.ERROR_SPEECH_TIMEOUT,"Voice attempt timed out. Try again or use a button."),10000);
        new Thread(this::supply,"acasia-shared-voice-input").start();
    }
    private void supply(){
        float[] pcm=new float[64000];int offset=0,voiced=0,quiet=0,lastVoiced=0;
        try{
            synchronized(this){if(closed||finished)return;capture=inputFactory.get();}
            post(()->listener.onReadyForSpeech(new Bundle()));
            while(!closed&&offset<pcm.length){
                float[] chunk=capture.read();if(chunk==null)break;
                try{
                    int count=Math.min(chunk.length,pcm.length-offset);System.arraycopy(chunk,0,pcm,offset,count);offset+=count;
                    double energy=0;for(int i=0;i<count;i++)energy+=chunk[i]*chunk[i];double rms=Math.sqrt(energy/Math.max(1,count));
                    if(rms>VoiceProfilePolicy.AUDIO_FLOOR){voiced+=count;quiet=0;lastVoiced=offset;}else quiet+=count;
                    float level=(float)Math.max(0,Math.min(10,(20*Math.log10(rms+1e-8)+60)/4));post(()->listener.onRmsChanged(level));
                    if(offset>=19200&&voiced>=3200&&quiet>=9600)break;
                }finally{Arrays.fill(chunk,0);}
            }
            synchronized(this){if(capture!=null)capture.close();if(closed)return;audio=Arrays.copyOf(pcm,offset);}
            double energy=0;int clipped=0;for(int i=0;i<offset;i++){energy+=pcm[i]*pcm[i];if(Math.abs(pcm[i])>.98f)clipped++;}
            trace(TraceHistory.Stage.CAPTURE,"duration_ms",Integer.toString(offset/16),"voiced_ms",Integer.toString(voiced/16),"rms_milli",Long.toString(Math.round(1000*Math.sqrt(energy/Math.max(1,offset)))),"clipped_permille",Integer.toString(1000*clipped/Math.max(1,offset)));
            // Batch delivery keeps the digitally appended synthetic speech in the same input stream.
            int end=VoiceProfilePolicy.recognitionEnd(offset,lastVoiced);byte[] source=new byte[end*2];
            for(int i=0;i<end;i++){int value=Math.round(Math.max(-1,Math.min(1,pcm[i]))*32767);source[i*2]=(byte)value;source[i*2+1]=(byte)(value>>8);}
            byte[] suffix;try(InputStream input=context.getAssets().open("voice-markers/marker-"+marker+".wav")){suffix=WavePcm.read(input);}
            synchronized(this){if(closed){Arrays.fill(source,(byte)0);return;}pendingInput=source;}post(()->beginRecognition(source,suffix));
        }catch(IOException|RuntimeException e){if(!closed){trace(TraceHistory.Stage.CAPTURE,"reason",e instanceof VoiceCapture.Silenced?"ANDROID_SILENCED":"INPUT_FAILED");post(()->fail(SpeechRecognizer.ERROR_AUDIO,"Audio input unavailable. Use a button or try again."));}}
        finally{Arrays.fill(pcm,0);synchronized(this){if(capture!=null)capture.close();}}
    }
    private void beginRecognition(byte[] source,byte[] suffix){
        if(closed||finished){Arrays.fill(source,(byte)0);return;}
        status("Microphone off - checking your command…");
        try{
            pipe=ParcelFileDescriptor.createPipe();recognizer=SpeechRecognizer.createOnDeviceSpeechRecognizer(context);recognizer.setRecognitionListener(this);
            Intent injected=new Intent(request).putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE,pipe[0])
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT,1).putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING,AudioFormat.ENCODING_PCM_16BIT)
                .putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE,16000).putExtra(RecognizerIntent.EXTRA_SEGMENTED_SESSION,RecognizerIntent.EXTRA_AUDIO_SOURCE);
            if(Build.VERSION.SDK_INT>=34)injected.putExtra(RecognizerIntent.EXTRA_REQUEST_WORD_CONFIDENCE,true);
            recognizer.startListening(injected);
            new Thread(()->{
                try(OutputStream output=new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])){output.write(source);output.write(suffix);output.write(new byte[9600]);trace(TraceHistory.Stage.RECOGNITION,"reason","PIPE_WRITTEN");}
                catch(IOException|RuntimeException e){if(!closed)post(()->fail(SpeechRecognizer.ERROR_AUDIO,"Supplied audio could not be processed. Use a button."));}
                finally{trace(TraceHistory.Stage.RECOGNITION,"reason","PIPE_CLOSED");Arrays.fill(source,(byte)0);synchronized(this){if(pendingInput==source)pendingInput=null;}}
            },"acasia-offline-audio-pipe").start();
        }catch(IOException|RuntimeException e){Arrays.fill(source,(byte)0);fail(SpeechRecognizer.ERROR_CLIENT,"Offline supplied-audio recognition unavailable. Use a button.");}
    }
    private void collect(Bundle b){if(closed||finished)return;ArrayList<String> words=new ArrayList<>();int[] levels=new int[0];if(Build.VERSION.SDK_INT>=34){List<RecognitionPart> raw=WordEvidence.parts(b);if(raw!=null){levels=new int[raw.size()];for(int i=0;i<raw.size();i++){words.add(raw.get(i).getRawText());levels[i]=raw.get(i).getConfidenceLevel();}}}parts.add(new SpeechSourcePolicy.Part(b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION),b.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES),words,levels));}
    private void complete(){
        if(closed||finished)return;finished=true;main.removeCallbacksAndMessages(null);disposeRecognizer();stopInput();
        SpeechSourcePolicy.Result result=SpeechSourcePolicy.extract(parts,marker);
        DiagnosticsManager.set(context,"source_check",result.failure.name());trace(TraceHistory.Stage.SOURCE_CHECK,"reason",result.failure.name(),"parts",Integer.toString(parts.size()));
        ArrayList<String> words=new ArrayList<>();ArrayList<Integer> qualities=new ArrayList<>();for(SpeechSourcePolicy.Part part:parts){words.addAll(part.words);for(int q:part.levels)qualities.add(q);}int[] levels=new int[qualities.size()];for(int i=0;i<levels.length;i++)levels[i]=qualities.get(i);
        int wordQuality=result.verified()?WordEvidencePolicy.level(result.text.get(0),words,levels):0;parts.clear();
        if(!result.verified()){failure="Recognizer did not confirm the supplied audio. Voice matching is unavailable; use buttons.";listener.onError(SpeechRecognizer.ERROR_CLIENT);return;}
        DiagnosticsManager.set(context,"capture","Supplied audio confirmed by on-device recognizer");
        Bundle transcript=new Bundle();transcript.putString("text",result.text.get(0));listener.onEvent(TRANSCRIPT,transcript);
        float[] sample; synchronized(this){sample=audio;audio=null;}
        if(sample==null){failure="No command audio captured. Try again.";listener.onError(SpeechRecognizer.ERROR_NO_MATCH);return;}
        status(ownerRequired?"Checking your voice…":"Checking direct command…");
        new Thread(()->{
            try{
                boolean match=!ownerRequired;
                if(ownerRequired){
                    try(SpeakerEncoder encoder=new SpeakerEncoder(context)){
                        float[] embedding=encoder.encodeCommand(sample);
                        try{float similarity=VoiceProfilePolicy.similarity(owner,embedding);match=similarity>=VoiceProfilePolicy.THRESHOLD;trace(TraceHistory.Stage.SPEAKER,"quality",embedding==null?"INSUFFICIENT_AUDIO":"EMBEDDING_READY","similarity_milli",Integer.toString(Math.round(similarity*1000)),"reason",match?"MATCHED":"REJECTED");}finally{if(embedding!=null)Arrays.fill(embedding,0);}
                    }
                }
                if(closed)return;
                if(!match){failure="Voice did not match, or the sample was too short/noisy. Try saying Answer or utha le clearly.";DiagnosticsManager.set(context,"speaker","Voice not matched / insufficient audio");post(()->listener.onError(SpeechRecognizer.ERROR_NO_MATCH));return;}
                // Whole-input scores cover the appended synthetic source check, not the user's command.
                // A genuine low aggregate score remains a conservative veto; a high augmented score cannot establish command quality.
                float[] commandConfidence=ProfileConfidence.command(result.confidences(),wordQuality);
                trace(TraceHistory.Stage.RECOGNITION,"reason","RESULT","confidence",commandConfidence.length==0?"MISSING":Float.toString(commandConfidence[0]),"word_quality",Integer.toString(wordQuality));
                Bundle out=new Bundle();out.putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION,result.text);out.putFloatArray(SpeechRecognizer.CONFIDENCE_SCORES,commandConfidence);out.putInt(WordEvidence.LEVEL,wordQuality);out.putBoolean(SOURCE_VERIFIED,true);out.putBoolean(OWNER_VERIFIED,ownerRequired);
                DiagnosticsManager.set(context,"speaker",ownerRequired?"Voice profile matched command audio":"Voice matching off");post(()->listener.onResults(out));
            }catch(RuntimeException|LinkageError e){failure="Local voice matching unavailable. Use a button.";post(()->listener.onError(SpeechRecognizer.ERROR_CLIENT));}
            finally{Arrays.fill(sample,0);}
        },"acasia-verify-command-voice").start();
    }
    private void fail(int code,String message){if(closed||finished)return;finished=true;failure=message;main.removeCallbacksAndMessages(null);disposeRecognizer();stopInput();listener.onError(code);}
    private void disposeRecognizer(){if(recognizer!=null){SpeechRecognizer previous=recognizer;recognizer=null;try{previous.cancel();}catch(RuntimeException ignored){}try{previous.destroy();}catch(RuntimeException ignored){}}}
    private synchronized void stopInput(){if(capture!=null)capture.close();if(pipe!=null)for(ParcelFileDescriptor fd:pipe)try{fd.close();}catch(IOException ignored){}}
    @Override public void close(){closed=true;main.removeCallbacksAndMessages(null);stopInput();synchronized(this){if(audio!=null){Arrays.fill(audio,0);audio=null;}if(owner!=null){Arrays.fill(owner,0);owner=null;}if(pendingInput!=null){Arrays.fill(pendingInput,(byte)0);pendingInput=null;}}if(Looper.myLooper()==Looper.getMainLooper()){disposeRecognizer();parts.clear();}else main.post(()->{disposeRecognizer();parts.clear();});}
    public void onReadyForSpeech(Bundle b){trace(TraceHistory.Stage.RECOGNITION,"reason","READY");}public void onBeginningOfSpeech(){trace(TraceHistory.Stage.RECOGNITION,"reason","SPEECH_ONSET");}public void onRmsChanged(float f){}public void onBufferReceived(byte[] b){}public void onEndOfSpeech(){trace(TraceHistory.Stage.RECOGNITION,"reason","ENDPOINT");}public void onPartialResults(Bundle b){}public void onEvent(int t,Bundle b){}
    public void onSegmentResults(Bundle b){collect(b);}public void onEndOfSegmentedSession(){complete();}
    public void onResults(Bundle b){collect(b);complete();}public void onError(int code){fail(code,"Offline recognition could not finish ("+code+"). Try again or use a button.");}
}
