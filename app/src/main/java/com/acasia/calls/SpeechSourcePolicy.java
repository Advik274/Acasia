package com.acasia.calls;

import java.util.*;

/** Synthetic spoken suffix, supplied digitally and never played aloud: a compatibility heuristic. */
final class SpeechSourcePolicy {
    enum Failure { NONE, NO_PARTS, TOO_MANY_PARTS, INVALID_MARKER, INVALID_CONFIDENCE, MARKER_MISSING }
    static final String[][] MARKERS={
        {"purple pineapple","पर्पल पाइनएप्पल","पर्पल पाइन एप्पल"},
        {"silver watermelon","सिल्वर वॉटरमेलन","सिल्वर वाटरमेलन","सिल्वर वॉटर मेलन"},
        {"orange chocolate","ऑरेंज चॉकलेट","ओरेंज चॉकलेट"}
    };
    static final class Part {
        final List<String> text,words;final float[] scores;final int[] levels;
        Part(List<String> text,float[] scores){this(text,scores,Collections.emptyList(),new int[0]);}
        Part(List<String> text,float[] scores,List<String> words,int[] levels){this.text=text==null?Collections.emptyList():new ArrayList<>(text);this.scores=scores==null?null:scores.clone();this.words=new ArrayList<>(words);this.levels=levels.clone();}
    }
    static final class Result {
        Failure failure=Failure.NO_PARTS;
        final ArrayList<String> text=new ArrayList<>();final ArrayList<Float> scores=new ArrayList<>();
        boolean verified(){return !text.isEmpty();}
        float[] confidences(){float[] out=new float[scores.size()];for(int i=0;i<out.length;i++)out[i]=scores.get(i);return out;}
    }
    static Result extract(List<Part> parts,int marker){
        Result result=new Result();if(marker<0||marker>=MARKERS.length){result.failure=Failure.INVALID_MARKER;return result;}if(parts==null||parts.isEmpty())return result;if(parts.size()>12){result.failure=Failure.TOO_MANY_PARTS;return result;}
        for(int rank=0;rank<3;rank++){
            StringBuilder whole=new StringBuilder();float confidence=1;boolean unknown=false;
            for(Part p:parts){
                if(p.text.isEmpty())continue;int at=Math.min(rank,p.text.size()-1);whole.append(p.text.get(at)).append(' ');
                float s=p.scores!=null&&at<p.scores.length?p.scores[at]:-1;
                if(!Float.isFinite(s)||s>1||(s<0&&s!=-1)){confidence=-2;break;}if(s<0)unknown=true;else confidence=Math.min(confidence,s);
            }
            if(confidence==-2){if(rank==0){result.failure=Failure.INVALID_CONFIDENCE;return result;}continue;}
            String text=Commands.normalize(whole.toString()),candidate=null;
            for(String suffix:MARKERS[marker]){
                String safe=Commands.normalize(suffix);
                if(text.equals(safe)){candidate="";break;}
                if(text.endsWith(" "+safe)){candidate=text.substring(0,text.length()-safe.length()).trim();break;}
            }
            if(candidate==null){if(rank==0){result.failure=Failure.MARKER_MISSING;return result;}continue;}
            if(!result.text.contains(candidate)){result.failure=Failure.NONE;result.text.add(candidate);result.scores.add(unknown?-1:confidence);}
        }
        return result;
    }
}
