package com.acasia.calls;
import java.util.*;

/** Word-level quality is accepted only when those words exactly align with the command text. */
final class WordEvidencePolicy {
    static int level(String candidate,List<String> words,int[] levels){
        String expected=Commands.normalize(candidate);if(expected.isEmpty()||words==null||levels==null||words.size()!=levels.length)return 0;
        StringBuilder prefix=new StringBuilder();int minimum=5;
        for(int i=0;i<words.size();i++){
            String word=Commands.normalize(words.get(i));if(word.isEmpty())continue;
            if(levels[i]<1||levels[i]>5)return 0;
            if(prefix.length()>0)prefix.append(' ');prefix.append(word);minimum=Math.min(minimum,levels[i]);
            if(prefix.toString().equals(expected))return minimum;
            if(!expected.startsWith(prefix+" "))return 0;
        }
        return 0;
    }
}
