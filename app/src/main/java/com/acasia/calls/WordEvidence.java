package com.acasia.calls;
import android.os.*;
import android.speech.*;
import java.util.*;

final class WordEvidence {
    static final String LEVEL="acasia.command.word.quality";
    static List<RecognitionPart> parts(Bundle b){return Build.VERSION.SDK_INT>=34?b.getParcelableArrayList(SpeechRecognizer.RECOGNITION_PARTS,RecognitionPart.class):null;}
    static int level(Bundle b,String candidate){
        if(b.containsKey(LEVEL))return b.getInt(LEVEL,0);
        if(Build.VERSION.SDK_INT<34)return 0;
        List<RecognitionPart> parts=parts(b);if(parts==null)return 0;
        ArrayList<String> words=new ArrayList<>();int[] levels=new int[parts.size()];
        for(int i=0;i<parts.size();i++){words.add(parts.get(i).getRawText());levels[i]=parts.get(i).getConfidenceLevel();}
        return WordEvidencePolicy.level(candidate,words,levels);
    }
}
