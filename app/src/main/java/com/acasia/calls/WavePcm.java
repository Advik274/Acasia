package com.acasia.calls;

import java.io.*;
import java.nio.*;
import java.nio.charset.StandardCharsets;

/** Bounded reader for the app's synthetic 16-kHz mono PCM fixtures, not user files. */
final class WavePcm {
    static byte[] read(InputStream input)throws IOException{
        ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] block=new byte[4096];int n;
        while((n=input.read(block))!=-1){if(out.size()+n>512000)throw new IOException("Oversized audio asset");out.write(block,0,n);}
        byte[] data=out.toByteArray();if(data.length<44)throw new IOException("Invalid WAV");
        ByteBuffer b=ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);b.position(12);boolean format=false;
        while(b.remaining()>=8){byte[] id=new byte[4];b.get(id);int size=b.getInt();if(size<0||size>b.remaining())throw new IOException("Invalid WAV chunk");
            String name=new String(id,StandardCharsets.US_ASCII);int start=b.position();
            if("fmt ".equals(name)&&size>=16){format=b.getShort()==1&&b.getShort()==1&&b.getInt()==16000;b.position(start+14);format&=b.getShort()==16;}
            if("data".equals(name)){if(!format||(size&1)!=0)throw new IOException("Unsupported PCM");return java.util.Arrays.copyOfRange(data,start,start+size);}
            b.position(start+size+(size%2));
        }
        throw new IOException("No PCM data");
    }
}
