package com.acasia.calls;
import java.util.Locale;
import java.text.Normalizer;
public final class Commands {
 static final String LEGACY_DECLINE="decline, cut the call, phone kaat de, reject, kaat de, काट दे, not now, call kaat do, कॉल काट दो, फोन काट दो";
 public static final String[] ACTIONS={"ANSWER","DECLINE","SPEAKER","SILENCE"};
 public static final String[] DEFAULTS={"answer, accept call, call utha lo, pick up, utha le, उठा ले, haan utha le, हाँ उठा ले, call uthao, कॉल उठाओ, फोन उठाओ, phone uthao", "decline, cut the call, phone kaat de, reject, kaat de, काट दे, call kaat do, कॉल काट दो, फोन काट दो", "speaker, answer on speaker, put on speaker, speaker pe daal, स्पीकर पर लगाओ, स्पीकर पे डाल", "silence, mute ringtone, chup kar, चुप कर, silent karo, साइलेंट करो"};
 public static String normalize(String s){return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[\\p{P}\\p{S}]+"," ").trim().replaceAll("\\s+"," ");}
 public static String recognized(java.util.List<String> results,float[] confidence,String[] aliases){if(results==null||results.isEmpty()||confidence==null||confidence.length<results.size())return "NONE";String chosen="NONE";for(int i=0;i<results.size();i++){if(!Float.isFinite(confidence[i])||confidence[i]<0.65f||confidence[i]>1f){if(i==0)return "NONE";continue;}String action=parse(results.get(i),aliases);if(i==0&&action.equals("NONE"))return "NONE";if(!action.equals("NONE")){if(!chosen.equals("NONE")&&!chosen.equals(action))return "NONE";chosen=action;}}return chosen;}
 public static String parse(String input){return parse(input,DEFAULTS);}
 public static String parse(String input,String[] aliases){String s=normalize(input),found="NONE";if(s.isEmpty())return found;for(int j=0;j<Math.min(ACTIONS.length,aliases==null?0:aliases.length);j++)for(String alias:(aliases[j]==null?"":aliases[j]).split("[,\\n]"))if(s.equals(normalize(alias))){if(!found.equals("NONE")&&!found.equals(ACTIONS[j]))return "NONE";found=ACTIONS[j];}return found;}
}
