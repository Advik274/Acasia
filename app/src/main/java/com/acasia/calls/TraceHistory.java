package com.acasia.calls;

import java.io.*;
import java.util.*;

/** Bounded metadata only. No API accepts a transcript, caller name, number or audio. */
final class TraceHistory {
    enum Stage { EPISODE, ATTEMPT, CAPTURE, RECOGNITION, SOURCE_CHECK, SPEAKER, DECISION, RETRY, ACTION, END, STALE }
    static final int CALLS=20,EVENTS=96;
    private static final Set<String> KEYS=Set.of("version","engine","language","owner","duration_ms","voiced_ms","rms_milli","clipped_permille","parts","reason","confidence","word_quality","similarity_milli","quality","action","origin","outcome","error","delay_ms","remaining_ms");
    private static final class Event {
        int attempt;long elapsed;Stage stage;final Map<String,String> fields=new LinkedHashMap<>();
    }
    private static final class Call {
        String id,source;long wall,started;final List<Event> events=new ArrayList<>();
    }
    private final List<Call> calls=new ArrayList<>();
    void begin(String id,String source,long wall,long elapsed){
        if(!id.matches("[a-f0-9-]{36}")||!Set.of("CELLULAR","WHATSAPP","TEST").contains(source)||find(id)!=null)return;
        Call c=new Call();c.id=id;c.source=source;c.wall=wall;c.started=elapsed;calls.add(c);while(calls.size()>CALLS)calls.remove(0);
    }
    private Call find(String id){for(Call c:calls)if(c.id.equals(id))return c;return null;}
    void event(String id,int attempt,long now,Stage stage,String... pairs){
        Call c=find(id);if(c==null)return;Event e=new Event();e.stage=stage;e.attempt=Math.max(0,attempt);e.elapsed=Math.max(0,now-c.started);
        for(int i=0;i+1<pairs.length&&e.fields.size()<6;i+=2){String key=pairs[i],value=pairs[i+1];if(KEYS.contains(key)&&value!=null&&value.matches("[A-Za-z0-9_.:/+\\-]{1,48}"))e.fields.put(key,value);}
        c.events.add(e);while(c.events.size()>EVENTS)c.events.remove(0);
    }
    String encode(){
        try{ByteArrayOutputStream raw=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(raw);out.writeInt(1);out.writeInt(calls.size());
            for(Call c:calls){out.writeUTF(c.id);out.writeUTF(c.source);out.writeLong(c.wall);out.writeLong(c.started);out.writeInt(c.events.size());for(Event e:c.events){out.writeInt(e.attempt);out.writeLong(e.elapsed);out.writeUTF(e.stage.name());out.writeInt(e.fields.size());for(var f:e.fields.entrySet()){out.writeUTF(f.getKey());out.writeUTF(f.getValue());}}}
            out.flush();return Base64.getEncoder().encodeToString(raw.toByteArray());
        }catch(IOException e){throw new IllegalStateException(e);}
    }
    static TraceHistory decode(String text){
        TraceHistory h=new TraceHistory();if(text==null||text.isEmpty()||text.length()>2*1024*1024)return h;
        try(DataInputStream in=new DataInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(text)))){
            if(in.readInt()!=1)return h;int count=in.readInt();if(count<0||count>CALLS)return new TraceHistory();
            for(int i=0;i<count;i++){String id=in.readUTF(),source=in.readUTF();long wall=in.readLong(),start=in.readLong();h.begin(id,source,wall,start);if(h.find(id)==null)return new TraceHistory();int n=in.readInt();if(n<0||n>EVENTS)return new TraceHistory();
                for(int j=0;j<n;j++){int attempt=in.readInt();long elapsed=in.readLong();Stage stage=Stage.valueOf(in.readUTF());int fields=in.readInt();if(fields<0||fields>6||elapsed<0)return new TraceHistory();String[] values=new String[fields*2];for(int k=0;k<values.length;k++)values[k]=in.readUTF();h.event(id,attempt,start+elapsed,stage,values);}}
            if(in.read()!=-1)return new TraceHistory();return h;
        }catch(IOException|RuntimeException e){return new TraceHistory();}
    }
    String report(){
        if(calls.isEmpty())return "No call traces yet.";StringBuilder b=new StringBuilder();
        for(int i=calls.size()-1;i>=0;i--){Call c=calls.get(i);b.append(c.source).append(" · ").append(c.id).append(" · start_ms=").append(c.wall).append('\n');for(Event e:c.events){b.append("+").append(e.elapsed).append("ms a").append(e.attempt).append(' ').append(e.stage);for(var f:e.fields.entrySet())b.append(' ').append(f.getKey()).append('=').append(f.getValue());b.append('\n');}b.append('\n');}
        return b.toString();
    }
}
