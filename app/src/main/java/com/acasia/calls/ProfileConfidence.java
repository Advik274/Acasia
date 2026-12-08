package com.acasia.calls;

/** Augmented-input scores cannot establish command quality, but a real low score is a conservative veto. */
final class ProfileConfidence {
    static float[] command(float[] aggregate,int wordQuality){
        float[] scores=aggregate==null?new float[0]:aggregate.clone();
        if(wordQuality!=0||scores.length==0)return scores;
        boolean zeros=true;
        for(float s:scores){if(!Float.isFinite(s)||s>1||s<0&&s!=-1)return scores;if(s!=0)zeros=false;}
        if(zeros||scores[0]<0||scores[0]>=.65f)java.util.Arrays.fill(scores,-1);
        return scores;
    }
}
