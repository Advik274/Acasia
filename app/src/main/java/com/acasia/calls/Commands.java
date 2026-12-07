package com.acasia.calls;
import java.util.Locale;
import java.text.Normalizer;
public final class Commands {
 public static final String[] ACTIONS={"ANSWER","DECLINE","SPEAKER","SILENCE"};
 public static final String[] DEFAULTS={"answer, pick up, utha le, उठा ले, haan utha le, हाँ उठा ले, call uthao, कॉल उठाओ, फोन उठाओ, phone uthao", "decline, reject, kaat de, काट दे, not now, call kaat do, कॉल काट दो, फोन काट दो", "answer on speaker, put on speaker, speaker pe daal, स्पीकर पर लगाओ, स्पीकर पे डाल", "silence, chup kar, चुप कर, silent karo, साइलेंट करो"};
 public static String normalize(String s){return Normalizer.normalize(s==null?"":s,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT).replaceAll("[\\p{P}\\p{S}]+"," ").trim().replaceAll("\\s+"," ");}
 public static String parse(String input){return parse(input,DEFAULTS);}
 public static String parse(String input,String[] aliases){String s=normalize(input),found="NONE";if(s.isEmpty())return found;for(int j=0;j<ACTIONS.length;j++)for(String alias:aliases[j].split("[,\\n]"))if(s.equals(normalize(alias))){if(!found.equals("NONE")&&!found.equals(ACTIONS[j]))return "NONE";found=ACTIONS[j];}return found;}
}
