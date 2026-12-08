package com.acasia.calls;

import android.content.Context;
import android.util.AtomicFile;
import java.io.*;

/** App-private, no-backup, bounded embedding only. Never persists PCM, transcripts or names. */
final class VoiceProfileStore {
    private static AtomicFile file(Context c){return new AtomicFile(new File(c.getNoBackupFilesDir(),"owner-voice.bin"));}
    static synchronized float[] load(Context c){
        try(DataInputStream in=new DataInputStream(file(c).openRead())){
            if(!VoiceProfilePolicy.MODEL.equals(in.readUTF()))return null;
            int length=in.readInt();if(length!=VoiceProfilePolicy.DIMENSION)return null;
            float[] embedding=new float[length];for(int i=0;i<length;i++)embedding[i]=in.readFloat();
            if(in.read()!=-1)return null;
            return VoiceProfilePolicy.normalize(embedding);
        }catch(IOException|RuntimeException e){return null;}
    }
    static synchronized void save(Context c,float[] embedding)throws IOException{
        float[] safe=VoiceProfilePolicy.normalize(embedding);if(safe==null||safe.length!=VoiceProfilePolicy.DIMENSION)throw new IOException("Invalid profile");
        AtomicFile target=file(c);FileOutputStream raw=target.startWrite();
        try{DataOutputStream out=new DataOutputStream(raw);out.writeUTF(VoiceProfilePolicy.MODEL);out.writeInt(safe.length);for(float v:safe)out.writeFloat(v);out.flush();target.finishWrite(raw);}
        catch(IOException|RuntimeException e){target.failWrite(raw);throw e;}
    }
    static synchronized void delete(Context c){Config.prefs(c).edit().putBoolean("owner_voice",false).apply();file(c).delete();}
}
