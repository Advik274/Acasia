package com.acasia.calls;

/** Pure numeric policy. Similarity is not a probability or an authentication guarantee. */
final class VoiceProfilePolicy {
    static final String MODEL = "campplus-voxceleb-v1-sha98daf9bc";
    static final int DIMENSION = 512;
    static final float THRESHOLD = .55f;
    static final double AUDIO_FLOOR = .003;
    static float[] normalize(float[] input) {
        if (input == null || input.length < 16 || input.length > 1024) return null;
        double norm = 0;
        for (float v : input) { if (!Float.isFinite(v)) return null; norm += v * (double)v; }
        if (norm < 1e-12) return null;
        float[] result = input.clone();
        for (int i=0;i<result.length;i++) result[i] /= Math.sqrt(norm);
        return result;
    }
    static float similarity(float[] a, float[] b) {
        a=normalize(a); b=normalize(b);
        if(a==null||b==null||a.length!=b.length)return -1;
        double sum=0; for(int i=0;i<a.length;i++)sum+=a[i]*b[i];
        return (float)Math.max(-1,Math.min(1,sum));
    }
    static boolean matches(float[] owner,float[] candidate) {return similarity(owner,candidate)>=THRESHOLD;}
    static float[] average(java.util.List<float[]> samples) {
        if(samples==null||samples.size()!=3)return null;
        float[] first=normalize(samples.get(0));if(first==null)return null;
        float[] sum=new float[first.length];
        for(float[] sample:samples){
            float[] n=normalize(sample);if(n==null||n.length!=sum.length)return null;
            for(float[] other:samples)if(!matches(n,other))return null;
            for(int i=0;i<n.length;i++)sum[i]+=n[i];
        }
        return normalize(sum);
    }
    static boolean usableAudio(float[] pcm) {return audioProblem(pcm,40)==null;}
    static boolean usableCommandAudio(float[] pcm){return audioProblem(pcm,10)==null;}
    static String enrollmentProblem(float[] pcm){return audioProblem(pcm,40);}
    private static String audioProblem(float[] pcm,int minimumFrames) {
        if(pcm==null||pcm.length<16000)return "Recording was too short. Read the whole phrase, then tap Finish.";
        if(pcm.length>16000*8)return "Recording exceeded eight seconds. Try a shorter phrase.";
        int loudFrames=0,clipped=0;
        for(int pos=0;pos+320<=pcm.length;pos+=320){
            double energy=0;
            for(int i=pos;i<pos+320;i++){float v=pcm[i];if(!Float.isFinite(v))return "Microphone returned invalid audio. Try again.";energy+=v*v;if(Math.abs(v)>.98f)clipped++;}
            if(Math.sqrt(energy/320)>AUDIO_FLOOR)loudFrames++;
        }
        if(clipped>=pcm.length*.02)return "Audio is clipping. Move a little farther from the microphone and use your normal voice.";
        if(loudFrames<minimumFrames)return "Not enough audible speech. Check microphone access and read the whole phrase in your normal voice.";
        return null;
    }
    // With no detected voiced frame, preserve the input rather than truncating it to 40 ms.
    static int recognitionEnd(int captured,int lastVoiced){return lastVoiced<=0?captured:Math.min(captured,lastVoiced+640);}
}
