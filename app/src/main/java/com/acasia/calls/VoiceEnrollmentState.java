package com.acasia.calls;

import androidx.lifecycle.ViewModel;
import java.util.*;

/** Completed fingerprints survive a pause/rotation in RAM, never in saved state or on disk. */
public final class VoiceEnrollmentState extends ViewModel {
    final List<float[]> samples=new ArrayList<>();
    private final List<String> prompts=new ArrayList<>(Arrays.asList(
        "Answer the phone. I am ready to talk.",
        "Utha le. Haan, main baat kar sakta hoon.",
        "Decline the call. I will call back later.",
        "Call kaat do. Abhi main busy hoon.",
        "Silence the ringing. I need a quiet moment.",
        "Chup kar. Main thodi der mein phone karunga.",
        "Pick up. Hello, can you hear my voice?",
        "Not now. Please let the phone stop ringing."
    ));
    private int alternate=4;
    public VoiceEnrollmentState(){Collections.shuffle(prompts);}
    String prompt(){return prompts.get(Math.min(samples.size(),3));}
    void differentPhrase(){Collections.swap(prompts,Math.min(samples.size(),3),alternate);alternate=4+(alternate-3)%4;}
    void reset(){for(float[] sample:samples)Arrays.fill(sample,0);samples.clear();Collections.shuffle(prompts);}
    @Override protected void onCleared(){reset();}
}
