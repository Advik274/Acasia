package com.acasia.calls;

import android.content.Context;
import com.k2fsa.sherpa.onnx.*;

/** Worker-thread native model; each use releases streams and keeps PCM only in RAM. */
final class SpeakerEncoder implements AutoCloseable {
    private final SpeakerEmbeddingExtractor extractor;
    SpeakerEncoder(Context context){extractor=new SpeakerEmbeddingExtractor(context.getAssets(),new SpeakerEmbeddingExtractorConfig("voice/speaker.onnx",2,false,"cpu"));}
    float[] encode(float[] pcm){return encode(pcm,false);}
    float[] encodeCommand(float[] pcm){return encode(pcm,true);}
    private float[] encode(float[] pcm,boolean command){
        if(!(command?VoiceProfilePolicy.usableCommandAudio(pcm):VoiceProfilePolicy.usableAudio(pcm)))return null;
        OnlineStream stream=extractor.createStream();
        try{stream.acceptWaveform(pcm,16000);stream.inputFinished();return extractor.isReady(stream)?VoiceProfilePolicy.normalize(extractor.compute(stream)):null;}
        finally{stream.release();}
    }
    public void close(){extractor.release();}
}
